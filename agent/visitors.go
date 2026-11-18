package main

import (
	"net/url"
	"strings"
)

func visitorLabels(row logRecord, region func(string) string) map[string]string {
	ua := strings.ToLower(row.userAgent)
	browser, os, device := "_unknown", "_unknown", "_unknown"
	switch {
	case strings.Contains(ua, "bot"), strings.Contains(ua, "spider"), strings.Contains(ua, "crawler"):
		browser, device = "bot", "bot"
	case strings.Contains(ua, "edg/"), strings.Contains(ua, "edga/"), strings.Contains(ua, "edgios/"):
		browser = "edge"
	case strings.Contains(ua, "opr/"), strings.Contains(ua, "opera"):
		browser = "opera"
	case strings.Contains(ua, "samsungbrowser/"):
		browser = "samsung"
	case strings.Contains(ua, "firefox/"), strings.Contains(ua, "fxios/"):
		browser = "firefox"
	case strings.Contains(ua, "chrome/"), strings.Contains(ua, "crios/"):
		browser = "chrome"
	case strings.Contains(ua, "safari/"):
		browser = "safari"
	}
	switch {
	case strings.Contains(ua, "iphone"), strings.Contains(ua, "ipad"), strings.Contains(ua, "ipod"):
		os = "ios"
	case strings.Contains(ua, "android"):
		os = "android"
	case strings.Contains(ua, "windows"):
		os = "windows"
	case strings.Contains(ua, "cros"):
		os = "chromeos"
	case strings.Contains(ua, "mac os"):
		os = "macos"
	case strings.Contains(ua, "linux"):
		os = "linux"
	}
	if device != "bot" {
		switch {
		case strings.Contains(ua, "ipad"), os == "android" && !strings.Contains(ua, "mobile"):
			device = "tablet"
		case os == "ios", strings.Contains(ua, "mobile"):
			device = "mobile"
		case os != "_unknown":
			device = "desktop"
		}
	}
	location := "_unknown"
	if region != nil {
		location = region(row.ClientIP)
	}
	return map[string]string{"browser": browser, "os": os, "device": device,
		"referrer": referrerClass(row.referer), "region": location}
}

func referrerClass(raw string) string {
	if raw == "-" {
		return "direct"
	}
	u, err := url.Parse(raw)
	if err != nil || (u.Scheme != "http" && u.Scheme != "https") || u.Hostname() == "" {
		return "_unknown"
	}
	host := strings.ToLower(strings.TrimSuffix(u.Hostname(), "."))
	for _, search := range []string{"google.com", "google.com.hk", "bing.com", "baidu.com", "sogou.com",
		"so.com", "duckduckgo.com", "search.yahoo.com", "yandex.com", "yandex.ru"} {
		if host == search || strings.HasSuffix(host, "."+search) {
			return "search"
		}
	}
	return "external"
}
