package com.slotledger.reservation.controller;

import com.slotledger.reservation.dto.CreateTimeSlotRequest;
import com.slotledger.reservation.dto.GenerateTimeSlotsRequest;
import com.slotledger.reservation.dto.TimeSlotResponse;
import com.slotledger.reservation.service.TimeSlotService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api")
public class TimeSlotController {

    private final TimeSlotService timeSlotService;

    public TimeSlotController(TimeSlotService timeSlotService) {
        this.timeSlotService = timeSlotService;
    }

    @PostMapping("/resources/{resourceId}/time-slots")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public TimeSlotResponse create(
            @PathVariable Long resourceId,
            @Valid @RequestBody CreateTimeSlotRequest request) {
        return timeSlotService.create(resourceId, request);
    }

    @PostMapping("/resources/{resourceId}/time-slots/generate")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public List<TimeSlotResponse> generate(
            @PathVariable Long resourceId,
            @Valid @RequestBody GenerateTimeSlotsRequest request) {
        return timeSlotService.generate(resourceId, request);
    }

    @GetMapping("/time-slots")
    public Page<TimeSlotResponse> list(
            @RequestParam(required = false) Long resourceId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "false") boolean availableOnly,
            @PageableDefault(size = 20, sort = "startAt", direction = Sort.Direction.ASC) Pageable pageable) {
        return timeSlotService.list(resourceId, from, to, availableOnly, pageable);
    }
}
