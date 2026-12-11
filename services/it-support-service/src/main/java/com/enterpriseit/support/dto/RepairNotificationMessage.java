package com.enterpriseit.support.dto;

import java.util.UUID;

public record RepairNotificationMessage(UUID companyId, UUID employeeId, UUID eventId, String message) {}
