package com.letterofday.server.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.letterofday.server.user.entity.SocialAccount;
import com.letterofday.server.user.entity.SocialProvider;

public interface SocialAccountRepository extends JpaRepository<SocialAccount, Long> {

	boolean existsByProviderAndProviderUid(SocialProvider provider, String providerUid);
}
