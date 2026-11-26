package main

import (
	"errors"
	"net/netip"
	"regexp"
	"strings"
	"time"

	"github.com/lionsoul2014/ip2region/binding/golang/xdb"
)

type visitorGeo struct {
	manual     map[netip.Addr]string
	ipv4, ipv6 *xdb.Searcher
	misses     map[netip.Addr]time.Time
}

var countryLabel = regexp.MustCompile(`^\p{L}[\p{L}\p{M}\p{N} .()·'_-]{0,79}$`)

func openVisitorGeo(_ string) visitorGeo { return visitorGeo{} }
func (g *visitorGeo) configure(cfg config) error {
	if !cfg.IP2RegionEnabled {
		return nil
	}
	if cfg.IP2RegionIPv4 == "" && cfg.IP2RegionIPv6 == "" {
		return errors.New("启用 ip2region 时须配置至少一个 xdb 文件")
	}
	for _, item := range []struct {
		path    string
		version *xdb.Version
		target  **xdb.Searcher
	}{
		{cfg.IP2RegionIPv4, xdb.IPv4, &g.ipv4}, {cfg.IP2RegionIPv6, xdb.IPv6, &g.ipv6},
	} {
		if item.path == "" {
			continue
		}
		if err := xdb.VerifyFromFile(item.path); err != nil {
			g.close()
			return errors.New("ip2region xdb 文件不可用或格式无效")
		}
		header, err := xdb.LoadHeaderFromFile(item.path)
		if err != nil {
			g.close()
			return errors.New("读取 ip2region xdb 头失败")
		}
		version, err := xdb.VersionFromHeader(header)
		if err != nil || version.Id != item.version.Id {
			g.close()
			return errors.New("ip2region xdb IP 版本不匹配")
		}
		*item.target, err = xdb.NewWithFileOnly(item.version, item.path)
		if err != nil {
			g.close()
			return errors.New("打开 ip2region xdb 失败")
		}
	}
	return nil
}
func (g visitorGeo) close() {
	if g.ipv4 != nil {
		g.ipv4.Close()
	}
	if g.ipv6 != nil {
		g.ipv6.Close()
	}
}

func (g visitorGeo) lookup(ip netip.Addr) (geoEntry, error) {
	ip = ip.Unmap()
	if !ip.IsGlobalUnicast() || ip.IsPrivate() {
		return geoEntry{}, nil
	}
	searcher := g.ipv6
	if ip.Is4() {
		searcher = g.ipv4
	}
	if searcher == nil {
		return geoEntry{}, nil
	}
	value, err := searcher.Search(ip.String())
	if err != nil {
		return geoEntry{}, err
	}
	parts := strings.Split(value, "|")
	if len(parts) == 0 || parts[0] == "0" || !countryLabel.MatchString(parts[0]) {
		return geoEntry{}, nil
	}
	location := make([]string, 0, len(parts))
	for _, part := range parts {
		part = strings.TrimSpace(part)
		if part != "" && part != "0" {
			location = append(location, part)
		}
	}
	area := strings.Join(location, " / ")
	if len([]rune(area)) > 256 {
		return geoEntry{}, nil
	}
	return geoEntry{IP: ip.String(), Country: parts[0], Area: area}, nil
}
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
