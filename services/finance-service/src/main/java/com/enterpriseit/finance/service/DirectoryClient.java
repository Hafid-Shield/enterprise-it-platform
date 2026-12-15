package com.enterpriseit.finance.service;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;

import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
class DirectoryClient {
    private final RestClient purchasing;
    private final RestClient supplier;

    DirectoryClient(RestClient.Builder builder, @Value("${purchasing-service.url}") String purchasingUrl,
                    @Value("${supplier-service.url}") String supplierUrl) {
        var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        var factory = new JdkClientHttpRequestFactory(client);
        factory.setReadTimeout(Duration.ofSeconds(5));
        purchasing = builder.clone().requestFactory(factory).baseUrl(purchasingUrl).build();
        supplier = builder.clone().requestFactory(factory).baseUrl(supplierUrl).build();
    }


    Order requireOrder(UUID companyId, UUID orderId) {
        Order[] orders;
        try {
            orders = purchasing.get().uri("/api/purchase-orders?companyId={companyId}", companyId)
                    .retrieve().body(Order[].class);
        } catch (RestClientException exception) {
            throw new ServiceFailure(ServiceFailure.Kind.UNAVAILABLE, "Purchasing service unavailable");
        }
        if (orders != null) {
            for (Order order : orders) {
                if (orderId.equals(order.id())) {
                    return order;
                }
            }
        }
        throw new ServiceFailure(ServiceFailure.Kind.NOT_FOUND, "Purchase order not found in this company");
    }

    boolean hasDeliveredOrder(UUID companyId, UUID orderId) {
        Delivery[] deliveries;
        try {
            deliveries = supplier.get().uri("/api/supplier-deliveries?companyId={companyId}", companyId)
                    .retrieve().body(Delivery[].class);
        } catch (RestClientException exception) {
            throw new ServiceFailure(ServiceFailure.Kind.UNAVAILABLE, "Supplier service unavailable");
        }
        if (deliveries != null) {
            for (Delivery delivery : deliveries) {
                if (orderId.equals(delivery.orderId()) && "DELIVERED".equals(delivery.status())) {
                    return true;
                }
            }
        }
        return false;
    }

    record Order(UUID id, BigDecimal agreedTotal, String currency) {}
    record Delivery(UUID orderId, String status) {}

}
