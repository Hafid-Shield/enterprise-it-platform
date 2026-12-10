package com.enterpriseit.equipment.service;

public class EquipmentException extends RuntimeException {
    public enum Kind { NOT_FOUND, CONFLICT, COMPANY_UNAVAILABLE }

    private final Kind kind;

    public EquipmentException(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
