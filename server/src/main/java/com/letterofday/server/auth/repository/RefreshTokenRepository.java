package com.letterofday.server.auth.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.letterofday.server.auth.entity.RefreshToken;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

	Optional<RefreshToken> findByTokenHash(String tokenHash);

	/** 계정당 1개: 있으면 덮어쓰고 없으면 새로 만듦 (= 예전 기기는 로그아웃) */
	@Modifying(clearAutomatically = true)
	@Query(value = """
			INSERT INTO refresh_tokens (user_id, token_hash, expires_at)
			VALUES (:userId, :tokenHash, :expiresAt) AS new
			ON DUPLICATE KEY UPDATE token_hash = new.token_hash, expires_at = new.expires_at,
			                        created_at = CURRENT_TIMESTAMP
			""", nativeQuery = true)
	void upsert(Long userId, String tokenHash, LocalDateTime expiresAt);

	/** 재발급: 기존 토큰이 아직 유효할 때만 새 토큰으로 교체. 동시에 두 번 오면 한쪽만 성공(1), 나머지는 0 */
	@Modifying(clearAutomatically = true)
	@Query("""
			update RefreshToken r set r.tokenHash = :newHash, r.expiresAt = :newExpiresAt
			where r.tokenHash = :oldHash and r.expiresAt > :now
			""")
	int rotate(String oldHash, String newHash, LocalDateTime newExpiresAt, LocalDateTime now);

	@Modifying(clearAutomatically = true)
	@Query("delete from RefreshToken r where r.userId = :userId")
	void deleteByUserId(Long userId);
}
