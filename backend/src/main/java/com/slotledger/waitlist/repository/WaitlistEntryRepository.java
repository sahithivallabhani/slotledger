package com.slotledger.waitlist.repository;

import com.slotledger.common.domain.SlotStatus;
import com.slotledger.waitlist.domain.WaitlistEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WaitlistEntryRepository extends JpaRepository<WaitlistEntry, Long> {

    boolean existsByTimeSlotIdAndUserIdAndStatus(Long timeSlotId, Long userId, SlotStatus status);

    List<WaitlistEntry> findByTimeSlotIdAndStatusOrderByFairnessScoreDescCreatedAtAsc(
            Long timeSlotId,
            SlotStatus status);

    Page<WaitlistEntry> findByUserId(Long userId, Pageable pageable);

    Page<WaitlistEntry> findByUserIdAndStatus(Long userId, SlotStatus status, Pageable pageable);
}
