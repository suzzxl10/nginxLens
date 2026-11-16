package main

import (
	"context"
	"encoding/base64"
	"errors"
	"log"
	"net/http"
	"os"
	"path/filepath"
	"sort"
	"time"
)

type runner struct {
	client   *client
	journal  *journal
	state    *journalState
	interval time.Duration
	files    map[string]*os.File
	errors   map[string]string
	backoff  time.Duration
	retryAt  time.Time
	fatal    bool
	more     bool
}

func newRunner(cfg config, c *client) (*runner, error) {
	if cfg.DataDir == "" {
		cfg.DataDir = "data"
	}
	if cfg.IntervalSeconds == 0 {
		cfg.IntervalSeconds = 5
	}
	if cfg.MaxBufferBytes == 0 {
		cfg.MaxBufferBytes = 16 * 1024 * 1024
	}
	if cfg.IntervalSeconds < 1 || cfg.IntervalSeconds > 60 || cfg.MaxBufferBytes < 64*1024 || cfg.MaxBufferBytes > 1024*1024*1024 {
		return nil, errors.New("采集间隔须在1到60秒，缓冲容量须在64KiB到1GiB")
	}
	j, state, err := openJournal(cfg.DataDir, cfg.MaxBufferBytes, c.id, c.baseURL)
	if err != nil {
		return nil, err
	}
	return &runner{client: c, journal: j, state: state, interval: time.Duration(cfg.IntervalSeconds) * time.Second, files: map[string]*os.File{}, errors: map[string]string{}}, nil
}
func (r *runner) close() {
	for _, f := range r.files {
		f.Close()
	}
	r.journal.unlock()
}

