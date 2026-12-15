package com.enterpriseit.gateway.security;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.http.HttpMethod;
import org.springframework.util.MultiValueMap;

final class TenantPolicy {
    private static final String ADMIN = "company-admin";
    private static final String EMPLOYEE = "employee";
    private static final String TECH = "technician";
    private static final String HR = "hr";
    private static final String BUYER = "purchasing";
    private static final String FINANCE = "finance";
    private static final String AUDITOR = "auditor";
    private static final String ID = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";

    private static final List<Rule> RULES = List.of(
            rule("GET", "/api/companies/(" + ID + ")", Scope.PATH, null, ADMIN, EMPLOYEE, TECH, BUYER, FINANCE, AUDITOR, HR),
            rule("POST", "/api/companies/(" + ID + ")/departments", Scope.PATH, null, ADMIN, HR),
            rule("GET", "/api/companies/(" + ID + ")/departments", Scope.PATH, null, ADMIN, HR),
            rule("GET", "/api/companies/(" + ID + ")/technicians", Scope.PATH, null, ADMIN),
            rule("GET", "/api/employees", Scope.QUERY, null, ADMIN, HR),
            rule("POST", "/api/employees", Scope.BODY, null, ADMIN, HR),
            rule("PUT", "/api/employees/" + ID + "(?:/department|/deactivation)?", Scope.QUERY, null, ADMIN, HR),
            rule("GET", "/api/equipment", Scope.QUERY, null, ADMIN),
            rule("GET", "/api/equipment/mine", Scope.INBOX, null, ADMIN, EMPLOYEE, TECH, BUYER, FINANCE, AUDITOR, HR),
            rule("POST", "/api/equipment", Scope.BODY, null, ADMIN),
            rule("GET", "/api/equipment/" + ID + "/history", Scope.QUERY, null, ADMIN),
            rule("PUT", "/api/equipment/" + ID + "/assignment", Scope.QUERY, null, ADMIN),
            rule("DELETE", "/api/equipment/" + ID + "/assignment", Scope.QUERY, null, ADMIN),
            rule("GET", "/api/software-requests", Scope.QUERY, null, ADMIN),
            rule("GET", "/api/software-requests/mine", Scope.INBOX, null, ADMIN, EMPLOYEE, TECH, BUYER, FINANCE, AUDITOR, HR),
            rule("POST", "/api/software-requests", Scope.BODY, "employeeId", ADMIN, EMPLOYEE, TECH, BUYER, FINANCE, AUDITOR, HR),
            rule("PUT", "/api/software-requests/" + ID + "/decision", Scope.QUERY, "reviewerId", ADMIN),
            rule("PUT", "/api/software-requests/" + ID + "/access", Scope.QUERY, "actorId", ADMIN),
            rule("GET", "/api/support-tickets", Scope.QUERY, null, ADMIN),
            rule("GET", "/api/support-tickets/mine", Scope.INBOX, null, ADMIN, EMPLOYEE, TECH, BUYER, FINANCE, AUDITOR, HR),
            rule("GET", "/api/support-tickets/assigned", Scope.INBOX, null, TECH),
            rule("POST", "/api/support-tickets", Scope.BODY, "reporterId", ADMIN, EMPLOYEE, TECH, BUYER, FINANCE, AUDITOR, HR),
            rule("PUT", "/api/support-tickets/" + ID + "/assignment", Scope.QUERY, null, ADMIN),
            rule("PUT", "/api/support-tickets/" + ID + "/repair", Scope.QUERY, "technicianId", ADMIN, TECH),
            rule("GET", "/api/purchase-requests", Scope.QUERY, null, ADMIN, BUYER),
            rule("GET", "/api/purchase-requests/mine", Scope.INBOX, null, ADMIN, EMPLOYEE, TECH, BUYER, FINANCE, AUDITOR, HR),
            rule("POST", "/api/purchase-requests", Scope.BODY, "employeeId", ADMIN, EMPLOYEE, TECH, BUYER, FINANCE, AUDITOR, HR),
            rule("PUT", "/api/purchase-requests/" + ID + "/decision", Scope.QUERY, "reviewerId", ADMIN, BUYER),
            rule("GET", "/api/purchase-orders", Scope.QUERY, null, ADMIN, BUYER, FINANCE),
            rule("POST", "/api/purchase-orders", Scope.BODY, null, ADMIN, BUYER),
            rule("PUT", "/api/purchase-orders/" + ID + "/pricing", Scope.QUERY, null, ADMIN, BUYER),
            rule("GET", "/api/suppliers", Scope.QUERY, null, ADMIN, BUYER, FINANCE),
            rule("POST", "/api/suppliers", Scope.BODY, null, ADMIN, BUYER),
            rule("GET", "/api/suppliers/" + ID + "/orders", Scope.QUERY, null, ADMIN, BUYER, FINANCE),
            rule("GET", "/api/supplier-deliveries", Scope.QUERY, null, ADMIN, BUYER),
            rule("POST", "/api/supplier-deliveries", Scope.BODY, null, ADMIN, BUYER),
            rule("GET", "/api/invoices(?:/" + ID + "/pdf)?", Scope.QUERY, null, ADMIN, FINANCE),
            rule("POST", "/api/invoices", Scope.BODY, null, ADMIN, FINANCE),
            rule("PUT", "/api/invoices/" + ID + "/(approval|payment)", Scope.QUERY, null, ADMIN, FINANCE),
            rule("GET", "/api/documents(?:/" + ID + "/content)?", Scope.QUERY, null, ADMIN, TECH, BUYER, FINANCE, AUDITOR),
            rule("POST", "/api/documents", Scope.BODY, null, ADMIN, TECH, BUYER, FINANCE),
            rule("GET", "/api/notifications", Scope.INBOX, null, ADMIN, EMPLOYEE, TECH, BUYER, FINANCE, AUDITOR, HR),
            rule("PUT", "/api/notifications/" + ID + "/read", Scope.INBOX, null, ADMIN, EMPLOYEE, TECH, BUYER, FINANCE, AUDITOR, HR),
            rule("POST", "/api/notifications", Scope.BODY, null, ADMIN),
            rule("GET", "/api/audit-events", Scope.QUERY, null, ADMIN, AUDITOR)
    );

