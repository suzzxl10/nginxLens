package main

import (
	"context"
	"encoding/json"
	"fmt"
	"io"
	"net/http"
	"os"
	"path/filepath"
	"strings"
	"testing"
	"time"
)

func TestBlacklistSyncPreservesManualRules(t *testing.T) {
	path := filepath.Join(t.TempDir(), "blacklist.conf")
	original := "# manual\r\ndeny 192.0.2.0/24;\r\ndeny 2001:db8::1; # old\r\n"
	if err := os.WriteFile(path, []byte(original), 0640); err != nil {
		t.Fatal(err)
	}
	var reports []blacklistReport
	edit := blacklistEdit{
		ID: "edit", ServerID: "17", Version: blacklistVersion([]byte(original)),
		IPs: []string{"2001:db8::1"}, ExpiresAt: time.Now().Add(time.Minute).UnixMilli(),
	}
	c := &client{
		baseURL: "https://example.test", id: "17", token: "synthetic",
		http: &http.Client{Transport: geoTestTransport(func(req *http.Request) (*http.Response, error) {
			if req.Method != http.MethodPost || req.Header.Get("X-Agent-Id") != "17" ||
				req.URL.Path != "/app-api/nginxlens/agent/blacklist-file" {
				t.Fatalf("unexpected request: %s %s", req.Method, req.URL.Path)
			}
			var report blacklistReport
			if err := json.NewDecoder(req.Body).Decode(&report); err != nil {
				t.Fatal(err)
			}
			reports = append(reports, report)
			reply := "null"
			if report.Result == nil {
				payload, err := json.Marshal(edit)
				if err != nil {
					t.Fatal(err)
				}
				reply = string(payload)
			}
			return &http.Response{StatusCode: 200,
				Body: io.NopCloser(strings.NewReader(`{"code":0,"data":` + reply + `}`))}, nil
		})},
	}
	edit.ServerID = "99"
	if ack, err := c.syncIPBan(context.Background(), path, nil); err != nil || ack == nil || ack.Outcome != "failed" {
		t.Fatalf("accepted another server: %+v, %v", ack, err)
	}
	edit.ServerID = "17"
	ack, err := c.syncIPBan(context.Background(), path, nil)
	if err != nil || ack == nil || ack.Outcome != "written" {
		t.Fatalf("unban failed: %+v, %v", ack, err)
	}
	if _, err := c.syncIPBan(context.Background(), path, ack); err != nil {
		t.Fatal(err)
	}
	data, err := os.ReadFile(path)
	if err != nil || string(data) != "# manual\r\ndeny 192.0.2.0/24;\r\n" {
		t.Fatalf("manual rules changed: %q, %v", data, err)
	}
	if reports[0].Complete || reports[0].CompleteV2 == nil || !*reports[0].CompleteV2 || len(reports[0].CIDRs) != 1 || reports[0].CIDRs[0] != "192.0.2.0/24" || len(reports[0].IPs) != 1 || len(reports[2].IPs) != 0 || reports[2].Result.Outcome != "written" {
		t.Fatalf("unexpected file report: %+v", reports)
	}
}

func TestBlacklistChecksVersionAndAddsSingleIP(t *testing.T) {
	path := filepath.Join(t.TempDir(), "blacklist.conf")
	if err := os.WriteFile(path, []byte("# manual"), 0640); err != nil {
		t.Fatal(err)
	}
	data, info, err := readBlacklist(path)
	if err != nil {
		t.Fatal(err)
	}
	edit := blacklistEdit{Version: "old", IPs: []string{"192.0.2.6"}, Blocked: true, ExpiresAt: time.Now().Add(time.Minute).UnixMilli()}
	if got := applyBlacklistEdit(path, data, info, edit); got != "conflict" {
		t.Fatalf("stale version: %s", got)
	}
	edit.Version = blacklistVersion(data)
	if got := applyBlacklistEdit(path, data, info, edit); got != "written" {
		t.Fatalf("write: %s", got)
	}
	if result, err := os.ReadFile(path); err != nil || string(result) != "# manual\ndeny 192.0.2.6;\n" {
		t.Fatalf("list: %q, %v", result, err)
	}
}

func TestBlacklistCIDRsAndUnknownRules(t *testing.T) {
	data := []byte("deny 192.0.2.12/24;\ndeny 2001:db8::/32;\ndeny 198.51.100.4;\n")
	ips, complete := blacklistIPs(data)
	cidrs := blacklistCIDRs(data)
	if complete || !blacklistComplete(data) || len(ips) != 1 || len(cidrs) != 2 || cidrs[0] != "192.0.2.0/24" || cidrs[1] != "2001:db8::/32" {
		t.Fatalf("unexpected rules: %v %v %v", ips, cidrs, complete)
	}
	if blacklistComplete(append(data, []byte("allow all;\n")...)) {
		t.Fatal("unknown rule must leave the snapshot incomplete")
	}
}

func TestBlacklistRejectsOversizedFile(t *testing.T) {
	path := filepath.Join(t.TempDir(), "blacklist.conf")
	if err := os.WriteFile(path, []byte(strings.Repeat("#", maxBlacklistBytes+1)), 0640); err != nil {
		t.Fatal(err)
	}
	_, _, err := readBlacklist(path)
	if err != errBlacklistTooLarge {
		t.Fatalf("unexpected error: %v", err)
	}
}

func TestBlacklistReportsTooManyRules(t *testing.T) {
	path := filepath.Join(t.TempDir(), "blacklist.conf")
	var data strings.Builder
	for i := 0; i <= maxBlacklistIPs; i++ {
		fmt.Fprintf(&data, "deny 10.%d.%d.%d;\n", i/65536, (i/256)%256, i%256)
	}
	if err := os.WriteFile(path, []byte(data.String()), 0640); err != nil {
		t.Fatal(err)
	}
	var reported blacklistReport
	c := &client{baseURL: "https://example.test", id: "17", token: "synthetic",
		http: &http.Client{Transport: geoTestTransport(func(req *http.Request) (*http.Response, error) {
			if err := json.NewDecoder(req.Body).Decode(&reported); err != nil {
				t.Fatal(err)
			}
			return &http.Response{StatusCode: 200, Body: io.NopCloser(strings.NewReader(`{"code":0,"data":null}`))}, nil
		})}}
	if _, err := c.syncIPBan(context.Background(), path, nil); err != nil {
		t.Fatal(err)
	}
	if reported.Error != "too_many_ips" || reported.Version != "" || len(reported.IPs) != 0 {
		t.Fatalf("unexpected oversized report: %+v", reported)
	}
}
