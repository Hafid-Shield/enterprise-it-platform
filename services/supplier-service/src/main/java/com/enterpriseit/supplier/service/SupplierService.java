package com.enterpriseit.supplier.service;

import com.enterpriseit.supplier.dao.Supplier;
import com.enterpriseit.supplier.dto.SupplierDtos.*;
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
public class SupplierService {
    private final SupplierRepository records;
    private final DirectoryClient directory;

    public SupplierService(SupplierRepository records, DirectoryClient directory) {
        this.records = records;
        this.directory = directory;
    }

    @Transactional
    public View create(Create input) {
        directory.requireCompany(input.companyId());
        try {
            return view(records.saveAndFlush(new Supplier(UUID.randomUUID(), input.companyId(), input.name().strip(), input.contactEmail().strip(), now())));
        } catch (DataIntegrityViolationException exception) {
            throw new ServiceFailure(ServiceFailure.Kind.CONFLICT, "A matching record already exists");
        }
    }

    public List<View> list(UUID companyId) {
        return records.findAllByCompanyIdOrderByCreatedAtDescIdAsc(companyId).stream().map(SupplierService::view).toList();
    }

    public List<OrderView> orders(UUID companyId, UUID supplierId) {
        Supplier supplier = records.findByCompanyIdAndId(companyId, supplierId)
                .orElseThrow(() -> new ServiceFailure(ServiceFailure.Kind.NOT_FOUND, "Supplier not found"));
        return directory.ordersForCompany(companyId).stream()
                .filter(order -> supplier.getName().equalsIgnoreCase(order.supplierName()))
                .map(order -> new OrderView(order.id(), order.itemName(), order.quantity()))
                .toList();
    }

    private static View view(Supplier item) {
        return new View(item.getId(), item.getName(), item.getContactEmail(), item.getCreatedAt());
    }

    private static OffsetDateTime now() {
        return OffsetDateTime.now(ZoneOffset.UTC);
    }
}
