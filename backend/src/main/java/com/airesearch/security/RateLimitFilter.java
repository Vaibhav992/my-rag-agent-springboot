package com.airesearch.security;

import com.airesearch.config.SecuritySettings.RateLimitProperties;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.service.RateLimitService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

@RequiredArgsConstructor
class RateLimitFilter extends OncePerRequestFilter {

    private static final String AUTH_PREFIX = "/api/v1/auth/";

    private final RateLimitService rateLimits;
    private final RateLimitProperties properties;
    private final HandlerExceptionResolver exceptionResolver;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !HttpMethod.POST.matches(request.getMethod())
                || !request.getServletPath().startsWith(AUTH_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String key = request.getRemoteAddr() + ":" + request.getServletPath();
        Optional<Duration> retryAfter = rateLimits.tryConsume(key, properties.authRequests(), properties.authPeriod());
        if (retryAfter.isPresent()) {
            response.setHeader(
                    HttpHeaders.RETRY_AFTER, String.valueOf(retryAfter.get().toSeconds() + 1));
            exceptionResolver.resolveException(
                    request,
                    response,
                    null,
                    new ApplicationException(ErrorCode.RATE_LIMITED, "Too many requests, try again later"));
            return;
        }
        filterChain.doFilter(request, response);
    }
}
