package com.slotledger.common.redis;

import com.slotledger.common.error.SlotLedgerException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Redis-backed fixed-window rate limiter using atomic INCR + EXPIRE.
 */
@Service
public class RateLimiterService {

    private static final Logger log = LoggerFactory.getLogger(RateLimiterService.class);
    private static final String KEY_PREFIX = "slotledger:ratelimit:";

    private final StringRedisTemplate redisTemplate;
    private final boolean enabled;
    private final long windowSeconds;

    public RateLimiterService(
            StringRedisTemplate redisTemplate,
            @Value("${app.rate-limit.enabled:true}") boolean enabled,
            @Value("${app.rate-limit.window-seconds:60}") long windowSeconds) {
        this.redisTemplate = redisTemplate;
        this.enabled = enabled;
        this.windowSeconds = windowSeconds;
    }

    public void checkLimit(String bucket, String clientKey, int maxRequests) {
        if (!enabled) {
            return;
        }
        String key = KEY_PREFIX + bucket + ":" + clientKey;
        try {
            Long count = redisTemplate.opsForValue().increment(key);
            if (count != null && count == 1L) {
                redisTemplate.expire(key, Duration.ofSeconds(windowSeconds));
            }
            if (count != null && count > maxRequests) {
                throw new SlotLedgerException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "RATE_LIMIT_EXCEEDED",
                        "Too many requests; please try again later");
            }
        } catch (SlotLedgerException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            log.warn("Rate limiter bypassed due to Redis error: {}", ex.getMessage());
        }
    }
}
