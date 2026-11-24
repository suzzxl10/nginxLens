package main

import (
	"context"
	"encoding/base64"
	"io"
	"log"
	"net/http"
	"os"
	"path/filepath"
	"slices"
	"strings"
	"time"
	"unicode"
	"unicode/utf8"
)

const maxDirectoryFiles = 256

type directoryListing struct {
	Path        string   `json:"path"`
	Directories []string `json:"directories"`
	Readable    bool     `json:"readable"`
	Truncated   bool     `json:"truncated"`
}

func directoryPath(path string) bool {
	return strings.HasPrefix(path, "/") && strings.HasSuffix(path, "/")
}

func groupedPath(path string) bool {
	return directoryPath(path) || strings.Contains(path, "*")
}

func groupFolder(path string) string {
	if directoryPath(path) {
		return filepath.Clean(path)
	}
	return filepath.Dir(path)
}

func matchesGroup(path, file string) bool {
	if filepath.Dir(file) != groupFolder(path) {
		return false
	}
	name := strings.ToLower(filepath.Base(file))
	if strings.HasPrefix(name, ".") || !strings.HasSuffix(name, ".log") ||
		name == "error.log" || strings.HasSuffix(name, "_error.log") || strings.HasSuffix(name, "-error.log") {
		return false
	}
	if directoryPath(path) {
		return true
	}
	prefix, suffix, _ := strings.Cut(filepath.Base(path), "*")
	filename := filepath.Base(file)
	return len(filename) >= len(prefix)+len(suffix) && strings.HasPrefix(filename, prefix) && strings.HasSuffix(filename, suffix)
}

func (r *runner) reportDirectories(ctx context.Context, encoded string) {
	if encoded == "" {
		return
	}
	decoded, err := base64.RawURLEncoding.DecodeString(encoded)
	path := string(decoded)
	if err != nil || !filepath.IsAbs(path) || filepath.Clean(path) != path || len(path) > 512 {
		return
	}
	listing := listDirectories(path)
	if err := r.client.send(ctx, http.MethodPost, "/app-api/nginxlens/agent/directories", listing, nil); err != nil {
		log.Printf("目录列表上报失败: %v", err)
	}
}

func listDirectories(path string) directoryListing {
	listing := directoryListing{Path: path, Directories: []string{}}
	dir, err := openDirectory(path)
	if err != nil {
		return listing
	}
	defer dir.Close()
	for {
		entries, err := dir.ReadDir(128)
		if err != nil && err != io.EOF {
			return directoryListing{Path: path, Directories: []string{}}
		}
		for _, entry := range entries {
			child := filepath.Join(path, entry.Name())
			if !entry.IsDir() || strings.HasPrefix(entry.Name(), ".") || len(child) > 512 ||
				!utf8.ValidString(child) || strings.IndexFunc(child, unicode.IsControl) >= 0 {
				continue
			}
			if len(listing.Directories) == 128 {
				listing.Truncated = true
				listing.Readable = true
				return listing
			}
			listing.Directories = append(listing.Directories, child)
		}
		if err == io.EOF {
			listing.Readable = true
			return listing
		}
	}
}

