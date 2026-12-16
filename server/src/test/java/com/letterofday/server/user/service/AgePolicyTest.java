package com.letterofday.server.user.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

/** 만 14세 계산 (DB 없이) */
class AgePolicyTest {

	@Test
	void 만14세_생일_당일부터_가능() {
		LocalDate birth = LocalDate.of(2010, 5, 10);
		assertThat(AgePolicy.isOldEnough(birth, LocalDate.of(2024, 5, 9))).isFalse();
		assertThat(AgePolicy.isOldEnough(birth, LocalDate.of(2024, 5, 10))).isTrue();
	}

	@Test
	// 14는 4의 배수가 아니라서 윤일생의 만 14세 생일은 항상 평년
	void 윤일생은_평년엔_2월28일부터_가능() {
		LocalDate birth = LocalDate.of(2012, 2, 29);
		assertThat(AgePolicy.isOldEnough(birth, LocalDate.of(2026, 2, 27))).isFalse();
		assertThat(AgePolicy.isOldEnough(birth, LocalDate.of(2026, 2, 28))).isTrue();
	}
}
