package com.letterofday.server.common.security;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** application.properties의 jwt.* 값 */
@ConfigurationProperties("jwt")
public record JwtProperties(
		String secret,        // base64, 32바이트 이상 (.env의 JWT_SECRET)
		Duration accessTtl,   // access 토큰 유효 시간 (30분)
		Duration refreshTtl,  // refresh 토큰 유효 시간 (7일)
		Duration signupTtl) { // 가입 토큰 유효 시간 (10분)
}
