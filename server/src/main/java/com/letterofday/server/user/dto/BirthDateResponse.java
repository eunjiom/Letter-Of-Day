package com.letterofday.server.user.dto;

import java.time.LocalDate;

/** nextChangeableDate: 이 날짜부터 다시 바꿀 수 있음 (오늘이면 지금 바로 가능) */
public record BirthDateResponse(LocalDate birthDate, LocalDate nextChangeableDate) {
}
