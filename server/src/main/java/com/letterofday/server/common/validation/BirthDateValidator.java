package com.letterofday.server.common.validation;

import java.time.Clock;
import java.time.LocalDate;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class BirthDateValidator implements ConstraintValidator<BirthDate, LocalDate> {

	private static final LocalDate MIN = LocalDate.of(1900, 1, 1);

	private final Clock clock;

	@Override
	public boolean isValid(LocalDate value, ConstraintValidatorContext context) {
		if (value == null) {
			return true;
		}
		return !value.isBefore(MIN) && !value.isAfter(LocalDate.now(clock));
	}
}
