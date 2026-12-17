package com.slotledger.waitlist.service;

import com.slotledger.auth.security.JwtService;
import com.slotledger.common.domain.SlotStatus;
import com.slotledger.common.error.SlotLedgerException;
import com.slotledger.fairness.repository.AuditLogRepository;
import com.slotledger.reservation.domain.TimeSlot;
import com.slotledger.reservation.repository.BookingRepository;
import com.slotledger.reservation.repository.TimeSlotRepository;
import com.slotledger.resource.domain.Resource;
import com.slotledger.user.domain.User;
import com.slotledger.user.domain.UserRole;
import com.slotledger.user.repository.UserRepository;
import com.slotledger.waitlist.dto.JoinWaitlistRequest;
import com.slotledger.waitlist.repository.WaitlistEntryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WaitlistServiceTest {

    @Mock
    private WaitlistEntryRepository waitlistEntryRepository;
    @Mock
    private TimeSlotRepository timeSlotRepository;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private WaitlistService waitlistService;

    @Test
    void joinRejectsWhenSlotStillHasCapacity() {
        var principal = new JwtService.JwtPrincipal(1L, "alice@example.com", UserRole.USER);
        var user = new User("alice@example.com", "Alice", "hash", UserRole.USER);
        var resource = new Resource("LAB-01", "Lab", "Desc", 2);
        var slot = new TimeSlot(resource, Instant.now().plusSeconds(3600), Instant.now().plusSeconds(7200), 2);
        slot.setBookedCount(1);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(timeSlotRepository.findById(10L)).thenReturn(Optional.of(slot));

        assertThatThrownBy(() -> waitlistService.join(principal, new JoinWaitlistRequest(10L)))
                .isInstanceOf(SlotLedgerException.class)
                .satisfies(ex -> {
                    var sle = (SlotLedgerException) ex;
                    assertThat(sle.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(sle.getCode()).isEqualTo("SLOT_HAS_CAPACITY");
                });
    }

    @Test
    void joinRejectsDuplicateActiveWaitlistEntry() {
        var principal = new JwtService.JwtPrincipal(1L, "alice@example.com", UserRole.USER);
        var user = new User("alice@example.com", "Alice", "hash", UserRole.USER);
        var resource = new Resource("LAB-01", "Lab", "Desc", 1);
        var slot = new TimeSlot(resource, Instant.now().plusSeconds(3600), Instant.now().plusSeconds(7200), 1);
        slot.setBookedCount(1);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(timeSlotRepository.findById(10L)).thenReturn(Optional.of(slot));
        when(bookingRepository.existsByTimeSlotIdAndUserIdAndStatus(10L, 1L, SlotStatus.BOOKED)).thenReturn(false);
        when(waitlistEntryRepository.existsByTimeSlotIdAndUserIdAndStatus(10L, 1L, SlotStatus.WAITLISTED))
                .thenReturn(true);

        assertThatThrownBy(() -> waitlistService.join(principal, new JoinWaitlistRequest(10L)))
                .isInstanceOf(SlotLedgerException.class)
                .satisfies(ex -> assertThat(((SlotLedgerException) ex).getCode()).isEqualTo("ALREADY_WAITLISTED"));
    }
}
