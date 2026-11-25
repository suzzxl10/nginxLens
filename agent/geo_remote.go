package main

import (
	"bytes"
	"context"
	"encoding/json"
	"io"
	"net/http"
	"net/netip"
	"strconv"
	"strings"
	"sync"
	"time"
)

type geoEntry struct {
	IP      string `json:"ip"`
	Country string `json:"country"`
	Area    string `json:"area"`
}

func (r *runner) resolveGeo(ctx context.Context, rows []logRecord) error {
	seen := make(map[string]bool)
	var addresses []string
	for _, row := range rows {
		ip, err := netip.ParseAddr(row.ClientIP)
		if err != nil {
			continue
		}
		if !publicGeoIP(ip.Unmap()) && !ip.IsPrivate() {
			continue
		}
		address := ip.Unmap().String()
		if !seen[address] {
			seen[address] = true
			addresses = append(addresses, address)
		}
	}
	r.geo.manual = make(map[netip.Addr]string)
	for len(addresses) > 0 {
		count := min(100, len(addresses))
		batch := addresses[:count]
		addresses = addresses[count:]
		var found []geoEntry
		if err := r.client.send(ctx, http.MethodPost, "/app-api/nginxlens/agent/ip-areas/query", map[string]any{"ips": batch}, &found); err != nil {
			return err
		}
		for _, entry := range found {
			if ip, err := netip.ParseAddr(entry.IP); err == nil {
				r.geo.manual[ip.Unmap()] = entry.Country
			}
		}
		missing := make([]string, 0, len(batch))
		for _, address := range batch {
			if _, ok := r.geo.manual[netip.MustParseAddr(address)]; !ok && publicGeoIP(netip.MustParseAddr(address)) {
				missing = append(missing, address)
			}
		}
		online := resolveBatchGeo(ctx, missing)
		entries := make([]geoEntry, 0, len(online))
		for _, address := range missing {
			if entry, ok := online[address]; ok {
				entries = append(entries, entry)
			}
		}
		if len(entries) > 0 {
			if err := r.client.send(ctx, http.MethodPost, "/app-api/nginxlens/agent/ip-areas", map[string]any{"entries": entries}, nil); err != nil {
				return err
			}
			found = nil
			if err := r.client.send(ctx, http.MethodPost, "/app-api/nginxlens/agent/ip-areas/query", map[string]any{"ips": batch}, &found); err != nil {
				return err
			}
			for _, entry := range found {
				if ip, err := netip.ParseAddr(entry.IP); err == nil {
					r.geo.manual[ip.Unmap()] = entry.Country
				}
			}
		}
		for _, address := range batch {
			ip := netip.MustParseAddr(address)
			if _, ok := r.geo.manual[ip]; ok {
				continue
			}
			if !publicGeoIP(ip) {
				continue
			}
			entry := resolveRemoteGeo(ctx, address)
			if entry.Country == "" {
				entry = r.geo.localEntry(ip)
			}
			if ctx.Err() != nil {
				return ctx.Err()
			}
			if entry.Country == "" {
				continue
			}
			if err := r.client.send(ctx, http.MethodPost, "/app-api/nginxlens/agent/ip-areas", map[string]any{"entries": []geoEntry{entry}}, nil); err != nil {
				return err
			}
			found = nil
			if err := r.client.send(ctx, http.MethodPost, "/app-api/nginxlens/agent/ip-areas/query", map[string]any{"ips": []string{address}}, &found); err != nil {
				return err
			}
			for _, entry := range found {
				if ip, err := netip.ParseAddr(entry.IP); err == nil {
					r.geo.manual[ip.Unmap()] = entry.Country
				}
			}
		}
	}
	return nil
}

var geoExcluded = []netip.Prefix{
	netip.MustParsePrefix("0.0.0.0/8"), netip.MustParsePrefix("100.64.0.0/10"),
	netip.MustParsePrefix("192.0.0.0/24"), netip.MustParsePrefix("192.0.2.0/24"),
	netip.MustParsePrefix("198.18.0.0/15"), netip.MustParsePrefix("198.51.100.0/24"),
	netip.MustParsePrefix("203.0.113.0/24"), netip.MustParsePrefix("240.0.0.0/4"),
	netip.MustParsePrefix("2001:db8::/32"), netip.MustParsePrefix("2001::/23"),
	netip.MustParsePrefix("2002::/16"), netip.MustParsePrefix("3fff::/20"),
}

func publicGeoIP(ip netip.Addr) bool {
	if !ip.IsGlobalUnicast() || ip.IsPrivate() {
		return false
	}
	for _, prefix := range geoExcluded {
		if prefix.Contains(ip) {
			return false
		}
	}
	return true
}

var geoLimitMu sync.Mutex
var geoNext [3]time.Time

