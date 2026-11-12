package com.suzzxl.nginxlens.collection.controller.admin;

import com.suzzxl.framework.common.pojo.CommonResult;
import com.suzzxl.nginxlens.collection.controller.admin.vo.LogFormatRespVO;
import com.suzzxl.nginxlens.collection.controller.admin.vo.LogFormatSaveReqVO;
import com.suzzxl.nginxlens.collection.service.LogFormatService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import static com.suzzxl.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/nginxlens/log-format")
public class LogFormatController {
    private final LogFormatService service;
    public LogFormatController(LogFormatService service) { this.service = service; }

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermission('nginxlens:source:query') or @ss.hasPermission('nginxlens:log-format:query')")
    public CommonResult<List<LogFormatRespVO>> list() { return success(service.list()); }

    @PostMapping("/create")
    @PreAuthorize("@ss.hasPermission('nginxlens:log-format:create')")
    public CommonResult<String> create(@Valid @RequestBody LogFormatSaveReqVO request) {
        return success(service.create(request));
    }

    @PutMapping("/update")
    @PreAuthorize("@ss.hasPermission('nginxlens:log-format:update')")
    public CommonResult<Boolean> update(@RequestParam("id") String id, @Valid @RequestBody LogFormatSaveReqVO request) {
        service.update(id, request);
        return success(true);
    }

    @DeleteMapping("/delete")
    @PreAuthorize("@ss.hasPermission('nginxlens:log-format:delete')")
    public CommonResult<Boolean> delete(@RequestParam("id") String id) {
        service.delete(id);
        return success(true);
    }
}
