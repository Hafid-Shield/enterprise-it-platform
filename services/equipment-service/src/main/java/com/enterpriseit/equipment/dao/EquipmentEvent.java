package com.enterpriseit.equipment.dao;

import jakarta.persistence.*;
import java.util.UUID;
import java.time.OffsetDateTime;

@Entity
@Table(name = "equipment_events")
public class EquipmentEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long sequenceId;
    private UUID equipmentId;
    private UUID employeeId;
    private String action;
    private OffsetDateTime occurredAt;

    protected EquipmentEvent() {}

    public EquipmentEvent(UUID equipmentId, UUID employeeId, String action, OffsetDateTime occurredAt) {
        this.equipmentId = equipmentId;
        this.employeeId = employeeId;
        this.action = action;
        this.occurredAt = occurredAt;
    }


    public Long getSequenceId() { return sequenceId; }
    public UUID getEquipmentId() { return equipmentId; }
    public UUID getEmployeeId() { return employeeId; }
    public String getAction() { return action; }
    public OffsetDateTime getOccurredAt() { return occurredAt; }
}
