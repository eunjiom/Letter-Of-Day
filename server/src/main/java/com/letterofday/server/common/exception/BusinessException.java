package com.letterofday.server.common.exception;

import java.util.Map;

import lombok.Getter;

/**
 * 서비스 규칙을 어겼을 때 던지는 예외.
 * 예: throw new BusinessException(ErrorCode.DIARY_NOT_FOUND);
 * 응답에 값을 더 담을 땐: new BusinessException(code, Map.of("nextChangeableDate", "2027-01-01"))
 */
@Getter
public class BusinessException extends RuntimeException {

	private final ErrorCode errorCode;
	/** 에러 응답에 추가로 담을 값 */
	private final Map<String, Object> properties;

	public BusinessException(ErrorCode errorCode) {
		this(errorCode, Map.of());
	}

	public BusinessException(ErrorCode errorCode, Map<String, Object> properties) {
		super(errorCode.getMessage());
		this.errorCode = errorCode;
		this.properties = Map.copyOf(properties);
	}
}
