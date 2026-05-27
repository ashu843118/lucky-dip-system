package com.assignment.luckydip.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI luckyDipOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Daily Lucky Dip API")
                        .description("API documentation for Lucky Dip coding assignment")
                        .version("1.0.0"));
    }
}
