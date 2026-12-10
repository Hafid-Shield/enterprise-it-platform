package com.enterpriseit.supplier.service;

import com.enterpriseit.supplier.dao.Delivery;
import com.enterpriseit.supplier.dto.DeliveryDtos.*;
import com.enterpriseit.supplier.repository.DeliveryRepository;
import com.enterpriseit.supplier.dao.Supplier;
import com.enterpriseit.supplier.repository.SupplierRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DeliveryService {
    private final DeliveryRepository records;
    private final DirectoryClient directory;
    private final SupplierRepository suppliers;

    public DeliveryService(DeliveryRepository records, DirectoryClient directory, SupplierRepository suppliers) {
        this.records = records;
        this.directory = directory;
        this.suppliers = suppliers;
    }

    @Transactional
    public View create(Create input) {
        Supplier supplier = suppliers.findByCompanyIdAndId(input.companyId(), input.supplierId())
                .orElseThrow(() -> new ServiceFailure(ServiceFailure.Kind.NOT_FOUND, "Supplier not found"));
        var order = directory.requireOrder(input.companyId(), input.orderId());
        if (!supplier.getName().equalsIgnoreCase(order.supplierName())) {
            throw new ServiceFailure(ServiceFailure.Kind.CONFLICT, "Purchase order belongs to a different supplier");
        }
        return view(records.save(new Delivery(UUID.randomUUID(), input.companyId(), input.supplierId(), input.orderId(), input.status().name(), input.expectedAt(), now())));
    }

    public List<View> list(UUID companyId) {
        return records.findAllByCompanyIdOrderByCreatedAtDescIdAsc(companyId).stream().map(DeliveryService::view).toList();
    }

    private static View view(Delivery item) {
        return new View(item.getId(), item.getSupplierId(), item.getOrderId(), item.getStatus(), item.getExpectedAt(), item.getCreatedAt());
    }

    private static OffsetDateTime now() {
        return OffsetDateTime.now(ZoneOffset.UTC);
    }
}
