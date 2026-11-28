package com.airesearch.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

    @Bean
    OpenAPI openApi(AppProperties properties) {
        return new OpenAPI()
                .info(new Info()
                        .title(properties.name())
                        .description(properties.description())
                        .version("v1"));
    }
}
