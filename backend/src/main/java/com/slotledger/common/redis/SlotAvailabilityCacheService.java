package com.slotledger.common.redis;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.slotledger.reservation.dto.TimeSlotResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;

/**
 * Caches time-slot availability snapshots in Redis with explicit eviction on mutations.
 */
@Service
public class SlotAvailabilityCacheService {

    private static final Logger log = LoggerFactory.getLogger(SlotAvailabilityCacheService.class);
    private static final String KEY_PREFIX = "slotledger:slot:";
    private static final Duration TTL = Duration.ofSeconds(60);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public SlotAvailabilityCacheService(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    public Optional<TimeSlotResponse> get(Long slotId) {
        try {
            String raw = redisTemplate.opsForValue().get(KEY_PREFIX + slotId);
            if (raw == null) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(raw, TimeSlotResponse.class));
        } catch (Exception ex) {
            log.debug("Redis cache read skipped for slotId={}: {}", slotId, ex.getMessage());
            return Optional.empty();
        }
    }

    public void put(TimeSlotResponse response) {
        try {
            String json = objectMapper.writeValueAsString(response);
            redisTemplate.opsForValue().set(KEY_PREFIX + response.id(), json, TTL);
        } catch (JsonProcessingException | RuntimeException ex) {
            log.debug("Redis cache write skipped for slotId={}: {}", response.id(), ex.getMessage());
        }
    }

    public void evict(Long slotId) {
        try {
            redisTemplate.delete(KEY_PREFIX + slotId);
        } catch (RuntimeException ex) {
            log.debug("Redis cache eviction skipped for slotId={}: {}", slotId, ex.getMessage());
        }
    }
}
