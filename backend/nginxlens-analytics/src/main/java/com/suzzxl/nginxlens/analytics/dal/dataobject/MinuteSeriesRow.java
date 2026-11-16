package com.suzzxl.nginxlens.analytics.dal.dataobject;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class MinuteSeriesRow {
    private LocalDateTime bucketStart;
    private Long requestCount;
    private Long pageViewCount;
    private Long status4xxCount;
    private Long status5xxCount;
}
