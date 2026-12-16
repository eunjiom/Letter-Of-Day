package com.letterofday.server.auth.dto;

import java.time.LocalDate;

import com.letterofday.server.common.validation.BirthDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** signupToken: 소셜 로그인 후 받은 10분짜리 가입 토큰 */
public record SignupRequest(
		@NotBlank String signupToken,
		@NotNull @BirthDate LocalDate birthDate) {
}
