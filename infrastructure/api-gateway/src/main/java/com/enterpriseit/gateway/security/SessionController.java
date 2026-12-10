package com.enterpriseit.gateway.security;

import java.util.Set;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.server.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@RestController
class SessionController {
    @GetMapping("/session")
    Mono<ResponseEntity<Session>> session(Authentication principal, ServerWebExchange exchange) {
        var identity = TenantAuthorizationFilter.identity(principal);
        if (identity == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        Mono<CsrfToken> csrf = exchange.getRequiredAttribute(CsrfToken.class.getName());
        return csrf.map(token -> ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new Session(username(principal), identity.companyId(), identity.employeeId(), identity.roles(),
                        token.getHeaderName(), token.getToken())));
    }

    private static String username(Authentication principal) {
        if (principal.getPrincipal() instanceof org.springframework.security.oauth2.core.oidc.user.OidcUser user
                && user.getPreferredUsername() != null) {
            return user.getPreferredUsername();
        }
        return principal.getName();
    }

    record Session(String username, String companyId, String employeeId, Set<String> roles,
                   String csrfHeader, String csrfToken) {}
}
