package com.slotledger.reservation.controller;

import com.slotledger.auth.security.JwtAuthenticationFilter;
import com.slotledger.auth.security.JwtService;
import com.slotledger.common.domain.SlotStatus;
import com.slotledger.common.error.GlobalExceptionHandler;
import com.slotledger.common.error.SlotLedgerException;
import com.slotledger.common.redis.RateLimiterService;
import com.slotledger.common.web.RequestIdFilter;
import com.slotledger.config.SecurityConfig;
import com.slotledger.reservation.dto.BookingResponse;
import com.slotledger.reservation.service.BookingService;
import com.slotledger.user.domain.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = BookingController.class)
@Import({ SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class, RequestIdFilter.class })
@ActiveProfiles("test")
class BookingControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @MockitoBean
        private BookingService bookingService;

        @MockitoBean
        private JwtService jwtService;

        @MockitoBean
        private RateLimiterService rateLimiterService;

        private UsernamePasswordAuthenticationToken userAuth(Long userId, UserRole role) {
                var principal = new JwtService.JwtPrincipal(userId, "user" + userId + "@example.com", role);
                return new UsernamePasswordAuthenticationToken(
                                principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + role.name())));
        }

        @Test
        void createBookingReturnsCreatedWithRequestId() throws Exception {
                var response = new BookingResponse(
                                100L, 10L, 1L, "LAB-01",
                                Instant.now(), Instant.now().plusSeconds(3600),
                                1L, SlotStatus.BOOKED, "idem-1", Instant.now(), Instant.now());
                when(bookingService.create(any(), any(), eq("idem-1"))).thenReturn(response);

                mockMvc.perform(post("/api/bookings")
                                .with(authentication(userAuth(1L, UserRole.USER)))
                                .header(RequestIdFilter.REQUEST_ID_HEADER, "req-book-1")
                                .header("Idempotency-Key", "idem-1")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {"timeSlotId":10}
                                                """))
                                .andExpect(status().isCreated())
                                .andExpect(header().string(RequestIdFilter.REQUEST_ID_HEADER, "req-book-1"))
                                .andExpect(jsonPath("$.id").value(100))
                                .andExpect(jsonPath("$.status").value("BOOKED"));
        }

        @Test
        void cancelAnotherUsersBookingReturnsForbiddenApiError() throws Exception {
                when(bookingService.cancel(eq(100L), any()))
                                .thenThrow(new SlotLedgerException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Not allowed"));

                mockMvc.perform(delete("/api/bookings/100")
                                .with(authentication(userAuth(2L, UserRole.USER)))
                                .header(RequestIdFilter.REQUEST_ID_HEADER, "req-book-403"))
                                .andExpect(status().isForbidden())
                                .andExpect(jsonPath("$.code").value("FORBIDDEN"))
                                .andExpect(jsonPath("$.requestId").value("req-book-403"));
        }
}
