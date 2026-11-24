package main

import (
	"encoding/json"
	"errors"
	"io"
	"os"
	"path/filepath"
)

type agentPolicy struct {
	Version             int64        `json:"version"`
	DetailsEnabled      bool         `json:"detailsEnabled"`
	DetailRetentionDays int          `json:"detailRetentionDays"`
	RuleVersion         int          `json:"ruleVersion"`
	Timezone            string       `json:"timezone"`
	VisitorHashKey      string       `json:"visitorHashKey"`
	IPAreaRules         []ipAreaRule `json:"ipAreaRules,omitempty"`
}

type ipAreaRule struct {
	IP      string `json:"ip"`
	Country string `json:"country"`
}
type sourceCheckpoint struct {
	Config             source          `json:"config"`
	Initialized        bool            `json:"initialized"`
	Identity           string          `json:"fileIdentity"`
	Offset             int64           `json:"offset"`
	Prefix             string          `json:"prefixHash,omitempty"`
	PrefixBytes        int             `json:"prefixBytes,omitempty"`
	Skipping           bool            `json:"skippingOversizedLine,omitempty"`
	Drained            int             `json:"drainedPolls,omitempty"`
	Pending            *aggregateBatch `json:"pending,omitempty"`
	ParseFailures      int64           `json:"parseFailures"`
	GapCount           int64           `json:"gapCount"`
	DroppedDetails     int64           `json:"droppedDetails"`
	LastSuccess        int64           `json:"lastSuccessEpochMillis,omitempty"`
	CoverageStart      int64           `json:"coverageStartEpochMillis,omitempty"`
	CoverageEnd        int64           `json:"coverageEndEpochMillis,omitempty"`
	PendingCoverageEnd int64           `json:"pendingCoverageEndEpochMillis,omitempty"`
	DirectoryFiles     []string        `json:"directoryFiles,omitempty"`
}

func (cp *sourceCheckpoint) resetCoverage() {
	cp.CoverageStart = 0
	cp.CoverageEnd = 0
	cp.PendingCoverageEnd = 0
}

type journalState struct {
	Version     int                          `json:"version"`
	AgentID     string                       `json:"agentId"`
	URL         string                       `json:"url"`
	Policy      agentPolicy                  `json:"policy"`
	Sources     []source                     `json:"sources"`
	Checkpoints map[string]*sourceCheckpoint `json:"checkpoints"`
}
type journal struct {
	path     string
	maxBytes int64
	unlock   func() error
}

func openJournal(dir string, maxBytes int64, id, baseURL string) (*journal, *journalState, error) {
	if err := os.MkdirAll(dir, 0700); err != nil {
		return nil, nil, errors.New("创建状态目录失败")
	}
	unlock, err := lockState(filepath.Join(dir, "agent.lock"))
	if err != nil {
		return nil, nil, errors.New("状态目录已被使用或不可写")
	}
	j := &journal{filepath.Join(dir, "state.json"), maxBytes, unlock}
	f, err := os.Open(j.path)
	if errors.Is(err, os.ErrNotExist) {
		return j, &journalState{Version: 1, AgentID: id, URL: baseURL, Checkpoints: map[string]*sourceCheckpoint{}}, nil
	}
	if err != nil {
		unlock()
		return nil, nil, errors.New("读取采集状态失败")
	}
	defer f.Close()
	var state journalState
	data, err := io.ReadAll(io.LimitReader(f, maxBytes+1))
	if err != nil || int64(len(data)) > maxBytes || json.Unmarshal(data, &state) != nil || state.Version != 1 || state.AgentID != id || state.URL != baseURL || state.Checkpoints == nil {
		unlock()
		return nil, nil, errors.New("采集状态无效或不属于当前服务与 Agent，已停止以防重复采集")
	}
	for sourceID, cp := range state.Checkpoints {
		if cp == nil || cp.Offset < 0 || cp.PrefixBytes < 0 || cp.PrefixBytes > 256 ||
			cp.Config.checkpointKey() != sourceID ||
			(cp.Pending != nil && (cp.Pending.SourceID != cp.Config.ID || len(cp.Pending.Buckets) > 720)) {
			unlock()
			return nil, nil, errors.New("采集状态校验失败")
		}
	}
	// 崩溃前未完成原子替换的文件不代表已提交进度。
	if err := os.Remove(j.path + ".next"); err != nil && !errors.Is(err, os.ErrNotExist) {
		unlock()
		return nil, nil, errors.New("清理未提交状态失败")
	}
	return j, &state, nil
}
func (j *journal) save(state *journalState) error {
	data, err := json.Marshal(state)
	if err != nil {
		return errors.New("序列化采集状态失败")
	}
	if int64(len(data)) > j.maxBytes {
		return errors.New("spool_full")
	}
	f, err := os.OpenFile(j.path+".next", os.O_CREATE|os.O_TRUNC|os.O_WRONLY, 0600)
	if err != nil {
		return errors.New("写入状态失败")
	}
	if _, err = f.Write(data); err != nil {
		f.Close()
		return errors.New("写入状态失败")
	}
	if err = f.Sync(); err != nil {
		f.Close()
		return errors.New("同步状态失败")
	}
	if err = f.Close(); err != nil {
		return errors.New("关闭状态文件失败")
	}
	if err = os.Rename(j.path+".next", j.path); err != nil {
		return errors.New("提交状态失败")
	}
	return syncStateDir(filepath.Dir(j.path))
}
func cloneCheckpoint(cp *sourceCheckpoint) *sourceCheckpoint { next := *cp; return &next }
