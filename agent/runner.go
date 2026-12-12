package main

import (
	"context"
	"encoding/base64"
	"errors"
	"log"
	"net/http"
	"net/netip"
	"os"
	"path/filepath"
	"reflect"
	"sort"
	"time"
)

type runner struct {
	client     *client
	journal    *journal
	state      *journalState
	interval   time.Duration
	files      map[string]*os.File
	errors     map[string]string
	network    retry
	geoRetry   retry
	geoPending []netip.Addr
	rejected   map[string]sourceRetry
	lastScan   map[string]int64
	parsers    map[string]*logParser
	idleDirty  bool
	geo        visitorGeo
	fatal      bool
	more       bool
}

type retry struct {
	delay time.Duration
	at    time.Time
}

func (r *retry) postpone(interval time.Duration) {
	if r.delay == 0 {
		r.delay = interval
	} else {
		r.delay *= 2
	}
	r.delay = min(r.delay, 5*time.Minute)
	r.at = time.Now().Add(r.delay)
}

type sourceRetry struct {
	retry
	state string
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
	r := &runner{client: c, journal: j, state: state, interval: time.Duration(cfg.IntervalSeconds) * time.Second,
		files: map[string]*os.File{}, errors: map[string]string{}, rejected: map[string]sourceRetry{}, lastScan: map[string]int64{},
		parsers: map[string]*logParser{}}
	if err := r.geo.configure(cfg); err != nil {
		j.unlock()
		return nil, err
	}
	if cfg.IP2RegionEnabled {
		r.loadGeoQueue()
	}
	return r, nil
}
func (r *runner) close() {
	r.geo.close()
	for _, f := range r.files {
		f.Close()
	}
	r.journal.unlock()
}

func (r *runner) releaseFile(id string) {
	if f := r.files[id]; f != nil {
		f.Close()
		delete(r.files, id)
	}
	delete(r.errors, id)
	delete(r.lastScan, id)
	delete(r.rejected, id)
}

func (r *runner) discardPending(id string) error {
	cp := r.state.Checkpoints[id]
	if cp == nil || cp.Pending == nil {
		return errors.New("该来源没有未确认批次")
	}
	next := cloneCheckpoint(cp)
	next.Pending = nil
	next.GapCount++
	next.resetCoverage()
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
	if !r.idleDirty && reflect.DeepEqual(r.state, next) {
		return nil
	}
	if err := r.journal.save(next); err != nil {
		r.fatal = true
		return err
	}
	r.state = next
	r.idleDirty = false
	return nil
}
func (r *runner) checkpoint(id string, cp *sourceCheckpoint) error {
	if reflect.DeepEqual(r.state.Checkpoints[id], cp) {
		return nil
	}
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
	var headers http.Header
	if err := r.client.sendWithHeader(ctx, http.MethodGet, sourcesPath, nil, &sources, &headers); err != nil {
		return err
	}
	if len(sources) > 1024 {
		return errors.New("来源数量超过1024的本地容量上限")
	}
	seen := map[string]source{}
	for _, src := range sources {
		if src.ID == "" || seen[src.ID].ID != "" || src.ConfigVersion < 1 || src.Directory != "" {
			return errors.New("来源配置无效")
		}
		seen[src.ID] = src
	}
	next := r.copyState()
	next.Policy = policy
	next.Sources = sources
	for id, cp := range next.Checkpoints {
		current := seen[cp.Config.ID]
		if current.Paused {
			if cp.CoverageStart != 0 || cp.CoverageEnd != 0 || cp.PendingCoverageEnd != 0 {
				updated := cloneCheckpoint(cp)
				updated.resetCoverage()
				next.Checkpoints[id] = updated
			}
			if r.files[id] != nil {
				r.releaseFile(id)
			}
			continue
		}
		if cp.Pending == nil && (current.ID == "" || cp.Config.Directory != "" &&
			current.Path != cp.Config.Directory && current.Path != cp.Config.Path &&
			(!groupedPath(current.Path) || !matchesGroup(current.Path, cp.Config.Path))) {
			delete(next.Checkpoints, id)
			r.releaseFile(id)
		}
	}
	for id := range r.errors {
		if seen[id].ID == "" && next.Checkpoints[id] == nil {
			delete(r.errors, id)
		}
	}
	if err := r.commit(next); err != nil {
		return err
	}
	r.reportDirectories(ctx, headers.Get("X-NginxLens-Browse"))
	return nil
}
func batchRejection(err error) string {
	var status *httpStatusError
	if errors.As(err, &status) {
		switch status.Code {
		case http.StatusBadRequest, http.StatusRequestEntityTooLarge, http.StatusUnprocessableEntity:
			return "invalid_batch"
		}
	}
	var business *businessError
	if !errors.As(err, &business) {
		return ""
	}
	switch business.Code {
	case 1010004001:
		return "source_unavailable"
	case 1010004002:
		return "source_version_conflict"
	case 1010004003:
		return "batch_conflict"
	case 400, 1010004004:
		return "invalid_batch"
	default:
		return ""
	}
}

