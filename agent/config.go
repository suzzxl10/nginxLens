package main

import (
	"encoding/json"
	"errors"
	"fmt"
	"os"
)

type config struct {
	URL        string `json:"url"`
	AgentID    string `json:"agentId"`
	AgentToken string `json:"agentToken"`
}

func loadConfig(path string, lookup func(string) (string, bool)) (config, error) {
	var cfg config
	data, err := os.ReadFile(path)
	if err != nil && !errors.Is(err, os.ErrNotExist) {
		return cfg, fmt.Errorf("读取配置文件失败: %w", err)
	}
	if err == nil {
		if err := json.Unmarshal(data, &cfg); err != nil {
			return cfg, errors.New("配置文件不是有效的 JSON")
		}
	}
	if value, ok := lookup("NGINXLENS_URL"); ok {
		cfg.URL = value
	}
	if value, ok := lookup("NGINXLENS_AGENT_ID"); ok {
		cfg.AgentID = value
	}
	if value, ok := lookup("NGINXLENS_AGENT_TOKEN"); ok {
		cfg.AgentToken = value
	}
	return cfg, nil
}
