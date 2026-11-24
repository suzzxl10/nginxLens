package com.suzzxl.nginxlens.collection.controller.app.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record AgentDirectoriesVO(
        @NotBlank @Size(max = 512) String path,
        @NotNull @Size(max = 128) List<@NotBlank @Size(max = 512) String> directories,
        boolean readable, boolean truncated) {}