    private static Rule rule(String method, String path, Scope scope, String actorField, String... roles) {
        return new Rule(HttpMethod.valueOf(method), Pattern.compile(path), scope, actorField, Set.of(roles));
    }

    static Rule authorize(HttpMethod method, String path, MultiValueMap<String, String> query, Identity identity) {
        if (identity == null || path == null) {
            return null;
        }
        for (Rule rule : RULES) {
            var match = rule.path().matcher(path);
            if (method != rule.method() || !match.matches()
                    || rule.roles().stream().noneMatch(identity.roles()::contains)) {
                continue;
            }
            boolean inbox = rule.scope() == Scope.INBOX;
            boolean queryAllowed = query.keySet().stream().allMatch(key ->
                    ((inbox || rule.scope() == Scope.QUERY) && key.equals("companyId"))
                            || (inbox && key.equals("employeeId")));
            if (!queryAllowed) {
                return null;
            }
            boolean scopeMatches = switch (rule.scope()) {
                case PATH -> identity.companyId().equals(match.group(1));
                case QUERY -> singleEquals(query, "companyId", identity.companyId());
                case INBOX -> singleEquals(query, "companyId", identity.companyId())
                        && singleEquals(query, "employeeId", identity.employeeId());
                case BODY -> true;
            };
            return scopeMatches ? rule : null;
        }
        return null;
    }

    private static boolean singleEquals(MultiValueMap<String, String> query, String key, String expected) {
        return List.of(expected).equals(query.get(key));
    }

    enum Scope { PATH, QUERY, BODY, INBOX }

    record Rule(HttpMethod method, Pattern path, Scope scope, String actorField, Set<String> roles) {
        boolean checksBody() {
            return scope == Scope.BODY || actorField != null;
        }
    }

    record Identity(String companyId, String employeeId, Set<String> roles) {
        static Identity from(Map<String, Object> claims) {
            Object company = claims.get("company_id");
            Object employee = claims.get("employee_id");
            if (!(company instanceof String companyId) || !(employee instanceof String employeeId)
                    || !canonicalUuid(companyId) || !canonicalUuid(employeeId)) {
                return null;
            }
            Object roles = claims.get("app_roles");
            if (!(roles instanceof List<?> list)) {
                return null;
            }
            Set<String> knownRoles = list.stream().filter(String.class::isInstance)
                    .map(String.class::cast).collect(Collectors.toUnmodifiableSet());
            return knownRoles.isEmpty() ? null : new Identity(companyId, employeeId, knownRoles);
        }

        private static boolean canonicalUuid(String value) {
            try {
                return UUID.fromString(value).toString().equals(value);
            } catch (IllegalArgumentException exception) {
                return false;
            }
        }
    }
}