func (r *runner) directorySources(src source) []source {
	existing := r.state.Checkpoints[src.ID]
	firstScan := existing == nil || existing.Config.Path != src.Path
	folder := groupFolder(src.Path)
	if !strings.HasPrefix(folder, "/") || !filepath.IsAbs(folder) || folder == "/" ||
		strings.ContainsAny(folder, "*?[]") ||
		(!directoryPath(src.Path) && (strings.Count(src.Path, "*") != 1 || !strings.HasSuffix(src.Path, ".log"))) {
		r.errors[src.ID] = "source_unreadable"
		return nil
	}
	dir, err := openDirectory(folder)
	if err != nil {
		r.errors[src.ID] = "source_unreadable"
		return nil
	}
	defer dir.Close()
	present := make(map[string]source)
	for {
		entries, err := dir.ReadDir(128)
		if err != nil && err != io.EOF {
			r.errors[src.ID] = "source_unreadable"
			return nil
		}
		for _, entry := range entries {
			path := filepath.Join(folder, entry.Name())
			if !entry.Type().IsRegular() || !matchesGroup(src.Path, path) {
				continue
			}
			file := src
			file.Directory, file.Path = src.Path, path
			if len(present) >= maxDirectoryFiles {
				r.errors[src.ID] = "source_unreadable"
				return nil
			}
			present[file.checkpointKey()] = file
		}
		if err == io.EOF {
			break
		}
	}
	next := r.copyState()
	if existing != nil && !groupedPath(existing.Config.Path) && matchesGroup(src.Path, existing.Config.Path) {
		moved := cloneCheckpoint(existing)
		moved.Config.Directory = src.Path
		key := moved.Config.checkpointKey()
		next.Checkpoints[key] = moved
		r.moveFileHandle(src.ID, key)
	}
	names := make([]string, 0, len(present))
	for _, file := range present {
		names = append(names, filepath.Base(file.Path))
	}
	slices.Sort(names)
	if firstScan || existing.Config.ConfigVersion != src.ConfigVersion || !slices.Equal(names, existing.DirectoryFiles) {
		next.Checkpoints[src.ID] = &sourceCheckpoint{
			Config: src, DirectoryFiles: names, CoverageStart: time.Now().UnixMilli(),
		}
	}
	tracked := 0
	for _, cp := range next.Checkpoints {
		if cp.Config.ID == src.ID && cp.Config.Directory != "" && matchesGroup(src.Path, cp.Config.Path) {
			tracked++
		}
	}
	files := make([]source, 0, len(present))
	for key, file := range present {
		cp := next.Checkpoints[key]
		if cp == nil {
			if tracked == maxDirectoryFiles {
				r.errors[src.ID] = "source_unreadable"
				continue
			}
			if !firstScan {
				file.HistoryMode = "from_beginning"
			}
			next.Checkpoints[key] = &sourceCheckpoint{Config: file}
			tracked++
		} else {
			file.HistoryMode = cp.Config.HistoryMode
			if cp.Config.Directory != src.Path {
				updated := cloneCheckpoint(cp)
				updated.Config.Directory = src.Path
				next.Checkpoints[key] = updated
			}
		}
		files = append(files, file)
	}
	for key, f := range r.files {
		cp := next.Checkpoints[key]
		if cp == nil || cp.Config.ID != src.ID || cp.Config.Directory != src.Path || present[key].ID != "" {
			continue
		}
		// Drain the old file once more, then release the handle while keeping its checkpoint.
		if info, err := f.Stat(); err == nil && cp.Offset < info.Size() {
			file := src
			file.Directory, file.Path, file.HistoryMode = src.Path, cp.Config.Path, cp.Config.HistoryMode
			files = append(files, file)
		} else {
			f.Close()
			delete(r.files, key)
			delete(r.errors, key)
		}
	}
	if err := r.commit(next); err != nil {
		r.errors[src.ID] = "checkpoint_failed"
		return nil
	}
	return files
}

func openDirectory(path string) (*os.File, error) {
	info, err := os.Stat(path)
	if err != nil {
		return nil, err
	}
	if !info.IsDir() {
		return nil, &os.PathError{Op: "readdir", Path: path, Err: os.ErrInvalid}
	}
	file, err := openLog(path)
	if err != nil {
		return nil, err
	}
	if info, err := file.Stat(); err != nil || !info.IsDir() {
		file.Close()
		return nil, &os.PathError{Op: "readdir", Path: path, Err: os.ErrInvalid}
	}
	return file, nil
}

func (r *runner) directoryProgress(src source, active []source, item *sourceProgress) {
	for key, cp := range r.state.Checkpoints {
		if cp.Config.ID != src.ID || cp.Config.Directory != src.Path || cp.Config.ConfigVersion != src.ConfigVersion {
			continue
		}
		item.ReadOffset += cp.Offset
		item.ParseFailures += cp.ParseFailures
		item.GapCount += cp.GapCount
		item.DroppedDetails += cp.DroppedDetails
		item.LastSuccess = max(item.LastSuccess, cp.LastSuccess)
		if cp.Pending != nil {
			item.PendingBatches++
		}
		if state := r.errors[key]; state != "" && (item.State == "waiting" || item.State == "backlog") {
			item.State = state
		}
	}
	if item.State == "waiting" {
		if item.PendingBatches > 0 {
			item.State = "backlog"
		} else if item.LastSuccess > 0 {
			item.State = "ready"
		}
	}
	if len(active) == 0 || r.errors[src.ID] != "" {
		return
	}
	start := r.state.Checkpoints[src.ID].CoverageStart
	var end int64
	for _, file := range active {
		cp := r.state.Checkpoints[file.checkpointKey()]
		if cp == nil || cp.Config.ConfigVersion != src.ConfigVersion || cp.CoverageEnd == 0 {
			return
		}
		start = max(start, cp.CoverageStart)
		if end == 0 || cp.CoverageEnd < end {
			end = cp.CoverageEnd
		}
	}
	if start <= end {
		item.CoverageStart, item.CoverageEnd = start, end
		if item.State == "waiting" {
			item.State = "ready"
		}
	}
}
