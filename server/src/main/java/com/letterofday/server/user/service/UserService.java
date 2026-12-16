package com.letterofday.server.user.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.letterofday.server.common.exception.BusinessException;
import com.letterofday.server.common.exception.ErrorCode;
import com.letterofday.server.user.dto.BirthDateResponse;
import com.letterofday.server.user.entity.User;
import com.letterofday.server.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService {

	private final UserRepository userRepository;
	private final AgePolicy agePolicy;
	private final Clock clock;

	/**
	 * 생년월일 수정: 마지막 수정일로부터 1년에 1번.
	 * 같은 날짜로 바꾸면 아무것도 안 하고 횟수도 안 씀. 가입 직후 첫 수정은 바로 가능.
	 */
	@Transactional
	public BirthDateResponse changeBirthDate(Long userId, LocalDate newBirthDate) {
		User user = userRepository.findByIdForUpdate(userId)
				.orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
		LocalDate today = LocalDate.now(clock);

		if (user.getBirthDate().equals(newBirthDate)) {
			return new BirthDateResponse(user.getBirthDate(), nextChangeableDate(user, today));
		}

		LocalDate next = nextChangeableDate(user, today);
		if (next.isAfter(today)) {
			throw new BusinessException(ErrorCode.BIRTH_DATE_CHANGE_LIMIT,
					Map.of("nextChangeableDate", next.toString()));
		}
		agePolicy.check(newBirthDate);

		user.changeBirthDate(newBirthDate, LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
		return new BirthDateResponse(user.getBirthDate(), nextChangeableDate(user, today));
	}

	/** 마지막 수정일 + 1년. 수정한 적 없거나 이미 지났으면 오늘 */
	private LocalDate nextChangeableDate(User user, LocalDate today) {
		if (user.getBirthDateChangedAt() == null) {
			return today;
		}
		LocalDate next = user.getBirthDateChangedAt().toLocalDate().plusYears(1);
		return next.isAfter(today) ? next : today;
	}
}
