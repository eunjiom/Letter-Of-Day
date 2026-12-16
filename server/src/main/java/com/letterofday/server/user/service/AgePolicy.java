package com.letterofday.server.user.service;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.stereotype.Component;

import com.letterofday.server.common.exception.BusinessException;
import com.letterofday.server.common.exception.ErrorCode;

import lombok.RequiredArgsConstructor;

/** 만 14세 이상인지 (한국 날짜 기준) */
@Component
@RequiredArgsConstructor
public class AgePolicy {

	static final int MIN_AGE = 14;

	private final Clock clock;

	/** 14번째 생일 당일부터 가능. 2월 29일생은 평년엔 2월 28일을 생일로 침 */
	public static boolean isOldEnough(LocalDate birthDate, LocalDate today) {
		return !birthDate.plusYears(MIN_AGE).isAfter(today);
	}

	public void check(LocalDate birthDate) {
		if (!isOldEnough(birthDate, LocalDate.now(clock))) {
			throw new BusinessException(ErrorCode.UNDER_AGE);
		}
	}
}
