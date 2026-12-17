package com.slotledger.auth.controller;

import com.slotledger.auth.dto.AuthResponse;
import com.slotledger.auth.dto.UserSummaryResponse;
import com.slotledger.auth.security.JwtAuthenticationFilter;
import com.slotledger.auth.security.JwtService;
import com.slotledger.auth.service.AuthService;
import com.slotledger.common.error.GlobalExceptionHandler;
import com.slotledger.common.redis.RateLimiterService;
import com.slotledger.common.web.RequestIdFilter;
import com.slotledger.config.SecurityConfig;
import com.slotledger.user.domain.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AuthController.class)
@Import({ SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class, RequestIdFilter.class })
@ActiveProfiles("test")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private RateLimiterService rateLimiterService;

    @Test
    void registerReturnsCreatedAndRequestId() throws Exception {
        var response = new AuthResponse(
                "jwt-123",
                "Bearer",
                3600,
                new UserSummaryResponse(1L, "alice@example.com", "Alice", UserRole.USER));
        when(authService.register(any())).thenReturn(response);

        mockMvc.perform(post("/api/auth/register")
                .header(RequestIdFilter.REQUEST_ID_HEADER, "req-auth-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"alice@example.com","fullName":"Alice","password":"Password123"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string(RequestIdFilter.REQUEST_ID_HEADER, "req-auth-1"))
                .andExpect(jsonPath("$.accessToken").value("jwt-123"))
                .andExpect(jsonPath("$.user.role").value("USER"));
    }

    @Test
    void registerReturnsValidationErrorWithRequestId() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .header(RequestIdFilter.REQUEST_ID_HEADER, "req-auth-bad")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"not-an-email","fullName":"","password":"short"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(header().string(RequestIdFilter.REQUEST_ID_HEADER, "req-auth-bad"))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.requestId").value("req-auth-bad"))
                .andExpect(jsonPath("$.fieldErrors").isNotEmpty());
    }
}