func (r *runner) discardPending(id string) error {
	cp := r.state.Checkpoints[id]
	if cp == nil || cp.Pending == nil {
		return errors.New("该来源没有未确认批次")
	}
	next := cloneCheckpoint(cp)
	next.Pending = nil
	next.GapCount++
	return r.checkpoint(id, next)
}
func (r *runner) copyState() *journalState {
	next := *r.state
	next.Checkpoints = make(map[string]*sourceCheckpoint, len(r.state.Checkpoints))
	for id, cp := range r.state.Checkpoints {
		next.Checkpoints[id] = cp
	}
	return &next
}
func (r *runner) commit(next *journalState) error {
	if err := r.journal.save(next); err != nil {
		r.fatal = true
		return err
	}
	r.state = next
	return nil
}
func (r *runner) checkpoint(id string, cp *sourceCheckpoint) error {
	next := r.copyState()
	next.Checkpoints[id] = cp
	return r.commit(next)
}
func (r *runner) sync(ctx context.Context) error {
	if err := r.client.request(ctx, http.MethodPost, "/app-api/nginxlens/agent/heartbeat", nil); err != nil {
		return err
	}
	var policy agentPolicy
	if err := r.client.request(ctx, http.MethodGet, "/app-api/nginxlens/agent/policy", &policy); err != nil {
		return err
	}
	key, err := base64.StdEncoding.DecodeString(policy.VisitorHashKey)
	if err != nil || len(key) < 32 || policy.Version < 1 || policy.RuleVersion != 1 {
		return errors.New("采集策略无效或版本不受支持")
	}
	var sources []source
	if err := r.client.request(ctx, http.MethodGet, "/app-api/nginxlens/agent/sources", &sources); err != nil {
		return err
	}
	if len(sources) > 1024 {
		return errors.New("来源数量超过1024的本地容量上限")
	}
	seen := map[string]bool{}
	for _, src := range sources {
		if src.ID == "" || seen[src.ID] || src.ConfigVersion < 1 || !filepath.IsAbs(src.Path) {
			return errors.New("来源配置无效")
		}
		seen[src.ID] = true
	}
	next := r.copyState()
	next.Policy = policy
	next.Sources = sources
	for id, cp := range next.Checkpoints {
		if !seen[id] && cp.Pending == nil {
			delete(next.Checkpoints, id)
			if f := r.files[id]; f != nil {
				f.Close()
				delete(r.files, id)
			}
		}
	}
	return r.commit(next)
}
func (r *runner) failNetwork() {
	if r.backoff == 0 {
		r.backoff = r.interval
	} else {
		r.backoff *= 2
	}
	if r.backoff > 5*time.Minute {
		r.backoff = 5 * time.Minute
	}
	r.retryAt = time.Now().Add(r.backoff)
}
func (r *runner) flush(ctx context.Context, id string) error {
	cp := r.state.Checkpoints[id]
	if cp == nil || cp.Pending == nil {
		return nil
	}
	if time.Now().Before(r.retryAt) {
		return errors.New("send_backoff")
	}
	var ack struct {
		BatchID   string `json:"batchId"`
		Duplicate bool   `json:"duplicate"`
	}
	if err := r.client.send(ctx, http.MethodPost, "/app-api/nginxlens/agent/aggregate-batches", cp.Pending, &ack); err != nil {
		r.failNetwork()
		return err
	}
	if ack.BatchID != cp.Pending.ID {
		r.failNetwork()
		return errors.New("服务端批次确认不匹配")
	}
	next := cloneCheckpoint(cp)
	next.Pending = nil
	next.LastSuccess = time.Now().UnixMilli()
	if err := r.checkpoint(id, next); err != nil {
		return err
	}
	r.backoff = 0
	r.retryAt = time.Time{}
	return nil
}
func (r *runner) collect(src source) ([]logRecord, error) {
	r.more = false
	cp := r.state.Checkpoints[src.ID]
	if cp == nil {
		cp = &sourceCheckpoint{Config: src}
	}
	if cp.Pending != nil {
		return nil, errors.New("pending_batch")
	}
	next := cloneCheckpoint(cp)
	if next.Config.Path != src.Path {
		if f := r.files[src.ID]; f != nil {
			f.Close()
			delete(r.files, src.ID)
		}
		next.Identity = ""
		next.Offset = 0
		next.Prefix = ""
		next.PrefixBytes = 0
		next.Skipping = false
		next.Initialized = false
	}
	next.Config = src
	p, err := compileParser(src.FormatContent)
	if err != nil {
		return nil, err
	}
	f := r.files[src.ID]
	if f == nil {
		f, err = openTracked(src, next)
		if err != nil {
			return nil, err
		}
		r.files[src.ID] = f
	}
	info, err := f.Stat()
	if err != nil {
		return nil, errors.New("source_unreadable")
	}
	id, err := fileIdentity(f)
	if err != nil {
		return nil, errors.New("file_identity_failed")
	}
	for otherID, other := range r.state.Checkpoints {
		if otherID != src.ID && other.Identity == id {
			return nil, errors.New("overlapping_source")
		}
	}
	if next.Identity == "" {
		next.Identity = id
		if !next.Initialized && src.HistoryMode == "new_only" {
			next.Offset = info.Size()
		}
		next.Initialized = true
	}
	if next.PrefixBytes > 0 {
		prefix, err := prefixHash(f, next.PrefixBytes)
		if err != nil || prefix != next.Prefix || info.Size() < next.Offset {
			next.Offset = 0
			next.Prefix = ""
			next.PrefixBytes = 0
			next.Skipping = false
			next.GapCount++
		}
	} else if info.Size() < next.Offset {
		next.Offset = 0
		next.Skipping = false
		next.GapCount++
	}
	rows, eof, err := scanFile(f, next, p)
	if err != nil {
		return nil, errors.New("read_failed")
	}
	if next.PrefixBytes == 0 && next.Offset > 0 {
		n := next.Offset
		if n > 256 {
			n = 256
		}
		next.PrefixBytes = int(n)
		next.Prefix, err = prefixHash(f, int(n))
		if err != nil {
			return nil, errors.New("read_failed")
		}
	}
	if eof {
		active, err := openLog(src.Path)
		if err == nil {
			activeID, _ := fileIdentity(active)
			active.Close()
			if activeID != id {
				next.Drained++
				if next.Drained >= 2 && len(rows) == 0 {
					f.Close()
					delete(r.files, src.ID)
					next.Identity = ""
					next.Offset = 0
					next.Prefix = ""
					next.PrefixBytes = 0
					next.Skipping = false
					next.Drained = 0
					// 新文件从头读取，不能再次套用首次接入的 new_only。
					next.Config.HistoryMode = "from_beginning"
				}
			} else {
				next.Drained = 0
			}
		}
	} else {
		next.Drained = 0
	}
	if len(rows) > 0 {
		key, err := base64.StdEncoding.DecodeString(r.state.Policy.VisitorHashKey)
		if err != nil {
			return nil, errors.New("policy_invalid")
		}
		batchID, err := batchID()
		if err != nil {
			return nil, err
		}
		next.Pending = &aggregateBatch{ID: batchID, SourceID: src.ID, ConfigVersion: src.ConfigVersion, RuleVersion: 1, Buckets: aggregate(rows, key)}
	}
	if err := r.checkpoint(src.ID, next); err != nil {
		return nil, err
	}
	r.more = !eof
	return rows, nil
}
func (r *runner) details(ctx context.Context, src source, rows []logRecord) {
	if !r.state.Policy.DetailsEnabled || len(rows) == 0 {
		return
	}
	for len(rows) > 0 {
		n := len(rows)
		if n > 200 {
			n = 200
		}
		part := rows[:n]
		rows = rows[n:]
		id, err := batchID()
		if err != nil {
			return
		}
		payload := struct {
			ID            string      `json:"batchId"`
			SourceID      string      `json:"sourceId"`
			ConfigVersion int         `json:"sourceConfigVersion"`
			PolicyVersion int64       `json:"policyVersion"`
			Records       []logRecord `json:"records"`
		}{id, src.ID, src.ConfigVersion, r.state.Policy.Version, part}
		if err = r.client.send(ctx, http.MethodPost, "/app-api/nginxlens/agent/detail-batches", payload, nil); err != nil {
			cp := cloneCheckpoint(r.state.Checkpoints[src.ID])
			cp.DroppedDetails += int64(n + len(rows))
			if saveErr := r.checkpoint(src.ID, cp); saveErr != nil {
				log.Printf("明细失败计数保存失败，已停止该来源明细发送")
			}
			r.errors[src.ID] = "details_not_confirmed"
			return
		}
	}
}

