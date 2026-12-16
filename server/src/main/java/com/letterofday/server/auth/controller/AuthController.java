package com.letterofday.server.auth.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.letterofday.server.auth.dto.RefreshRequest;
import com.letterofday.server.auth.dto.SignupRequest;
import com.letterofday.server.auth.dto.TokenResponse;
import com.letterofday.server.auth.service.AuthService;
import com.letterofday.server.common.security.CurrentUserId;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "인증")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

	private final AuthService authService;

	@Operation(summary = "가입", description = "소셜 로그인 후 받은 가입 토큰 + 생년월일. 만 14세 이상만 가능")
	@SecurityRequirements
	@PostMapping("/signup")
	@ResponseStatus(HttpStatus.CREATED)
	public TokenResponse signup(@Valid @RequestBody SignupRequest request) {
		return authService.signup(request.signupToken(), request.birthDate());
	}

	@Operation(summary = "토큰 재발급", description = "access·refresh 둘 다 새로 줌. 이전 refresh 토큰은 더 못 씀")
	@SecurityRequirements
	@PostMapping("/refresh")
	public TokenResponse refresh(@Valid @RequestBody RefreshRequest request) {
		return authService.refresh(request.refreshToken());
	}

	@Operation(summary = "로그아웃")
	@PostMapping("/logout")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void logout(@CurrentUserId Long userId) {
		authService.logout(userId);
	}
}
