package com.suzzxl.nginxlens.request.controller.admin;

import com.suzzxl.framework.apilog.core.annotation.ApiAccessLog;
import com.suzzxl.framework.common.pojo.CommonResult;
import com.suzzxl.nginxlens.request.dal.mysql.RequestDetailClearMapper.Job;
import com.suzzxl.nginxlens.request.service.RequestDetailClearService;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import static com.suzzxl.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/nginxlens/requests")
@Validated
@PreAuthorize("@ss.hasPermission('nginxlens:request:delete')")
public class RequestDetailClearController {
    public record Progress(String taskId, String state, long deletedCount) {
        static Progress from(Job job) {
            return job == null ? new Progress(null, "idle", 0)
                    : new Progress(job.taskId(), job.state(), job.deletedCount());
        }
    }

    private final RequestDetailClearService service;

    public RequestDetailClearController(RequestDetailClearService service) {
        this.service = service;
    }

    @DeleteMapping("/clear")
    @ApiAccessLog(enable = false)
    public CommonResult<Long> clear(@RequestParam("siteId") @Positive long siteId,
            @RequestParam(value = "requestId", required = false) @Pattern(regexp = "[0-9a-f]{32}") String requestId) {
        return success(service.clear(siteId, requestId));
    }

    @PostMapping("/clear-task")
    @ApiAccessLog(enable = false)
    public CommonResult<Progress> start(@RequestParam("siteId") @Positive long siteId,
            @RequestParam(value = "requestId", required = false) @Pattern(regexp = "[0-9a-f]{32}") String requestId,
            @RequestParam(value = "retryTaskId", required = false) @Size(max = 36) String retryTaskId) {
        return success(Progress.from(service.start(siteId, requestId, retryTaskId)));
    }

    @GetMapping("/clear-task")
    @ApiAccessLog(enable = false)
    public CommonResult<Progress> status(@RequestParam("siteId") @Positive long siteId) {
        return success(Progress.from(service.status(siteId)));
    }
}
