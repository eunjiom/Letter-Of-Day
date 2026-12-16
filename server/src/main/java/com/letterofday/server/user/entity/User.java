package com.letterofday.server.user.entity;

import java.time.LocalDate;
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

/** 회원 (users 테이블). 코인·광고·알림 컬럼은 해당 기능에서 추가 */
@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String email;

	@Column(nullable = false)
	private LocalDate birthDate;

	/** 생년월일 마지막 수정 시각 (가입 때는 비어 있음) */
	private LocalDateTime birthDateChangedAt;

	@Column(insertable = false, updatable = false)
	private LocalDateTime createdAt;

	private LocalDateTime deletedAt;

	public User(String email, LocalDate birthDate) {
		this.email = email;
		this.birthDate = birthDate;
	}

	public void changeBirthDate(LocalDate birthDate, LocalDateTime changedAt) {
		this.birthDate = birthDate;
		this.birthDateChangedAt = changedAt;
	}
}
