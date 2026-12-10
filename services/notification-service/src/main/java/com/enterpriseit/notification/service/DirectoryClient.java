package com.enterpriseit.notification.service;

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

    DirectoryClient(RestClient.Builder builder, @Value("${company-service.url}") String companyUrl) {
        var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        var factory = new JdkClientHttpRequestFactory(client);
        factory.setReadTimeout(Duration.ofSeconds(5));
        company = builder.clone().requestFactory(factory).baseUrl(companyUrl).build();
    }

    void requireEmployee(UUID companyId, UUID employeeId) {
        verify("/api/companies/{companyId}/employees/{employeeId}", companyId, employeeId);
    }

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
