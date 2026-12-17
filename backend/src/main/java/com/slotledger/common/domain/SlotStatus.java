package com.slotledger.common.domain;

/**
 * Lifecycle status shared by bookings and waitlist entries.
 */
public enum SlotStatus {
    BOOKED,
    WAITLISTED,
    PROMOTED,
    CANCELLED,
    EXPIRED
}