type sourceProgress struct {
	SourceID       string `json:"sourceId"`
	ConfigVersion  int    `json:"configVersion"`
	ReadOffset     int64  `json:"readOffset"`
	ParseFailures  int64  `json:"parseFailures"`
	GapCount       int64  `json:"gapCount"`
	DroppedDetails int64  `json:"droppedDetails"`
	PendingBatches int    `json:"pendingBatches"`
	LastSuccess    int64  `json:"lastSuccessEpochMillis"`
	State          string `json:"state"`
}

func (r *runner) report(ctx context.Context) {
	items := make([]sourceProgress, 0, len(r.state.Checkpoints))
	for id, cp := range r.state.Checkpoints {
		state := "ready"
		pending := 0
		if cp.Pending != nil {
			pending = 1
			state = "backlog"
		}
		if msg := r.errors[id]; msg != "" {
			state = msg
		}
		if len(state) > 64 {
			state = "checkpoint_failed"
		}
		for _, c := range state {
			if (c < 'a' || c > 'z') && c != '_' {
				state = "checkpoint_failed"
				break
			}
		}
		items = append(items, sourceProgress{id, cp.Config.ConfigVersion, cp.Offset, cp.ParseFailures, cp.GapCount, cp.DroppedDetails, pending, cp.LastSuccess, state})
	}
	sort.Slice(items, func(i, j int) bool { return items[i].SourceID < items[j].SourceID })
	if err := r.client.send(ctx, http.MethodPost, "/app-api/nginxlens/agent/progress", struct {
		Sources []sourceProgress `json:"sources"`
	}{items}, nil); err != nil {
		log.Printf("采集状态上报失败: %v", err)
	}
}
func (r *runner) tick(ctx context.Context) bool {
	if r.fatal {
		log.Printf("状态写入失败后采集已停止，请检查缓冲容量、磁盘和权限后重启")
		return false
	}
	connected := false
	if !time.Now().Before(r.retryAt) {
		if err := r.sync(ctx); err != nil {
			r.failNetwork()
			log.Printf("同步失败，使用已保存配置，发送进入退避: %v", err)
		} else {
			connected = true
			r.retryAt = time.Time{}
			r.backoff = 0
		}
	}
	if r.state.Policy.Version == 0 {
		return false
	}
	if r.fatal {
		return false
	}
	for id := range r.state.Checkpoints {
		if ctx.Err() != nil {
			return false
		}
		if err := r.flush(ctx, id); err != nil {
			r.errors[id] = "send_failed"
		}
		if r.fatal {
			return false
		}
	}
	more := false
	for _, src := range r.state.Sources {
		if ctx.Err() != nil {
			return false
		}
		delete(r.errors, src.ID)
		rows, err := r.collect(src)
		if err != nil {
			r.errors[src.ID] = err.Error()
			log.Printf("来源 %s 暂停: %s", src.ID, err.Error())
			if r.fatal {
				return false
			}
			continue
		}
		if connected && !time.Now().Before(r.retryAt) {
			if err := r.flush(ctx, src.ID); err != nil {
				r.errors[src.ID] = "send_failed"
			} else if r.more {
				more = true
			}
			r.details(ctx, src, rows)
		} else if r.state.Policy.DetailsEnabled && len(rows) > 0 {
			cp := cloneCheckpoint(r.state.Checkpoints[src.ID])
			cp.DroppedDetails += int64(len(rows))
			if err := r.checkpoint(src.ID, cp); err != nil {
				r.errors[src.ID] = "checkpoint_failed"
			}
		}
		if r.fatal {
			return false
		}
	}
	if connected {
		r.report(ctx)
	}
	log.Printf("采集轮询完成，来源 %d 个，异常或积压 %d 个", len(r.state.Sources), len(r.errors))
	return connected && more && !time.Now().Before(r.retryAt)
}
