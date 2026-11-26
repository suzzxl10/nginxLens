package main

import (
	"crypto/hmac"
	"crypto/rand"
	"crypto/sha256"
	"encoding/base64"
	"encoding/binary"
	"encoding/hex"
	"math/bits"
	"net/netip"
	"sort"
)

type pathMetric struct {
	Path      string `json:"path"`
	Requests  int64  `json:"requestCount"`
	Errors4xx int64  `json:"status4xxCount"`
	Errors5xx int64  `json:"status5xxCount"`
	TotalTime int64  `json:"totalRequestTimeMillis"`
	Timed     int64  `json:"timedRequestCount"`
}
type metricBucket struct {
	Start         int64                       `json:"bucketStartEpochMillis"`
	Requests      int64                       `json:"requestCount"`
	PV            int64                       `json:"pageViewCount"`
	Status2xx     int64                       `json:"status2xxCount"`
	Status3xx     int64                       `json:"status3xxCount"`
	Status4xx     int64                       `json:"status4xxCount"`
	Status5xx     int64                       `json:"status5xxCount"`
	Other         int64                       `json:"otherStatusCount"`
	IPSketch      string                      `json:"ipSketch,omitempty"`
	VisitorSketch string                      `json:"visitorSketch,omitempty"`
	Paths         []pathMetric                `json:"paths,omitempty"`
	Visitors      map[string]map[string]int64 `json:"visitors,omitempty"`
	ip            [1024]byte
	visitor       [1024]byte
	paths         map[string]*pathMetric
}
type aggregateBatch struct {
	ID            string           `json:"batchId"`
	SourceID      string           `json:"sourceId"`
	ConfigVersion int              `json:"sourceConfigVersion"`
	RuleVersion   int              `json:"ruleVersion"`
	Buckets       []*metricBucket  `json:"buckets"`
	IPCounts      map[string]int64 `json:"ipCounts,omitempty"`
}

func batchID() (string, error) {
	var raw [16]byte
	if _, err := rand.Read(raw[:]); err != nil {
		return "", err
	}
	return hex.EncodeToString(raw[:]), nil
}
func addSketch(registers *[1024]byte, key []byte, value string) {
	h := hmac.New(sha256.New, key)
	h.Write([]byte(value))
	value64 := binary.BigEndian.Uint64(h.Sum(nil)[:8])
	index := value64 >> 54
	rank := bits.LeadingZeros64(value64<<10) + 1
	if rank > 55 {
		rank = 55
	}
	if byte(rank) > registers[index] {
		registers[index] = byte(rank)
	}
}
func aggregate(rows []logRecord, key []byte, region func(string) string) []*metricBucket {
	buckets := map[int64]*metricBucket{}
	for _, row := range rows {
		start := row.Timestamp / 60000 * 60000
		b := buckets[start]
		if b == nil {
			b = &metricBucket{Start: start, paths: map[string]*pathMetric{}, Visitors: map[string]map[string]int64{}}
			buckets[start] = b
		}
		b.Requests++
		for dimension, label := range visitorLabels(row, region) {
			counts := b.Visitors[dimension]
			if counts == nil {
				counts = map[string]int64{}
				b.Visitors[dimension] = counts
			}
			if dimension == "region" && len(key) > 0 {
				if ip, err := netip.ParseAddr(row.ClientIP); err == nil {
					hash := sha256.New()
					hash.Write(key)
					hash.Write([]byte("nginxlens:region:"))
					hash.Write(ip.Unmap().AsSlice())
					label = hex.EncodeToString(hash.Sum(nil)) + "|" + label
				}
			} else if counts[label] == 0 && len(counts) >= 63 {
				label = "_other"
			}
			counts[label]++
		}
		if row.Method == "GET" || row.Method == "HEAD" {
			b.PV++
		}
		switch row.Status / 100 {
		case 2:
			b.Status2xx++
		case 3:
			b.Status3xx++
		case 4:
			b.Status4xx++
		case 5:
			b.Status5xx++
		default:
			b.Other++
		}
		if len(key) > 0 {
			addSketch(&b.ip, key, row.ClientIP)
			addSketch(&b.visitor, key, row.ClientIP+"\x00"+row.userAgent)
		}
		path := row.Path
		if b.paths[path] == nil && len(b.paths) >= 99 {
			path = "[other]"
		}
		p := b.paths[path]
		if p == nil {
			p = &pathMetric{Path: path}
			b.paths[path] = p
		}
		p.Requests++
		if row.Status/100 == 4 {
			p.Errors4xx++
		}
		if row.Status/100 == 5 {
			p.Errors5xx++
		}
		if row.RequestTimeMillis != nil {
			p.TotalTime += *row.RequestTimeMillis
			p.Timed++
		}
	}
	result := make([]*metricBucket, 0, len(buckets))
	for _, b := range buckets {
		if len(key) > 0 {
			b.IPSketch = base64.StdEncoding.EncodeToString(b.ip[:])
			b.VisitorSketch = base64.StdEncoding.EncodeToString(b.visitor[:])
		}
		for _, p := range b.paths {
			b.Paths = append(b.Paths, *p)
		}
		sort.Slice(b.Paths, func(i, j int) bool { return b.Paths[i].Path < b.Paths[j].Path })
		result = append(result, b)
	}
	sort.Slice(result, func(i, j int) bool { return result[i].Start < result[j].Start })
	return result
}
