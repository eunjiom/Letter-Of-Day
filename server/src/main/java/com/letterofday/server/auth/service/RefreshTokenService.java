package com.letterofday.server.auth.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.letterofday.server.auth.entity.RefreshToken;
import com.letterofday.server.auth.repository.RefreshTokenRepository;
import com.letterofday.server.common.exception.BusinessException;
import com.letterofday.server.common.exception.ErrorCode;
import com.letterofday.server.common.security.JwtProperties;

import lombok.RequiredArgsConstructor;

/**
 * refresh 토큰: 랜덤 32바이트 문자열. DB엔 SHA-256 해시만 저장.
 * 재발급할 때마다 새 토큰으로 바뀌고(이전 것은 바로 못 씀), 계정당 1개만 유지.
 */
@Service
@RequiredArgsConstructor
public class RefreshTokenService {

	private static final SecureRandom RANDOM = new SecureRandom();

	private final RefreshTokenRepository refreshTokenRepository;
	private final JwtProperties properties;
	private final Clock clock;

	/** 새로 발급 (기존 토큰은 덮어써서 무효) */
	@Transactional
	public String issue(Long userId) {
		String token = newToken();
		refreshTokenRepository.upsert(userId, hash(token), expiresAt());
		return token;
	}

	/** 교체 발급. 반환: [회원 id, 새 토큰] */
	@Transactional
	public Rotated rotate(String oldToken) {
		String oldHash = hash(oldToken);
		RefreshToken saved = refreshTokenRepository.findByTokenHash(oldHash)
				.orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));

		String newToken = newToken();
		int updated = refreshTokenRepository.rotate(oldHash, hash(newToken), expiresAt(), now());
		if (updated == 0) {
			throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
		}
		return new Rotated(saved.getUserId(), newToken);
	}

	@Transactional
	public void delete(Long userId) {
		refreshTokenRepository.deleteByUserId(userId);
	}

	private LocalDateTime now() {
		return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
	}

	private LocalDateTime expiresAt() {
		return now().plus(properties.refreshTtl());
	}

	private static String newToken() {
		byte[] bytes = new byte[32];
		RANDOM.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	static String hash(String token) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	public record Rotated(Long userId, String refreshToken) {
	}
}
