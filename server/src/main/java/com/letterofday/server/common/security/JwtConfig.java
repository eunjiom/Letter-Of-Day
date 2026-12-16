package com.letterofday.server.common.security;

import java.util.Base64;
import java.util.Objects;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

/**
 * JWT 서명(HS256) 설정.
 * 토큰 종류는 "type" 클레임으로 구분한다: access(로그인 후 API 호출용), signup(가입 전 10분짜리)
 */
@Configuration
public class JwtConfig {

	public static final String TYPE = "type";
	public static final String ACCESS = "access";
	public static final String SIGNUP = "signup";

	@Bean
	public SecretKey jwtSecretKey(JwtProperties properties) {
		if (properties.secret() == null || properties.secret().isBlank()) {
			throw new IllegalStateException("JWT_SECRET이 비어 있습니다. server/.env를 확인하세요.");
		}
		byte[] bytes = Base64.getDecoder().decode(properties.secret());
		if (bytes.length < 32) {
			throw new IllegalStateException("JWT_SECRET은 32바이트 이상이어야 합니다.");
		}
		return new SecretKeySpec(bytes, "HmacSHA256");
	}

	@Bean
	public JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
		return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
	}

	/** 로그인이 필요한 API가 쓰는 디코더: access 토큰만 통과 */
	@Bean
	public JwtDecoder jwtDecoder(SecretKey jwtSecretKey) {
		return decoder(jwtSecretKey, ACCESS);
	}

	/** 서명 + 만료 + 토큰 종류까지 확인하는 디코더 */
	public static NimbusJwtDecoder decoder(SecretKey key, String type) {
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
		OAuth2TokenValidator<Jwt> validator = new DelegatingOAuth2TokenValidator<>(
				JwtValidators.createDefault(),
				new JwtClaimValidator<Object>(JwtClaimNames.EXP, Objects::nonNull),
				new JwtClaimValidator<Object>(TYPE, type::equals));
		decoder.setJwtValidator(validator);
		return decoder;
	}
}
