package com.letterofday.server.common.exception;

import org.springframework.http.HttpStatus;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 서비스 에러 코드 목록.
 * 앱은 응답의 code 값으로 분기한다. (메시지 문장은 바뀔 수 있음)
 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

	// 공통
	INVALID_INPUT(HttpStatus.BAD_REQUEST, "입력값이 올바르지 않습니다."),
	INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버에 문제가 생겼습니다. 잠시 후 다시 시도해 주십시오."),

	// 인증
	UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다."),
	EXPIRED_TOKEN(HttpStatus.UNAUTHORIZED, "토큰이 만료되었습니다."),
	INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "유효하지 않은 토큰입니다."),
	INVALID_SIGNUP_TOKEN(HttpStatus.UNAUTHORIZED, "가입 정보가 만료되었습니다. 다시 로그인해 주십시오."),
	INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "다시 로그인해 주십시오."),
	FORBIDDEN(HttpStatus.FORBIDDEN, "접근 권한이 없습니다."),

	// 회원
	ALREADY_SIGNED_UP(HttpStatus.CONFLICT, "이미 가입된 계정입니다."),
	USER_NOT_FOUND(HttpStatus.NOT_FOUND, "회원 정보를 찾을 수 없습니다."),
	UNDER_AGE(HttpStatus.BAD_REQUEST, "만 14세 이상만 가입할 수 있습니다."),
	BIRTH_DATE_CHANGE_LIMIT(HttpStatus.BAD_REQUEST, "생년월일은 1년에 1번만 변경할 수 있습니다.");

	private final HttpStatus status;
	private final String message;
}
