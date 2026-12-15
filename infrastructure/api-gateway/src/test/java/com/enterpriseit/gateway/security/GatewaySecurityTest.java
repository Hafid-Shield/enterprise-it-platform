package com.enterpriseit.gateway.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import reactor.core.publisher.Mono;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import org.springframework.context.ApplicationContext;
import java.util.List;

import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockOidcLogin;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.springSecurity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.config.name=gateway-security-test", "spring.cloud.config.enabled=false", "eureka.client.enabled=false",
        "enterprise.identity.issuer=http://localhost:8180/realms/enterprise-it",
        "enterprise.identity.backchannel=http://localhost:8180/realms/enterprise-it"
})
@AutoConfigureWebTestClient
class GatewaySecurityTest {
    @Autowired
    WebTestClient client;

    @Autowired
    ApplicationContext context;

    @MockitoBean
    EmployeeActivity activity;

    @BeforeEach
    void activeEmployeesByDefault() {
        when(activity.isActive(any())).thenReturn(Mono.just(true));
    }

    @Test
    void inactiveEmployeeCannotUseAnExistingSession() {
        when(activity.isActive(any())).thenReturn(Mono.just(false));
        WebTestClient.bindToApplicationContext(context).apply(springSecurity()).configureClient().build()
                .mutateWith(mockOidcLogin().idToken(builder -> builder
                        .claim("company_id", "10000000-0000-4000-8000-000000000001")
                        .claim("employee_id", "30000000-0000-4000-8000-000000000005")
                        .claim("app_roles", List.of("finance"))))
                .get().uri("/session").exchange().expectStatus().isForbidden();
    }

    @Test
    void signedInSessionExposesCompanyRoleAndCsrfToken() {
        WebTestClient.bindToApplicationContext(context).apply(springSecurity()).configureClient().build()
                .mutateWith(mockOidcLogin().idToken(builder -> builder
                        .claim("company_id", "10000000-0000-4000-8000-000000000001")
                        .claim("employee_id", "30000000-0000-4000-8000-000000000005")
                        .claim("app_roles", List.of("finance"))))
                .get().uri("/session").exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.companyId").isEqualTo("10000000-0000-4000-8000-000000000001")
                .jsonPath("$.roles[0]").isEqualTo("finance")
                .jsonPath("$.csrfToken").isNotEmpty();
    }

    @Test
    void businessApiAndSessionRequireSignIn() {
        client.get().uri("/api/invoices").exchange().expectStatus().isUnauthorized();
        client.get().uri("/session").exchange().expectStatus().isUnauthorized();
    }

    @Test
    void loginRedirectUsesKeycloakAndPkce() {
        client.get().uri("/oauth2/authorization/keycloak").exchange().expectStatus().is3xxRedirection()
                .expectHeader().value("Location", location -> assertThat(location)
                        .startsWith("http://localhost:8180/realms/enterprise-it/protocol/openid-connect/auth?")
                        .contains("client_id=enterprise-it-gateway", "response_type=code", "code_challenge_method=S256"));
    }

    @Test
    void bogusBearerTokenIsRejected() {
        client.get().uri("/api/invoices").headers(headers -> headers.setBearerAuth("not-a-token"))
                .exchange().expectStatus().isUnauthorized();
    }
}
