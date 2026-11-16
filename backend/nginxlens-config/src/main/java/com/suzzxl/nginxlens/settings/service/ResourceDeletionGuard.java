package com.suzzxl.nginxlens.settings.service;

/** 各业务模块只检查自身关联。调用方先锁父对象，再逐一检查；禁止级联删除历史数据。 */
public interface ResourceDeletionGuard {
    /** type只允许site/server/source，存在关联时抛出框架业务异常。 */
    void assertDeletable(String type, Long id);
}
