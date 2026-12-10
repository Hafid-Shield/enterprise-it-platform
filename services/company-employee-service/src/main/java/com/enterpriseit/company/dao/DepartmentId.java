package com.enterpriseit.company.dao;

import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.UUID;

@Embeddable
public record DepartmentId(UUID companyId, UUID id) implements Serializable {}
