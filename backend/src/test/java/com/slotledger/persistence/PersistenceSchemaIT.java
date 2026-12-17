package com.slotledger.persistence;

import com.slotledger.common.domain.SlotStatus;
import com.slotledger.fairness.domain.AuditLog;
import com.slotledger.fairness.repository.AuditLogRepository;
import com.slotledger.reservation.domain.Booking;
import com.slotledger.reservation.domain.TimeSlot;
import com.slotledger.reservation.repository.BookingRepository;
import com.slotledger.reservation.repository.TimeSlotRepository;
import com.slotledger.resource.domain.Resource;
import com.slotledger.resource.repository.ResourceRepository;
import com.slotledger.user.domain.User;
import com.slotledger.user.domain.UserRole;
import com.slotledger.user.repository.UserRepository;
import com.slotledger.waitlist.domain.WaitlistEntry;
import com.slotledger.waitlist.repository.WaitlistEntryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true"
})
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class PersistenceSchemaIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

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

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Test
    void flywaySchemaValidatesAndRepositoriesPersistEntities() {
        User user = userRepository.save(new User("it-user@slotledger.local", "IT User", "hashed-pw", UserRole.USER));
        Resource resource = resourceRepository.save(new Resource("IT-RES-01", "IT Resource", "Test", 2));

        Instant start = Instant.now().truncatedTo(ChronoUnit.SECONDS).plus(1, ChronoUnit.HOURS);
        Instant end = start.plus(1, ChronoUnit.HOURS);
        TimeSlot slot = timeSlotRepository.saveAndFlush(new TimeSlot(resource, start, end, 2));
        assertThat(slot.getVersion()).isNotNull();

        Booking booking = bookingRepository.save(new Booking(slot, user, SlotStatus.BOOKED, "idem-key-1"));
        WaitlistEntry waitlist = waitlistEntryRepository.save(
                new WaitlistEntry(slot, user, SlotStatus.WAITLISTED, new BigDecimal("12.5000")));
        AuditLog auditLog = auditLogRepository.save(
                new AuditLog(user, "Booking", booking.getId(), "CREATED", "req-it-1", "Created in IT"));

        assertThat(booking.getId()).isNotNull();
        assertThat(waitlist.getId()).isNotNull();
        assertThat(auditLog.getId()).isNotNull();
        assertThat(waitlistEntryRepository.findByTimeSlotIdAndStatusOrderByFairnessScoreDescCreatedAtAsc(
                slot.getId(), SlotStatus.WAITLISTED)).hasSize(1);
    }
}
