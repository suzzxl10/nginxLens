package main

import (
	"encoding/json"
	"errors"
	"fmt"
	"os"
	"strconv"
)

type config struct {
	URL              string `json:"url"`
	ContextPath      string `json:"contextPath"`
	AgentID          string `json:"agentId"`
	AgentToken       string `json:"agentToken"`
	DataDir          string `json:"dataDir"`
	IntervalSeconds  int    `json:"intervalSeconds"`
	MaxBufferBytes   int64  `json:"maxBufferBytes"`
	IP2RegionEnabled bool   `json:"ip2regionEnabled"`
	IP2RegionIPv4    string `json:"ip2regionIPv4"`
	IP2RegionIPv6    string `json:"ip2regionIPv6"`
	BlacklistFile    string `json:"blacklistFile"`
}

func loadConfig(path string, lookup func(string) (string, bool)) (config, error) {
	cfg := config{ContextPath: "/nginxlens"}
	data, err := os.ReadFile(path)
	if err != nil && !errors.Is(err, os.ErrNotExist) {
		return cfg, fmt.Errorf("读取配置文件失败: %w", err)
	}
	if err == nil {
		if err := json.Unmarshal(data, &cfg); err != nil {
			return cfg, errors.New("配置文件不是有效的 JSON")
		}
	}
	if value, ok := lookup("NGINXLENS_URL"); ok && value != "" {
		cfg.URL = value
	}
	if value, ok := lookup("NGINXLENS_AGENT_ID"); ok && value != "" {
		cfg.AgentID = value
	}
	if value, ok := lookup("NGINXLENS_AGENT_TOKEN"); ok && value != "" {
		cfg.AgentToken = value
	}
	if value, ok := lookup("NGINXLENS_DATA_DIR"); ok && value != "" {
		cfg.DataDir = value
	}
	if value, ok := lookup("NGINXLENS_IP2REGION_ENABLED"); ok && value != "" {
		cfg.IP2RegionEnabled, err = strconv.ParseBool(value)
		if err != nil {
			return cfg, errors.New("NGINXLENS_IP2REGION_ENABLED 须为 true 或 false")
		}
	}
	if value, ok := lookup("NGINXLENS_IP2REGION_IPV4"); ok && value != "" {
		cfg.IP2RegionIPv4 = value
	}
	if value, ok := lookup("NGINXLENS_IP2REGION_IPV6"); ok && value != "" {
		cfg.IP2RegionIPv6 = value
	}
	if value, ok := lookup("NGINXLENS_BLACKLIST_FILE"); ok && value != "" {
		cfg.BlacklistFile = value
	}
	return cfg, nil
}
