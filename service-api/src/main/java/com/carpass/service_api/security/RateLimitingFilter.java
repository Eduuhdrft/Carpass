package com.carpass.service_api.security;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Protecao basica contra forca bruta e abuso em rotas publicas e de autenticacao.
 */
@Component
public class RateLimitingFilter extends OncePerRequestFilter {

	private static final long WINDOW_MS = 60_000L;
	private static final int MAX_AUTH_LOGIN = 15;
	private static final int MAX_AUTH_SENSITIVE = 10;
	private static final int MAX_PUBLIC = 40;
	private static final int MAX_TRACKED_KEYS = 10_000;

	private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {

		String path = request.getRequestURI();
		int limit = limitFor(request.getMethod(), path);
		if (limit <= 0) {
			filterChain.doFilter(request, response);
			return;
		}

		if (counters.size() > MAX_TRACKED_KEYS) {
			long now = System.currentTimeMillis();
			counters.entrySet().removeIf(entry -> now - entry.getValue().windowStartMs >= WINDOW_MS);
		}

		String key = clientIp(request) + ":" + bucketFor(path);
		if (!allow(key, limit)) {
			response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
			response.setContentType(MediaType.APPLICATION_JSON_VALUE);
			response.setHeader("Retry-After", "60");
			response.getWriter().write("""
					{"status":429,"error":"Too Many Requests","message":"Muitas tentativas em sequencia. Aguarde um minuto e tente novamente.","timestamp":"%s"}
					""".formatted(Instant.now().toString()).trim());
			return;
		}

		filterChain.doFilter(request, response);
	}

	private int limitFor(String method, String path) {
		if ("POST".equalsIgnoreCase(method)) {
			if ("/api/v1/auth/login".equals(path)) {
				return MAX_AUTH_LOGIN;
			}
			if ("/api/v1/auth/register".equals(path)
					|| "/api/v1/auth/password/forgot".equals(path)
					|| "/api/v1/auth/password/reset".equals(path)) {
				return MAX_AUTH_SENSITIVE;
			}
		}
		if (path.startsWith("/api/v1/public/")) {
			return MAX_PUBLIC;
		}
		return -1;
	}

	private String bucketFor(String path) {
		if (path.startsWith("/api/v1/public/")) {
			return "public";
		}
		return path;
	}

	private boolean allow(String key, int limit) {
		long now = System.currentTimeMillis();
		WindowCounter counter = counters.compute(key, (k, existing) -> {
			if (existing == null || now - existing.windowStartMs >= WINDOW_MS) {
				return new WindowCounter(now);
			}
			return existing;
		});
		return counter.count.incrementAndGet() <= limit;
	}

	private String clientIp(HttpServletRequest request) {
		String forwarded = request.getHeader("X-Forwarded-For");
		if (forwarded != null && !forwarded.isBlank()) {
			int comma = forwarded.indexOf(',');
			return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
		}
		return request.getRemoteAddr();
	}

	private static final class WindowCounter {
		final long windowStartMs;
		final AtomicInteger count = new AtomicInteger(0);

		WindowCounter(long windowStartMs) {
			this.windowStartMs = windowStartMs;
		}
	}
}
