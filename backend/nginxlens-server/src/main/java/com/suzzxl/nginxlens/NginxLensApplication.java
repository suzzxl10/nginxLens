package com.suzzxl.nginxlens;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import com.suzzxl.module.system.controller.admin.oauth2.OAuth2TokenController;

@SpringBootApplication
public class NginxLensApplication {

    // 本应用接管令牌管理端点，避免框架原控制器将凭据返回给浏览器。
    @Configuration(proxyBeanMethods = false)
    @ComponentScan(basePackages = "com.suzzxl.module", excludeFilters =
            @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = OAuth2TokenController.class))
    static class FrameworkModules {}

    public static void main(String[] args) {
        SpringApplication.run(NginxLensApplication.class, args);
    }
}
