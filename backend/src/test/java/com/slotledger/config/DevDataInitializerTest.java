package com.slotledger.config;

import com.slotledger.reservation.domain.TimeSlot;
import com.slotledger.reservation.repository.TimeSlotRepository;
import com.slotledger.resource.domain.Resource;
import com.slotledger.resource.repository.ResourceRepository;
import com.slotledger.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DevDataInitializerTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private ResourceRepository resourceRepository;

    @Mock
    private TimeSlotRepository timeSlotRepository;

    @InjectMocks
    private DevDataInitializer initializer;

    @Test
    void runIsIdempotentWhenSeedDataAlreadyExists() {
        Resource existingResource = new Resource("EXISTING", "Existing", "Desc", 1);
        when(userRepository.existsByEmail(any())).thenReturn(true);
        when(resourceRepository.findByCode(any())).thenReturn(Optional.of(existingResource));
        when(timeSlotRepository.findByResourceIdAndStartAtAndEndAt(any(), any(), any()))
                .thenReturn(Optional.of(new TimeSlot(existingResource, Instant.now(), Instant.now().plusSeconds(3600), 1)));

        initializer.run();

        verify(userRepository, never()).save(any());
        verify(resourceRepository, never()).save(any());
        verify(timeSlotRepository, never()).save(any());
    }
}
