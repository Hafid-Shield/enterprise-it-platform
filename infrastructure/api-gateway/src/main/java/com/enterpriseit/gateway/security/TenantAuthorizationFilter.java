package com.enterpriseit.gateway.security;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.Map;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferLimitException;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

final class TenantAuthorizationFilter implements WebFilter {
    private static final int MAX_BODY_BYTES = 1_500_000;
    private static final java.util.regex.Pattern UI_ASSET =
            java.util.regex.Pattern.compile("/ui/[A-Za-z0-9][A-Za-z0-9._-]*\\.(js|css)");
    private final ObjectMapper strictJson;

    private final EmployeeActivity activity;

    TenantAuthorizationFilter(ObjectMapper mapper, EmployeeActivity activity) {
        this.activity = activity;
        strictJson = mapper.copy()
                .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        var request = exchange.getRequest();
        String rawPath = request.getURI().getRawPath();
        if (UI_ASSET.matcher(rawPath).matches() || java.util.Set.of("/", "/index.html",
                "/oauth2/authorization/keycloak", "/login/oauth2/code/keycloak", "/logout").contains(rawPath)) {
            return chain.filter(exchange);
        }
        return exchange.getPrincipal().ofType(Authentication.class)
                .flatMap(authentication -> Mono.justOrEmpty(identity(authentication)))
                .flatMap(identity -> activity.isActive(identity).flatMap(active -> {
                    if (!active) {
                        return Mono.just(new CheckedRequest(null, HttpStatus.FORBIDDEN));
                    }
                    if ("/session".equals(rawPath)) {
                        return Mono.just(new CheckedRequest(exchange, null));
                    }
                    var rule = TenantPolicy.authorize(request.getMethod(), request.getURI().getRawPath(),
                            request.getQueryParams(), identity);
                    if (rule == null) {
                        return Mono.just(new CheckedRequest(null, HttpStatus.FORBIDDEN));
                    }
                    if (!rule.checksBody()) {
                        return Mono.just(new CheckedRequest(exchange, null));
                    }
                    MediaType contentType = request.getHeaders().getContentType();
                    if (contentType == null || !MediaType.APPLICATION_JSON.isCompatibleWith(contentType)) {
                        return Mono.just(new CheckedRequest(null, HttpStatus.UNSUPPORTED_MEDIA_TYPE));
                    }
                    return DataBufferUtils.join(request.getBody(), MAX_BODY_BYTES)
                            .map(buffer -> checkBody(exchange, buffer, identity, rule))
                            .defaultIfEmpty(new CheckedRequest(null, HttpStatus.BAD_REQUEST))
                            .onErrorResume(DataBufferLimitException.class, ignored ->
                                    Mono.just(new CheckedRequest(null, HttpStatus.PAYLOAD_TOO_LARGE)));
                }))
                .defaultIfEmpty(new CheckedRequest(null, HttpStatus.FORBIDDEN))
                .flatMap(checked -> {
                    if (checked.status() == null) {
                        return chain.filter(checked.exchange());
                    }
                    exchange.getResponse().setStatusCode(checked.status());
                    return exchange.getResponse().setComplete();
                });
    }

    static TenantPolicy.Identity identity(Authentication authentication) {
        if (!authentication.isAuthenticated()) {
            return null;
        }
        Map<String, Object> claims;
        if (authentication instanceof JwtAuthenticationToken jwt) {
            claims = jwt.getTokenAttributes();
        } else if (authentication instanceof OAuth2AuthenticationToken oauth
                && oauth.getPrincipal() instanceof OidcUser user) {
            claims = user.getIdToken().getClaims();
        } else {
            return null;
        }
        return TenantPolicy.Identity.from(claims);
    }

    private CheckedRequest checkBody(ServerWebExchange exchange, DataBuffer buffer,
                                     TenantPolicy.Identity identity, TenantPolicy.Rule rule) {
        byte[] bytes;
        try {
            bytes = new byte[buffer.readableByteCount()];
            buffer.read(bytes);
        } finally {
            DataBufferUtils.release(buffer);
        }

        try {
            JsonNode body = strictJson.readTree(bytes);
            if (body == null || !body.isObject()) {
                return new CheckedRequest(null, HttpStatus.BAD_REQUEST);
            }
            if ((rule.scope() == TenantPolicy.Scope.BODY
                    && !identity.companyId().equals(body.path("companyId").textValue()))
                    || (rule.actorField() != null
                    && !identity.employeeId().equals(body.path(rule.actorField()).textValue()))) {
                return new CheckedRequest(null, HttpStatus.FORBIDDEN);
            }
        } catch (IOException exception) {
            return new CheckedRequest(null, HttpStatus.BAD_REQUEST);
        }

        var decorator = new ServerHttpRequestDecorator(exchange.getRequest()) {
            @Override
            public Flux<DataBuffer> getBody() {
                return Flux.defer(() -> Flux.just(exchange.getResponse().bufferFactory().wrap(bytes)));
            }
        };
        return new CheckedRequest(exchange.mutate().request(decorator).build(), null);
    }

    private record CheckedRequest(ServerWebExchange exchange, HttpStatus status) {}
}
