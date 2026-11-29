package com.servibrief;

import org.springframework.beans.BeanWrapperImpl;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.*;

import static com.servibrief.TenantEntities.*;

@Service
public class EmployeeAccountService {
    private final TeamMemberRepository teamMembers;
    private final UserRepository users;
    private final SubscriptionRepository subscriptions;
    private final ActivityEventRepository activity;
    private final CustomerRepository customers;
    private final QuotationRepository quotations;
    private final InvoiceRepository invoices;
    private final ServiceTemplateRepository serviceTemplates;
    private final RecurringPlanRepository recurringPlans;
    private final ReminderRepository reminders;
    private final PasswordEncoder encoder;
    private final CurrentTenant tenant;
    private final Entitlements entitlements;

    public EmployeeAccountService(TeamMemberRepository teamMembers, UserRepository users,
                                  SubscriptionRepository subscriptions, ActivityEventRepository activity,
                                  CustomerRepository customers, QuotationRepository quotations,
                                  InvoiceRepository invoices, ServiceTemplateRepository serviceTemplates,
                                  RecurringPlanRepository recurringPlans, ReminderRepository reminders,
                                  PasswordEncoder encoder, CurrentTenant tenant, Entitlements entitlements) {
        this.teamMembers = teamMembers;
        this.users = users;
        this.subscriptions = subscriptions;
        this.activity = activity;
        this.customers = customers;
        this.quotations = quotations;
        this.invoices = invoices;
        this.serviceTemplates = serviceTemplates;
        this.recurringPlans = recurringPlans;
        this.reminders = reminders;
        this.encoder = encoder;
        this.tenant = tenant;
        this.entitlements = entitlements;
    }

    public List<TeamMember> list() {
        entitlements.require("EMPLOYEES");
        Map<String, Long> userIds = users.findAllByBusinessId(tenant.business().getId()).stream()
                .collect(java.util.stream.Collectors.toMap(u -> u.getEmail().toLowerCase(), AppUser::getId, (a, b) -> a));
        List<TeamMember> values = teamMembers.findAllByBusinessIdOrderByIdDesc(tenant.business().getId());
        values.forEach(member -> {
            if (member.getAppUserId() == null)
                member.setAppUserId(userIds.get(member.getEmail().toLowerCase()));
            member.setEmployeeId(member.getAppUserId());
        });
        return values;
    }

