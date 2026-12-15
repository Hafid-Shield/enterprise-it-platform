package com.enterpriseit.company.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public final class CompanyEmployeeDtos {
    private CompanyEmployeeDtos() {}

    public record Name(@NotBlank @Size(max = 150) String name) {}
    public record Created(UUID id) {}
    public record NewEmployee(@NotNull UUID companyId, @NotNull UUID departmentId,
                              @NotBlank @Size(max = 150) String fullName,
                              @NotBlank @Size(max = 150) String jobTitle, boolean supportTechnician) {}
    public record TechnicianView(UUID id, String fullName) {}
    public record ReporterContact(String fullName, String departmentName) {}
    public record DepartmentView(UUID id, String name) {}
    public record EditEmployee(@NotBlank @Size(max = 150) String fullName,
                               @NotBlank @Size(max = 150) String jobTitle) {}
    public record MoveEmployee(@NotNull UUID departmentId) {}
    public record EmployeeView(UUID id, UUID departmentId, String fullName, String jobTitle, boolean active) {}
}
