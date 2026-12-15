package com.enterpriseit.company.service;

import com.enterpriseit.company.dao.Employee;
import com.enterpriseit.company.repository.EmployeeRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
class KeycloakDeactivation {
    private static final Logger log = LoggerFactory.getLogger(KeycloakDeactivation.class);
    private static final String USERS = "/admin/realms/{realm}/users";
    private final EmployeeRepository employees;
    private final RestClient keycloak;
    private final String realm;
    private final String clientId;
    private final String clientSecret;

    KeycloakDeactivation(EmployeeRepository employees, RestClient.Builder builder,
                         @Value("${enterprise.keycloak.url}") String url,
                         @Value("${enterprise.keycloak.realm}") String realm,
                         @Value("${enterprise.keycloak.client-id}") String clientId,
                         @Value("${enterprise.keycloak.client-secret}") String clientSecret) {
        this.employees = employees;
        this.realm = realm;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(5));
        keycloak = builder.requestFactory(factory).baseUrl(url).build();
    }

    @Scheduled(fixedDelayString = "${enterprise.keycloak.poll-ms:5000}")
    void synchronize() {
        if (clientSecret.isBlank()) {
            return;
        }
        var due = employees.findTop20ByActiveFalseAndKeycloakSyncedFalseAndKeycloakRetryAtLessThanEqualOrderByKeycloakRetryAtAsc(
                OffsetDateTime.now());
        if (due.isEmpty()) {
            return;
        }
        String token;
        try {
            token = accessToken();
        } catch (RestClientException failure) {
            due.forEach(employee -> retry(employee, failure));
            return;
        }
        for (Employee employee : due) {
            try {
                disableAccounts(employee, token);
                employees.markKeycloakSynced(employee.getId());
            } catch (RestClientException failure) {
                retry(employee, failure);
            }
        }
    }

    private void retry(Employee employee, RestClientException failure) {
        employees.retryKeycloak(employee.getId(), OffsetDateTime.now().plusSeconds(30));
        log.warn("Keycloak deactivation will retry for employee {} ({})",
                employee.getId(), failure.getClass().getSimpleName());
    }

    private String accessToken() {
        var body = new LinkedMultiValueMap<String, String>();
        body.add("grant_type", "client_credentials");
        body.add("client_id", clientId);
        body.add("client_secret", clientSecret);
        JsonNode result = keycloak.post().uri("/realms/{realm}/protocol/openid-connect/token", realm)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(body).retrieve().body(JsonNode.class);
        if (result == null || !result.path("access_token").isTextual()) {
            throw new RestClientException("Keycloak returned no access token");
        }
        return result.path("access_token").asText();
    }

    private void disableAccounts(Employee employee, String token) {
        String companyId = employee.getCompanyId().toString();
        String employeeId = employee.getId().toString();
        JsonNode[] accounts = keycloak.get().uri(USERS + "?q={query}&briefRepresentation=false&max=2",
                        realm, "company_id:" + companyId + " employee_id:" + employeeId)
                .headers(headers -> headers.setBearerAuth(token)).retrieve().body(JsonNode[].class);
        if (accounts == null || accounts.length > 1) {
            throw new RestClientException("Keycloak employee account mapping is ambiguous");
        }
        if (accounts.length == 0) {
            return;
        }
        JsonNode attributes = accounts[0].path("attributes");
        if (!matches(attributes, "company_id", companyId) || !matches(attributes, "employee_id", employeeId)
                || !(accounts[0] instanceof ObjectNode account)) {
            throw new RestClientException("Keycloak employee account mapping did not match");
        }
        UUID keycloakId = UUID.fromString(account.path("id").asText());
        if (account.path("enabled").asBoolean()) {
            account.put("enabled", false);
            keycloak.put().uri(USERS + "/{id}", realm, keycloakId)
                    .headers(headers -> headers.setBearerAuth(token)).body(account).retrieve().toBodilessEntity();
        }
        keycloak.post().uri(USERS + "/{id}/logout", realm, keycloakId)
                .headers(headers -> headers.setBearerAuth(token)).retrieve().toBodilessEntity();
    }

    private static boolean matches(JsonNode attributes, String key, String value) {
        JsonNode values = attributes.path(key);
        return values.isArray() && values.size() == 1 && value.equals(values.path(0).asText());
    }
}
