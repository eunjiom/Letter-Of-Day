package com.letterofday.server.auth;

import static com.letterofday.server.support.AuthTestSupport.newSignupToken;
import static com.letterofday.server.support.AuthTestSupport.signup;
import static com.letterofday.server.support.AuthTestSupport.signupBody;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.letterofday.server.auth.dto.TokenResponse;
import com.letterofday.server.auth.service.AuthService;
import com.letterofday.server.common.security.JwtTokenProvider;
import com.letterofday.server.support.AuthTestSupport.Tokens;

/** 가입, 토큰 재발급, 로그아웃 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthApiTest {

	static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Seoul"));

	@Autowired
	MockMvc mockMvc;
	@Autowired
	JwtTokenProvider jwtTokenProvider;
	@Autowired
	JwtDecoder jwtDecoder;
	@Autowired
	JwtEncoder jwtEncoder;
	@Autowired
	JdbcTemplate jdbcTemplate;
	@Autowired
	AuthService authService;

	ResultActions postSignup(String signupToken, String birthDate) throws Exception {
		return mockMvc.perform(post("/api/auth/signup")
				.contentType(MediaType.APPLICATION_JSON)
				.content(signupBody(signupToken, birthDate)));
	}

	ResultActions postRefresh(String refreshToken) throws Exception {
		return mockMvc.perform(post("/api/auth/refresh")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"refreshToken": "%s"}
						""".formatted(refreshToken)));
	}

	// ===== 가입 =====

	@Test
	void 가입_성공하면_201과_토큰_2개() throws Exception {
		postSignup(newSignupToken(jwtTokenProvider), "2000-01-01")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.accessToken").isString())
				.andExpect(jsonPath("$.refreshToken").isString());
	}

	@Test
	void 가입하면_회원과_소셜계정이_저장됨() throws Exception {
		Tokens tokens = signup(mockMvc, jwtTokenProvider, jwtDecoder, LocalDate.of(2000, 1, 1));

		Integer social = jdbcTemplate.queryForObject(
				"select count(*) from social_accounts where user_id = ? and provider = 'KAKAO'",
				Integer.class, tokens.userId());
		String birthDate = jdbcTemplate.queryForObject(
				"select birth_date from users where id = ?", String.class, tokens.userId());
		assertThat(social).isEqualTo(1);
		assertThat(birthDate).isEqualTo("2000-01-01");
	}

	@Test
	void 같은_소셜계정으로_두번_가입하면_409_ALREADY_SIGNED_UP() throws Exception {
		String token = newSignupToken(jwtTokenProvider);
		postSignup(token, "2000-01-01").andExpect(status().isCreated());

		postSignup(token, "2000-01-01")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("ALREADY_SIGNED_UP"));
	}

	@Test
	void 오늘_딱_만14세면_가입_가능() throws Exception {
		postSignup(newSignupToken(jwtTokenProvider), TODAY.minusYears(14).toString())
				.andExpect(status().isCreated());
	}

	@Test
	void 만14세_하루_전이면_400_UNDER_AGE() throws Exception {
		postSignup(newSignupToken(jwtTokenProvider), TODAY.minusYears(14).plusDays(1).toString())
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("UNDER_AGE"));
	}

	@Test
	void 미래_날짜는_400_INVALID_INPUT() throws Exception {
		postSignup(newSignupToken(jwtTokenProvider), TODAY.plusDays(1).toString())
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_INPUT"))
				.andExpect(jsonPath("$.errors[0].field").value("birthDate"));
	}

	@Test
	void 생년_1900년_이전은_400_INVALID_INPUT() throws Exception {
		postSignup(newSignupToken(jwtTokenProvider), "1899-12-31")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_INPUT"));
	}

	@Test
	void 생년월일_없으면_400_INVALID_INPUT() throws Exception {
		mockMvc.perform(post("/api/auth/signup")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"signupToken": "%s"}
								""".formatted(newSignupToken(jwtTokenProvider))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_INPUT"));
	}

	@Test
	void 엉터리_가입토큰은_401_INVALID_SIGNUP_TOKEN() throws Exception {
		postSignup("abc.def.ghi", "2000-01-01")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_SIGNUP_TOKEN"));
	}

	@Test
	void access토큰을_가입토큰으로_쓰면_401_INVALID_SIGNUP_TOKEN() throws Exception {
		postSignup(jwtTokenProvider.createAccessToken(1L), "2000-01-01")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_SIGNUP_TOKEN"));
	}

	@Test
	void 만료된_가입토큰은_401_INVALID_SIGNUP_TOKEN() throws Exception {
		Instant past = Instant.now().minusSeconds(3600);
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuedAt(past)
				.expiresAt(past.plusSeconds(600))
				.claim("type", "signup")
				.claim("provider", "KAKAO")
				.claim("providerUid", "expired-user")
				.build();
		String expired = jwtEncoder.encode(JwtEncoderParameters.from(
				JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();

		postSignup(expired, "2000-01-01")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_SIGNUP_TOKEN"));
	}

	// ===== 재발급 =====

	@Test
	void 재발급하면_새_토큰을_주고_이전_refresh는_못씀() throws Exception {
		Tokens tokens = signup(mockMvc, jwtTokenProvider, jwtDecoder, LocalDate.of(2000, 1, 1));

		postRefresh(tokens.refreshToken())
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isString())
				.andExpect(jsonPath("$.refreshToken").isString());

		postRefresh(tokens.refreshToken())
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
	}

	@Test
	void 엉터리_refresh는_401_INVALID_REFRESH_TOKEN() throws Exception {
		postRefresh("not-a-real-token")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
	}

	@Test
	void 기간_지난_refresh는_401_INVALID_REFRESH_TOKEN() throws Exception {
		Tokens tokens = signup(mockMvc, jwtTokenProvider, jwtDecoder, LocalDate.of(2000, 1, 1));
		jdbcTemplate.update("update refresh_tokens set expires_at = now() - interval 1 minute where user_id = ?",
				tokens.userId());

		postRefresh(tokens.refreshToken())
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
	}

	@Test
	void 다시_로그인하면_예전_기기의_refresh는_못씀() throws Exception {
		Tokens tokens = signup(mockMvc, jwtTokenProvider, jwtDecoder, LocalDate.of(2000, 1, 1));
		// 다른 기기에서 로그인 (소셜 로그인 기능도 issueTokens로 토큰을 받음)
		TokenResponse other = authService.issueTokens(tokens.userId());

		postRefresh(tokens.refreshToken())
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
		postRefresh(other.refreshToken()).andExpect(status().isOk());
	}

	// ===== 로그아웃 =====

	@Test
	void 로그아웃하면_204이고_refresh_못씀() throws Exception {
		Tokens tokens = signup(mockMvc, jwtTokenProvider, jwtDecoder, LocalDate.of(2000, 1, 1));

		mockMvc.perform(post("/api/auth/logout")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + tokens.accessToken()))
				.andExpect(status().isNoContent());

		postRefresh(tokens.refreshToken())
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
	}

	@Test
	void 토큰_없이_로그아웃하면_401_UNAUTHORIZED() throws Exception {
		mockMvc.perform(post("/api/auth/logout"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}
}
