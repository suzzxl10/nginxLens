package com.suzzxl.nginxlens.collection.controller.admin.vo;

import com.suzzxl.framework.common.pojo.PageResult;
import java.util.List;

public record SourceProgressPageRespVO(PageResult<SourceProgressRespVO> page,
                                       List<SourceProgressSummaryVO> summaries,
                                       long nowEpochMillis) {}
