package com.suzzxl.nginxlens.collection.controller.admin.vo;

import com.suzzxl.framework.common.pojo.PageParam;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class SourceProgressPageReqVO extends PageParam {
    @Positive private Long siteId;
    @Positive private Long serverId;
    @Pattern(regexp = "healthy|offline|backlog|abnormal")
    private String stateGroup;
    private boolean includeSummary = true;
    private boolean coverageOnly;

    @Override
    @Min(1)
    public Integer getPageSize() {
        return super.getPageSize();
    }
}
