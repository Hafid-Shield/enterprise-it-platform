package com.enterpriseit.gateway.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import static org.assertj.core.api.Assertions.assertThat;

class TenantAuthorizationFilterTest {
    private static final String ALPHA = "10000000-0000-4000-8000-000000000001";
    private static final String BETA = "10000000-0000-4000-8000-000000000002";
    private static final String EMPLOYEE = "30000000-0000-4000-8000-000000000002";
    private static final String OTHER = "30000000-0000-4000-8000-000000000003";
    private final TenantAuthorizationFilter filter = new TenantAuthorizationFilter(new ObjectMapper(), activeDirectory());

    private static EmployeeActivity activeDirectory() {
        var directory = org.mockito.Mockito.mock(EmployeeActivity.class);
        org.mockito.Mockito.when(directory.isActive(org.mockito.ArgumentMatchers.any()))
                .thenReturn(reactor.core.publisher.Mono.just(true));
        return directory;
    }

    @Test
    void financeCanAccessOwnCompanyInvoices() {
        assertForwarded(MockServerHttpRequest.get("/api/invoices?companyId=" + ALPHA).build(), "finance");
    }

    @Test
    void financeCannotReadAnotherCompanyInvoices() {
        assertBlocked(MockServerHttpRequest.get("/api/invoices?companyId=" + BETA).build(),
                "finance", HttpStatus.FORBIDDEN);
    }

    @Test
    void employeeCannotApproveOrReadFinanceRecords() {
        assertBlocked(MockServerHttpRequest.put("/api/invoices/" + OTHER + "/approval?companyId=" + ALPHA).build(),
                "employee", HttpStatus.FORBIDDEN);
        assertBlocked(MockServerHttpRequest.get("/api/invoices?companyId=" + ALPHA).build(),
                "employee", HttpStatus.FORBIDDEN);
    }

    @Test
    void employeeCanSubmitOnlyTheirOwnRequest() {
        assertForwarded(report(ALPHA, EMPLOYEE), "employee");
        assertBlocked(report(BETA, EMPLOYEE), "employee", HttpStatus.FORBIDDEN);
        assertBlocked(report(ALPHA, OTHER), "employee", HttpStatus.FORBIDDEN);
    }

    @Test
    void rejectsDuplicateCompanyFieldsAndParameters() {
        assertBlocked(MockServerHttpRequest.post("/api/support-tickets").contentType(MediaType.APPLICATION_JSON)
                .body("{\"companyId\":\"" + ALPHA + "\",\"companyId\":\"" + BETA + "\",\"reporterId\":\"" + EMPLOYEE + "\"}"),
                "employee", HttpStatus.BAD_REQUEST);
        assertBlocked(MockServerHttpRequest.get("/api/invoices?companyId=" + ALPHA + "&companyId=" + BETA).build(),
                "finance", HttpStatus.FORBIDDEN);
    }

    @Test
    void signedEmployeeCanOnlyReadTheirOwnInbox() {
        assertForwarded(MockServerHttpRequest.get("/api/notifications?companyId=" + ALPHA + "&employeeId=" + EMPLOYEE).build(),
                "employee");
        assertBlocked(MockServerHttpRequest.get("/api/notifications?companyId=" + ALPHA + "&employeeId=" + OTHER).build(),
                "company-admin", HttpStatus.FORBIDDEN);
    }

    @Test
    void deniesUnknownRoutesAndAlternatePathSpellings() {
        assertBlocked(MockServerHttpRequest.get("/api/invoices/?companyId=" + ALPHA).build(),
                "finance", HttpStatus.FORBIDDEN);
        assertBlocked(MockServerHttpRequest.get("/api;matrix/invoices?companyId=" + ALPHA).build(),
                "finance", HttpStatus.FORBIDDEN);
        assertBlocked(MockServerHttpRequest.post("/api/companies").build(),
                "company-admin", HttpStatus.FORBIDDEN);
    }

    @Test
    void rejectsMissingIdentityClaims() {
        assertThat(TenantPolicy.Identity.from(Map.of("app_roles", List.of("company-admin")))).isNull();
    }

    @Test
    void hrCanManageEmployeesButCannotApprovePurchases() {
        assertForwarded(MockServerHttpRequest.get("/api/employees?companyId=" + ALPHA).build(), "hr");
        assertBlocked(MockServerHttpRequest.put("/api/purchase-requests/" + OTHER + "/decision?companyId=" + ALPHA).build(),
                "hr", HttpStatus.FORBIDDEN);
    }

    @Test
    void purchaseHistoryIsLimitedToTheSignedInEmployee() {
        assertForwarded(MockServerHttpRequest.get("/api/purchase-requests/mine?companyId=" + ALPHA + "&employeeId=" + EMPLOYEE)
                .build(), "employee");
        assertBlocked(MockServerHttpRequest.get("/api/purchase-requests/mine?companyId=" + ALPHA + "&employeeId=" + OTHER)
                .build(), "employee", HttpStatus.FORBIDDEN);
        assertBlocked(MockServerHttpRequest.get("/api/purchase-requests/mine?companyId=" + BETA + "&employeeId=" + EMPLOYEE)
                .build(), "employee", HttpStatus.FORBIDDEN);
    }

    @Test
    void technicianAccessIsLimitedToTheirOwnAssignedTickets() {
        assertForwarded(MockServerHttpRequest.get("/api/support-tickets/assigned?companyId=" + ALPHA
                + "&employeeId=" + EMPLOYEE).build(), "technician");
        assertBlocked(MockServerHttpRequest.get("/api/support-tickets/assigned?companyId=" + ALPHA
                + "&employeeId=" + OTHER).build(), "technician", HttpStatus.FORBIDDEN);
        assertBlocked(MockServerHttpRequest.get("/api/employees?companyId=" + ALPHA).build(),
                "technician", HttpStatus.FORBIDDEN);
        assertBlocked(MockServerHttpRequest.get("/api/support-tickets?companyId=" + ALPHA).build(),
                "technician", HttpStatus.FORBIDDEN);
        assertBlocked(MockServerHttpRequest.get("/api/companies/" + ALPHA + "/support-reporters/" + OTHER).build(),
                "technician", HttpStatus.FORBIDDEN);
    }

    private MockServerHttpRequest report(String companyId, String actorId) {
        return MockServerHttpRequest.post("/api/support-tickets").contentType(MediaType.APPLICATION_JSON)
                .body("{\"companyId\":\"" + companyId + "\",\"reporterId\":\"" + actorId + "\"}");
    }

    private void assertForwarded(MockServerHttpRequest request, String role) {
        AtomicBoolean forwarded = new AtomicBoolean();
        filter.filter(exchange(request, role), checked -> {
            forwarded.set(true);
            return Mono.empty();
        }).block();
        assertThat(forwarded).isTrue();
    }

    private void assertBlocked(MockServerHttpRequest request, String role, HttpStatus status) {
        ServerWebExchange exchange = exchange(request, role);
        filter.filter(exchange, checked -> Mono.error(new AssertionError("Request was forwarded"))).block();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(status);
    }

    private ServerWebExchange exchange(MockServerHttpRequest request, String role) {
        Jwt token = Jwt.withTokenValue("verified-in-test").header("alg", "RS256").subject(EMPLOYEE)
                .claim("company_id", ALPHA).claim("employee_id", EMPLOYEE)
                .claim("app_roles", List.of(role)).build();
        return MockServerWebExchange.from(request).mutate().principal(Mono.just(new JwtAuthenticationToken(token, List.of()))).build();
    }
}
