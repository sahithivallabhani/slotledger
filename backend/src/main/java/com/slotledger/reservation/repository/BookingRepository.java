package com.slotledger.reservation.repository;

import com.slotledger.common.domain.SlotStatus;
import com.slotledger.reservation.domain.Booking;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    Optional<Booking> findByIdempotencyKey(String idempotencyKey);

    boolean existsByTimeSlotIdAndUserIdAndStatus(Long timeSlotId, Long userId, SlotStatus status);

    List<Booking> findByTimeSlotIdAndStatus(Long timeSlotId, SlotStatus status);

    Page<Booking> findByUserId(Long userId, Pageable pageable);

    Page<Booking> findByUserIdAndStatus(Long userId, SlotStatus status, Pageable pageable);
}
