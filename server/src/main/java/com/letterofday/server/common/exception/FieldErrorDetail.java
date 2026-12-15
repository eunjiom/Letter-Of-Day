package com.letterofday.server.common.exception;

/**
 * 입력값 검증 실패 시 어떤 칸이 왜 틀렸는지.
 */
public record FieldErrorDetail(String field, String message) {
}
