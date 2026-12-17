package com.slotledger.common.error;

/**
 * Represents a single field-level validation failure in an {@link ApiErrorResponse}.
 */
public record FieldErrorDetail(String field, String message) {
}
