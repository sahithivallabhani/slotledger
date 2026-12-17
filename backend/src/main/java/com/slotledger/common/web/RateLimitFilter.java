package com.slotledger.common.web;

import com.slotledger.common.error.SlotLedgerException;
import com.slotledger.common.redis.RateLimiterService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.io.IOException;

/**
 * Applies Redis-backed rate limiting to {@code /api/auth/**} and {@code /api/bookings/**}.
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimiterService rateLimiterService;
    private final HandlerExceptionResolver exceptionResolver;
    private final int authMaxRequests;
    private final int bookingMaxRequests;

    public RateLimitFilter(
            RateLimiterService rateLimiterService,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver,
            @Value("${app.rate-limit.auth-max-requests:20}") int authMaxRequests,
            @Value("${app.rate-limit.booking-max-requests:60}") int bookingMaxRequests) {
        this.rateLimiterService = rateLimiterService;
        this.exceptionResolver = exceptionResolver;
        this.authMaxRequests = authMaxRequests;
        this.bookingMaxRequests = bookingMaxRequests;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        String clientIp = request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";

        try {
            if (path.startsWith("/api/auth/")) {
                rateLimiterService.checkLimit("auth", clientIp, authMaxRequests);
            } else if (path.startsWith("/api/bookings")) {
                rateLimiterService.checkLimit("bookings", clientIp, bookingMaxRequests);
            }
        } catch (SlotLedgerException ex) {
            exceptionResolver.resolveException(request, response, null, ex);
            return;
        }

        filterChain.doFilter(request, response);
    }
}
