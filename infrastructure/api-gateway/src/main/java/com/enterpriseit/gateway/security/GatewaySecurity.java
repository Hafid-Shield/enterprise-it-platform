package com.enterpriseit.gateway.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.client.oidc.web.server.logout.OidcClientInitiatedServerLogoutSuccessHandler;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.InMemoryReactiveClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.ReactiveClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.authentication.HttpStatusServerEntryPoint;
import org.springframework.security.web.server.authentication.RedirectServerAuthenticationSuccessHandler;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import org.springframework.security.web.server.csrf.WebSessionServerCsrfTokenRepository;
import org.springframework.security.web.server.util.matcher.AndServerWebExchangeMatcher;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatcher;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatchers;

@Configuration
@EnableWebFluxSecurity
class GatewaySecurity {
    private static final String CLIENT_ID = "enterprise-it-gateway";

    @Bean
    ReactiveClientRegistrationRepository clients(@Value("${enterprise.identity.issuer}") String issuer,
                                                 @Value("${enterprise.identity.backchannel}") String backchannel) {
        return new InMemoryReactiveClientRegistrationRepository(ClientRegistration.withRegistrationId("keycloak")
                .clientId(CLIENT_ID)
                .clientAuthenticationMethod(ClientAuthenticationMethod.NONE)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                .scope("openid", "profile")
                .issuerUri(issuer)
                .authorizationUri(issuer + "/protocol/openid-connect/auth")
                .tokenUri(backchannel + "/protocol/openid-connect/token")
                .jwkSetUri(backchannel + "/protocol/openid-connect/certs")
                .providerConfigurationMetadata(Map.of("end_session_endpoint", issuer + "/protocol/openid-connect/logout"))
                .clientName("Enterprise IT")
                .build());
    }

    @Bean
    ReactiveJwtDecoder jwtDecoder(@Value("${enterprise.identity.issuer}") String issuer,
                                  @Value("${enterprise.identity.backchannel}") String backchannel) {
        var decoder = NimbusReactiveJwtDecoder.withJwkSetUri(backchannel + "/protocol/openid-connect/certs").build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(issuer),
                token -> token.getAudience() != null && token.getAudience().contains(CLIENT_ID)
                        && "Bearer".equals(token.getClaimAsString("typ"))
                        ? OAuth2TokenValidatorResult.success()
                        : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Wrong token type or audience", null))));
        return decoder;
    }

    @Bean
    @Order(0)
    SecurityWebFilterChain bearerApi(ServerHttpSecurity http, ReactiveJwtDecoder decoder, ObjectMapper mapper, EmployeeActivity activity) {
        var hasBearer = (ServerWebExchangeMatcher) exchange -> {
            String authorization = exchange.getRequest().getHeaders().getFirst("Authorization");
            return authorization != null && authorization.regionMatches(true, 0, "Bearer ", 0, 7)
                    ? ServerWebExchangeMatcher.MatchResult.match()
                    : ServerWebExchangeMatcher.MatchResult.notMatch();
        };
        return http.securityMatcher(new AndServerWebExchangeMatcher(
                        ServerWebExchangeMatchers.pathMatchers("/api/**"), hasBearer))
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchanges -> exchanges.anyExchange().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtDecoder(decoder)))
                .addFilterAfter(new TenantAuthorizationFilter(mapper, activity), SecurityWebFiltersOrder.AUTHORIZATION)
                .build();
    }

    @Bean
    @Order(1)
    SecurityWebFilterChain browser(ServerHttpSecurity http, ReactiveClientRegistrationRepository clients,
                                   ObjectMapper mapper, EmployeeActivity activity) {
        var logout = new OidcClientInitiatedServerLogoutSuccessHandler(clients);
        logout.setPostLogoutRedirectUri("{baseUrl}/");
        var csrfTokens = new WebSessionServerCsrfTokenRepository();
        var redirect = new RedirectServerAuthenticationSuccessHandler("/");
        return http.csrf(csrf -> csrf.csrfTokenRepository(csrfTokens))
                .authorizeExchange(exchanges -> exchanges
                        .pathMatchers("/", "/index.html", "/ui/*", "/oauth2/authorization/keycloak",
                                "/login/oauth2/code/keycloak").permitAll()
                        .anyExchange().authenticated())
                .exceptionHandling(errors -> errors.authenticationEntryPoint(new HttpStatusServerEntryPoint(HttpStatus.UNAUTHORIZED)))
                .oauth2Login(login -> login.clientRegistrationRepository(clients)
                        .authenticationSuccessHandler((exchange, authentication) ->
                                csrfTokens.generateToken(exchange.getExchange())
                                        .flatMap(token -> csrfTokens.saveToken(exchange.getExchange(), token))
                                        .then(redirect.onAuthenticationSuccess(exchange, authentication))))
                .logout(config -> config.logoutSuccessHandler(logout))
                .addFilterAfter(new TenantAuthorizationFilter(mapper, activity), SecurityWebFiltersOrder.AUTHORIZATION)
                .build();
    }
}
