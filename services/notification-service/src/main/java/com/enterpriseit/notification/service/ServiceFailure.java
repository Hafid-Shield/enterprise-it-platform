package com.enterpriseit.notification.service;

public class ServiceFailure extends RuntimeException {
    public enum Kind { NOT_FOUND, CONFLICT, UNAVAILABLE, INVALID }

    private final Kind kind;

    public ServiceFailure(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