func (r *runner) flush(ctx context.Context, id string) string {
	cp := r.state.Checkpoints[id]
	if cp == nil || cp.Pending == nil {
		return ""
	}
	rejected := r.rejected[id]
	if time.Now().Before(rejected.at) {
		return rejected.state
	}
	if time.Now().Before(r.network.at) {
		return "send_backoff"
	}
	var ack struct {
		BatchID   string `json:"batchId"`
		Duplicate bool   `json:"duplicate"`
	}
	if err := r.client.send(ctx, http.MethodPost, "/app-api/nginxlens/agent/aggregate-batches", cp.Pending, &ack); err != nil {
		log.Printf("来源 %s 汇总批次 %s 发送失败: %v", id, cp.Pending.ID, err)
		if state := batchRejection(err); state != "" {
			rejected.state = state
			rejected.postpone(r.interval)
			r.rejected[id] = rejected
			return state
		}
		r.network.postpone(r.interval)
		return "send_failed"
	}
	if ack.BatchID != cp.Pending.ID {
		log.Printf("来源 %s 汇总批次 %s 确认标识不匹配", id, cp.Pending.ID)
		r.network.postpone(r.interval)
		return "send_failed"
	}
	next := cloneCheckpoint(cp)
	next.Pending = nil
	next.LastSuccess = time.Now().UnixMilli()
	if next.PendingCoverageEnd != 0 {
		next.CoverageEnd = next.PendingCoverageEnd
		next.PendingCoverageEnd = 0
	}
	// 先保存可重试的 IP，再清除已确认批次，避免重启时遗漏归属地补充。
	r.enqueueGeo(cp.Pending.IPCounts)
	if err := r.checkpoint(id, next); err != nil {
		return "checkpoint_failed"
	}
	delete(r.rejected, id)
	r.network = retry{}
	return ""
}
func (r *runner) parser(format string) (*logParser, error) {
	if p := r.parsers[format]; p != nil {
		return p, nil
	}
	p, err := compileParser(format)
	if err != nil {
		return nil, err
	}
	if len(r.parsers) >= 64 {
		clear(r.parsers)
	}
	r.parsers[format] = p
	return p, nil
}
func (r *runner) collectWithContext(ctx context.Context, src source) ([]logRecord, error) {
	r.more = false
	key := src.checkpointKey()
	cp := r.state.Checkpoints[key]
	if cp == nil {
		cp = &sourceCheckpoint{Config: src}
	}
	if cp.Pending != nil {
		return nil, errors.New("pending_batch")
	}
	next := cloneCheckpoint(cp)
	if next.Config.ConfigVersion != src.ConfigVersion {
		next.resetCoverage()
	}
	if next.Config.Path != src.Path {
		if f := r.files[key]; f != nil {
			f.Close()
			delete(r.files, key)
		}
		next.Identity = ""
		next.Offset = 0
		next.Prefix = ""
		next.PrefixBytes = 0
		next.Skipping = false
		next.Initialized = false
	}
	if !filepath.IsAbs(src.Path) {
		return nil, errors.New("source_unreadable")
	}
	next.Config = src
	p, err := r.parser(src.FormatContent)
	if err != nil {
		return nil, err
	}
	f := r.files[key]
	if f == nil {
		f, err = openTracked(src, next)
		if err != nil {
			return nil, err
		}
		r.files[key] = f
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
		if otherID != key && other.Identity == id {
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
	scanStartedAt := time.Now().UnixMilli()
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
	caughtUp := false
	if eof {
		active, err := openSourceLog(src, src.Path)
		if err != nil {
			r.errors[key] = "source_unreadable"
		} else {
			activeID, idErr := fileIdentity(active)
			activeInfo, statErr := active.Stat()
			active.Close()
			if statErr != nil || idErr != nil || !activeInfo.Mode().IsRegular() {
				r.errors[key] = "source_unreadable"
			} else if activeID != id {
				next.Drained++
				if next.Drained >= 2 && len(rows) == 0 {
					f.Close()
					delete(r.files, key)
					next.Identity = ""
					next.Offset = 0
					next.Prefix = ""
					next.PrefixBytes = 0
					next.Skipping = false
					next.Drained = 0
					next.resetCoverage()
					// 新文件从头读取，不能再次套用首次接入的 new_only。
					next.Config.HistoryMode = "from_beginning"
				}
			} else {
				next.Drained = 0
				caughtUp = !next.Skipping && next.Offset == activeInfo.Size()
			}
		}
	} else {
		next.Drained = 0
	}
	if next.GapCount != cp.GapCount || next.ParseFailures != cp.ParseFailures || scanStartedAt < next.CoverageEnd || scanStartedAt < r.lastScan[key] {
		next.resetCoverage()
	}
	if caughtUp {
		// 从首次追平时开始观察，文件中的历史行无法证明此前没有缺口。
		if next.CoverageStart == 0 {
			next.CoverageStart = scanStartedAt
		}
		if len(rows) == 0 {
			if next.CoverageEnd == 0 || scanStartedAt/60000 > next.CoverageEnd/60000 {
				// 只有空闲覆盖时间可延迟至本轮统一落盘，偏移和待发批次仍须立即提交。
				if cp.CoverageEnd != 0 && reflect.DeepEqual(cp, next) {
					r.idleDirty = true
					cp.CoverageEnd = scanStartedAt
					r.lastScan[key] = scanStartedAt
					return nil, nil
				}
				next.CoverageEnd = scanStartedAt
			}
		} else {
			next.PendingCoverageEnd = scanStartedAt
		}
	}
	if len(rows) > 0 {
		hashKey, err := base64.StdEncoding.DecodeString(r.state.Policy.VisitorHashKey)
		if err != nil {
			return nil, errors.New("policy_invalid")
		}
		batchID, err := batchID()
		if err != nil {
			return nil, err
		}
		ipCounts := make(map[string]int64)
		for _, row := range rows {
			ipCounts[row.ClientIP]++
		}
		next.Pending = &aggregateBatch{ID: batchID, SourceID: src.ID, ConfigVersion: src.ConfigVersion, RuleVersion: 1, Buckets: aggregate(rows, hashKey, defaultRegion), IPCounts: ipCounts}
	}
	if err := r.checkpoint(key, next); err != nil {
		return nil, err
	}
	r.lastScan[key] = scanStartedAt
	r.more = !eof
	return rows, nil
}

func (r *runner) moveFileHandle(from, to string) {
	if f := r.files[from]; f != nil {
		if previous := r.files[to]; previous != nil {
			previous.Close()
		}
		r.files[to] = f
		delete(r.files, from)
	}
	if scannedAt, ok := r.lastScan[from]; ok {
		r.lastScan[to] = scannedAt
		delete(r.lastScan, from)
	}
}

func (r *runner) restoreSingleFile(src source) bool {
	key := src.ID + ":" + src.Path
	cp := r.state.Checkpoints[key]
	if cp == nil {
		return true
	}
	if cp.Pending != nil {
		r.errors[src.ID] = "pending_batch"
		return false
	}
	next := r.copyState()
	updated := cloneCheckpoint(cp)
	updated.Config.Directory = ""
	next.Checkpoints[src.ID] = updated
	delete(next.Checkpoints, key)
	r.moveFileHandle(key, src.ID)
	delete(r.errors, key)
	return r.commit(next) == nil
}
func (r *runner) details(ctx context.Context, src source, rows []logRecord) {
	if !r.state.Policy.DetailsEnabled || len(rows) == 0 {
		return
	}
	for len(rows) > 0 {
		n := len(rows)
		if n > 1000 {
			n = 1000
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
			key := src.checkpointKey()
			cp := cloneCheckpoint(r.state.Checkpoints[key])
			cp.DroppedDetails += int64(n + len(rows))
			if saveErr := r.checkpoint(key, cp); saveErr != nil {
				log.Printf("明细失败计数保存失败，已停止该来源明细发送")
			}
			r.errors[key] = "details_not_confirmed"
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
	CoverageStart  int64  `json:"coverageStartEpochMillis,omitempty"`
	CoverageEnd    int64  `json:"coverageEndEpochMillis,omitempty"`
}

func (r *runner) report(ctx context.Context, directoryFiles map[string][]source) {
	items := make([]sourceProgress, 0, len(r.state.Sources))
	for _, src := range r.state.Sources {
		if src.Paused {
			continue
		}
		item := sourceProgress{SourceID: src.ID, ConfigVersion: src.ConfigVersion, State: "waiting"}
		if groupedPath(src.Path) {
			r.directoryProgress(src, directoryFiles[src.ID], &item)
		} else if cp := r.state.Checkpoints[src.ID]; cp != nil && !groupedPath(cp.Config.Path) {
			if cp.Pending != nil {
				item.PendingBatches = 1
				item.State = "backlog"
			} else if cp.Config.ConfigVersion == src.ConfigVersion && cp.CoverageEnd != 0 {
				item.State = "ready"
			}
			if cp.Config.ConfigVersion == src.ConfigVersion {
				item.ReadOffset = cp.Offset
				item.ParseFailures = cp.ParseFailures
				item.GapCount = cp.GapCount
				item.DroppedDetails = cp.DroppedDetails
				item.LastSuccess = cp.LastSuccess
				if cp.CoverageEnd != 0 {
					item.CoverageStart = cp.CoverageStart
					item.CoverageEnd = cp.CoverageEnd
				}
			}
		}
		if msg := r.errors[src.ID]; msg != "" {
			item.State = msg
		}
		if len(item.State) > 64 {
			item.State = "checkpoint_failed"
		}
		for _, c := range item.State {
			if (c < 'a' || c > 'z') && c != '_' {
				item.State = "checkpoint_failed"
				break
			}
		}
		items = append(items, item)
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
	if !time.Now().Before(r.network.at) {
		if err := r.sync(ctx); err != nil {
			r.network.postpone(r.interval)
			log.Printf("同步失败，使用已保存配置，发送进入退避: %v", err)
		} else {
			connected = true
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
		if state := r.flush(ctx, id); state != "" {
			r.errors[id] = state
		}
		if r.fatal {
			return false
		}
	}
	var files []source
	directoryFiles := make(map[string][]source)
	for _, src := range r.state.Sources {
		if src.Paused {
			continue
		}
		if groupedPath(src.Path) {
			if cp := r.state.Checkpoints[src.ID]; cp != nil && cp.Pending != nil {
				continue
			}
			delete(r.errors, src.ID)
			directoryFiles[src.ID] = r.directorySources(src)
			files = append(files, directoryFiles[src.ID]...)
		} else if r.restoreSingleFile(src) {
			files = append(files, src)
		}
	}
	if r.fatal {
		return false
	}
	sort.Slice(files, func(i, j int) bool {
		// Explicit file sources get priority over overlapping directory sources.
		if (files[i].Directory == "") != (files[j].Directory == "") {
			return files[i].Directory == ""
		}
		return files[i].checkpointKey() < files[j].checkpointKey()
	})
	more := false
	for _, src := range files {
		if ctx.Err() != nil {
			return false
		}
		key := src.checkpointKey()
		if cp := r.state.Checkpoints[key]; cp != nil && cp.Pending != nil {
			continue
		}
		delete(r.errors, key)
		rows, err := r.collectWithContext(ctx, src)
		if err != nil {
			r.errors[key] = err.Error()
			log.Printf("来源 %s 暂停: %s", src.ID, err.Error())
			if r.fatal {
				return false
			}
			continue
		}
		if connected && !time.Now().Before(r.network.at) {
			if state := r.flush(ctx, key); state != "" {
				r.errors[key] = state
			} else if r.more {
				more = true
				r.errors[key] = "backlog"
			}
		}
		if connected && !time.Now().Before(r.network.at) {
			r.details(ctx, src, rows)
		} else if r.state.Policy.DetailsEnabled && len(rows) > 0 {
			cp := cloneCheckpoint(r.state.Checkpoints[key])
			cp.DroppedDetails += int64(len(rows))
			if err := r.checkpoint(key, cp); err != nil {
				r.errors[key] = "checkpoint_failed"
			}
		}
		if r.fatal {
			return false
		}
	}
	if r.idleDirty {
		if err := r.commit(r.state); err != nil {
			return false
		}
	}
	if connected {
		r.report(ctx, directoryFiles)
		if !time.Now().Before(r.network.at) {
			r.drainGeo(ctx)
		}
	}
	log.Printf("采集轮询完成，来源 %d 个，异常或积压 %d 个", len(r.state.Sources), len(r.errors))
	return connected && more && !time.Now().Before(r.network.at)
}
