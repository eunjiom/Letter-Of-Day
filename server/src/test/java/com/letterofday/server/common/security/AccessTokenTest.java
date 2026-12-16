package com.letterofday.server.common.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.letterofday.server.user.entity.SocialProvider;

/** 로그인이 필요한 주소에 토큰이 없거나 잘못됐을 때 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccessTokenTest {

	static final String PROTECTED = "/test/business";

	@Autowired
	MockMvc mockMvc;
	@Autowired
	JwtTokenProvider jwtTokenProvider;
	@Autowired
	JwtEncoder jwtEncoder;

	ResultActions callWith(String bearer) throws Exception {
		return mockMvc.perform(get(PROTECTED).header(HttpHeaders.AUTHORIZATION, bearer));
	}

	@Test
	void 토큰_없으면_401_UNAUTHORIZED() throws Exception {
		mockMvc.perform(get(PROTECTED))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
				.andExpect(jsonPath("$.instance").value(PROTECTED));
	}

	@Test
	void 없는_주소도_토큰_없으면_401() throws Exception {
		mockMvc.perform(get("/abc"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void 엉터리_토큰은_401_INVALID_TOKEN() throws Exception {
		callWith("Bearer abc.def.ghi")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
	}

	@Test
	void 만료된_토큰은_401_EXPIRED_TOKEN() throws Exception {
		Instant past = Instant.now().minusSeconds(3600);
		callWith("Bearer " + encode(JwtClaimsSet.builder()
				.subject("1").issuedAt(past).expiresAt(past.plusSeconds(1800)).claim("type", "access").build()))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("EXPIRED_TOKEN"));
	}

	@Test
	void 가입토큰으로_API_호출하면_401_INVALID_TOKEN() throws Exception {
		callWith("Bearer " + jwtTokenProvider.createSignupToken(SocialProvider.GOOGLE, "uid", null))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
	}

	@Test
	void 만료시간_없는_토큰은_401_INVALID_TOKEN() throws Exception {
		callWith("Bearer " + encode(JwtClaimsSet.builder().subject("1").claim("type", "access").build()))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
	}

	@Test
	void 정상_토큰이면_통과() throws Exception {
		// /test/business는 통과 후 일부러 400을 던지는 주소
		callWith("Bearer " + jwtTokenProvider.createAccessToken(1L))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_INPUT"));
	}

	@Test
	void 스웨거는_토큰_없이_열림() throws Exception {
		mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
	}

	private String encode(JwtClaimsSet claims) {
		return jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
				.getTokenValue();
	}
}
