package com.enterpriseit.gateway.security;

import org.junit.jupiter.api.Test;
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
