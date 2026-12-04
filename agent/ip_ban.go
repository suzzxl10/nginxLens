package main

import (
	"bytes"
	"context"
	"crypto/sha256"
	"errors"
	"fmt"
	"io"
	"log"
	"net/http"
	"net/netip"
	"os"
	"path/filepath"
	"regexp"
	"sort"
	"strings"
	"time"
)

const maxBlacklistBytes = 1024 * 1024
const maxBlacklistIPs = 10000

var denyIP = regexp.MustCompile(`^deny[ \t]+([^ \t;]+)[ \t]*;[ \t]*(?:#.*)?$`)

type blacklistReport struct {
	Version    string        `json:"version,omitempty"`
	IPs        []string      `json:"ips"`
	Complete   bool          `json:"complete"`
	CompleteV2 *bool         `json:"completeV2,omitempty"`
	Result     *blacklistAck `json:"result,omitempty"`
	CIDRs      []string      `json:"cidrs"`
	Error      string        `json:"error,omitempty"`
}

type blacklistAck struct {
	ID      string `json:"id"`
	Outcome string `json:"outcome"`
}

type blacklistEdit struct {
	ID        string   `json:"id"`
	ServerID  string   `json:"serverId"`
	Version   string   `json:"version"`
	IPs       []string `json:"ips"`
	Blocked   bool     `json:"blocked"`
	ExpiresAt int64    `json:"expiresAt"`
}

func (c *client) runIPBans(ctx context.Context, path string) {
	ticker := time.NewTicker(5 * time.Second)
	defer ticker.Stop()
	var ack *blacklistAck
	for {
		next, err := c.syncIPBan(ctx, path, ack)
		if err == nil {
			ack = next
		} else if ctx.Err() == nil {
			log.Printf("黑名单同步：%v", err)
		}
		select {
		case <-ctx.Done():
			return
		case <-ticker.C:
		}
	}
}

func (c *client) syncIPBan(ctx context.Context, path string, ack *blacklistAck) (*blacklistAck, error) {
	data, info, err := readBlacklist(path)
	report := blacklistReport{IPs: []string{}, Result: ack}
	if err == nil {
		report.IPs, report.Complete = blacklistIPs(data)
		complete := blacklistComplete(data)
		report.CompleteV2 = &complete
		report.CIDRs = blacklistCIDRs(data)
		if len(report.IPs)+len(report.CIDRs) <= maxBlacklistIPs {
			report.Version = blacklistVersion(data)
		} else {
			report.IPs = []string{}
			report.CIDRs = nil
			report.Error = "too_many_ips"
		}
	} else if errors.Is(err, errBlacklistTooLarge) {
		report.Error = "file_too_large"
	} else {
		report.Error = "unreadable"
	}
	var edit *blacklistEdit
	if err := c.send(ctx, http.MethodPost, "/app-api/nginxlens/agent/blacklist-file", report, &edit); err != nil {
		return nil, err
	}
	if edit == nil {
		return nil, nil
	}
	outcome := "failed"
	if err == nil && edit.ServerID == c.id && report.Version != "" {
		outcome = applyBlacklistEdit(path, data, info, *edit)
	}
	return &blacklistAck{ID: edit.ID, Outcome: outcome}, nil
}

func blacklistVersion(data []byte) string {
	return fmt.Sprintf("%x", sha256.Sum256(data))
}

var errBlacklistTooLarge = errors.New("黑名单超过 1 MiB")

func readBlacklist(path string) ([]byte, os.FileInfo, error) {
	info, err := os.Lstat(path)
	if err != nil {
		return nil, nil, err
	}
	if !info.Mode().IsRegular() {
		return nil, nil, errors.New("黑名单须为普通文件")
	}
	file, err := os.Open(path)
	if err != nil {
		return nil, nil, err
	}
	defer file.Close()
	opened, err := file.Stat()
	if err != nil || !os.SameFile(info, opened) {
		return nil, nil, errors.New("黑名单文件已变化")
	}
	data, err := io.ReadAll(io.LimitReader(file, maxBlacklistBytes+1))
	if err != nil {
		return nil, nil, errors.New("黑名单无法读取")
	}
	if len(data) > maxBlacklistBytes {
		return nil, nil, errBlacklistTooLarge
	}
	return data, info, nil
}

func lineCIDR(line string) (netip.Prefix, bool) {
	parts := denyIP.FindStringSubmatch(strings.TrimSpace(line))
	if parts == nil {
		return netip.Prefix{}, false
	}
	prefix, err := netip.ParsePrefix(parts[1])
	return prefix, err == nil && !prefix.Addr().Is4In6()
}

