package com.letterofday.server.user.controller;

import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.letterofday.server.common.security.CurrentUserId;
import com.letterofday.server.user.dto.BirthDateChangeRequest;
import com.letterofday.server.user.dto.BirthDateResponse;
import com.letterofday.server.user.service.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "회원")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

	private final UserService userService;

	@Operation(summary = "생년월일 수정", description = "마지막 수정일로부터 1년에 1번. 같은 날짜면 변경 없음")
	@PatchMapping("/me/birth-date")
	public BirthDateResponse changeBirthDate(@CurrentUserId Long userId,
			@Valid @RequestBody BirthDateChangeRequest request) {
		return userService.changeBirthDate(userId, request.birthDate());
	}
}
