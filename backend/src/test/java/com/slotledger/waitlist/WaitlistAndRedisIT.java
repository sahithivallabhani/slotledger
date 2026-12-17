package com.slotledger.waitlist;

import com.slotledger.auth.security.JwtService;
import com.slotledger.common.domain.SlotStatus;
import com.slotledger.common.redis.SlotAvailabilityCacheService;
import com.slotledger.reservation.domain.TimeSlot;
import com.slotledger.reservation.dto.BookingResponse;
import com.slotledger.reservation.dto.CreateBookingRequest;
import com.slotledger.reservation.dto.TimeSlotResponse;
import com.slotledger.reservation.repository.BookingRepository;
import com.slotledger.reservation.repository.TimeSlotRepository;
import com.slotledger.reservation.service.BookingService;
import com.slotledger.resource.domain.Resource;
import com.slotledger.resource.repository.ResourceRepository;
import com.slotledger.user.domain.User;
import com.slotledger.user.domain.UserRole;
import com.slotledger.user.repository.UserRepository;
import com.slotledger.waitlist.domain.WaitlistEntry;
import com.slotledger.waitlist.dto.JoinWaitlistRequest;
import com.slotledger.waitlist.dto.WaitlistEntryResponse;
import com.slotledger.waitlist.repository.WaitlistEntryRepository;
import com.slotledger.waitlist.service.WaitlistService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true"
})
@Testcontainers
class WaitlistAndRedisIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

    @DynamicPropertySource
    static void registerProps(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> "test-only-jwt-secret-at-least-32-bytes-long-1234");
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
        registry.add("spring.data.redis.password", () -> "");
    }

    @Autowired
    private BookingService bookingService;
    @Autowired
    private WaitlistService waitlistService;
    @Autowired
    private SlotAvailabilityCacheService cacheService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ResourceRepository resourceRepository;
    @Autowired
    private TimeSlotRepository timeSlotRepository;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private WaitlistEntryRepository waitlistEntryRepository;

    @Test
    void cancellingBookingPromotesEarliestWaitlistedUserAndEvictsCache() {
        Resource resource = resourceRepository.save(new Resource("WL-IT-01", "Waitlist Lab", "Test", 1));
        Instant start = Instant.now().truncatedTo(ChronoUnit.SECONDS).plus(3, ChronoUnit.HOURS);
        TimeSlot slot = timeSlotRepository.save(new TimeSlot(resource, start, start.plus(1, ChronoUnit.HOURS), 1));

        User alice = userRepository.save(new User("wl-alice@slotledger.local", "Alice", "hash", UserRole.USER));
        User bob = userRepository.save(new User("wl-bob@slotledger.local", "Bob", "hash", UserRole.USER));

        var alicePrincipal = new JwtService.JwtPrincipal(alice.getId(), alice.getEmail(), alice.getRole());
        var bobPrincipal = new JwtService.JwtPrincipal(bob.getId(), bob.getEmail(), bob.getRole());

        BookingResponse aliceBooking = bookingService.create(alicePrincipal, new CreateBookingRequest(slot.getId()), "wl-k1");
        WaitlistEntryResponse bobWaitlist = waitlistService.join(bobPrincipal, new JoinWaitlistRequest(slot.getId()));
        assertThat(bobWaitlist.position()).isEqualTo(1);

        // Prime Redis cache and verify it gets evicted on cancellation + promotion
        cacheService.put(new TimeSlotResponse(slot.getId(), resource.getId(), resource.getCode(), start, slot.getEndAt(), 1, 1, 0));
        assertThat(cacheService.get(slot.getId())).isPresent();

        bookingService.cancel(aliceBooking.id(), alicePrincipal);

        assertThat(cacheService.get(slot.getId())).isEmpty();

        WaitlistEntry promoted = waitlistEntryRepository.findById(bobWaitlist.id()).orElseThrow();
        assertThat(promoted.getStatus()).isEqualTo(SlotStatus.PROMOTED);
        assertThat(promoted.getPromotedAt()).isNotNull();

        TimeSlot reloaded = timeSlotRepository.findById(slot.getId()).orElseThrow();
        assertThat(reloaded.getBookedCount()).isEqualTo(1);
        assertThat(bookingRepository.findByTimeSlotIdAndStatus(slot.getId(), SlotStatus.BOOKED)).hasSize(1);
    }
}
