package main

import (
	"context"
	"encoding/base64"
	"encoding/json"
	"fmt"
	"io"
	"net/http"
	"os"
	"path/filepath"
	"strings"
	"testing"
)

const testFormat = `$remote_addr [$time_local] "$request" $status`
const testLine = "198.51.100.1 [27/Nov/2025:13:15:00 +0800] \"GET / HTTP/1.1\" 200\n"

func testRunner(t *testing.T, dir string) *runner {
	t.Helper()
	c, err := newClient("http://127.0.0.1", "1", "test", "")
	if err != nil {
		t.Fatal(err)
	}
	r, err := newRunner(config{DataDir: dir}, c)
	if err != nil {
		t.Fatal(err)
	}
	r.state.Policy = agentPolicy{Version: 1, RuleVersion: 1, VisitorHashKey: base64.StdEncoding.EncodeToString(make([]byte, 32))}
	return r
}

func TestPausedSourceKeepsOffsetAndRetriesFrozenBatch(t *testing.T) {
	dir := t.TempDir()
	r := testRunner(t, dir)
	src := source{ID: "1", Path: filepath.Join(dir, "access.log"), ConfigVersion: 1, FormatContent: testFormat}
	if err := os.WriteFile(src.Path, []byte(testLine), 0600); err != nil {
		t.Fatal(err)
	}
	ctx := context.Background()
	if _, err := r.collectWithContext(ctx, src); err != nil {
		t.Fatal(err)
	}
	frozen := r.state.Checkpoints[src.ID].Pending.ID
	src.Paused = true
	src.ConfigVersion++
	reports, sent := 0, 0
	transport := geoTestTransport(func(req *http.Request) (*http.Response, error) {
		var data any
		switch req.URL.Path {
		case "/app-api/nginxlens/agent/heartbeat":
		case "/app-api/nginxlens/agent/policy":
			data = r.state.Policy
		case sourcesPath:
			if req.Header.Get("X-NginxLens-Source-Pause") != "1" {
				t.Fatal("未声明停用来源能力")
			}
			data = []source{src}
		case "/app-api/nginxlens/agent/aggregate-batches":
			var batch aggregateBatch
			if err := json.NewDecoder(req.Body).Decode(&batch); err != nil {
				t.Fatal(err)
			}
			if (sent == 0) != (batch.ID == frozen) || batch.Buckets[0].Requests != 1 {
				t.Fatal("停用应重试原批次，恢复后只读取新增行")
			}
			sent++
			data = map[string]string{"batchId": batch.ID}
		case "/app-api/nginxlens/agent/progress":
			var report struct{ Sources []sourceProgress }
			if err := json.NewDecoder(req.Body).Decode(&report); err != nil {
				t.Fatal(err)
			}
			reports += len(report.Sources)
		default:
			t.Fatalf("意外的接口 %s", req.URL.Path)
		}
		body, err := json.Marshal(map[string]any{"code": 0, "data": data})
		if err != nil {
			t.Fatal(err)
		}
		return &http.Response{StatusCode: 200, Body: io.NopCloser(strings.NewReader(string(body)))}, nil
	})
	r.client.http.Transport = transport
	if err := os.WriteFile(src.Path, []byte(testLine+testLine), 0600); err != nil {
		t.Fatal(err)
	}
	r.tick(ctx)
	cp := r.state.Checkpoints[src.ID]
	if sent != 1 || reports != 0 || len(r.files) != 0 || cp.CoverageEnd != 0 || cp.Pending != nil || cp.Offset != int64(len(testLine)) {
		t.Fatal("停用后应关闭文件、保留进度并清空覆盖")
	}
	r.close()
	r = testRunner(t, dir)
	defer r.close()
	r.client.http.Transport = transport
	r.tick(ctx)
	if sent != 1 || reports != 0 || len(r.files) != 0 {
		t.Fatal("重启后不应读取已停用来源")
	}
	src.Paused = false
	src.ConfigVersion++
	r.tick(ctx)
	if sent != 2 || reports != 1 || r.state.Checkpoints[src.ID].Offset != int64(2*len(testLine)) {
		t.Fatal("恢复后未从上次偏移继续")
	}
	r.state.Checkpoints[src.ID].CoverageEnd = 1
	r.tick(ctx)
	if r.idleDirty || r.state.Checkpoints[src.ID].CoverageEnd <= 1 {
		t.Fatal("空闲覆盖更新未在本轮提交")
	}
}