func resolveBatchGeo(ctx context.Context, addresses []string) map[string]geoEntry {
	result := make(map[string]geoEntry)
	if len(addresses) == 0 {
		return result
	}
	geoLimitMu.Lock()
	wait := time.Until(geoNext[0])
	if wait < 0 {
		wait = 0
	}
	geoNext[0] = time.Now().Add(wait + 4*time.Second)
	geoLimitMu.Unlock()
	timer := time.NewTimer(wait)
	defer timer.Stop()
	select {
	case <-ctx.Done():
		return result
	case <-timer.C:
	}
	data, _ := json.Marshal(addresses)
	req, err := http.NewRequestWithContext(ctx, http.MethodPost, "http://ip-api.com/batch?lang=zh-CN", bytes.NewReader(data))
	if err != nil {
		return result
	}
	req.Header.Set("Content-Type", "application/json")
	client := &http.Client{Timeout: 3 * time.Second}
	resp, err := client.Do(req)
	if err != nil {
		return result
	}
	defer resp.Body.Close()
	if resp.StatusCode == http.StatusTooManyRequests || resp.Header.Get("X-Rl") == "0" {
		seconds, err := strconv.Atoi(resp.Header.Get("X-Ttl"))
		if err != nil || seconds < 1 {
			seconds = 60
		}
		geoLimitMu.Lock()
		next := time.Now().Add(time.Duration(seconds) * time.Second)
		if next.After(geoNext[0]) {
			geoNext[0] = next
		}
		geoLimitMu.Unlock()
	}
	if resp.StatusCode != http.StatusOK {
		return result
	}
	var rows []struct {
		Query   string `json:"query"`
		Status  string `json:"status"`
		Country string `json:"country"`
		Region  string `json:"regionName"`
		City    string `json:"city"`
	}
	if json.NewDecoder(io.LimitReader(resp.Body, 256*1024)).Decode(&rows) != nil {
		return result
	}
	allowed := make(map[string]bool, len(addresses))
	for _, ip := range addresses {
		allowed[ip] = true
	}
	for _, row := range rows {
		if !allowed[row.Query] || row.Status != "success" || !countryLabel.MatchString(row.Country) {
			continue
		}
		parts := []string{row.Country}
		for _, part := range []string{row.Region, row.City} {
			part = strings.TrimSpace(part)
			if part != "" && part != row.Country && len([]rune(strings.Join(parts, " / ")+part))+3 <= 256 {
				parts = append(parts, part)
			}
		}
		result[row.Query] = geoEntry{IP: row.Query, Country: row.Country, Area: strings.Join(parts, " / ")}
	}
	return result
}

func resolveRemoteGeo(ctx context.Context, ip string) geoEntry {
	client := &http.Client{Timeout: 3 * time.Second}
	providers := []struct {
		url  string
		body []byte
	}{
		{"https://free.freeipapi.com/api/v1/json/" + ip, nil},
		{"https://api.ip.sb/geoip/" + ip, nil},
	}
	for offset, provider := range providers {
		index := offset + 1
		geoLimitMu.Lock()
		wait := time.Until(geoNext[index])
		if wait < 0 {
			wait = 0
		}
		delays := [...]time.Duration{4 * time.Second, time.Second, 600 * time.Millisecond}
		geoNext[index] = time.Now().Add(wait + delays[index])
		geoLimitMu.Unlock()
		timer := time.NewTimer(wait)
		select {
		case <-ctx.Done():
			timer.Stop()
			return geoEntry{}
		case <-timer.C:
		}
		method := http.MethodGet
		if provider.body != nil {
			method = http.MethodPost
		}
		req, err := http.NewRequestWithContext(ctx, method, provider.url, bytes.NewReader(provider.body))
		if err != nil {
			continue
		}
		if provider.body != nil {
			req.Header.Set("Content-Type", "application/json")
		}
		resp, err := client.Do(req)
		if err != nil {
			continue
		}
		var value any
		err = json.NewDecoder(io.LimitReader(resp.Body, 65536)).Decode(&value)
		resp.Body.Close()
		if resp.StatusCode == http.StatusTooManyRequests {
			geoLimitMu.Lock()
			geoNext[index] = time.Now().Add(time.Minute)
			geoLimitMu.Unlock()
		}
		if err != nil || resp.StatusCode != http.StatusOK {
			continue
		}
		if list, ok := value.([]any); ok && len(list) > 0 {
			value = list[0]
		}
		fields, ok := value.(map[string]any)
		if !ok {
			continue
		}
		get := func(keys ...string) string {
			for _, key := range keys {
				if s, ok := fields[key].(string); ok && strings.TrimSpace(s) != "" {
					return strings.TrimSpace(s)
				}
			}
			return ""
		}
		country := get("country", "countryName")
		if !countryLabel.MatchString(country) {
			continue
		}
		parts := []string{country}
		for _, part := range []string{get("regionName", "region"), get("city", "cityName")} {
			if part != "" && part != country && len([]rune(strings.Join(parts, " / ")+part))+3 <= 256 {
				parts = append(parts, part)
			}
		}
		return geoEntry{IP: ip, Country: country, Area: strings.Join(parts, " / ")}
	}
	return geoEntry{}
}
