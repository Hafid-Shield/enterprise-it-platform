package com.enterpriseit.purchasing.service;

public class WorkflowException extends RuntimeException {
    public enum Kind { EMPLOYEE_NOT_FOUND, COMPANY_UNAVAILABLE, CONFLICT }

    private final Kind kind;

    public WorkflowException(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
