package com.slotledger.reservation.service;

import com.slotledger.auth.security.JwtService;
import com.slotledger.common.domain.SlotStatus;
import com.slotledger.common.error.SlotLedgerException;
import com.slotledger.reservation.dto.BookingResponse;
import com.slotledger.reservation.dto.CreateBookingRequest;
import com.slotledger.reservation.repository.BookingRepository;
import com.slotledger.user.domain.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingTxService bookingTxService;

    @Mock
    private BookingRepository bookingRepository;

    @InjectMocks
    private BookingService bookingService;

    @Test
    void createRetriesOnOptimisticLockAndSucceeds() {
        var principal = new JwtService.JwtPrincipal(1L, "alice@example.com", UserRole.USER);
        var request = new CreateBookingRequest(10L);
        var expected = new BookingResponse(
                100L, 10L, 1L, "LAB-01",
                Instant.now(), Instant.now().plusSeconds(3600),
                1L, SlotStatus.BOOKED, "idem-1", Instant.now(), Instant.now());

        when(bookingTxService.tryCreateBooking(1L, 10L, "idem-1"))
                .thenThrow(new ObjectOptimisticLockingFailureException("TimeSlot", 10L))
                .thenReturn(expected);

        BookingResponse actual = bookingService.create(principal, request, "idem-1");

        assertThat(actual.id()).isEqualTo(100L);
        verify(bookingTxService, times(2)).tryCreateBooking(1L, 10L, "idem-1");
    }

    @Test
    void createThrowsConflictAfterMaxOptimisticLockRetries() {
        var principal = new JwtService.JwtPrincipal(1L, "alice@example.com", UserRole.USER);
        var request = new CreateBookingRequest(10L);

        when(bookingTxService.tryCreateBooking(1L, 10L, null))
                .thenThrow(new ObjectOptimisticLockingFailureException("TimeSlot", 10L));

        assertThatThrownBy(() -> bookingService.create(principal, request, null))
                .isInstanceOf(SlotLedgerException.class)
                .satisfies(ex -> {
                    var sle = (SlotLedgerException) ex;
                    assertThat(sle.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(sle.getCode()).isEqualTo("CONCURRENT_MODIFICATION");
                });
        verify(bookingTxService, times(3)).tryCreateBooking(1L, 10L, null);
    }
}
