package com.letterofday.server.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

/**
 * Swagger UI: 서버 실행 후 http://localhost:8080/swagger-ui.html
 */
@Configuration
public class SwaggerConfig {

	@Bean
	public OpenAPI openAPI() {
		return new OpenAPI()
				.info(new Info()
						.title("날의 편지 API")
						.description("날의 편지 서버 API 문서")
						.version("v1"));
	}
}
