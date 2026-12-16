package com.letterofday.server.auth.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 로그인 유지 토큰 (계정당 1개). 원문은 저장하지 않고 SHA-256 해시만 저장 */
@Entity
@Table(name = "refresh_tokens")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RefreshToken {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true)
	private Long userId;

	@Column(nullable = false, unique = true, columnDefinition = "char(64)")
	private String tokenHash;

	@Column(nullable = false)
	private LocalDateTime expiresAt;

	@Column(insertable = false, updatable = false)
	private LocalDateTime createdAt;
}
