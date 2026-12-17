package com.slotledger.reservation.service;

import com.slotledger.common.error.SlotLedgerException;
import com.slotledger.common.redis.SlotAvailabilityCacheService;
import com.slotledger.reservation.domain.TimeSlot;
import com.slotledger.reservation.dto.CreateTimeSlotRequest;
import com.slotledger.reservation.dto.GenerateTimeSlotsRequest;
import com.slotledger.reservation.dto.TimeSlotResponse;
import com.slotledger.reservation.repository.TimeSlotRepository;
import com.slotledger.resource.domain.Resource;
import com.slotledger.resource.repository.ResourceRepository;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class TimeSlotService {

    private static final Logger log = LoggerFactory.getLogger(TimeSlotService.class);

    private final TimeSlotRepository timeSlotRepository;
    private final ResourceRepository resourceRepository;
    private final SlotAvailabilityCacheService slotAvailabilityCacheService;

    public TimeSlotService(
            TimeSlotRepository timeSlotRepository,
            ResourceRepository resourceRepository,
            SlotAvailabilityCacheService slotAvailabilityCacheService) {
        this.timeSlotRepository = timeSlotRepository;
        this.resourceRepository = resourceRepository;
        this.slotAvailabilityCacheService = slotAvailabilityCacheService;
    }

    @Transactional
    public TimeSlotResponse create(Long resourceId, CreateTimeSlotRequest request) {
        validateWindow(request.startAt(), request.endAt());
        Resource resource = findActiveResourceOrThrow(resourceId);

        if (timeSlotRepository.findByResourceIdAndStartAtAndEndAt(resourceId, request.startAt(), request.endAt())
                .isPresent()) {
            throw new SlotLedgerException(
                    HttpStatus.CONFLICT,
                    "TIME_SLOT_EXISTS",
                    "A time slot already exists for this resource and window");
        }

        int capacity = request.capacity() != null ? request.capacity() : resource.getDefaultCapacity();
        TimeSlot saved = timeSlotRepository.save(new TimeSlot(resource, request.startAt(), request.endAt(), capacity));
        slotAvailabilityCacheService.evict(saved.getId());
        log.info("Created time slot id={} resourceId={} window=[{}, {}]",
                saved.getId(), resourceId, saved.getStartAt(), saved.getEndAt());
        return TimeSlotResponse.from(saved);
    }

    @Transactional
    public List<TimeSlotResponse> generate(Long resourceId, GenerateTimeSlotsRequest request) {
        validateWindow(request.from(), request.to());
        Resource resource = findActiveResourceOrThrow(resourceId);

        int capacity = request.capacity() != null ? request.capacity() : resource.getDefaultCapacity();
        Duration step = Duration.ofMinutes(request.slotDurationMinutes());

        List<TimeSlotResponse> created = new ArrayList<>();
        Instant cursor = request.from();
        while (!cursor.plus(step).isAfter(request.to())) {
            Instant slotEnd = cursor.plus(step);
            if (timeSlotRepository.findByResourceIdAndStartAtAndEndAt(resourceId, cursor, slotEnd).isEmpty()) {
                TimeSlot saved = timeSlotRepository.save(new TimeSlot(resource, cursor, slotEnd, capacity));
                created.add(TimeSlotResponse.from(saved));
            }
            cursor = slotEnd;
        }

        log.info("Generated {} time slots for resourceId={} range=[{}, {}]",
                created.size(), resourceId, request.from(), request.to());
        return created;
    }

    @Transactional(readOnly = true)
    public Page<TimeSlotResponse> list(
            Long resourceId,
            Instant from,
            Instant to,
            boolean availableOnly,
            Pageable pageable) {
        if (from != null && to != null && !to.isAfter(from)) {
            throw new SlotLedgerException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_TIME_RANGE",
                    "'to' must be strictly after 'from'");
        }

        Specification<TimeSlot> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (resourceId != null) {
                predicates.add(cb.equal(root.get("resource").get("id"), resourceId));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("startAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("endAt"), to));
            }
            if (availableOnly) {
                predicates.add(cb.lessThan(root.get("bookedCount"), root.get("capacity")));
            }
            if (query != null && TimeSlot.class.equals(query.getResultType())) {
                query.orderBy(cb.asc(root.get("startAt")));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return timeSlotRepository.findAll(spec, pageable)
                .map(TimeSlotResponse::from);
    }

    private void validateWindow(Instant startAt, Instant endAt) {
        if (!endAt.isAfter(startAt)) {
            throw new SlotLedgerException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_TIME_RANGE",
                    "endAt must be strictly after startAt");
        }
    }

    private Resource findActiveResourceOrThrow(Long resourceId) {
        Resource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new SlotLedgerException(
                        HttpStatus.NOT_FOUND,
                        "RESOURCE_NOT_FOUND",
                        "Resource not found: " + resourceId));
        if (!resource.isActive()) {
            throw new SlotLedgerException(
                    HttpStatus.CONFLICT,
                    "RESOURCE_INACTIVE",
                    "Cannot create time slots for inactive resource: " + resourceId);
        }
        return resource;
    }
}