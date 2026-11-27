package main

import (
	"context"
	"encoding/json"
	"errors"
	"io"
	"log"
	"net/http"
	"net/netip"
	"os"
	"time"
)

var errIP2RegionLookup = errors.New("ip_region_lookup_failed")

const (
	maxGeoPending      = 10000
	maxGeoPendingBytes = 512 * 1024
)

type geoEntry struct {
	IP      string `json:"ip"`
	Country string `json:"country"`
	Area    string `json:"area"`
}

type geoQueueState struct {
	AgentID string       `json:"agentId"`
	URL     string       `json:"url"`
	IPs     []netip.Addr `json:"ips"`
}

func (r *runner) loadGeoQueue() {
	f, err := os.Open(r.journal.path + ".geo")
	if errors.Is(err, os.ErrNotExist) {
		return
	}
	if err != nil {
		log.Print("读取 IP 归属地待补充队列失败")
		return
	}
	defer f.Close()
	data, err := io.ReadAll(io.LimitReader(f, maxGeoPendingBytes+1))
	var saved geoQueueState
	if err != nil || len(data) > maxGeoPendingBytes || json.Unmarshal(data, &saved) != nil ||
		saved.AgentID != r.state.AgentID || saved.URL != r.state.URL || len(saved.IPs) > maxGeoPending {
		log.Print("IP 归属地待补充队列无效或不属于当前 Agent")
		return
	}
	for _, ip := range saved.IPs {
		if ip.IsValid() && ip.Zone() == "" {
			r.geoPending = append(r.geoPending, ip.Unmap())
		}
	}
}

func (r *runner) saveGeoQueue() {
	data, err := json.Marshal(geoQueueState{AgentID: r.state.AgentID, URL: r.state.URL, IPs: r.geoPending})
	if err != nil || len(data) > maxGeoPendingBytes {
		log.Print("IP 归属地待补充队列无法序列化或超过文件大小上限")
		return
	}
	if err := writeStateFile(r.journal.path+".geo", data); err != nil {
		log.Printf("保存 IP 归属地待补充队列失败: %v", err)
	}
}

func (r *runner) enqueueGeo(counts map[string]int64) {
	if len(counts) == 0 || (r.geo.ipv4 == nil && r.geo.ipv6 == nil) {
		return
	}
	seen := make(map[netip.Addr]bool, len(r.geoPending)+len(counts))
	for _, ip := range r.geoPending {
		seen[ip] = true
	}
	before, skipped := len(r.geoPending), 0
	now := time.Now()
	for address := range counts {
		ip, err := netip.ParseAddr(address)
		if err != nil || ip.Zone() != "" {
			continue
		}
		ip = ip.Unmap()
		if seen[ip] || r.geo.searcher(ip) == nil || now.Before(r.geo.misses[ip]) {
			continue
		}
		// shortcut: 有界队列保留已入队的 IP，长期不可用时跳过新增 IP，有长期积压需求时再扩容。
		if len(r.geoPending) == maxGeoPending {
			skipped++
			continue
		}
		seen[ip] = true
		r.geoPending = append(r.geoPending, ip)
	}
	if len(r.geoPending) != before {
		r.saveGeoQueue()
	}
	if skipped > 0 {
		log.Printf("IP 归属地待补充队列已满，本批 %d 个新 IP 未入队", skipped)
	}
}

func (r *runner) drainGeo(ctx context.Context) {
	if len(r.geoPending) == 0 || time.Now().Before(r.geoRetry.at) {
		return
	}
	ctx, cancel := context.WithTimeout(ctx, min(r.interval, 5*time.Second))
	defer cancel()
	processed := 0
	for processed < len(r.geoPending) && ctx.Err() == nil {
		end := min(processed+100, len(r.geoPending))
		if err := r.resolveGeo(ctx, r.geoPending[processed:end]); err != nil {
			r.geoRetry.postpone(r.interval)
			log.Printf("IP 归属地补充失败，保留 %d 个待处理 IP: %v", len(r.geoPending)-processed, err)
			break
		}
		r.geoRetry = retry{}
		processed = end
	}
	if processed > 0 {
		r.geoPending = r.geoPending[processed:]
		r.saveGeoQueue()
	}
}

func (r *runner) resolveGeo(ctx context.Context, batch []netip.Addr) error {
	var found []geoEntry
	if err := r.client.send(ctx, http.MethodPost, "/app-api/nginxlens/agent/ip-areas/query", map[string][]netip.Addr{"ips": batch}, &found); err != nil {
		return err
	}
	hasCountry := make(map[netip.Addr]bool, len(found))
	for _, entry := range found {
		if ip, err := netip.ParseAddr(entry.IP); err == nil && entry.Country != "" {
			hasCountry[ip.Unmap()] = true
		}
	}
	var resolved []geoEntry
	now := time.Now()
	for _, ip := range batch {
		if hasCountry[ip] || now.Before(r.geo.misses[ip]) {
			continue
		}
		entry, err := r.geo.lookup(ip)
		if err != nil {
			return errIP2RegionLookup
		}
		if entry.Country != "" {
			resolved = append(resolved, entry)
			delete(r.geo.misses, ip)
		} else {
			if r.geo.misses == nil || len(r.geo.misses) >= 10000 {
				r.geo.misses = make(map[netip.Addr]time.Time)
			}
			r.geo.misses[ip] = now.Add(time.Hour)
		}
	}
	if len(resolved) > 0 {
		return r.client.send(ctx, http.MethodPost, "/app-api/nginxlens/agent/ip-areas", map[string]any{"entries": resolved}, nil)
	}
	return nil
}
