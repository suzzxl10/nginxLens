//go:build !linux && !windows

package main

import (
	"errors"
	"os"
)

func openLog(path string) (*os.File, error) { return os.Open(path) }

func lockState(path string) (func() error, error) {
	return nil, errors.New("当前版本仅支持 Linux 和 Windows")
}
func fileIdentity(f *os.File) (string, error) { return "", errors.New("不支持的平台") }
func syncStateDir(path string) error          { return nil }
