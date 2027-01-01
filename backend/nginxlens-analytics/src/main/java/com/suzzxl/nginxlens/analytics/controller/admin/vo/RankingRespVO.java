package com.suzzxl.nginxlens.analytics.controller.admin.vo;

import java.util.List;

/** 排行及其分母在同一只读事务取值，计数与其余报表一致以字符串传输。 */
public record RankingRespVO(String total, List<PathMetricRespVO> paths, List<ServerMetricRespVO> servers) {}