func blacklistCIDRs(data []byte) []string {
	seen := make(map[string]bool)
	for _, line := range strings.Split(string(data), "\n") {
		if prefix, ok := lineCIDR(line); ok {
			seen[prefix.Masked().String()] = true
		}
	}
	result := make([]string, 0, len(seen))
	for cidr := range seen {
		result = append(result, cidr)
	}
	sort.Strings(result)
	return result
}

func blacklistComplete(data []byte) bool {
	for _, line := range strings.Split(string(data), "\n") {
		trimmed := strings.TrimSpace(line)
		if trimmed == "" || strings.HasPrefix(trimmed, "#") {
			continue
		}
		if _, ok := lineIP(line); ok {
			continue
		}
		if _, ok := lineCIDR(line); ok {
			continue
		}
		return false
	}
	return true
}

func lineIP(line string) (netip.Addr, bool) {
	parts := denyIP.FindStringSubmatch(strings.TrimSpace(line))
	if parts == nil {
		return netip.Addr{}, false
	}
	ip, err := netip.ParseAddr(parts[1])
	return ip.Unmap(), err == nil && ip.Zone() == ""
}

func blacklistIPs(data []byte) ([]string, bool) {
	seen := make(map[netip.Addr]bool)
	complete := true
	for _, line := range strings.Split(string(data), "\n") {
		if ip, ok := lineIP(line); ok {
			seen[ip] = true
		} else if trimmed := strings.TrimSpace(line); trimmed != "" && !strings.HasPrefix(trimmed, "#") {
			complete = false
		}
	}
	ips := make([]string, 0, len(seen))
	for ip := range seen {
		ips = append(ips, ip.String())
	}
	sort.Strings(ips)
	return ips, complete
}

func applyBlacklistEdit(path string, data []byte, info os.FileInfo, edit blacklistEdit) string {
	if blacklistVersion(data) != edit.Version {
		return "conflict"
	}
	if len(edit.IPs) < 1 || len(edit.IPs) > 100 || time.Now().UnixMilli() >= edit.ExpiresAt {
		return "failed"
	}
	changes := make(map[netip.Addr]bool)
	for _, raw := range edit.IPs {
		ip, err := netip.ParseAddr(raw)
		ip = ip.Unmap()
		if err != nil || ip.Zone() != "" || edit.Blocked && (ip.IsUnspecified() || ip.IsLoopback() ||
			ip.IsLinkLocalUnicast() || ip.IsMulticast() || ip.String() == "255.255.255.255") {
			return "failed"
		}
		changes[ip] = true
	}

	var result strings.Builder
	for _, line := range strings.SplitAfter(string(data), "\n") {
		if ip, valid := lineIP(line); valid && changes[ip] {
			if !edit.Blocked {
				continue
			}
			delete(changes, ip)
		}
		result.WriteString(line)
	}
	if edit.Blocked && len(changes) > 0 {
		newline := "\n"
		if bytes.Contains(data, []byte("\r\n")) {
			newline = "\r\n"
		}
		if len(data) > 0 && data[len(data)-1] != '\n' {
			result.WriteString(newline)
		}
		var added []string
		for ip := range changes {
			added = append(added, ip.String())
		}
		sort.Strings(added)
		for _, ip := range added {
			fmt.Fprintf(&result, "deny %s;%s", ip, newline)
		}
	}
	next := []byte(result.String())
	ips, _ := blacklistIPs(next)
	if len(next) > maxBlacklistBytes || len(ips)+len(blacklistCIDRs(next)) > maxBlacklistIPs {
		return "failed"
	}
	if bytes.Equal(data, next) {
		return "written"
	}
	return replaceBlacklist(path, data, next, info, edit.ExpiresAt)
}

func replaceBlacklist(path string, old, next []byte, info os.FileInfo, expiresAt int64) string {
	dir := filepath.Dir(path)
	file, err := os.CreateTemp(dir, ".nginxlens-blacklist-*")
	if err != nil {
		return "failed"
	}
	defer os.Remove(file.Name())
	_, err = file.Write(next)
	if err == nil {
		err = file.Chmod(info.Mode().Perm())
	}
	if err == nil {
		err = file.Sync()
	}
	closeErr := file.Close()
	if err != nil || closeErr != nil {
		return "failed"
	}
	current, latest, err := readBlacklist(path)
	if err != nil || !os.SameFile(info, latest) || !bytes.Equal(old, current) || info.Mode() != latest.Mode() {
		return "conflict"
	}
	if time.Now().UnixMilli() >= expiresAt || os.Rename(file.Name(), path) != nil || syncStateDir(dir) != nil {
		return "failed"
	}
	return "written"
}
