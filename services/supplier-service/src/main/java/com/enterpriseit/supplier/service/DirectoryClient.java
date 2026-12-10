package com.enterpriseit.supplier.service;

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
    private final RestClient company;
    private final RestClient purchasing;

    DirectoryClient(RestClient.Builder builder, @Value("${company-service.url}") String companyUrl,
                    @Value("${purchasing-service.url}") String purchasingUrl) {
        var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        var factory = new JdkClientHttpRequestFactory(client);
        factory.setReadTimeout(Duration.ofSeconds(5));
        company = builder.clone().requestFactory(factory).baseUrl(companyUrl).build();
        purchasing = builder.clone().requestFactory(factory).baseUrl(purchasingUrl).build();
    }

    void requireCompany(UUID companyId) {
        verify("/api/companies/{id}", companyId);
    }

    Order requireOrder(UUID companyId, UUID orderId) {
        return ordersForCompany(companyId).stream().filter(order -> orderId.equals(order.id()))
                .findFirst().orElseThrow(() ->
                        new ServiceFailure(ServiceFailure.Kind.NOT_FOUND, "Purchase order not found in this company"));
    }

    java.util.List<Order> ordersForCompany(UUID companyId) {
        try {
            Order[] orders = purchasing.get().uri("/api/purchase-orders?companyId={companyId}", companyId)
                    .retrieve().body(Order[].class);
            return orders == null ? java.util.List.of() : java.util.List.of(orders);
        } catch (RestClientException exception) {
            throw new ServiceFailure(ServiceFailure.Kind.UNAVAILABLE, "Purchasing service unavailable");
        }
    }

    record Order(UUID id, String supplierName, String itemName, int quantity) {}


    private void verify(String path, Object... ids) {
        try {
            company.get().uri(path, ids).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound exception) {
            throw new ServiceFailure(ServiceFailure.Kind.NOT_FOUND, "Company or employee not found");
        } catch (RestClientException exception) {
            throw new ServiceFailure(ServiceFailure.Kind.UNAVAILABLE, "Company service unavailable");
        }
    }

}
