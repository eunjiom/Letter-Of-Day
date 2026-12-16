package com.letterofday.server.auth.dto;

public record TokenResponse(String accessToken, String refreshToken) {
}
