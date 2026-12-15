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
        UUID companyId = input.companyId();
        UUID orderId = input.orderId();
        records.ensureOrderLock(companyId, orderId);
        records.lockOrder(companyId, orderId);
        if (records.existsByCompanyIdAndOrderIdAndStatus(companyId, orderId, "DELIVERED")) {
            throw new ServiceFailure(ServiceFailure.Kind.CONFLICT, "The order has already been fully delivered");
        }
        String status = input.status().name();
        Integer quantity = input.receivedQuantity();
        String reference = input.receiptReference() == null ? null : input.receiptReference().strip();
        if (input.status() == DeliveryStatus.DELIVERED) {
            long remaining = order.quantity() - records.receivedSoFar(companyId, orderId);
            if (quantity != null && (reference == null || reference.isBlank())) {
                throw new ServiceFailure(ServiceFailure.Kind.INVALID, "Enter a receipt reference for the received quantity");
            }
            if (quantity == null) {
                quantity = Math.toIntExact(remaining);
            }
            if (quantity <= 0 || quantity > remaining) {
                throw new ServiceFailure(ServiceFailure.Kind.CONFLICT, "Received quantity exceeds the remaining order quantity");
            }
            if (reference != null && records.existsByCompanyIdAndOrderIdAndReceiptReference(companyId, orderId, reference)) {
                throw new ServiceFailure(ServiceFailure.Kind.CONFLICT, "This receipt has already been recorded for the order");
            }
            status = quantity == remaining ? "DELIVERED" : "PARTIAL";
        } else if (quantity != null || reference != null) {
            throw new ServiceFailure(ServiceFailure.Kind.INVALID, "Quantities and receipt references apply only to received items");
        }
        return view(records.save(new Delivery(UUID.randomUUID(), companyId, input.supplierId(), orderId,
                status, input.expectedAt(), now(), quantity, reference)));
    }

    public List<View> list(UUID companyId) {
        return records.findAllByCompanyIdOrderByCreatedAtDescIdAsc(companyId).stream().map(DeliveryService::view).toList();
    }

    private static View view(Delivery item) {
        return new View(item.getId(), item.getSupplierId(), item.getOrderId(), item.getStatus(), item.getExpectedAt(), item.getCreatedAt(),
                item.getReceivedQuantity(), item.getReceiptReference());
    }

    private static OffsetDateTime now() {
        return OffsetDateTime.now(ZoneOffset.UTC);
    }
}
