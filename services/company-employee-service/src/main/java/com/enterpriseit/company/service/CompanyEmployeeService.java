package com.enterpriseit.company.service;

import com.enterpriseit.company.dao.Company;
import com.enterpriseit.company.dao.Department;
import com.enterpriseit.company.dao.DepartmentId;
import com.enterpriseit.company.dao.Employee;
import com.enterpriseit.company.dto.CompanyEmployeeDtos.*;
import com.enterpriseit.company.repository.CompanyRepository;
import com.enterpriseit.company.repository.DepartmentRepository;
import com.enterpriseit.company.repository.EmployeeRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CompanyEmployeeService {
    private final CompanyRepository companies;
    private final DepartmentRepository departments;
    private final EmployeeRepository employees;

    public CompanyEmployeeService(CompanyRepository companies, DepartmentRepository departments,
                                  EmployeeRepository employees) {
        this.companies = companies;
        this.departments = departments;
        this.employees = employees;
    }

    @Transactional
    public Created createCompany(Name request) {
        UUID id = UUID.randomUUID();
        companies.save(new Company(id, request.name().strip()));
        return new Created(id);
    }

    @Transactional
    public Created createDepartment(UUID companyId, Name request) {
        verifyCompany(companyId);
        UUID id = UUID.randomUUID();
        departments.save(new Department(new DepartmentId(companyId, id), request.name().strip()));
        return new Created(id);
    }

    @Transactional
    public Created createEmployee(NewEmployee request) {
        requireDepartment(request.companyId(), request.departmentId());
        UUID id = UUID.randomUUID();
        employees.save(new Employee(id, request.companyId(), request.departmentId(),
                request.fullName().strip(), request.jobTitle().strip(), request.supportTechnician()));
        return new Created(id);
    }

    @Transactional
    public void editEmployee(UUID companyId, UUID employeeId, EditEmployee input) {
        activeEmployeeForUpdate(companyId, employeeId).edit(input.fullName().strip(), input.jobTitle().strip());
    }

    @Transactional
    public void moveEmployee(UUID companyId, UUID employeeId, MoveEmployee input) {
        Employee employee = activeEmployeeForUpdate(companyId, employeeId);
        requireDepartment(companyId, input.departmentId());
        employee.moveTo(input.departmentId());
    }

    @Transactional
    public void deactivateEmployee(UUID companyId, UUID employeeId) {
        employeeForUpdate(companyId, employeeId).deactivate();
    }

    private Employee employeeForUpdate(UUID companyId, UUID employeeId) {
        return employees.findForUpdateByCompanyIdAndId(companyId, employeeId)
                .orElseThrow(() -> new RecordNotFoundException("Employee not found in this company"));
    }

    private Employee activeEmployeeForUpdate(UUID companyId, UUID employeeId) {
        Employee employee = employeeForUpdate(companyId, employeeId);
        if (!employee.isActive()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Employee is inactive");
        }
        return employee;
    }

    private void requireDepartment(UUID companyId, UUID departmentId) {
        if (!departments.existsById(new DepartmentId(companyId, departmentId))) {
            throw new RecordNotFoundException("Department not found in this company");
        }
    }

    public List<DepartmentView> listDepartments(UUID companyId) {
        verifyCompany(companyId);
        return departments.findAllById_CompanyIdOrderByNameAsc(companyId).stream()
                .map(department -> new DepartmentView(department.getId().id(), department.getName()))
                .toList();
    }

    public List<EmployeeView> listEmployees(UUID companyId) {
        return employees.findAllByCompanyIdOrderByFullNameAscIdAsc(companyId).stream()
                .map(employee -> new EmployeeView(employee.getId(), employee.getDepartmentId(),
                        employee.getFullName(), employee.getJobTitle(), employee.isActive()))
                .toList();
    }

    public List<TechnicianView> listTechnicians(UUID companyId) {
        return employees.findAllByCompanyIdAndSupportTechnicianTrueAndActiveTrueOrderByFullNameAscIdAsc(companyId).stream()
                .map(employee -> new TechnicianView(employee.getId(), employee.getFullName())).toList();
    }

    public void verifyTechnician(UUID companyId, UUID employeeId) {
        if (!employees.existsByCompanyIdAndIdAndSupportTechnicianTrueAndActiveTrue(companyId, employeeId)) {
            throw new RecordNotFoundException("Technician not found in this company");
        }
    }

    public ReporterContact supportReporter(UUID companyId, UUID employeeId) {
        Employee employee = employees.findByCompanyIdAndId(companyId, employeeId)
                .orElseThrow(() -> new RecordNotFoundException("Employee not found in this company"));
        String department = departments.findById(new DepartmentId(companyId, employee.getDepartmentId()))
                .map(Department::getName).orElse(null);
        return new ReporterContact(employee.getFullName(), department);
    }

    public void verifyCompany(UUID companyId) {
        if (!companies.existsById(companyId)) {
            throw new RecordNotFoundException("Company not found");
        }
    }

    public boolean isEmployeeActive(UUID companyId, UUID employeeId) {
        return employees.existsByCompanyIdAndIdAndActiveTrue(companyId, employeeId);
    }

    public void verifyEmployee(UUID companyId, UUID employeeId) {
        if (!employees.existsByCompanyIdAndId(companyId, employeeId)) {
            throw new RecordNotFoundException("Employee not found in this company");
        }
    }
}
