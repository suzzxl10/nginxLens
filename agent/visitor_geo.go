package main

import (
	"net/netip"
	"regexp"
)

type visitorGeo struct{ manual map[netip.Addr]string }

var countryLabel = regexp.MustCompile(`^\p{L}[\p{L}\p{M}\p{N} .()·'_-]{0,79}$`)

func openVisitorGeo(_ string) visitorGeo { return visitorGeo{} }
func (g visitorGeo) close()              {}
func (g visitorGeo) region(raw string) string {
	ip, err := netip.ParseAddr(raw)
	if err != nil {
		return "_unknown"
	}
	ip = ip.Unmap()
	if country, ok := g.manual[ip]; ok {
		return country
	}
	return defaultRegion(raw)
}

func defaultRegion(raw string) string {
	ip, err := netip.ParseAddr(raw)
	if err != nil {
		return "_unknown"
	}
	ip = ip.Unmap()
	if ip.IsPrivate() || !ip.IsGlobalUnicast() {
		return "_local"
	}
	return "_unknown"
}
