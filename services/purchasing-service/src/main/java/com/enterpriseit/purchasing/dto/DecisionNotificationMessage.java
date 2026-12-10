package com.enterpriseit.purchasing.dto;

import java.util.UUID;

public record DecisionNotificationMessage(UUID companyId, UUID employeeId, UUID eventId, String message) {}
