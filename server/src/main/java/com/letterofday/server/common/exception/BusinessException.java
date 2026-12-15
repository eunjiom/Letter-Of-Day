package com.letterofday.server.common.exception;

import lombok.Getter;

/**
 * 서비스 규칙을 어겼을 때 던지는 예외.
 * 예: throw new BusinessException(ErrorCode.DIARY_NOT_FOUND);
 */
@Getter
public class BusinessException extends RuntimeException {

	private final ErrorCode errorCode;

	public BusinessException(ErrorCode errorCode) {
		super(errorCode.getMessage());
		this.errorCode = errorCode;
	}
}
