package com.slotledger.waitlist.controller;

import com.slotledger.auth.security.JwtAuthenticationFilter;
import com.slotledger.auth.security.JwtService;
import com.slotledger.common.domain.SlotStatus;
import com.slotledger.common.error.GlobalExceptionHandler;
import com.slotledger.common.web.RequestIdFilter;
import com.slotledger.config.SecurityConfig;
import com.slotledger.user.domain.UserRole;
import com.slotledger.waitlist.dto.WaitlistEntryResponse;
import com.slotledger.waitlist.service.WaitlistService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = WaitlistController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class, RequestIdFilter.class})
@ActiveProfiles("test")
class WaitlistControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WaitlistService waitlistService;

    @MockitoBean
    private JwtService jwtService;

    private UsernamePasswordAuthenticationToken userAuth(Long userId) {
        var principal = new JwtService.JwtPrincipal(userId, "user@example.com", UserRole.USER);
        return new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
    }

    @Test
    void joinWaitlistReturnsCreatedWithPosition() throws Exception {
        var response = new WaitlistEntryResponse(
                50L, 10L, 1L, "LAB-01",
                Instant.now(), Instant.now().plusSeconds(3600),
                1L, SlotStatus.WAITLISTED, BigDecimal.ZERO, 1, null, Instant.now(), Instant.now());
        when(waitlistService.join(any(), any())).thenReturn(response);

        mockMvc.perform(post("/api/waitlist")
                        .with(authentication(userAuth(1L)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"timeSlotId":10}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(50))
                .andExpect(jsonPath("$.position").value(1));
    }

    @Test
    void listMyWaitlistReturnsPagedEntries() throws Exception {
        var response = new WaitlistEntryResponse(
                50L, 10L, 1L, "LAB-01",
                Instant.now(), Instant.now().plusSeconds(3600),
                1L, SlotStatus.WAITLISTED, BigDecimal.ZERO, 2, null, Instant.now(), Instant.now());
        when(waitlistService.listMine(any(), any(), any())).thenReturn(new PageImpl<>(List.of(response)));

        mockMvc.perform(get("/api/waitlist/me")
                        .with(authentication(userAuth(1L))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].position").value(2));
    }
}
