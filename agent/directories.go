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
	return r.reconcileDirectory(src, present)
}

func (r *runner) reconcileDirectory(src source, present map[string]source) []source {
	existing := r.state.Checkpoints[src.ID]
	firstScan := existing == nil || existing.Config.Path != src.Path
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
	parent := &sourceCheckpoint{Config: src}
	if !firstScan && existing.Config.ConfigVersion == src.ConfigVersion {
		parent = cloneCheckpoint(existing)
	}
	if parent.CoverageStart == 0 || !slices.Equal(names, parent.DirectoryFiles) {
		parent.DirectoryFiles = names
		parent.CoverageStart = time.Now().UnixMilli()
		r.moveRenamedFiles(src, next, present)
	}
	next.Checkpoints[src.ID] = parent
	files := make([]source, 0, len(present))
	for key, file := range present {
		cp := next.Checkpoints[key]
		if cp == nil {
			if !firstScan {
				file.HistoryMode = "from_beginning"
			}
			next.Checkpoints[key] = &sourceCheckpoint{Config: file}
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
	// 上限只约束本轮匹配的文件。已消失文件排空两轮后回收，未确认批次始终保留。
	for key, cp := range next.Checkpoints {
		if cp.Config.ID != src.ID || cp.Config.Directory != src.Path || present[key].ID != "" || cp.Pending != nil {
			continue
		}
		f := r.files[key]
		if f == nil && cp.Identity != "" {
			// 重启时旧文件可能已轮转到不再匹配的文件名。
			tracked := cloneCheckpoint(cp)
			if old, err := openTracked(cp.Config, tracked); err == nil {
				if tracked.Identity == cp.Identity {
					f = old
					r.files[key] = old
				} else {
					old.Close()
				}
			}
		}
		if f != nil {
			info, err := f.Stat()
			if err != nil {
				r.errors[key] = "source_unreadable"
				continue
			}
			if cp.Offset < info.Size() {
				file := src
				file.Directory, file.Path, file.HistoryMode = src.Path, cp.Config.Path, cp.Config.HistoryMode
				files = append(files, file)
				continue
			}
		}
		if cp.Drained == 0 {
			updated := cloneCheckpoint(cp)
			updated.Drained = 1
			next.Checkpoints[key] = updated
			continue
		}
		if cp.Config.ConfigVersion == src.ConfigVersion {
			parent.ParseFailures += cp.ParseFailures
			parent.GapCount += cp.GapCount
			parent.DroppedDetails += cp.DroppedDetails
			parent.LastSuccess = max(parent.LastSuccess, cp.LastSuccess)
		}
		delete(next.Checkpoints, key)
		r.releaseFile(key)
	}
	if err := r.commit(next); err != nil {
		r.errors[src.ID] = "checkpoint_failed"
		return nil
	}
	return files
}

// 轮转后的文件名仍匹配同一来源时，偏移和待发批次跟随文件身份，避免从头再读。
func (r *runner) moveRenamedFiles(src source, next *journalState, present map[string]source) {
	byIdentity := make(map[string]string)
	for key, cp := range next.Checkpoints {
		if cp.Config.ID == src.ID && cp.Config.Directory == src.Path && cp.Identity != "" {
			byIdentity[cp.Identity] = key
		}
	}
	for key, file := range present {
		if len(byIdentity) == 0 || next.Checkpoints[key] != nil {
			continue
		}
		f, err := openSourceLog(file, file.Path)
		if err != nil {
			continue
		}
		id, err := fileIdentity(f)
		info, statErr := f.Stat()
		f.Close()
		oldKey, found := byIdentity[id]
		if err != nil || statErr != nil || !found {
			continue
		}
		cp := next.Checkpoints[oldKey]
		if old, err := os.Stat(cp.Config.Path); err == nil && os.SameFile(old, info) {
			continue
		}
		moved := cloneCheckpoint(cp)
		moved.Config.Path = file.Path
		moved.Drained = 0
		next.Checkpoints[key] = moved
		delete(next.Checkpoints, oldKey)
		delete(byIdentity, id)
		r.moveFileHandle(oldKey, key)
		if retry, ok := r.rejected[oldKey]; ok {
			r.rejected[key] = retry
			delete(r.rejected, oldKey)
		}
		delete(r.errors, oldKey)
	}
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
	if parent := r.state.Checkpoints[src.ID]; parent != nil && parent.Config.ConfigVersion == src.ConfigVersion {
		item.ParseFailures = parent.ParseFailures
		item.GapCount = parent.GapCount
		item.DroppedDetails = parent.DroppedDetails
		item.LastSuccess = parent.LastSuccess
	}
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
