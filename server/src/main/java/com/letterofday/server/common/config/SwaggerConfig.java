package com.letterofday.server.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

/**
 * Swagger UI: 서버 실행 후 http://localhost:8080/swagger-ui.html
 * 오른쪽 위 Authorize 버튼에 access 토큰을 넣으면 로그인이 필요한 API도 호출할 수 있다.
 */
@Configuration
public class SwaggerConfig {

	public static final String BEARER = "bearerAuth";

	@Bean
	public OpenAPI openAPI() {
		return new OpenAPI()
				.info(new Info()
						.title("날의 편지 API")
						.description("날의 편지 서버 API 문서")
						.version("v1"))
				.components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
						.type(SecurityScheme.Type.HTTP)
						.scheme("bearer")
						.bearerFormat("JWT")))
				.addSecurityItem(new SecurityRequirement().addList(BEARER));
	}
}
