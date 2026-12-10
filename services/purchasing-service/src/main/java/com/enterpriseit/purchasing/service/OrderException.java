package com.enterpriseit.purchasing.service;

public class OrderException extends RuntimeException {
    private final boolean conflict;

    public OrderException(boolean conflict, String message) {
        super(message);
        this.conflict = conflict;
    }

    public boolean isConflict() {
        return conflict;
    }
}
