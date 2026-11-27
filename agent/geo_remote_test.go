package main

import (
	"context"
	"encoding/base64"
	"encoding/binary"
	"encoding/json"
	"fmt"
	"io"
	"net/http"
	"os"
	"path/filepath"
	"strings"
	"testing"
	"time"

	"github.com/lionsoul2014/ip2region/binding/golang/xdb"
)

type geoTestTransport func(*http.Request) (*http.Response, error)

func (send geoTestTransport) RoundTrip(request *http.Request) (*http.Response, error) {
	return send(request)
}

func TestAggregateReportingWithGeoUnavailable(t *testing.T) {
	for _, name := range []string{"disabled", "retry", "restart"} {
		t.Run(name, func(t *testing.T) {
			dir := t.TempDir()
			logPath := filepath.Join(dir, "access.log")
			const ip = "198.51.100.10"
			line := ip + ` [27/Nov/2025:15:00:00 +0800] "GET / HTTP/1.1" 200` + "\n"
			if err := os.WriteFile(logPath, []byte(line), 0600); err != nil {
				t.Fatal(err)
			}
			c, err := newClient("http://127.0.0.1", "1", "test-token", "")
			if err != nil {
				t.Fatal(err)
			}
			cfg := config{DataDir: dir}
			if name != "disabled" {
				cfg.IP2RegionEnabled = true
				cfg.IP2RegionIPv4 = filepath.Join(dir, "ipv4.xdb")
				writeGeoTestXDB(t, cfg.IP2RegionIPv4)
			}
			r, err := newRunner(cfg, c)
			if err != nil {
				t.Fatal(err)
			}
			defer func() {
				if r != nil {
					r.close()
				}
			}()
			policy := agentPolicy{Version: 1, RuleVersion: 1, VisitorHashKey: base64.StdEncoding.EncodeToString(make([]byte, 32))}
			r.state.Policy = policy
			src := source{ID: "1", Path: logPath, ConfigVersion: 1, FormatContent: `$remote_addr [$time_local] "$request" $status`}

			var batchID string
			var aggregateAttempts, geoAttempts, geoWrites int
			c.http.Transport = geoTestTransport(func(request *http.Request) (*http.Response, error) {
				status, body := http.StatusOK, `{"code":0}`
				switch request.URL.Path {
				case "/app-api/nginxlens/agent/heartbeat", "/app-api/nginxlens/agent/progress":
				case "/app-api/nginxlens/agent/policy":
					data, _ := json.Marshal(policy)
					body = fmt.Sprintf(`{"code":0,"data":%s}`, data)
				case "/app-api/nginxlens/agent/sources":
					data, _ := json.Marshal([]source{src})
					body = fmt.Sprintf(`{"code":0,"data":%s}`, data)
				case "/app-api/nginxlens/agent/aggregate-batches":
					var batch aggregateBatch
					if err := json.NewDecoder(request.Body).Decode(&batch); err != nil {
						t.Fatal(err)
					}
					aggregateAttempts++
					if batch.IPCounts[ip] != 1 {
						t.Fatalf("IP 请求次数为 %d，期望 1", batch.IPCounts[ip])
					}
					if aggregateAttempts == 1 {
						batchID = batch.ID
						status = http.StatusServiceUnavailable // 模拟入库后确认丢失。
					} else {
						if batchID == "" || batch.ID != batchID {
							t.Fatal("重试必须沿用原批次 ID")
						}
						body = fmt.Sprintf(`{"code":0,"data":{"batchId":%q,"duplicate":true}}`, batchID)
					}
				case "/app-api/nginxlens/agent/ip-areas/query":
					geoAttempts++
					if aggregateAttempts != 2 || r.state.Checkpoints["1"].Pending != nil {
						t.Fatal("归属地补充必须在汇总确认且保存状态后执行")
					}
					var query struct{ IPs []string }
					if err := json.NewDecoder(request.Body).Decode(&query); err != nil || len(query.IPs) != 1 || query.IPs[0] != ip {
						t.Fatalf("重试 IP 不正确: %v（%v）", query.IPs, err)
					}
					if geoAttempts == 1 {
						status = http.StatusServiceUnavailable
					} else {
						body = `{"code":0,"data":[]}`
					}
				case "/app-api/nginxlens/agent/ip-areas":
					var update struct{ Entries []geoEntry }
					if err := json.NewDecoder(request.Body).Decode(&update); err != nil || len(update.Entries) != 1 ||
						update.Entries[0].IP != ip || update.Entries[0].Country != "Example" {
						t.Fatalf("归属地补充不正确: %v（%v）", update.Entries, err)
					}
					geoWrites++
				default:
					t.Fatalf("出现意外请求: %s", request.URL.Path)
				}
				return &http.Response{StatusCode: status, Body: io.NopCloser(strings.NewReader(body))}, nil
			})

			ctx := context.Background()
			rows, err := r.collectWithContext(ctx, src)
			if err != nil || len(rows) != 1 {
				t.Fatalf("采集得到 %d 条记录，错误 %v", len(rows), err)
			}
			if state := r.flush(ctx, src.ID); state != "send_failed" || r.state.Checkpoints[src.ID].Pending == nil {
				t.Fatalf("确认失败须保留待发批次，当前状态 %q", state)
			}
			r.network = retry{}
			if state := r.flush(ctx, src.ID); state != "" || r.state.Checkpoints[src.ID].Pending != nil {
				t.Fatalf("汇总确认后应清除待发批次，当前状态 %q", state)
			}
			if r.state.Checkpoints[src.ID].Offset != int64(len(line)) {
				t.Fatal("已确认的采集偏移不正确")
			}
			r.tick(ctx)
			if cfg.IP2RegionEnabled {
				if geoAttempts != 1 || len(r.geoPending) != 1 || r.state.Checkpoints[src.ID].Pending != nil {
					t.Fatal("归属地查询失败须保留归属地队列和汇总确认状态")
				}
				r.tick(ctx)
				if geoAttempts != 1 {
					t.Fatal("退避期间应保留队列，等待后续轮询重试")
				}
				if name == "restart" {
					r.close()
					r, err = newRunner(cfg, c)
					if err != nil {
						t.Fatal(err)
					}
				} else {
					r.geoRetry.at = time.Time{}
				}
				r.tick(ctx) // 原日志已经读完，直接重试归属地队列。
				if geoAttempts != 2 || geoWrites != 1 || len(r.geoPending) != 0 {
					t.Fatalf("重试查询 %d 次，写入 %d 次，待处理 %d 个", geoAttempts, geoWrites, len(r.geoPending))
				}
			} else if geoAttempts != 0 || len(r.geoPending) != 0 {
				t.Fatal("关闭 ip2region 时应跳过归属地补充")
			}
			if aggregateAttempts != 2 {
				t.Fatalf("汇总请求 %d 次，归属地重试不应再次上报汇总", aggregateAttempts)
			}
		})
	}
}

func writeGeoTestXDB(t *testing.T, path string) {
	t.Helper()
	const region = "Example|0|Example City"
	segment := xdb.XdbBufferMinBytes
	label := segment + xdb.IPv4.SegmentIndexSize
	data := make([]byte, label+len(region))
	binary.LittleEndian.PutUint16(data, xdb.Structure20)
	// 仅为测试地址 198.51.100.10 写入一个 IPv4 区间。
	vector := xdb.HeaderInfoLength + (198*xdb.VectorIndexCols+51)*xdb.VectorIndexSize
	binary.LittleEndian.PutUint32(data[vector:], uint32(segment))
	binary.LittleEndian.PutUint32(data[vector+4:], uint32(segment))
	copy(data[segment:], []byte{10, 100, 51, 198, 10, 100, 51, 198})
	binary.LittleEndian.PutUint16(data[segment+8:], uint16(len(region)))
	binary.LittleEndian.PutUint32(data[segment+10:], uint32(label))
	copy(data[label:], region)
	if err := os.WriteFile(path, data, 0600); err != nil {
		t.Fatal(err)
	}
}
