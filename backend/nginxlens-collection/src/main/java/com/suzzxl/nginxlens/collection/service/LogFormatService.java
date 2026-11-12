package com.suzzxl.nginxlens.collection.service;

import com.suzzxl.nginxlens.collection.controller.admin.vo.LogFormatRespVO;
import com.suzzxl.nginxlens.collection.controller.admin.vo.LogFormatSaveReqVO;
import java.util.List;

public interface LogFormatService {
    List<LogFormatRespVO> list();
    String create(LogFormatSaveReqVO request);
    void update(String id, LogFormatSaveReqVO request);
    void delete(String id);
    void validate(String id);
}
