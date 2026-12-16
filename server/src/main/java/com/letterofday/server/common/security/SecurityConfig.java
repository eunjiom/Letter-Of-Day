package com.letterofday.server.common.security;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * 로그인 검사 설정.
 * - 세션 없이 매 요청 Authorization: Bearer {access 토큰}으로 확인
 * - 가입·토큰 재발급·Swagger만 토큰 없이 허용, 나머지는 전부 로그인 필요
 * - 실패 응답은 GlobalExceptionHandler로 넘겨 다른 에러와 같은 형식으로 보냄
 */
@Configuration
public class SecurityConfig {

	private static final String[] PUBLIC_POST = {
			"/api/auth/signup",
			"/api/auth/refresh",
	};

	private static final String[] PUBLIC_GET = {
			"/swagger-ui.html",
			"/swagger-ui/**",
			"/v3/api-docs/**",
	};

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http,
			@Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) throws Exception {
		http
				.csrf(AbstractHttpConfigurer::disable)
				.httpBasic(AbstractHttpConfigurer::disable)
				.formLogin(AbstractHttpConfigurer::disable)
				.logout(AbstractHttpConfigurer::disable)
				.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(HttpMethod.POST, PUBLIC_POST).permitAll()
						.requestMatchers(HttpMethod.GET, PUBLIC_GET).permitAll()
						.requestMatchers("/error").permitAll()
						.anyRequest().authenticated())
				.oauth2ResourceServer(o -> o
						.jwt(Customizer.withDefaults())
						.authenticationEntryPoint((req, res, e) -> resolver.resolveException(req, res, null, e))
						.accessDeniedHandler((req, res, e) -> resolver.resolveException(req, res, null, e)))
				.exceptionHandling(ex -> ex
						.authenticationEntryPoint((req, res, e) -> resolver.resolveException(req, res, null, e))
						.accessDeniedHandler((req, res, e) -> resolver.resolveException(req, res, null, e)));
		return http.build();
	}
}
