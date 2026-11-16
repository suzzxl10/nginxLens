package com.suzzxl.nginxlens.collection.controller.admin;

import com.suzzxl.framework.common.pojo.CommonResult;
import com.suzzxl.nginxlens.collection.controller.admin.vo.SourceProgressRespVO;
import com.suzzxl.nginxlens.collection.service.SourceProgressService;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import static com.suzzxl.framework.common.pojo.CommonResult.success;

@RestController
@Validated
@RequestMapping("/nginxlens/collection")
public class SourceProgressController {
    private final SourceProgressService service;
    public SourceProgressController(SourceProgressService service) { this.service = service; }

    @GetMapping("/progress")
    @PreAuthorize("@ss.hasPermission('nginxlens:source:query') or @ss.hasPermission('nginxlens:server:query')")
    public CommonResult<List<SourceProgressRespVO>> list(@RequestParam(required=false) @Min(1) Long siteId,
            @RequestParam(required=false) @Min(1) Long serverId) {
        return success(service.list(siteId, serverId));
    }
}
