package com.suzzxl.nginxlens.collection.service;

import com.suzzxl.framework.common.exception.ErrorCode;
import com.suzzxl.framework.common.pojo.PageResult;
import com.suzzxl.nginxlens.collection.controller.admin.vo.ServerPageReqVO;
import com.suzzxl.nginxlens.collection.controller.admin.vo.ServerSaveReqVO;
import com.suzzxl.nginxlens.collection.dal.dataobject.ServerDO;
import com.suzzxl.nginxlens.collection.dal.mysql.ServerMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import java.util.Objects;
import static com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@Validated
public class ServerServiceImpl implements ServerService {
    private static final ErrorCode SERVER_NOT_FOUND = new ErrorCode(1010001001, "服务器不存在");
    private static final ErrorCode SERVER_NAME_EXISTS = new ErrorCode(1010001002, "服务器名称已存在");
    private final ServerMapper mapper;

    public ServerServiceImpl(ServerMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public Long createServer(ServerSaveReqVO request) {
        String name = request.getName().trim();
        validateName(name, null);
        ServerDO server = new ServerDO();
        server.setName(name);
        server.setDescription(request.getDescription() == null ? "" : request.getDescription().trim());
        try {
            mapper.insert(server);
        } catch (DuplicateKeyException ex) {
            throw exception(SERVER_NAME_EXISTS);
        }
        return server.getId();
    }

    @Override
    public void updateServer(ServerSaveReqVO request) {
        getServer(request.getId());
        String name = request.getName().trim();
        validateName(name, request.getId());
        ServerDO server = new ServerDO();
        server.setId(request.getId());
        server.setName(name);
        server.setDescription(request.getDescription() == null ? "" : request.getDescription().trim());
        try {
            if (mapper.updateById(server) == 0) throw exception(SERVER_NOT_FOUND);
        } catch (DuplicateKeyException ex) {
            throw exception(SERVER_NAME_EXISTS);
        }
    }

    @Override
    public ServerDO getServer(Long id) {
        if (id == null) throw exception(SERVER_NOT_FOUND);
        ServerDO server = mapper.selectById(id);
        if (server == null) throw exception(SERVER_NOT_FOUND);
        return server;
    }

    @Override
    public PageResult<ServerDO> getServerPage(ServerPageReqVO request) {
        return mapper.selectPage(request, request.getName());
    }

    private void validateName(String name, Long id) {
        ServerDO existing = mapper.selectByName(name);
        if (existing != null && !Objects.equals(existing.getId(), id)) throw exception(SERVER_NAME_EXISTS);
    }
}
