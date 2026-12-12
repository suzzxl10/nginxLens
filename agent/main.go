package main

import (
	"bytes"
	"context"
	"encoding/json"
	"errors"
	"flag"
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
	Paused        bool   `json:"paused,omitempty"`
	Directory     string `json:"directory,omitempty"`
}

const sourcesPath = "/app-api/nginxlens/agent/sources"

func (s source) checkpointKey() string {
	if s.Directory != "" {
		return s.ID + ":" + s.Path
	}
	return s.ID
}

type client struct {
	baseURL     string
	contextPath string
	id          string
	token       string
	http        *http.Client
}

func newClient(baseURL, id, token, contextPath string) (*client, error) {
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
	if contextPath != "" && contextPath != "/nginxlens" {
		return nil, errors.New("contextPath 应为空或 /nginxlens")
	}
	return &client{strings.TrimRight(baseURL, "/"), contextPath, id, token, &http.Client{
		Timeout:       10 * time.Second,
		CheckRedirect: func(*http.Request, []*http.Request) error { return http.ErrUseLastResponse },
	}}, nil
}

func (c *client) request(ctx context.Context, method, path string, target any) error {
	return c.send(ctx, method, path, nil, target)
}

type businessError struct{ Code int }

func (e *businessError) Error() string { return fmt.Sprintf("中央服务业务错误码 %d", e.Code) }

type httpStatusError struct{ Code int }

func (e *httpStatusError) Error() string {
	return fmt.Sprintf("中央服务 HTTP 状态码 %d", e.Code)
}

func (c *client) send(ctx context.Context, method, path string, payload, target any) error {
	return c.sendWithHeader(ctx, method, path, payload, target, nil)
}

func (c *client) sendWithHeader(ctx context.Context, method, path string, payload, target any, responseHeader *http.Header) error {
	var bodyReader io.Reader
	if payload != nil {
		data, err := json.Marshal(payload)
		if err != nil {
			return errors.New("请求载荷无效")
		}
		bodyReader = bytes.NewReader(data)
	}
	req, err := http.NewRequestWithContext(ctx, method, c.baseURL+c.contextPath+path, bodyReader)
	if err != nil {
		return err
	}
	req.Header.Set("X-Agent-Id", c.id)
	req.Header.Set("X-Agent-Token", c.token)
	limit := int64(1024 * 1024)
	if path == sourcesPath {
		req.Header.Set("X-NginxLens-Source-Pause", "1")
		// 1024 个来源可能各带 4096 字节格式、路径及 JSON 转义。
		limit = 32 * 1024 * 1024
	}
	if payload != nil {
		req.Header.Set("Content-Type", "application/json")
	}
	res, err := c.http.Do(req)
	if err != nil {
		return errors.New("请求中央服务失败")
	}
	defer res.Body.Close()
	if res.StatusCode != http.StatusOK {
		return &httpStatusError{Code: res.StatusCode}
	}
	var body struct {
		Code *int            `json:"code"`
		Data json.RawMessage `json:"data"`
	}
	if err := json.NewDecoder(io.LimitReader(res.Body, limit)).Decode(&body); err != nil || body.Code == nil {
		return errors.New("中央服务响应无效")
	}
	if *body.Code != 0 {
		return &businessError{Code: *body.Code}
	}
	if target != nil {
		if err := json.Unmarshal(body.Data, target); err != nil {
			return errors.New("中央服务数据无效")
		}
	}
	if responseHeader != nil {
		*responseHeader = res.Header
	}
	return nil
}

func main() {
	configFile := flag.String("config", "config.json", "配置文件路径")
	discard := flag.String("discard-pending", "", "显式丢弃指定来源的未确认汇总批次，保留读取偏移并增加缺口计数")
	confirmLoss := flag.Bool("confirm-data-loss", false, "确认丢弃未确认数据的风险，仅配合 discard-pending 使用")
	flag.Parse()
	cfg, err := loadConfig(*configFile, os.LookupEnv)
	if err != nil {
		log.Fatal(err)
	}
	c, err := newClient(cfg.URL, cfg.AgentID, cfg.AgentToken, cfg.ContextPath)
	if err != nil {
		log.Fatal(err)
	}
	ctx, stop := signal.NotifyContext(context.Background(), os.Interrupt, syscall.SIGTERM)
	defer stop()
	runner, err := newRunner(cfg, c)
	if err != nil {
		log.Fatal(err)
	}
	defer runner.close()
	if *discard != "" {
		if !*confirmLoss {
			log.Fatal("丢弃批次必须同时指定 -confirm-data-loss；请先确认来源变更、删除和服务端状态")
		}
		if err := runner.discardPending(*discard); err != nil {
			log.Fatal(err)
		}
		log.Printf("已显式丢弃来源 %s 的未确认批次，保留进度并记录缺口", *discard)
		return
	}
	if cfg.BlacklistFile != "" {
		go c.runIPBans(ctx, cfg.BlacklistFile)
	}
	more := runner.tick(ctx)
	for {
		if more {
			if ctx.Err() != nil {
				return
			}
			more = runner.tick(ctx)
			continue
		}
		timer := time.NewTimer(runner.interval)
		select {
		case <-ctx.Done():
			timer.Stop()
			return
		case <-timer.C:
			more = runner.tick(ctx)
		}
	}
}
