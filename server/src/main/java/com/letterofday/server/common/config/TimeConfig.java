package com.letterofday.server.common.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** "오늘", "지금"은 이 Clock(한국 시간)으로 구한다. 테스트에서 시간을 바꾸기 쉬움 */
@Configuration
public class TimeConfig {

	public static final ZoneId KOREA = ZoneId.of("Asia/Seoul");

	@Bean
	public Clock clock() {
		return Clock.system(KOREA);
	}
}
