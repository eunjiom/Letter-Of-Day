package com.letterofday.server.common.exception;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 공통 예외 처리 테스트 전용 API. (테스트 코드에만 있음, 실제 서버에는 없음)
 */
@RestController
class ExceptionTestController {

	record TestRequest(
			@NotBlank(message = "내용을 입력해 주십시오.") String content,
			@Size(max = 30, message = "질문은 30자 이하여야 합니다.") String question) {
	}

	@PostMapping("/test/validation")
	void validation(@Valid @RequestBody TestRequest request) {
	}

	@GetMapping("/test/business")
	void business() {
		throw new BusinessException(ErrorCode.INVALID_INPUT);
	}

	@GetMapping("/test/unexpected")
	void unexpected() {
		throw new IllegalStateException("내부 정보가 담긴 메시지");
	}
}
