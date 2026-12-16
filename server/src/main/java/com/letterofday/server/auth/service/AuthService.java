package com.letterofday.server.auth.service;

import java.time.LocalDate;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.letterofday.server.auth.dto.TokenResponse;
import com.letterofday.server.common.exception.BusinessException;
import com.letterofday.server.common.exception.ErrorCode;
import com.letterofday.server.common.security.JwtTokenProvider;
import com.letterofday.server.common.security.JwtTokenProvider.SignupClaims;
import com.letterofday.server.user.entity.SocialAccount;
import com.letterofday.server.user.entity.User;
import com.letterofday.server.user.repository.SocialAccountRepository;
import com.letterofday.server.user.repository.UserRepository;
import com.letterofday.server.user.service.AgePolicy;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

	private final JwtTokenProvider jwtTokenProvider;
	private final RefreshTokenService refreshTokenService;
	private final UserRepository userRepository;
	private final SocialAccountRepository socialAccountRepository;
	private final AgePolicy agePolicy;

	/** 가입: 가입 토큰 확인 → 이미 가입했는지 → 만 14세 → 회원 생성 → 로그인 토큰 발급 */
	@Transactional
	public TokenResponse signup(String signupToken, LocalDate birthDate) {
		SignupClaims claims = jwtTokenProvider.parseSignupToken(signupToken);
		if (socialAccountRepository.existsByProviderAndProviderUid(claims.provider(), claims.providerUid())) {
			throw new BusinessException(ErrorCode.ALREADY_SIGNED_UP);
		}
		agePolicy.check(birthDate);

		User user = userRepository.save(new User(claims.email(), birthDate));
		try {
			// 같은 가입 토큰으로 동시에 두 번 요청하면 DB UNIQUE가 막아줌
			socialAccountRepository.saveAndFlush(new SocialAccount(user, claims.provider(), claims.providerUid()));
		} catch (DataIntegrityViolationException e) {
			throw new BusinessException(ErrorCode.ALREADY_SIGNED_UP);
		}
		return issueTokens(user.getId());
	}

	/** 재발급: 이전 refresh 토큰은 바로 못 쓰게 됨 */
	@Transactional
	public TokenResponse refresh(String refreshToken) {
		RefreshTokenService.Rotated rotated = refreshTokenService.rotate(refreshToken);
		return new TokenResponse(jwtTokenProvider.createAccessToken(rotated.userId()), rotated.refreshToken());
	}

	/** 로그아웃: refresh 토큰 삭제 (access 토큰은 최대 30분 뒤 만료) */
	@Transactional
	public void logout(Long userId) {
		refreshTokenService.delete(userId);
	}

	/** 로그인 성공 시 토큰 발급 (소셜 로그인 기능에서도 사용) */
	@Transactional
	public TokenResponse issueTokens(Long userId) {
		return new TokenResponse(jwtTokenProvider.createAccessToken(userId), refreshTokenService.issue(userId));
	}
}
