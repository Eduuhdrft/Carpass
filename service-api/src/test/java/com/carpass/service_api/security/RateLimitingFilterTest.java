package com.carpass.service_api.security;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RateLimitingFilterTest {

	@Test
	void blocksExcessiveLoginAttemptsWith429() throws Exception {
		RateLimitingFilter filter = new RateLimitingFilter();

		for (int i = 0; i < 15; i++) {
			MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/v1/auth/login");
			req.setRemoteAddr("10.0.0.1");
			MockHttpServletResponse res = new MockHttpServletResponse();
			filter.doFilter(req, res, new MockFilterChain());
			assertEquals(200, res.getStatus());
		}

		MockHttpServletRequest blocked = new MockHttpServletRequest("POST", "/api/v1/auth/login");
		blocked.setRemoteAddr("10.0.0.1");
		MockHttpServletResponse res = new MockHttpServletResponse();
		filter.doFilter(blocked, res, new MockFilterChain());
		assertEquals(429, res.getStatus());
	}
}
