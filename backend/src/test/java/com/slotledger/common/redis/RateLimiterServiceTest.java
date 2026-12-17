package com.slotledger.common.redis;

import com.slotledger.common.error.SlotLedgerException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpStatus;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RateLimiterServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Test
    void allowsWithinLimitAndSetsExpiryOnFirstRequest() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment("slotledger:ratelimit:auth:127.0.0.1")).thenReturn(1L);

        var limiter = new RateLimiterService(redisTemplate, true, 60);
        limiter.checkLimit("auth", "127.0.0.1", 5);

        verify(redisTemplate).expire("slotledger:ratelimit:auth:127.0.0.1", Duration.ofSeconds(60));
    }

    @Test
    void throws429WhenLimitExceeded() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment("slotledger:ratelimit:auth:127.0.0.1")).thenReturn(6L);

        var limiter = new RateLimiterService(redisTemplate, true, 60);

        assertThatThrownBy(() -> limiter.checkLimit("auth", "127.0.0.1", 5))
                .isInstanceOf(SlotLedgerException.class)
                .satisfies(ex -> {
                    var sle = (SlotLedgerException) ex;
                    assertThat(sle.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
                    assertThat(sle.getCode()).isEqualTo("RATE_LIMIT_EXCEEDED");
                });
    }
}
