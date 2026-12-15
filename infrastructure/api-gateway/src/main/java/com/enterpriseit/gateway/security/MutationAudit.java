package com.enterpriseit.gateway.security;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

@Component
final class MutationAudit implements GlobalFilter, Ordered {
    private static final Logger log = LoggerFactory.getLogger(MutationAudit.class);
    private final WebClient audit;

    MutationAudit(WebClient.Builder builder, @Value("${enterprise.audit.url:http://localhost:8090}") String url,
                  @Value("${enterprise.audit.ingest-key:}") String key) {
        audit = builder.baseUrl(url).defaultHeader("X-Audit-Ingest-Key", key).build();
    }

    @Override
    public int getOrder() {
        return 0;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        HttpMethod method = exchange.getRequest().getMethod();
        if (method != HttpMethod.POST && method != HttpMethod.PUT && method != HttpMethod.DELETE) {
            return chain.filter(exchange);
        }
        return chain.filter(exchange).then(Mono.defer(() -> {
            var status = exchange.getResponse().getStatusCode();
            if (status == null || !status.is2xxSuccessful()) {
                return Mono.empty();
            }
            return exchange.getPrincipal().ofType(Authentication.class)
                    .flatMap(authentication -> Mono.justOrEmpty(TenantAuthorizationFilter.identity(authentication)))
                    .flatMap(identity -> publish(event(exchange, identity)));
        }));
    }

    private static Event event(ServerWebExchange exchange, TenantPolicy.Identity identity) {
        var request = exchange.getRequest();
        String[] segments = request.getURI().getPath().split("/");
        String resource = segments[2];
        UUID resourceId = null;
        String operation = request.getMethod().name();
        if ("companies".equals(resource) && segments.length == 5) {
            resource = segments[4];
        } else if (segments.length >= 4) {
            resourceId = UUID.fromString(segments[3]);
            if (segments.length == 5) {
                operation += "_" + segments[4];
            }
        }
        String action = (operation + "_" + resource).toUpperCase(Locale.ROOT).replace('-', '_');
        return new Event(UUID.randomUUID(), UUID.fromString(identity.companyId()),
                UUID.fromString(identity.employeeId()), action, resource, resourceId, OffsetDateTime.now(ZoneOffset.UTC));
    }

    private Mono<Void> publish(Event event) {
        return audit.post().uri("/api/audit-events").bodyValue(event).retrieve().toBodilessEntity()
                .timeout(Duration.ofSeconds(2))
                .retryWhen(Retry.fixedDelay(1, Duration.ofMillis(150)).filter(error ->
                        error instanceof WebClientRequestException
                                || error instanceof java.util.concurrent.TimeoutException
                                || error instanceof WebClientResponseException response && response.getStatusCode().is5xxServerError()))
                .then()
                .onErrorResume(error -> {
                    log.error("Could not store audit event {} ({} by {} in {})",
                            event.id(), event.action(), event.actorId(), event.companyId(), error);
                    return Mono.empty();
                });
    }

    private record Event(UUID id, UUID companyId, UUID actorId, String action, String resourceType,
                         UUID resourceId, OffsetDateTime createdAt) {}
}
