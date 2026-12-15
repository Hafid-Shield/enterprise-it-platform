package com.enterpriseit.equipment.service;

import com.enterpriseit.equipment.dao.Equipment;
import com.enterpriseit.equipment.dao.EquipmentEvent;
import com.enterpriseit.equipment.dto.EquipmentDtos.*;
import com.enterpriseit.equipment.repository.EquipmentEventRepository;
import com.enterpriseit.equipment.repository.EquipmentRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
@Transactional(readOnly = true)
public class EquipmentService {
    private final EquipmentRepository equipment;
    private final EquipmentEventRepository events;
    private final RestClient company;

    public EquipmentService(EquipmentRepository equipment, EquipmentEventRepository events,
                            RestClient.Builder builder, @Value("${company-service.url}") String companyUrl) {
        this.equipment = equipment;
        this.events = events;
        this.company = builder.baseUrl(companyUrl).build();
    }

    @Transactional
    public Item create(NewItem input) {
        verifyCompanyRecord("/api/companies/{id}", input.companyId());
        Equipment asset = new Equipment(UUID.randomUUID(), input.companyId(), input.assetTag().strip(), input.name().strip());
        try {
            return view(equipment.saveAndFlush(asset));
        } catch (DataIntegrityViolationException exception) {
            throw new EquipmentException(EquipmentException.Kind.CONFLICT, "Asset tag already exists");
        }
    }

    public List<Item> list(UUID companyId) {
        return equipment.findAllByCompanyIdOrderByAssetTagAsc(companyId).stream().map(EquipmentService::view).toList();
    }

    public List<Item> assignedTo(UUID companyId, UUID employeeId) {
        return equipment.findAllByCompanyIdAndEmployeeIdOrderByAssetTagAsc(companyId, employeeId)
                .stream().map(EquipmentService::view).toList();
    }

    @Transactional
    public void assign(UUID companyId, UUID id, Assignment assignment) {
        verifyCompanyRecord("/api/companies/{companyId}/employees/{employeeId}", companyId, assignment.employeeId());
        Equipment asset = locked(companyId, id);
        if (asset.getEmployeeId() != null) {
            throw unavailable();
        }
        asset.assignTo(assignment.employeeId());
        record(asset, assignment.employeeId(), "ASSIGNED");
    }

    @Transactional
    public void returnEquipment(UUID companyId, UUID id) {
        Equipment asset = locked(companyId, id);
        UUID employeeId = asset.getEmployeeId();
        if (employeeId == null) {
            throw unavailable();
        }
        asset.assignTo(null);
        record(asset, employeeId, "RETURNED");
    }

    public List<Event> history(UUID companyId, UUID id) {
        if (!equipment.existsByCompanyIdAndId(companyId, id)) {
            throw new EquipmentException(EquipmentException.Kind.NOT_FOUND, "Equipment not found");
        }
        return events.findAllByEquipmentIdOrderBySequenceIdDesc(id).stream()
                .map(event -> new Event(event.getEmployeeId(), event.getAction(), event.getOccurredAt())).toList();
    }

    private Equipment locked(UUID companyId, UUID id) {
        return equipment.findByCompanyIdAndId(companyId, id).orElseThrow(EquipmentService::unavailable);
    }

    private void record(Equipment asset, UUID employeeId, String action) {
        events.save(new EquipmentEvent(asset.getId(), employeeId, action, OffsetDateTime.now(ZoneOffset.UTC)));
    }

    private static EquipmentException unavailable() {
        return new EquipmentException(EquipmentException.Kind.CONFLICT, "Equipment unavailable for this operation");
    }

    private void verifyCompanyRecord(String path, Object... ids) {
        try {
            company.get().uri(path, ids).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound exception) {
            throw new EquipmentException(EquipmentException.Kind.NOT_FOUND, "Company or employee not found");
        } catch (RestClientException exception) {
            throw new EquipmentException(EquipmentException.Kind.COMPANY_UNAVAILABLE, "Company service unavailable");
        }
    }

    private static Item view(Equipment asset) {
        return new Item(asset.getId(), asset.getAssetTag(), asset.getName(), asset.getEmployeeId());
    }
}
