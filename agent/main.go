package main

import (
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"log"
	"net"
	"net/http"
	"net/url"
	"os"
	"os/signal"
	"strings"
	"syscall"
	"time"
)

type source struct {
	ID            string `json:"id"`
	SiteID        string `json:"siteId"`
	Path          string `json:"path"`
	Format        string `json:"format"`
	FormatContent string `json:"formatContent"`
	HistoryMode   string `json:"historyMode"`
	ConfigVersion int    `json:"configVersion"`
}

type client struct {
	baseURL string
	id      string
	token   string
	http    *http.Client
}

func newClient(baseURL, id, token string) (*client, error) {
	u, err := url.Parse(baseURL)
	if err != nil || u.Host == "" || u.User != nil || u.RawQuery != "" || u.Fragment != "" {
		return nil, errors.New("服务地址无效")
	}
	ip := net.ParseIP(u.Hostname())
	if u.Scheme != "https" && !(u.Scheme == "http" && ip != nil && ip.IsLoopback()) {
		return nil, errors.New("服务地址须使用 HTTPS；本机回环 IP 可使用 HTTP")
	}
	if id == "" || token == "" {
		return nil, errors.New("必须设置 Agent ID 和凭据")
	}
	return &client{strings.TrimRight(baseURL, "/"), id, token, &http.Client{
		Timeout:       10 * time.Second,
		CheckRedirect: func(*http.Request, []*http.Request) error { return http.ErrUseLastResponse },
	}}, nil
}

func (c *client) request(ctx context.Context, method, path string, target any) error {
	req, err := http.NewRequestWithContext(ctx, method, c.baseURL+path, nil)
	if err != nil {
		return err
	}
	req.Header.Set("X-Agent-Id", c.id)
	req.Header.Set("X-Agent-Token", c.token)
	res, err := c.http.Do(req)
	if err != nil {
		return errors.New("请求中央服务失败")
	}
	defer res.Body.Close()
	if res.StatusCode != http.StatusOK {
		return fmt.Errorf("中央服务 HTTP 状态码 %d", res.StatusCode)
	}
	var body struct {
		Code *int            `json:"code"`
		Data json.RawMessage `json:"data"`
	}
	if err := json.NewDecoder(io.LimitReader(res.Body, 1024*1024)).Decode(&body); err != nil || body.Code == nil {
		return errors.New("中央服务响应无效")
	}
	if *body.Code != 0 {
		return fmt.Errorf("中央服务业务错误码 %d", *body.Code)
	}
	if target != nil {
		if err := json.Unmarshal(body.Data, target); err != nil {
			return errors.New("中央服务数据无效")
		}
	}
	return nil
}

func main() {
	cfg, err := loadConfig("config.json", os.LookupEnv)
	if err != nil {
		log.Fatal(err)
	}
	c, err := newClient(cfg.URL, cfg.AgentID, cfg.AgentToken)
	if err != nil {
		log.Fatal(err)
	}
	ctx, stop := signal.NotifyContext(context.Background(), os.Interrupt, syscall.SIGTERM)
	defer stop()
	run := func() {
		if err := c.request(ctx, http.MethodPost, "/app-api/nginxlens/agent/heartbeat", nil); err != nil {
			log.Printf("心跳失败: %v", err)
			return
		}
		var sources []source
		if err := c.request(ctx, http.MethodGet, "/app-api/nginxlens/agent/sources", &sources); err != nil {
			log.Printf("获取来源失败: %v", err)
			return
		}
		log.Printf("心跳成功，已获取 %d 个来源；日志采集尚未启用", len(sources))
	}
	run()
	ticker := time.NewTicker(time.Minute)
	defer ticker.Stop()
	for {
		select {
		case <-ctx.Done():
			return
		case <-ticker.C:
			run()
		}
	}
}
