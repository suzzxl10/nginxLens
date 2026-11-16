package com.suzzxl.nginxlens.collection.controller.admin;

import com.suzzxl.framework.common.pojo.CommonResult;
import com.suzzxl.framework.common.pojo.PageResult;
import com.suzzxl.framework.common.util.object.BeanUtils;
import com.suzzxl.nginxlens.collection.controller.admin.vo.ServerPageReqVO;
import com.suzzxl.nginxlens.collection.controller.admin.vo.ServerRespVO;
import com.suzzxl.nginxlens.collection.controller.admin.vo.ServerSaveReqVO;
import com.suzzxl.nginxlens.collection.dal.dataobject.ServerDO;
import com.suzzxl.nginxlens.collection.service.ServerService;
import com.suzzxl.nginxlens.collection.service.AgentService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import static com.suzzxl.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/nginxlens/server")
@Validated
public class ServerController {
    private final ServerService service;
    private final AgentService agentService;

    public ServerController(ServerService service, AgentService agentService) {
        this.service = service;
        this.agentService = agentService;
    }

    @PostMapping("/create")
    @PreAuthorize("@ss.hasPermission('nginxlens:server:create')")
    public CommonResult<String> create(@Valid @RequestBody ServerSaveReqVO request) {
        return success(service.createServer(request).toString());
    }

    @PutMapping("/update")
    @PreAuthorize("@ss.hasPermission('nginxlens:server:update')")
    public CommonResult<Boolean> update(@Valid @RequestBody ServerSaveReqVO request) {
        service.updateServer(request);
        return success(true);
    }

    @GetMapping("/get")
    @PreAuthorize("@ss.hasPermission('nginxlens:server:query')")
    public CommonResult<ServerRespVO> get(@RequestParam("id") Long id) {
        return success(BeanUtils.toBean(service.getServer(id), ServerRespVO.class));
    }

    @DeleteMapping("/delete")
    @PreAuthorize("@ss.hasPermission('nginxlens:server:delete')")
    public CommonResult<Boolean> delete(@RequestParam("id") Long id) {
        service.deleteServer(id);
        return success(true);
    }

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('nginxlens:server:query')")
    public CommonResult<PageResult<ServerRespVO>> page(@Valid ServerPageReqVO request) {
        PageResult<ServerDO> page = service.getServerPage(request);
        var statuses = agentService.getStatuses(page.getList().stream().map(ServerDO::getId).toList());
        var result = BeanUtils.toBean(page.getList(), ServerRespVO.class);
        result.forEach(server -> server.setAgentStatus(statuses.get(server.getId())));
        return success(new PageResult<>(result, page.getTotal()));
    }
}
