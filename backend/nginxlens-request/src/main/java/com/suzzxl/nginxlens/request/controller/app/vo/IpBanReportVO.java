package com.suzzxl.nginxlens.request.controller.app.vo;

import jakarta.validation.constraints.*;
import jakarta.validation.Valid;
import java.util.List;

public record IpBanReportVO(
        @Pattern(regexp = "[a-f0-9]{64}") String version,
        @NotNull Boolean complete,
        @NotNull @Size(max = 10000) List<@NotBlank @Size(max = 45) String> ips,
        @Valid Result result) {
    public record Result(@NotBlank @Size(max = 36) String id,
                         @NotNull @Pattern(regexp = "written|conflict|failed") String outcome) {}
}
