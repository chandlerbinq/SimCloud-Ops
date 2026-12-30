package com.simcloud.web.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI simCloudOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("SimCloud-Ops API")
                        .version("1.0.0")
                        .description("云桌面与 CAE 仿真计算智能部署运维、声明式应用集成与 AI 排障平台"));
    }
}