    public TeamMember get(Long id) {
        entitlements.require("EMPLOYEES");
        return teamMembers.findByIdAndBusinessId(id, tenant.business().getId())
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "NOT_FOUND", "Employee " + id + " was not found"));
    }

    @Transactional
    public TeamMember create(Map<String, Object> body) {
        entitlements.require("EMPLOYEES");
        String password = text(body.get("password"));
        if (password.length() < 8) throw validation("A password of at least 8 characters is required.");
        String email = normalizedEmail(body);
        ensureEmailAvailable(email, null);
        ensureSeatAvailable(null);
        TeamMember member = new TeamMember();
        apply(member, body);
        member.setBusiness(tenant.business());
        member.setCreatedBy(tenant.email());
        member.setUpdatedBy(tenant.email());
        member.setStatus("ACTIVE");
        member.setActive(true);
        teamMembers.saveAndFlush(member);
        AppUser user = linkedUser(member);
        user.setPasswordHash(encoder.encode(password));
        users.saveAndFlush(user);
        member.setAppUserId(user.getId());
        member.setEmployeeId(user.getId());
        return teamMembers.save(member);
    }

    @Transactional
    public TeamMember update(Long id, Map<String, Object> body) {
        entitlements.require("EMPLOYEES");
        TeamMember member = get(id);
        String password = text(body.get("password"));
        String email = normalizedEmail(body, member.getEmail());
        ensureEmailAvailable(email, member);
        boolean wasActive = member.isActive();
        apply(member, body);
        member.setEmail(email);
        boolean activating = !wasActive && member.isActive();
        if (activating) ensureSeatAvailable(member.getId());

        AppUser user = findLinkedUser(member).orElse(null);
        if (user == null && password.isBlank())
            throw validation("Set a password to create login access for this existing employee.");
        if (user == null) user = linkedUser(member);
        else {
            verifySameBusiness(user);
            user.setFullName(member.getFullName());
            user.setEmail(email);
        }
        user.setRole("EMPLOYEE");
        user.setActive(member.isActive());
        if (!password.isBlank()) {
            if (password.length() < 8) throw validation("Password must contain at least 8 characters.");
            user.setPasswordHash(encoder.encode(password));
        }
        users.saveAndFlush(user);
        member.setAppUserId(user.getId());
        member.setUpdatedBy(tenant.email());
        member.setEmployeeId(user.getId());
        return teamMembers.save(member);
    }

    @Transactional
    public void deactivate(Long id) {
        TeamMember member = get(id);
        member.setActive(false);
        member.setStatus("INACTIVE");
        member.setUpdatedBy(tenant.email());
        findLinkedUser(member).ifPresent(user -> {
            user.setActive(false);
            users.save(user);
        });
        teamMembers.save(member);
    }

    public List<Map<String, Object>> activitySummary(String employeeEmail) {
        entitlements.require("EMPLOYEE_ACTIVITY");
        List<ActivityEvent> events = activity.findAllByBusinessIdOrderByIdDesc(tenant.business().getId());
        List<TeamMember> members = list();
        Map<String, List<ActivityEvent>> byEmail = events.stream()
                .filter(event -> StringUtils.hasText(event.getEmployeeEmail()))
                .collect(java.util.stream.Collectors.groupingBy(event -> event.getEmployeeEmail().toLowerCase()));
        return members.stream()
                .filter(member -> employeeEmail == null || member.getEmail().equalsIgnoreCase(employeeEmail))
                .map(member -> {
                    List<ActivityEvent> records = byEmail.getOrDefault(member.getEmail().toLowerCase(), List.of());
                    String email = member.getEmail();
                    long customerCount = customers.findAllByBusinessIdAndCreatedByIgnoreCaseOrderByIdDesc(
                            tenant.business().getId(), email).size();
                    long quotationCount = quotations.findAllByBusinessIdAndCreatedByIgnoreCaseOrderByIdDesc(
                            tenant.business().getId(), email).size();
                    long invoiceCount = invoices.findAllByBusinessIdAndCreatedByIgnoreCaseOrderByIdDesc(
                            tenant.business().getId(), email).size();
                    long serviceTemplateCount = serviceTemplates.findAllByBusinessIdAndCreatedByIgnoreCaseOrderByIdDesc(
                            tenant.business().getId(), email).size();
                    long recurringPlanCount = recurringPlans.findAllByBusinessIdAndCreatedByIgnoreCaseOrderByIdDesc(
                            tenant.business().getId(), email).size();
                    Set<Long> ownedCustomerIds = customers.findAllByBusinessIdAndCreatedByIgnoreCaseOrderByIdDesc(
                            tenant.business().getId(), email).stream().map(Customer::getId)
                            .collect(java.util.stream.Collectors.toSet());
                    long reminderCount = reminders.findAllByBusinessIdOrderByIdDesc(tenant.business().getId()).stream()
                            .filter(reminder -> email.equalsIgnoreCase(reminder.getCreatedBy())
                                    || ownedCustomerIds.contains(reminder.getCustomerId())).count();
                    Map<String, Long> counts = new LinkedHashMap<>();
                    counts.put("customers", customerCount);
                    counts.put("quotations", quotationCount);
                    counts.put("invoices", invoiceCount);
                    counts.put("serviceTemplates", serviceTemplateCount);
                    counts.put("recurringPlans", recurringPlanCount);
                    counts.put("reminders", reminderCount);
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("employeeId", member.getAppUserId());
                    row.put("teamMemberId", member.getId());
                    row.put("employeeName", member.getFullName());
                    row.put("employeeEmail", member.getEmail());
                    row.put("active", member.isActive());
                    row.put("totalActions", records.size());
                    row.put("customerCount", customerCount);
                    row.put("quotationCount", quotationCount);
                    row.put("invoiceCount", invoiceCount);
                    row.put("serviceTemplateCount", serviceTemplateCount);
                    row.put("recurringServiceCount", recurringPlanCount);
                    row.put("reminderCount", reminderCount);
                    row.put("counts", counts);
                    row.put("countsByResource", records.stream()
                            .collect(java.util.stream.Collectors.groupingBy(
                                    event -> Objects.requireNonNullElse(event.getEntityType(), "Other"),
                                    java.util.stream.Collectors.counting())));
                    row.put("records", records.stream().map(event -> Map.of(
                            "id", event.getId(),
                            "action", event.getAction(),
                            "entityType", Objects.requireNonNullElse(event.getEntityType(), "Other"),
                            "entityId", Objects.requireNonNullElse(event.getEntityId(), -1L),
                            "description", Objects.requireNonNullElse(event.getDescription(), ""),
                            "createdAt", event.getCreatedAt()
                    )).toList());
                    return row;
                }).toList();
    }

    private void apply(TeamMember member, Map<String, Object> body) {
        body.remove("id"); body.remove("business"); body.remove("password"); body.remove("confirmPassword");
        if (body.containsKey("name")) body.put("fullName", body.get("name"));
        Object rawStatus = body.get("status");
        BeanWrapperImpl wrapper = new BeanWrapperImpl(member);
        body.forEach((key, value) -> {
            if (wrapper.isWritableProperty(key) && !"appUserId".equals(key)
                    && !"employeeId".equals(key) && !"createdBy".equals(key) && !"updatedBy".equals(key))
                wrapper.setPropertyValue(key, value);
        });
        if (rawStatus != null) {
            member.setActive(!"INACTIVE".equalsIgnoreCase(rawStatus.toString()));
            member.setStatus(member.isActive() ? "ACTIVE" : "INACTIVE");
        }
        if (!StringUtils.hasText(member.getFullName()) || !StringUtils.hasText(member.getEmail()))
            throw validation("Employee name and email are required.");
    }

    private AppUser linkedUser(TeamMember member) {
        AppUser user = findByIdOrEmail(member).orElseGet(() -> {
            AppUser created = new AppUser();
            created.setBusiness(tenant.business());
            return created;
        });
        verifySameBusiness(user);
        user.setFullName(member.getFullName());
        user.setEmail(member.getEmail().trim().toLowerCase());
        user.setRole("EMPLOYEE");
        user.setActive(member.isActive());
        return user;
    }

    private Optional<AppUser> findLinkedUser(TeamMember member) {
        return findByIdOrEmail(member).filter(user -> user.getBusiness().getId().equals(tenant.business().getId()));
    }

    private Optional<AppUser> findByIdOrEmail(TeamMember member) {
        if (member.getAppUserId() != null) {
            Optional<AppUser> byId = users.findById(member.getAppUserId());
            if (byId.isPresent()) return byId;
        }
        return users.findByEmailIgnoreCase(member.getEmail());
    }

    private void ensureSeatAvailable(Long excludingId) {
        long active = teamMembers.countByBusinessIdAndActiveTrue(tenant.business().getId());
        boolean alreadyCounted = excludingId != null && teamMembers.findByIdAndBusinessId(
                excludingId, tenant.business().getId()).map(TeamMember::isActive).orElse(false);
        long seats = subscriptions.findAllByBusinessIdOrderByIdDesc(tenant.business().getId()).stream()
                .filter(subscription -> "ACTIVE".equalsIgnoreCase(subscription.getStatus()))
                .findFirst().map(Subscription::getSeats).orElse(0);
        if (active - (alreadyCounted ? 1 : 0) >= seats)
            throw error(HttpStatus.CONFLICT, "SEAT_LIMIT_REACHED",
                    "No employee seats are available for the active subscription.");
    }

    private void ensureEmailAvailable(String email, TeamMember member) {
        users.findByEmailIgnoreCase(email).ifPresent(user -> {
            boolean sameLegacyEmployee = member != null
                    && member.getEmail().equalsIgnoreCase(email)
                    && user.getBusiness().getId().equals(tenant.business().getId())
                    && "EMPLOYEE".equalsIgnoreCase(user.getRole());
            boolean linked = member != null && user.getId().equals(member.getAppUserId());
            if (!sameLegacyEmployee && !linked)
                throw error(HttpStatus.CONFLICT, "EMAIL_EXISTS", "An account with this email already exists.");
        });
        teamMembers.findByEmailIgnoreCaseAndBusinessId(email, tenant.business().getId()).ifPresent(existing -> {
            if (member == null || !existing.getId().equals(member.getId()))
                throw error(HttpStatus.CONFLICT, "EMAIL_EXISTS", "An employee with this email already exists.");
        });
    }

    private void verifySameBusiness(AppUser user) {
        if (user.getBusiness() != null && !user.getBusiness().getId().equals(tenant.business().getId()))
            throw error(HttpStatus.CONFLICT, "EMAIL_EXISTS", "An account with this email already exists.");
    }

    private String normalizedEmail(Map<String, Object> body) { return normalizedEmail(body, null); }
    private String normalizedEmail(Map<String, Object> body, String fallback) {
        String email = text(body.getOrDefault("email", fallback));
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))
            throw validation("A valid employee email is required.");
        return email.trim().toLowerCase();
    }
    private static String text(Object value) { return value == null ? "" : value.toString().trim(); }
    private static ApiException validation(String message) {
        return error(HttpStatus.UNPROCESSABLE_ENTITY, "VALIDATION_ERROR", message);
    }
    private static ApiException error(HttpStatus status, String code, String message) {
        return new ApiException(status, code, message);
    }
}
