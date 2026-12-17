package com.slotledger.waitlist.controller;

import com.slotledger.auth.security.JwtService;
import com.slotledger.common.domain.SlotStatus;
import com.slotledger.waitlist.dto.JoinWaitlistRequest;
import com.slotledger.waitlist.dto.WaitlistEntryResponse;
import com.slotledger.waitlist.service.WaitlistService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/waitlist")
public class WaitlistController {

    private final WaitlistService waitlistService;

    public WaitlistController(WaitlistService waitlistService) {
        this.waitlistService = waitlistService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WaitlistEntryResponse join(
            @AuthenticationPrincipal JwtService.JwtPrincipal principal,
            @Valid @RequestBody JoinWaitlistRequest request) {
        return waitlistService.join(principal, request);
    }

    @GetMapping("/me")
    public Page<WaitlistEntryResponse> listMine(
            @AuthenticationPrincipal JwtService.JwtPrincipal principal,
            @RequestParam(required = false) SlotStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return waitlistService.listMine(principal, status, pageable);
    }

    @DeleteMapping("/{id}")
    public WaitlistEntryResponse cancel(
            @PathVariable Long id,
            @AuthenticationPrincipal JwtService.JwtPrincipal principal) {
        return waitlistService.cancel(id, principal);
    }
}
