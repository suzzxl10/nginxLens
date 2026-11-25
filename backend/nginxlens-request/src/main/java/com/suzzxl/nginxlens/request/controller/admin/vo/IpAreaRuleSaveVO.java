package com.suzzxl.nginxlens.request.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class IpAreaRuleSaveVO {
    @NotBlank @Size(max = 45)
    private String ip;
    @NotBlank @Size(max = 80)
    @Pattern(regexp = "^[\\p{L}][\\p{L}\\p{M}\\p{N} .()·'_-]{0,79}$")
    private String country;
    @NotBlank @Size(max = 256)
    private String area;
    private Boolean isNormal;
    @Size(max = 500)
    private String reason;
}
