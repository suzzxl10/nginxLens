package main

import (
	"context"
	"errors"
	"net/http"
	"net/netip"
	"time"
)

var errIP2RegionLookup = errors.New("ip_region_lookup_failed")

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
		hasCountry := make(map[netip.Addr]bool, len(found))
		exists := make(map[netip.Addr]bool, len(found))
		for _, entry := range found {
			if ip, err := netip.ParseAddr(entry.IP); err == nil {
				ip = ip.Unmap()
				exists[ip] = true
				if entry.Country != "" {
					r.geo.manual[ip] = entry.Country
					hasCountry[ip] = true
					delete(r.geo.misses, ip)
				}
			}
		}
		var resolved []geoEntry
		var missing []string
		for _, address := range batch {
			ip := netip.MustParseAddr(address)
			if hasCountry[ip] {
				continue
			}
			if time.Now().Before(r.geo.misses[ip]) {
				if !exists[ip] {
					missing = append(missing, address)
				}
				continue
			}
			entry, err := r.geo.lookup(ip)
			if err != nil {
				return errIP2RegionLookup
			}
			if entry.Country != "" {
				resolved = append(resolved, entry)
			} else {
				if !exists[ip] {
					missing = append(missing, address)
				}
				if r.geo.ipv4 != nil || r.geo.ipv6 != nil {
					if r.geo.misses == nil || len(r.geo.misses) >= 10000 {
						r.geo.misses = make(map[netip.Addr]time.Time)
					}
					r.geo.misses[ip] = time.Now().Add(time.Hour)
				}
			}
		}
		if len(resolved) > 0 {
			if err := r.client.send(ctx, http.MethodPost, "/app-api/nginxlens/agent/ip-areas", map[string]any{"entries": resolved}, nil); err != nil {
				return err
			}
		}
		if len(missing) > 0 {
			if err := r.client.send(ctx, http.MethodPost, "/app-api/nginxlens/agent/ip-areas/register", map[string]any{"ips": missing}, nil); err != nil {
				return err
			}
		}
	}
	return nil
}
