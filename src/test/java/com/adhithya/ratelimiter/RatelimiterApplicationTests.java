package com.adhithya.ratelimiter;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class RatelimiterApplicationTests {

	@Test
	void contextLoads() {
	}

	@Test
	void tierResolutionIsCaseInsensitiveAndFallsBackToFree() {
		var quotas = new com.adhithya.ratelimiter.config.QuotaConfig();

		assertEquals(quotas.resolve("pro"), quotas.resolve(" PRO "));
		assertEquals(quotas.resolve(null), quotas.resolve("unknown"));
	}

}
