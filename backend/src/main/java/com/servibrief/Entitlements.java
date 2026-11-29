package com.servibrief;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import static com.servibrief.TenantEntities.BaseEntity;
import static com.servibrief.TenantEntities.RecurringPlan;
import static com.servibrief.TenantEntities.ServiceReport;
import static com.servibrief.TenantEntities.TeamMember;
import static com.servibrief.TenantEntities.AppUser;

@Service
public class Entitlements {
    private final SubscriptionRepository subscriptions;
    private final CurrentTenant tenant;

    public Entitlements(SubscriptionRepository subscriptions, CurrentTenant tenant) {
        this.subscriptions = subscriptions;
        this.tenant = tenant;
    }

    public String currentPlan() {
        return subscriptions.findAllByBusinessIdOrderByIdDesc(tenant.business().getId()).stream()
                .findFirst()
                .map(item -> item.getPlanCode().toUpperCase())
                .orElse("FREE");
    }

    public void require(String feature) {
        if ("EMPLOYEES".equals(feature) || "TEAM_MANAGEMENT".equals(feature)
                || "EMPLOYEE_ACTIVITY".equals(feature) || "COMPANY_REPORTS".equals(feature)) {
            AppUser user = tenant.user();
            if (!"OWNER".equalsIgnoreCase(user.getRole()) && !"ADMIN".equalsIgnoreCase(user.getRole()))
                throw new ApiException(org.springframework.http.HttpStatus.FORBIDDEN, "FORBIDDEN",
                        "This role cannot access the requested resource");
        }
        String plan = currentPlan();
        boolean allowed = switch (feature) {
            case "SERVICE_REPORTS" -> rank(plan) >= rank("STARTER");
            case "RECURRING_SERVICES", "AUTOMATED_REMINDERS" -> rank(plan) >= rank("PRO");
            case "EMPLOYEES", "TEAM_MANAGEMENT", "EMPLOYEE_ACTIVITY", "COMPANY_REPORTS" -> "MAX".equals(plan);
            default -> true;
        };
        if (!allowed) throw new ApiException(HttpStatus.FORBIDDEN, "PLAN_REQUIRED",
                feature.replace('_', ' ').toLowerCase() + " is not included in the " + plan + " plan");
    }

    public boolean isEmployee() {
        return "EMPLOYEE".equalsIgnoreCase(tenant.user().getRole());
    }

    public void requireResource(Class<? extends BaseEntity> type) {
        if (type == ServiceReport.class) require("SERVICE_REPORTS");
        if (type == RecurringPlan.class) require("RECURRING_SERVICES");
        if (type == TeamMember.class) require("TEAM_MANAGEMENT");
    }

    private static int rank(String plan) {
        return switch (plan) {
            case "STARTER" -> 1;
            case "PRO" -> 2;
            case "MAX" -> 3;
            default -> 0;
        };
    }
}
