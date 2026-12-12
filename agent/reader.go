package main

import (
	"bufio"
	"crypto/sha256"
	"encoding/hex"
	"errors"
	"io"
	"os"
	"path/filepath"
	"time"
)

const maxLineBytes = 64 * 1024
const maxScanBytes = 1024 * 1024

func prefixHash(f *os.File, size int) (string, error) {
	if size == 0 {
		return "", nil
	}
	data := make([]byte, size)
	if _, err := f.ReadAt(data, 0); err != nil {
		return "", err
	}
	hash := sha256.Sum256(data)
	return hex.EncodeToString(hash[:]), nil
}
func openTracked(src source, cp *sourceCheckpoint) (*os.File, error) {
	f, err := openSourceLog(src, src.Path)
	if err == nil {
		info, statErr := f.Stat()
		if statErr != nil || !info.Mode().IsRegular() {
			f.Close()
			return nil, errors.New("source_not_regular")
		}
		id, idErr := fileIdentity(f)
		if idErr != nil {
			f.Close()
			return nil, idErr
		}
		if cp.Identity == "" || id == cp.Identity {
			return f, nil
		}
	}
	if cp.Identity != "" {
		files := make(map[string]*os.File)
		restoreRotated(src, map[string]string{cp.Identity: src.ID}, files)
		if old := files[src.ID]; old != nil {
			if f != nil {
				f.Close()
			}
			return old, nil
		}
	}
	if err != nil {
		return nil, errors.New("source_unreadable")
	}
	cp.Identity = ""
	cp.Offset = 0
	cp.Prefix = ""
	cp.PrefixBytes = 0
	cp.Skipping = false
	cp.GapCount++
	return f, nil
}

// 重启时一次搜索同目录全部失去活动路径的检查点。
func restoreRotated(src source, missing map[string]string, files map[string]*os.File) {
	dir := filepath.Dir(src.Path)
	d, err := os.Open(dir)
	if err != nil {
		return
	}
	names, _ := d.Readdirnames(1024)
	d.Close()
	for _, name := range names {
		f, err := openSourceLog(src, filepath.Join(dir, name))
		if err != nil {
			continue
		}
		if info, err := f.Stat(); err == nil && info.Mode().IsRegular() {
			id, _ := fileIdentity(f)
			if key, ok := missing[id]; ok {
				files[key] = f
				delete(missing, id)
				if len(missing) == 0 {
					return
				}
				continue
			}
		}
		f.Close()
	}
}

func openSourceLog(src source, path string) (*os.File, error) {
	if src.Directory == "" {
		return openLog(path)
	}
	info, err := os.Lstat(path)
	if err != nil || !info.Mode().IsRegular() {
		return nil, errors.New("source_unreadable")
	}
	file, err := openLog(path)
	if err != nil {
		return nil, err
	}
	opened, err := file.Stat()
	if err != nil || !os.SameFile(info, opened) {
		file.Close()
		return nil, errors.New("source_unreadable")
	}
	return file, nil
}

// scanFile 返回的是已完整消费行的偏移。普通半行留待下次，超长行流式丢弃且记录失败数。
func scanFile(f *os.File, cp *sourceCheckpoint, p *logParser) ([]logRecord, bool, error) {
	if _, err := f.Seek(cp.Offset, io.SeekStart); err != nil {
		return nil, false, err
	}
	reader := bufio.NewReaderSize(f, 16*1024)
	rows := make([]logRecord, 0, 512)
	minutes := map[int64]bool{}
	readBytes := 0
	eof := false
	for len(rows) < 2000 && readBytes < maxScanBytes {
		lineStart := cp.Offset
		consumed := 0
		line := make([]byte, 0, 1024)
		skipping := cp.Skipping
		for {
			part, err := reader.ReadSlice('\n')
			consumed += len(part)
			readBytes += len(part)
			if !skipping {
				if consumed > maxLineBytes {
					skipping = true
					line = nil
				} else {
					line = append(line, part...)
				}
			}
			if err == bufio.ErrBufferFull {
				if skipping && readBytes >= maxScanBytes {
					cp.Offset = lineStart + int64(consumed)
					cp.Skipping = true
					return rows, false, nil
				}
				continue
			}
			if err != nil {
				if err != io.EOF {
					return nil, false, err
				}
				eof = true
				if skipping {
					cp.Offset = lineStart + int64(consumed)
					cp.Skipping = true
				}
				return rows, eof, nil
			}
			cp.Offset = lineStart + int64(consumed)
			cp.Skipping = false
			if skipping {
				cp.ParseFailures++
				break
			}
			row, parseErr := p.parse(string(line[:len(line)-1]))
			if parseErr != nil {
				cp.ParseFailures++
				break
			}
			if row.Timestamp > time.Now().Add(5*time.Minute).UnixMilli() {
				cp.ParseFailures++
				break
			}
			minute := row.Timestamp / 60000
			if !minutes[minute] && len(minutes) >= 720 {
				cp.Offset = lineStart
				return rows, false, nil
			}
			minutes[minute] = true
			rows = append(rows, row)
			break
		}
	}
	return rows, eof, nil
}
