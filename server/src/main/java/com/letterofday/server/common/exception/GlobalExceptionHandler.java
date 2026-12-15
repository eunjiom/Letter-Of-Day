package com.letterofday.server.common.exception;

import java.net.URI;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

/**
 * 모든 에러를 ProblemDetail(RFC 9457) + code 형식으로 응답한다.
 *
 * <pre>
 * {
 *   "type": "about:blank",
 *   "title": "Bad Request",
 *   "status": 400,
 *   "detail": "입력값이 올바르지 않습니다.",
 *   "instance": "/api/...",
 *   "code": "INVALID_INPUT",
 *   "errors": [ { "field": "content", "message": "..." } ]   // 검증 실패 시만
 * }
 * </pre>
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private static final String CODE = "code";
	private static final String ERRORS = "errors";

	/** 서비스 규칙 위반 */
	@ExceptionHandler(BusinessException.class)
	public ResponseEntity<ProblemDetail> handleBusiness(BusinessException e, HttpServletRequest request) {
		ErrorCode errorCode = e.getErrorCode();
		return ResponseEntity.status(errorCode.getStatus()).body(toProblem(errorCode, request.getRequestURI()));
	}

	/** 예상하지 못한 에러: 내용은 로그에만 남기고 응답에는 숨긴다 */
	@ExceptionHandler(Exception.class)
	public ResponseEntity<ProblemDetail> handleUnexpected(Exception e, HttpServletRequest request) {
		log.error("Unexpected error", e);
		ErrorCode errorCode = ErrorCode.INTERNAL_ERROR;
		return ResponseEntity.status(errorCode.getStatus()).body(toProblem(errorCode, request.getRequestURI()));
	}

	/** @Valid 요청 본문 검증 실패 */
	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(
			MethodArgumentNotValidException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		List<FieldErrorDetail> errors = e.getBindingResult().getFieldErrors().stream()
				.map(fe -> new FieldErrorDetail(fe.getField(), fe.getDefaultMessage()))
				.toList();

		ProblemDetail problem = toProblem(ErrorCode.INVALID_INPUT, pathOf(request));
		problem.setProperty(ERRORS, errors);
		return ResponseEntity.status(ErrorCode.INVALID_INPUT.getStatus()).headers(headers).body(problem);
	}

	/** 스프링 기본 에러(404, 405 등)에도 code를 붙인다. 예: NOT_FOUND, METHOD_NOT_ALLOWED */
	@Override
	protected ResponseEntity<Object> handleExceptionInternal(
			Exception e, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		ResponseEntity<Object> response = super.handleExceptionInternal(e, body, headers, status, request);
		if (response != null && response.getBody() instanceof ProblemDetail problem) {
			if (problem.getProperties() == null || !problem.getProperties().containsKey(CODE)) {
				problem.setProperty(CODE, codeOf(status));
			}
			if (problem.getInstance() == null && pathOf(request) != null) {
				problem.setInstance(URI.create(pathOf(request)));
			}
		}
		return response;
	}

	private ProblemDetail toProblem(ErrorCode errorCode, String path) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(errorCode.getStatus(), errorCode.getMessage());
		problem.setProperty(CODE, errorCode.name());
		if (path != null) {
			problem.setInstance(URI.create(path));
		}
		return problem;
	}

	/** 에러가 난 요청 주소 (instance 필드) */
	private String pathOf(WebRequest request) {
		if (request instanceof ServletWebRequest servletRequest) {
			return servletRequest.getRequest().getRequestURI();
		}
		return null;
	}

	private String codeOf(HttpStatusCode status) {
		HttpStatus resolved = HttpStatus.resolve(status.value());
		return resolved != null ? resolved.name() : "HTTP_" + status.value();
	}
}
