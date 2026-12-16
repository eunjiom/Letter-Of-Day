package com.letterofday.server.common.security;

import java.time.Clock;
import java.time.Instant;

import javax.crypto.SecretKey;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;

import com.letterofday.server.common.exception.BusinessException;
import com.letterofday.server.common.exception.ErrorCode;
import com.letterofday.server.user.entity.SocialProvider;

/** access 토큰, 가입 토큰을 만들고 읽는다 */
@Component
public class JwtTokenProvider {

	private static final String PROVIDER = "provider";
	private static final String PROVIDER_UID = "providerUid";
	private static final String EMAIL = "email";

	private final JwtEncoder encoder;
	private final JwtDecoder signupDecoder;
	private final JwtProperties properties;
	private final Clock clock;

	public JwtTokenProvider(JwtEncoder encoder, SecretKey jwtSecretKey, JwtProperties properties, Clock clock) {
		this.encoder = encoder;
		this.signupDecoder = JwtConfig.decoder(jwtSecretKey, JwtConfig.SIGNUP);
		this.properties = properties;
		this.clock = clock;
	}

	/** 로그인 후 API 호출용 (sub = 회원 id) */
	public String createAccessToken(Long userId) {
		Instant now = Instant.now(clock);
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.subject(String.valueOf(userId))
				.issuedAt(now)
				.expiresAt(now.plus(properties.accessTtl()))
				.claim(JwtConfig.TYPE, JwtConfig.ACCESS)
				.build();
		return encode(claims);
	}

	/** 소셜 로그인은 됐지만 아직 가입 전인 사람에게 주는 10분짜리 토큰 */
	public String createSignupToken(SocialProvider provider, String providerUid, String email) {
		Instant now = Instant.now(clock);
		JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
				.issuedAt(now)
				.expiresAt(now.plus(properties.signupTtl()))
				.claim(JwtConfig.TYPE, JwtConfig.SIGNUP)
				.claim(PROVIDER, provider.name())
				.claim(PROVIDER_UID, providerUid);
		if (email != null) {
			claims.claim(EMAIL, email);
		}
		return encode(claims.build());
	}

	/** 가입 토큰 확인. 만료·위조·종류 다름이면 INVALID_SIGNUP_TOKEN */
	public SignupClaims parseSignupToken(String token) {
		try {
			Jwt jwt = signupDecoder.decode(token);
			SocialProvider provider = SocialProvider.valueOf(jwt.getClaimAsString(PROVIDER));
			String providerUid = jwt.getClaimAsString(PROVIDER_UID);
			if (providerUid == null || providerUid.isBlank()) {
				throw new BusinessException(ErrorCode.INVALID_SIGNUP_TOKEN);
			}
			return new SignupClaims(provider, providerUid, jwt.getClaimAsString(EMAIL));
		} catch (JwtException | IllegalArgumentException | NullPointerException e) {
			throw new BusinessException(ErrorCode.INVALID_SIGNUP_TOKEN);
		}
	}

	private String encode(JwtClaimsSet claims) {
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
	}

	public record SignupClaims(SocialProvider provider, String providerUid, String email) {
	}
}
