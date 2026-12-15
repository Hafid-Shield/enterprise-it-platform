package com.enterpriseit.purchasing.service;

import com.enterpriseit.purchasing.dao.PurchaseOrder;
import com.enterpriseit.purchasing.dao.PurchaseRequest;
import com.enterpriseit.purchasing.dto.PurchaseOrderDtos.CreateOrder;
import com.enterpriseit.purchasing.dto.PurchaseOrderDtos.OrderView;
import com.enterpriseit.purchasing.dto.PurchaseOrderDtos.Pricing;
import com.enterpriseit.purchasing.repository.PurchaseOrderRepository;
import com.enterpriseit.purchasing.repository.PurchaseRequestRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PurchaseOrderService {
    private final PurchaseOrderRepository orders;
    private final PurchaseRequestRepository requests;

    public PurchaseOrderService(PurchaseOrderRepository orders, PurchaseRequestRepository requests) {
        this.orders = orders;
        this.requests = requests;
    }

    @Transactional
    public OrderView create(CreateOrder input) {
        PurchaseRequest request = requests.findByCompanyIdAndId(input.companyId(), input.requestId())
                .orElseThrow(() -> new OrderException(false, "Purchase request not found"));
        if (!"APPROVED".equals(request.getStatus())) {
            throw new OrderException(true, "Purchase request must be approved");
        }
        if (orders.existsByRequestId(request.getId())) {
            throw new OrderException(true, "An order already exists for this request");
        }
        PurchaseOrder order = new PurchaseOrder(UUID.randomUUID(), input.companyId(), request.getId(),
                input.supplierName().strip(), request.getItemName(), request.getQuantity(),
                input.agreedTotal(), input.currency(), OffsetDateTime.now(ZoneOffset.UTC));
        return view(orders.save(order));
    }

    @Transactional
    public void recordPricing(UUID companyId, UUID id, Pricing input) {
        PurchaseOrder order = orders.findByCompanyIdAndId(companyId, id)
                .orElseThrow(() -> new OrderException(false, "Purchase order not found"));
        if (order.getAgreedTotal() != null || order.getCurrency() != null) {
            throw new OrderException(true, "Purchase order pricing is already recorded");
        }
        order.recordPricing(input.agreedTotal(), input.currency());
    }

    public List<OrderView> list(UUID companyId) {
        return orders.findAllByCompanyIdOrderByCreatedAtDescIdAsc(companyId).stream()
                .map(PurchaseOrderService::view).toList();
    }

    private static OrderView view(PurchaseOrder order) {
        return new OrderView(order.getId(), order.getRequestId(), order.getSupplierName(),
                order.getItemName(), order.getQuantity(), order.getAgreedTotal(), order.getCurrency(), order.getCreatedAt());
    }
}
