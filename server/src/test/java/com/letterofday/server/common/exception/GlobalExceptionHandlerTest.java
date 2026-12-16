package com.letterofday.server.common.exception;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.letterofday.server.common.security.JwtTokenProvider;

/** 모든 에러가 ProblemDetail + code + instance 형식으로 나오는지 (로그인한 상태로 요청) */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GlobalExceptionHandlerTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	JwtTokenProvider jwtTokenProvider;

	String bearer;

	@BeforeEach
	void login() {
		bearer = "Bearer " + jwtTokenProvider.createAccessToken(1L);
	}

	@Test
	void 없는_주소는_404_NOT_FOUND() throws Exception {
		mockMvc.perform(get("/abc").header(HttpHeaders.AUTHORIZATION, bearer))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.code").value("NOT_FOUND"))
				.andExpect(jsonPath("$.instance").value("/abc"));
	}

	@Test
	void 지원하지_않는_메서드는_405_METHOD_NOT_ALLOWED() throws Exception {
		mockMvc.perform(delete("/test/business").header(HttpHeaders.AUTHORIZATION, bearer))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"))
				.andExpect(jsonPath("$.instance").value("/test/business"));
	}

	@Test
	void 입력값_검증_실패는_400_INVALID_INPUT과_errors() throws Exception {
		String body = """
				{"content": "", "question": "%s"}
				""".formatted("가".repeat(31));

		mockMvc.perform(post("/test/validation").header(HttpHeaders.AUTHORIZATION, bearer).contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_INPUT"))
				.andExpect(jsonPath("$.detail").value("입력값이 올바르지 않습니다."))
				.andExpect(jsonPath("$.instance").value("/test/validation"))
				.andExpect(jsonPath("$.errors[*].field").value(containsInAnyOrder("content", "question")));
	}

	@Test
	void 서비스_예외는_ErrorCode대로() throws Exception {
		mockMvc.perform(get("/test/business").header(HttpHeaders.AUTHORIZATION, bearer))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_INPUT"))
				.andExpect(jsonPath("$.instance").value("/test/business"));
	}

	@Test
	void 예상못한_에러는_500이고_내부_메시지를_숨김() throws Exception {
		mockMvc.perform(get("/test/unexpected").header(HttpHeaders.AUTHORIZATION, bearer))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
				.andExpect(jsonPath("$.detail").value("서버에 문제가 생겼습니다. 잠시 후 다시 시도해 주십시오."))
				.andExpect(content().string(not(containsString("내부 정보"))));
	}
}
