package com.suzzxl.nginxlens.request.controller.admin.vo;

import jakarta.validation.constraints.*;
import java.util.List;

public record IpBanChangeReqVO(
        @NotNull @Positive Long serverId,
        @NotBlank @Pattern(regexp = "[a-f0-9]{64}") String version,
        @NotEmpty @Size(max = 100) List<@NotBlank @Size(max = 45) String> ips,
        @NotNull Boolean blocked) {}
