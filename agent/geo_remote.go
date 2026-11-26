package main

import (
	"context"
	"net/http"
	"net/netip"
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
		for _, entry := range found {
			if ip, err := netip.ParseAddr(entry.IP); err == nil && entry.Country != "" {
				r.geo.manual[ip.Unmap()] = entry.Country
				hasCountry[ip.Unmap()] = true
			}
		}
		var resolved []geoEntry
		for _, address := range batch {
			ip := netip.MustParseAddr(address)
			if hasCountry[ip] {
				continue
			}
			entry, err := r.geo.lookup(ip)
			if err != nil {
				return err
			}
			if entry.Country != "" {
				resolved = append(resolved, entry)
			}
		}
		if len(resolved) > 0 {
			if err := r.client.send(ctx, http.MethodPost, "/app-api/nginxlens/agent/ip-areas", map[string]any{"entries": resolved}, nil); err != nil {
				return err
			}
		}
		if err := r.client.send(ctx, http.MethodPost, "/app-api/nginxlens/agent/ip-areas/register", map[string]any{"ips": batch}, nil); err != nil {
			return err
		}
	}
	return nil
}
