package com.enterpriseit.equipment.repository;

import com.enterpriseit.equipment.dao.EquipmentEvent;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EquipmentEventRepository extends JpaRepository<EquipmentEvent, Long> {
    List<EquipmentEvent> findAllByEquipmentIdOrderBySequenceIdDesc(UUID equipmentId);
}
