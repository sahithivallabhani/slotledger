package com.slotledger.resource.controller;

import com.slotledger.auth.security.JwtAuthenticationFilter;
import com.slotledger.auth.security.JwtService;
import com.slotledger.common.error.GlobalExceptionHandler;
import com.slotledger.common.redis.RateLimiterService;
import com.slotledger.common.web.RequestIdFilter;
import com.slotledger.config.SecurityConfig;
import com.slotledger.resource.dto.ResourceResponse;
import com.slotledger.resource.service.ResourceService;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ResourceController.class)
@Import({ SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class, RequestIdFilter.class })
@ActiveProfiles("test")
class ResourceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ResourceService resourceService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private RateLimiterService rateLimiterService;

    @Test
    void unauthenticatedListReturnsUnauthorizedApiError() throws Exception {
        mockMvc.perform(get("/api/resources")
                .header(RequestIdFilter.REQUEST_ID_HEADER, "req-res-401"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.requestId").value("req-res-401"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void userCannotCreateResource() throws Exception {
        mockMvc.perform(post("/api/resources")
                .header(RequestIdFilter.REQUEST_ID_HEADER, "req-res-403")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"code":"LAB-01","name":"Lab 1","description":"Desc","defaultCapacity":2}
                        """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"))
                .andExpect(jsonPath("$.requestId").value("req-res-403"));
    }

    @Test
    @WithMockUser(roles = "MANAGER")
    void managerCanCreateResource() throws Exception {
        var created = new ResourceResponse(1L, "LAB-01", "Lab 1", "Desc", 2, true, Instant.now(), Instant.now());
        when(resourceService.create(any())).thenReturn(created);

        mockMvc.perform(post("/api/resources")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"code":"LAB-01","name":"Lab 1","description":"Desc","defaultCapacity":2}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("LAB-01"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void userCanListResources() throws Exception {
        var item = new ResourceResponse(1L, "LAB-01", "Lab 1", "Desc", 2, true, Instant.now(), Instant.now());
        when(resourceService.list(any(), any(), any())).thenReturn(new PageImpl<>(List.of(item)));

        mockMvc.perform(get("/api/resources"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].code").value("LAB-01"));
    }
}
