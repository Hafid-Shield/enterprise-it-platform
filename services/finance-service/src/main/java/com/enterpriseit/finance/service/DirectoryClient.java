package com.enterpriseit.finance.service;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
class DirectoryClient {
    private final RestClient purchasing;

    DirectoryClient(RestClient.Builder builder, @Value("${purchasing-service.url}") String purchasingUrl) {
        var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        var factory = new JdkClientHttpRequestFactory(client);
        factory.setReadTimeout(Duration.ofSeconds(5));
        purchasing = builder.clone().requestFactory(factory).baseUrl(purchasingUrl).build();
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

    record Order(UUID id, String supplierName) {}

}
