package main

import (
	"errors"
	"log"
	"net/netip"
	"os"
	"path/filepath"
	"regexp"
	"strings"

	"github.com/lionsoul2014/ip2region/binding/golang/xdb"
)

type visitorGeo struct {
	v4, v6 *xdb.Searcher
	manual map[netip.Addr]string
}

var countryLabel = regexp.MustCompile(`^\p{L}[\p{L}\p{M}\p{N} .()·'_-]{0,79}$`)

func openVisitorGeo(dir string) visitorGeo {
	return visitorGeo{
		v4: openGeoFile(filepath.Join(dir, "ip2region_v4.xdb"), xdb.IPv4),
		v6: openGeoFile(filepath.Join(dir, "ip2region_v6.xdb"), xdb.IPv6),
	}
}

func openGeoFile(path string, version *xdb.Version) *xdb.Searcher {
	header, err := xdb.LoadHeaderFromFile(path)
	if errors.Is(err, os.ErrNotExist) {
		return nil
	}
	if err == nil {
		actual, headerErr := xdb.VersionFromHeader(header)
		if headerErr == nil && actual.Id == version.Id {
			err = xdb.VerifyFromFile(path)
			if err == nil {
				var index []byte
				index, err = xdb.LoadVectorIndexFromFile(path)
				if err == nil {
					searcher, openErr := xdb.NewWithVectorIndex(version, path, index)
					if openErr == nil {
						return searcher
					}
				}
			}
		}
	}
	log.Printf("访客地域库 %s 无法使用，对应公网 IP 将归为未识别", filepath.Base(path))
	return nil
}

func (g visitorGeo) close() {
	if g.v4 != nil {
		g.v4.Close()
	}
	if g.v6 != nil {
		g.v6.Close()
	}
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
	if ip.IsPrivate() || !ip.IsGlobalUnicast() {
		return "_local"
	}
	searcher := g.v6
	if ip.Is4() {
		searcher = g.v4
	}
	if searcher == nil {
		return "_unconfigured"
	}
	result, err := searcher.Search(ip.AsSlice())
	country, _, _ := strings.Cut(result, "|")
	country = strings.TrimSpace(country)
	if err != nil || !countryLabel.MatchString(country) {
		return "_unknown"
	}
	return country
}
