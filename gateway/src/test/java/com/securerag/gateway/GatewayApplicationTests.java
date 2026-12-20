package com.securerag.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

// Activate the 'test' profile because main application.properties intentionally has no fallback
// JWT_SECRET — tests supply a synthetic 32-byte HS256 key via src/test/resources/application-test.properties.
@SpringBootTest
@ActiveProfiles("test")
class GatewayApplicationTests {

	@Test
	void contextLoads() {
	}

}
