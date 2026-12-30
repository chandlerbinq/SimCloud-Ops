package com.simcloud.web;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.simcloud")
@MapperScan("com.simcloud.core.mapper")
public class SimCloudOpsApplication {

    public static void main(String[] args) {
        SpringApplication.run(SimCloudOpsApplication.class, args);
    }
}
