package com.slotledger.reservation;

import com.slotledger.auth.security.JwtService;
import com.slotledger.common.domain.SlotStatus;
import com.slotledger.common.error.SlotLedgerException;
import com.slotledger.reservation.domain.TimeSlot;
import com.slotledger.reservation.dto.BookingResponse;
import com.slotledger.reservation.dto.CreateBookingRequest;
import com.slotledger.reservation.repository.BookingRepository;
import com.slotledger.reservation.repository.TimeSlotRepository;
import com.slotledger.reservation.service.BookingService;
import com.slotledger.resource.domain.Resource;
import com.slotledger.resource.repository.ResourceRepository;
import com.slotledger.user.domain.User;
import com.slotledger.user.domain.UserRole;
import com.slotledger.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true"
})
@Testcontainers
class BookingConcurrencyIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void jwtProps(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> "test-only-jwt-secret-at-least-32-bytes-long-1234");
        registry.add("spring.data.redis.password", () -> "test-redis-pw");
    }

    @Autowired
    private BookingService bookingService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ResourceRepository resourceRepository;

    @Autowired
    private TimeSlotRepository timeSlotRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Test
    void concurrentBookingsNeverOverbookAndIdempotencyWorks() throws Exception {
        Resource resource = resourceRepository.save(new Resource("CONC-01", "Concurrent Lab", "Test", 2));
        Instant start = Instant.now().truncatedTo(ChronoUnit.SECONDS).plus(2, ChronoUnit.HOURS);
        TimeSlot slot = timeSlotRepository.save(new TimeSlot(resource, start, start.plus(1, ChronoUnit.HOURS), 2));

        int threadCount = 6;
        List<User> users = new ArrayList<>();
        for (int i = 0; i < threadCount; i++) {
            users.add(userRepository.save(new User("conc-" + i + "@slotledger.local", "User " + i, "hash", UserRole.USER)));
        }

        var pool = Executors.newFixedThreadPool(threadCount);
        var startLatch = new CountDownLatch(1);
        var successes = new AtomicInteger(0);
        List<Future<BookingResponse>> futures = new ArrayList<>();

        for (User u : users) {
            futures.add(pool.submit(() -> {
                startLatch.await();
                var principal = new JwtService.JwtPrincipal(u.getId(), u.getEmail(), u.getRole());
                BookingResponse res = bookingService.create(principal, new CreateBookingRequest(slot.getId()), "key-" + u.getId());
                successes.incrementAndGet();
                return res;
            }));
        }

        startLatch.countDown();
        List<BookingResponse> booked = new ArrayList<>();
        for (Future<BookingResponse> f : futures) {
            try {
                booked.add(f.get());
            } catch (Exception ignored) {
                // Expected for losing threads once capacity=2 is reached.
            }
        }
        pool.shutdown();

        TimeSlot reloaded = timeSlotRepository.findById(slot.getId()).orElseThrow();
        assertThat(successes.get()).isEqualTo(2);
        assertThat(reloaded.getBookedCount()).isEqualTo(2);
        assertThat(bookingRepository.findByTimeSlotIdAndStatus(slot.getId(), SlotStatus.BOOKED)).hasSize(2);

        // Idempotent retry returns the same booking
        BookingResponse winner = booked.getFirst();
        var winnerPrincipal = new JwtService.JwtPrincipal(winner.userId(), "winner@slotledger.local", UserRole.USER);
        BookingResponse retry = bookingService.create(winnerPrincipal, new CreateBookingRequest(slot.getId()), winner.idempotencyKey());
        assertThat(retry.id()).isEqualTo(winner.id());

        // Conflicting payload with same idempotency key fails
        assertThatThrownBy(() -> bookingService.create(
                winnerPrincipal, new CreateBookingRequest(slot.getId() + 999), winner.idempotencyKey()))
                .isInstanceOf(SlotLedgerException.class)
                .satisfies(ex -> assertThat(((SlotLedgerException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));

        // Unauthorized user cannot cancel another user's booking
        var otherPrincipal = new JwtService.JwtPrincipal(users.getLast().getId() + 999, "other@slotledger.local", UserRole.USER);
        assertThatThrownBy(() -> bookingService.cancel(winner.id(), otherPrincipal))
                .isInstanceOf(SlotLedgerException.class)
                .satisfies(ex -> assertThat(((SlotLedgerException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }
}
