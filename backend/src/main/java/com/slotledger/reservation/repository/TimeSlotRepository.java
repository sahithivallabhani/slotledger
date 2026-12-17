package com.slotledger.reservation.repository;

import com.slotledger.reservation.domain.TimeSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface TimeSlotRepository extends JpaRepository<TimeSlot, Long>, JpaSpecificationExecutor<TimeSlot> {

        Optional<TimeSlot> findByResourceIdAndStartAtAndEndAt(Long resourceId, Instant startAt, Instant endAt);

        List<TimeSlot> findByResourceIdAndStartAtGreaterThanEqualAndEndAtLessThanEqualOrderByStartAtAsc(
                        Long resourceId,
                        Instant from,
                        Instant to);

}