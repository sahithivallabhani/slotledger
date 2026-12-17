package com.slotledger.common.error;

import org.springframework.http.HttpStatus;

/**
 * Base application exception mapped uniformly by {@link GlobalExceptionHandler}
 * into {@link ApiErrorResponse}.
 */
public class SlotLedgerException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public SlotLedgerException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }
}
