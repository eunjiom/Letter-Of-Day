package com.letterofday.server.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;
import com.letterofday.server.common.security.JwtTokenProvider;
import com.letterofday.server.user.entity.SocialProvider;

/** 테스트용: 가입해서 토큰 받기 */
public final class AuthTestSupport {

	private AuthTestSupport() {
	}

	public record Tokens(Long userId, String accessToken, String refreshToken) {
	}

	/** 매번 다른 소셜 계정용 가입 토큰 */
	public static String newSignupToken(JwtTokenProvider provider) {
		return provider.createSignupToken(SocialProvider.KAKAO, UUID.randomUUID().toString(), "test@example.com");
	}

	public static String signupBody(String signupToken, String birthDate) {
		return """
				{"signupToken": "%s", "birthDate": "%s"}
				""".formatted(signupToken, birthDate);
	}

	public static Tokens signup(MockMvc mockMvc, JwtTokenProvider provider, JwtDecoder decoder, LocalDate birthDate)
			throws Exception {
		String json = mockMvc.perform(post("/api/auth/signup")
						.contentType(MediaType.APPLICATION_JSON)
						.content(signupBody(newSignupToken(provider), birthDate.toString())))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		String access = JsonPath.read(json, "$.accessToken");
		String refresh = JsonPath.read(json, "$.refreshToken");
		Long userId = Long.valueOf(decoder.decode(access).getSubject());
		return new Tokens(userId, access, refresh);
	}
}
