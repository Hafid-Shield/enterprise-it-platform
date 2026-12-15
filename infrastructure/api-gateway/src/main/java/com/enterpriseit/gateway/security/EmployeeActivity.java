package com.enterpriseit.gateway.security;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

@Component
final class EmployeeActivity {
    private final WebClient directory;

    EmployeeActivity(WebClient.Builder builder, @Value("${enterprise.company-url}") String url) {
        directory = builder.baseUrl(url).build();
    }

    Mono<Boolean> isActive(TenantPolicy.Identity identity) {
        return directory.get().uri("/api/companies/{companyId}/employees/{employeeId}/activity",
                        identity.companyId(), identity.employeeId())
                .exchangeToMono(response -> {
                    if (response.statusCode().value() == 404) {
                        return Mono.just(false);
                    }
                    if (response.statusCode().is2xxSuccessful()) {
                        return response.bodyToMono(Boolean.class);
                    }
                    return response.createError();
                })
                .defaultIfEmpty(false)
                .timeout(Duration.ofSeconds(3))
                .onErrorMap(error -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Employee directory unavailable"));
    }
}
