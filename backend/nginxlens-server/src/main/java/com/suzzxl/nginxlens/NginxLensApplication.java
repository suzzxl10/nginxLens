package com.suzzxl.nginxlens;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"com.suzzxl.nginxlens", "com.suzzxl.module"})
public class NginxLensApplication {

    public static void main(String[] args) {
        SpringApplication.run(NginxLensApplication.class, args);
    }
}
