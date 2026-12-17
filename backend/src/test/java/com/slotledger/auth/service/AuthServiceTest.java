package com.slotledger.auth.service;

import com.slotledger.auth.dto.AuthResponse;
import com.slotledger.auth.dto.LoginRequest;
import com.slotledger.auth.dto.RegisterRequest;
import com.slotledger.auth.security.JwtService;
import com.slotledger.common.error.SlotLedgerException;
import com.slotledger.user.domain.User;
import com.slotledger.user.domain.UserRole;
import com.slotledger.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerCreatesUserAndReturnsToken() {
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(passwordEncoder.encode("StrongPass123")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");
        when(jwtService.getExpirationSeconds()).thenReturn(3600L);

        AuthResponse response = authService.register(
                new RegisterRequest("Alice@Example.com", "Alice", "StrongPass123"));

        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(response.user().email()).isEqualTo("alice@example.com");
        assertThat(response.user().role()).isEqualTo(UserRole.USER);
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("alice@example.com", "Alice", "StrongPass123")))
                .isInstanceOf(SlotLedgerException.class)
                .satisfies(ex -> assertThat(((SlotLedgerException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void loginRejectsInvalidPassword() {
        User user = new User("alice@example.com", "Alice", "hashed", UserRole.USER);
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("alice@example.com", "wrong")))
                .isInstanceOf(SlotLedgerException.class)
                .satisfies(ex -> assertThat(((SlotLedgerException) ex).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }
}
