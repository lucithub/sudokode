package com.sudokode.shared.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI sudokodeOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Sudokode API")
                        .version("v1")
                        .description(
                                "Server-authoritative Sudoku API (Ranked, Daily Challenge, Profiles & Leaderboards)")
                        .license(new License().name("MIT").url("https://opensource.org/licenses/MIT")));
    }
}
