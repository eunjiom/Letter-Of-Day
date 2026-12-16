package com.letterofday.server.user;

import static com.letterofday.server.support.AuthTestSupport.signup;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.letterofday.server.common.security.JwtTokenProvider;
import com.letterofday.server.support.AuthTestSupport.Tokens;

/** 생년월일 수정: 1년에 1번 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BirthDateApiTest {

	static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Seoul"));

	@Autowired
	MockMvc mockMvc;
	@Autowired
	JwtTokenProvider jwtTokenProvider;
	@Autowired
	JwtDecoder jwtDecoder;
	@Autowired
	JdbcTemplate jdbcTemplate;

	Tokens tokens;

	@BeforeEach
	void 가입() throws Exception {
		tokens = signup(mockMvc, jwtTokenProvider, jwtDecoder, LocalDate.of(2000, 1, 1));
	}

	ResultActions change(String birthDate) throws Exception {
		return change(tokens.accessToken(), birthDate);
	}

	ResultActions change(String accessToken, String birthDate) throws Exception {
		return mockMvc.perform(patch("/api/users/me/birth-date")
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"birthDate": "%s"}
						""".formatted(birthDate)));
	}

	@Test
	void 가입_직후_첫_수정은_바로_가능하고_다음_가능일은_1년_뒤() throws Exception {
		change("2001-02-03")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.birthDate").value("2001-02-03"))
				.andExpect(jsonPath("$.nextChangeableDate").value(TODAY.plusYears(1).toString()));
	}

	@Test
	void 바꾼_뒤_1년_안에_또_바꾸면_400_BIRTH_DATE_CHANGE_LIMIT와_다음_가능일() throws Exception {
		change("2001-02-03").andExpect(status().isOk());

		change("2002-03-04")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("BIRTH_DATE_CHANGE_LIMIT"))
				.andExpect(jsonPath("$.nextChangeableDate").value(TODAY.plusYears(1).toString()));
	}

	@Test
	void 같은_날짜로_바꾸면_횟수_안_쓰고_성공() throws Exception {
		change("2000-01-01")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nextChangeableDate").value(TODAY.toString()));

		change("2001-02-03").andExpect(status().isOk());
	}

	@Test
	void 수정_후_1년이_지나면_다시_바꿀_수_있음() throws Exception {
		change("2001-02-03").andExpect(status().isOk());
		jdbcTemplate.update("update users set birth_date_changed_at = ? where id = ?",
				TODAY.minusYears(1).atTime(23, 59, 59), tokens.userId());

		change("2002-03-04")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.birthDate").value("2002-03-04"));
	}

	@Test
	void 수정_후_1년에서_하루_모자라면_못_바꿈() throws Exception {
		change("2001-02-03").andExpect(status().isOk());
		jdbcTemplate.update("update users set birth_date_changed_at = ? where id = ?",
				TODAY.minusYears(1).plusDays(1).atStartOfDay(), tokens.userId());

		change("2002-03-04")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("BIRTH_DATE_CHANGE_LIMIT"))
				.andExpect(jsonPath("$.nextChangeableDate").value(TODAY.plusDays(1).toString()));
	}

	@Test
	void 만14세_미만으로_바꾸면_400_UNDER_AGE() throws Exception {
		change(TODAY.minusYears(10).toString())
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("UNDER_AGE"));
	}

	@Test
	void 미래_날짜는_400_INVALID_INPUT() throws Exception {
		change(TODAY.plusDays(1).toString())
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_INPUT"));
	}

	@Test
	void 없는_회원의_토큰이면_404_USER_NOT_FOUND() throws Exception {
		change(jwtTokenProvider.createAccessToken(Long.MAX_VALUE), "2001-02-03")
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
	}
}
