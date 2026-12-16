package com.letterofday.server.user.dto;

import java.time.LocalDate;

import com.letterofday.server.common.validation.BirthDate;

import jakarta.validation.constraints.NotNull;

public record BirthDateChangeRequest(
		@NotNull @BirthDate LocalDate birthDate) {
}
