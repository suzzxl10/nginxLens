package main

import (
	"errors"
	"math"
	"net"
	"net/url"
	"regexp"
	"strconv"
	"strings"
	"time"
	"unicode/utf8"
)

// 仅在内存中保存当前行解析结果，诊断不包含行内容。
type logRecord struct {
	Timestamp         int64  `json:"timestampEpochMillis"`
	Method            string `json:"method"`
	Path              string `json:"path"`
	Status            int    `json:"status"`
	ClientIP          string `json:"clientIp"`
	RequestTimeMillis *int64 `json:"requestTimeMillis,omitempty"`
	userAgent         string
	referer           string
}

type logParser struct {
	pattern *regexp.Regexp
	fields  []string
}

var formatVariable = regexp.MustCompile(`\$[A-Za-z_][A-Za-z0-9_]*`)

func compileParser(format string) (*logParser, error) {
	if len(format) == 0 || len(format) > 4096 || strings.ContainsAny(format, "\r\n") {
		return nil, errors.New("unsupported_format")
	}
	var pattern strings.Builder
	pattern.WriteString("^")
	fields := []string{}
	last := 0
	seen := map[string]bool{}
	for _, loc := range formatVariable.FindAllStringIndex(format, -1) {
		pattern.WriteString(regexp.QuoteMeta(format[last:loc[0]]))
		pattern.WriteString("(.*?)")
		name := format[loc[0]+1 : loc[1]]
		if seen[name] {
			return nil, errors.New("unsupported_format")
		}
		seen[name] = true
		fields = append(fields, name)
		last = loc[1]
	}
	pattern.WriteString(regexp.QuoteMeta(format[last:]))
	pattern.WriteString("$")
	if !seen["remote_addr"] || !seen["status"] || (!seen["time_local"] && !seen["time_iso8601"]) || (!seen["request"] && (!seen["request_method"] || !seen["uri"])) {
		return nil, errors.New("unsupported_format")
	}
	rx, err := regexp.Compile(pattern.String())
	if err != nil {
		return nil, errors.New("unsupported_format")
	}
	return &logParser{rx, fields}, nil
}

func (p *logParser) parse(line string) (logRecord, error) {
	bad := errors.New("invalid_log_line")
	values := p.pattern.FindStringSubmatch(strings.TrimSuffix(line, "\r"))
	if values == nil {
		return logRecord{}, bad
	}
	fields := make(map[string]string, len(p.fields))
	for i, key := range p.fields {
		value, err := decodeNginx(values[i+1])
		if err != nil {
			return logRecord{}, bad
		}
		fields[key] = value
	}
	timestamp, err := time.Parse("02/Jan/2006:15:04:05 -0700", fields["time_local"])
	if fields["time_iso8601"] != "" {
		timestamp, err = time.Parse(time.RFC3339, fields["time_iso8601"])
	}
	if err != nil || timestamp.UnixMilli() < 0 {
		return logRecord{}, bad
	}
	status, err := strconv.Atoi(fields["status"])
	if err != nil || status < 100 || status > 599 {
		return logRecord{}, bad
	}
	ip := net.ParseIP(fields["remote_addr"])
	if ip == nil {
		return logRecord{}, bad
	}
	method, path := fields["request_method"], fields["uri"]
	if raw, ok := fields["request"]; ok {
		parts := strings.Fields(raw)
		if len(parts) != 3 || !strings.HasPrefix(parts[2], "HTTP/") {
			return logRecord{}, bad
		}
		method, path = parts[0], parts[1]
	}
	if len(method) == 0 || len(method) > 16 {
		return logRecord{}, bad
	}
	for _, c := range method {
		if c < 'A' || c > 'Z' {
			return logRecord{}, bad
		}
	}
	if strings.HasPrefix(path, "http://") || strings.HasPrefix(path, "https://") {
		u, err := url.Parse(path)
		if err != nil {
			return logRecord{}, bad
		}
		path = u.EscapedPath()
		if path == "" {
			path = "/"
		}
	}
	path, _, _ = strings.Cut(path, "?")
	path, _, _ = strings.Cut(path, "#")
	if path != "*" && !strings.HasPrefix(path, "/") {
		return logRecord{}, bad
	}
	if !utf8.ValidString(path) {
		return logRecord{}, bad
	}
	for _, c := range path {
		if c <= 32 || c == 127 {
			return logRecord{}, bad
		}
	}
	if len(path) > 512 {
		path = path[:512]
		for !utf8.ValidString(path) {
			path = path[:len(path)-1]
		}
	}
	record := logRecord{Timestamp: timestamp.UnixMilli(), Method: method, Path: path, Status: status,
		ClientIP: ip.String(), userAgent: fields["http_user_agent"], referer: fields["http_referer"]}
	if raw := fields["request_time"]; raw != "" && raw != "-" {
		seconds, err := strconv.ParseFloat(raw, 64)
		if err != nil || math.IsNaN(seconds) || math.IsInf(seconds, 0) || seconds < 0 || seconds > 86400 {
			return logRecord{}, bad
		}
		millis := int64(math.Round(seconds * 1000))
		record.RequestTimeMillis = &millis
	}
	return record, nil
}

func decodeNginx(raw string) (string, error) {
	var out strings.Builder
	for i := 0; i < len(raw); i++ {
		if raw[i] != '\\' {
			out.WriteByte(raw[i])
			continue
		}
		if i+3 < len(raw) && raw[i+1] == 'x' {
			n, err := strconv.ParseUint(raw[i+2:i+4], 16, 8)
			if err != nil {
				return "", errors.New("invalid_escape")
			}
			out.WriteByte(byte(n))
			i += 3
		} else if i+1 < len(raw) && (raw[i+1] == '\\' || raw[i+1] == '"' || raw[i+1] == '/') {
			i++
			out.WriteByte(raw[i])
		} else {
			return "", errors.New("invalid_escape")
		}
	}
	return out.String(), nil
}
