package com.slotledger.reservation.controller;

import com.slotledger.auth.security.JwtAuthenticationFilter;
import com.slotledger.auth.security.JwtService;
import com.slotledger.common.error.GlobalExceptionHandler;
import com.slotledger.common.redis.RateLimiterService;
import com.slotledger.common.web.RequestIdFilter;
import com.slotledger.config.SecurityConfig;
import com.slotledger.reservation.dto.TimeSlotResponse;
import com.slotledger.reservation.service.TimeSlotService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TimeSlotController.class)
@Import({ SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class, RequestIdFilter.class })
@ActiveProfiles("test")
class TimeSlotControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @MockitoBean
        private TimeSlotService timeSlotService;

        @MockitoBean
        private JwtService jwtService;

        @MockitoBean
        private RateLimiterService rateLimiterService;

        @Test
        @WithMockUser(roles = "USER")
        void userCannotCreateTimeSlot() throws Exception {
                mockMvc.perform(post("/api/resources/1/time-slots")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {"startAt":"2026-12-20T10:00:00Z","endAt":"2026-12-20T11:00:00Z","capacity":2}
                                                """))
                                .andExpect(status().isForbidden())
                                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        void adminCanCreateTimeSlot() throws Exception {
                var slot = new TimeSlotResponse(
                                10L, 1L, "LAB-01",
                                Instant.parse("2026-12-20T10:00:00Z"),
                                Instant.parse("2026-12-20T11:00:00Z"),
                                2, 0, 2);
                when(timeSlotService.create(any(), any())).thenReturn(slot);

                mockMvc.perform(post("/api/resources/1/time-slots")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {"startAt":"2026-12-20T10:00:00Z","endAt":"2026-12-20T11:00:00Z","capacity":2}
                                                """))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.id").value(10))
                                .andExpect(jsonPath("$.availableSpots").value(2));
        }

        @Test
        @WithMockUser(roles = "USER")
        void userCanListTimeSlots() throws Exception {
                var slot = new TimeSlotResponse(
                                10L, 1L, "LAB-01",
                                Instant.parse("2026-12-20T10:00:00Z"),
                                Instant.parse("2026-12-20T11:00:00Z"),
                                2, 0, 2);
                when(timeSlotService.list(any(), any(), any(), anyBoolean(), any()))
                                .thenReturn(new PageImpl<>(List.of(slot)));

                mockMvc.perform(get("/api/time-slots?resourceId=1&availableOnly=true"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.content[0].resourceCode").value("LAB-01"));
        }
}