func TestDirectoryReclaimsOnlyDrainedFiles(t *testing.T) {
	dir := t.TempDir()
	r := testRunner(t, dir)
	defer r.close()
	src := source{ID: "1", Path: filepath.Join(dir, "*.log"), ConfigVersion: 1, HistoryMode: "new_only"}
	r.state.Checkpoints[src.ID] = &sourceCheckpoint{Config: src}
	file := src
	file.Directory = src.Path
	for i := range maxDirectoryFiles {
		file.Path = filepath.Join(dir, fmt.Sprintf("old%d.log", i))
		r.state.Checkpoints[file.checkpointKey()] = &sourceCheckpoint{Config: file, ParseFailures: 1}
	}
	pending := file.checkpointKey()
	r.state.Checkpoints[pending].Pending = &aggregateBatch{SourceID: src.ID, ID: "retry"}
	file.Path = filepath.Join(dir, "new.log")
	for range 2 {
		files := r.reconcileDirectory(src, map[string]source{file.checkpointKey(): file})
		if len(files) != 1 || files[0].HistoryMode != "from_beginning" || r.errors[src.ID] != "" {
			t.Fatal("历史文件占用了活动文件名额")
		}
	}
	item := sourceProgress{}
	r.directoryProgress(src, nil, &item)
	if len(r.state.Checkpoints) != 3 || item.PendingBatches != 1 || item.ParseFailures != maxDirectoryFiles {
		t.Fatalf("回收时丢失待重试批次或累计计数，检查点 %d，状态 %+v", len(r.state.Checkpoints), item)
	}
}

func TestDirectoryRotationAfterRestart(t *testing.T) {
	for _, name := range []string{"access.log.1", "archive.log"} {
		t.Run(name, func(t *testing.T) {
			dir := t.TempDir()
			r := testRunner(t, dir)
			src := source{ID: "1", Path: filepath.Join(dir, "*.log"), ConfigVersion: 1, FormatContent: testFormat, HistoryMode: "new_only"}
			file := src
			file.Directory, file.Path = src.Path, filepath.Join(dir, "access.log")
			if err := os.WriteFile(file.Path, []byte(testLine), 0600); err != nil {
				t.Fatal(err)
			}
			r.reconcileDirectory(src, map[string]source{file.checkpointKey(): file})
			if rows, err := r.collectWithContext(context.Background(), file); err != nil || len(rows) != 0 {
				t.Fatal("首次接入应跳过历史")
			}
			r.close()
			if err := os.WriteFile(file.Path, []byte(testLine+testLine), 0600); err != nil {
				t.Fatal(err)
			}
			old := filepath.Join(dir, name)
			if err := os.Rename(file.Path, old); err != nil {
				t.Fatal(err)
			}
			r = testRunner(t, dir)
			defer r.close()
			present := make(map[string]source)
			if strings.HasSuffix(name, ".log") {
				file.Path = old
				present[file.checkpointKey()] = file
			}
			files := r.reconcileDirectory(src, present)
			if len(files) != 1 {
				t.Fatalf("应找回未读完的轮转文件，实际 %d 个", len(files))
			}
			if rows, err := r.collectWithContext(context.Background(), files[0]); err != nil || len(rows) != 1 {
				t.Fatalf("恢复后应只读取新增行，实际 %d 行，错误 %v", len(rows), err)
			}
		})
	}
}

func TestParserCacheAndSourceResponseLimit(t *testing.T) {
	r := testRunner(t, t.TempDir())
	defer r.close()
	first, err := r.parser(testFormat)
	if next, again := r.parser(testFormat); err != nil || again != nil || first != next {
		t.Fatal("相同日志格式应复用解析器")
	}
	if _, err := r.parser("$request"); err == nil {
		t.Fatal("无效格式不得复用旧解析器")
	}
	for i := range 100 {
		if _, err := r.parser(fmt.Sprintf("%s %d", testFormat, i)); err != nil {
			t.Fatal(err)
		}
	}
	if len(r.parsers) > 64 {
		t.Fatal("解析器缓存超过上限")
	}
	body := `{"code":0,"data":[` + strings.Repeat(`{"formatContent":"`+strings.Repeat("x", 4096)+`"},`, 1023) + `{}]}`
	r.client.http.Transport = geoTestTransport(func(req *http.Request) (*http.Response, error) {
		return &http.Response{StatusCode: 200, Body: io.NopCloser(strings.NewReader(body))}, nil
	})
	var sources []source
	if err := r.client.request(context.Background(), http.MethodGet, sourcesPath, &sources); err != nil || len(sources) != 1024 {
		t.Fatalf("大来源配置读取失败，错误 %v", err)
	}
	if err := r.client.request(context.Background(), http.MethodGet, "/small", nil); err == nil {
		t.Fatal("其他接口仍应限制响应大小")
	}
}
