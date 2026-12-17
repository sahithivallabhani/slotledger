package com.slotledger.config;

import com.slotledger.reservation.domain.TimeSlot;
import com.slotledger.reservation.repository.TimeSlotRepository;
import com.slotledger.resource.domain.Resource;
import com.slotledger.resource.repository.ResourceRepository;
import com.slotledger.user.domain.User;
import com.slotledger.user.domain.UserRole;
import com.slotledger.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Idempotently seeds sample users, resources, and time slots in {@code dev} and {@code local} profiles.
 */
@Component
@Profile({"dev", "local"})
@ConditionalOnProperty(prefix = "app.seed", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DevDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataInitializer.class);

    private final UserRepository userRepository;
    private final ResourceRepository resourceRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final PasswordEncoder passwordEncoder;

    public DevDataInitializer(
            UserRepository userRepository,
            ResourceRepository resourceRepository,
            TimeSlotRepository timeSlotRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.resourceRepository = resourceRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedUser("admin@slotledger.local", "SlotLedger Admin", UserRole.ADMIN);
        seedUser("manager@slotledger.local", "SlotLedger Manager", UserRole.MANAGER);
        seedUser("alice@slotledger.local", "Alice Member", UserRole.USER);
        seedUser("bob@slotledger.local", "Bob Member", UserRole.USER);

        Resource gpuLab = seedResource(
                "GPU-A100-01",
                "GPU Compute Node A100",
                "Shared 8x A100 compute node for training jobs",
                2);
        Resource confRoom = seedResource(
                "ROOM-ATLAS-01",
                "Atlas Conference Room",
                "12-seat conference room with AV",
                1);

        Instant baseHour = Instant.now().truncatedTo(ChronoUnit.HOURS).plus(1, ChronoUnit.HOURS);
        seedSlot(gpuLab, baseHour, baseHour.plus(2, ChronoUnit.HOURS), gpuLab.getDefaultCapacity());
        seedSlot(gpuLab, baseHour.plus(2, ChronoUnit.HOURS), baseHour.plus(4, ChronoUnit.HOURS), gpuLab.getDefaultCapacity());
        seedSlot(confRoom, baseHour, baseHour.plus(1, ChronoUnit.HOURS), confRoom.getDefaultCapacity());

        log.info("DevDataInitializer completed idempotent seed check.");
    }

    private void seedUser(String email, String fullName, UserRole role) {
        if (!userRepository.existsByEmail(email)) {
            String devPasswordHash = passwordEncoder.encode("SlotLedgerDev!123");
            userRepository.save(new User(email, fullName, devPasswordHash, role));
        }
    }

    private Resource seedResource(String code, String name, String description, int defaultCapacity) {
        return resourceRepository.findByCode(code)
                .orElseGet(() -> resourceRepository.save(new Resource(code, name, description, defaultCapacity)));
    }

    private void seedSlot(Resource resource, Instant startAt, Instant endAt, int capacity) {
        timeSlotRepository.findByResourceIdAndStartAtAndEndAt(resource.getId(), startAt, endAt)
                .orElseGet(() -> timeSlotRepository.save(new TimeSlot(resource, startAt, endAt, capacity)));
    }
}
