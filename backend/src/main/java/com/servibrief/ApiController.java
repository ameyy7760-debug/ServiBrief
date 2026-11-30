package com.servibrief;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

import static com.servibrief.TenantEntities.*;

@RestController
@RequestMapping("/api/v1")
public class ApiController {
    private final ResourceService service;
    private final CurrentTenant tenant;
    private final AuthService authService;
    private final Entitlements entitlements;
    private final ObjectProvider<ClientRegistrationRepository> googleRegistrations;
    private final String backendUrl;
    private final SecurityAuditLogger securityAudit;
    private final ReminderNotificationService reminderNotifications;
    private final EmployeeAccountService employeeAccounts;
    private final PasswordResetService passwordResets;
    public ApiController(ResourceService service, CurrentTenant tenant, AuthService authService,
                         ObjectProvider<ClientRegistrationRepository> googleRegistrations,
                         Entitlements entitlements,
                         SecurityAuditLogger securityAudit,
                         ReminderNotificationService reminderNotifications,
                         EmployeeAccountService employeeAccounts,
                         PasswordResetService passwordResets,
                         @Value("${servibrief.backend-url}") String backendUrl) {
        this.service = service; this.tenant = tenant; this.authService = authService;
        this.googleRegistrations = googleRegistrations; this.backendUrl = backendUrl;
        this.entitlements = entitlements;
        this.securityAudit = securityAudit;
        this.reminderNotifications = reminderNotifications;
        this.employeeAccounts = employeeAccounts;
        this.passwordResets = passwordResets;
    }

    @PostMapping("/auth/login")
    public Map<String, Object> login(@RequestBody LoginRequest request,
                                     HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        Authentication authentication = authService.authenticate(request.email(), request.password());
        persistSession(authentication, httpRequest, httpResponse);
        return authService.principal(authService.currentUser(authentication));
    }
    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> register(@RequestBody Map<String, Object> request,
                                        HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        AppUser user = authService.register(request);
        Authentication authentication = authService.authenticate(user.getEmail(), String.valueOf(request.get("password")));
        persistSession(authentication, httpRequest, httpResponse);
        securityAudit.event("registration", "success", user.getEmail());
        return authService.principal(user);
    }
    @PostMapping("/auth/forgot-password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, String> forgotPassword(@RequestBody ForgotPasswordRequest request,
                                              HttpServletRequest httpRequest) {
        passwordResets.requestReset(request.email(), httpRequest.getRemoteAddr());
        return Map.of("message", "If an active account exists for that email, a password reset link has been sent.");
    }
    @PostMapping("/auth/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@RequestBody ResetPasswordRequest request) {
        passwordResets.resetPassword(request.token(), request.newPassword(), request.confirmPassword());
    }
    @GetMapping("/auth/google/config")
    public Map<String, Object> googleConfig() {
        boolean enabled = GoogleOAuthConfig.isConfigured(googleRegistrations);
        return Map.of("enabled", enabled, "authorizationUrl",
                backendUrl + "/oauth2/authorization/google");
    }
    @GetMapping("/auth/google/profile")
    public Map<String, Object> googleProfile(Authentication authentication) {
        if (!(authentication.getPrincipal() instanceof org.springframework.security.oauth2.core.user.OAuth2User principal))
            throw new ApiException(HttpStatus.UNAUTHORIZED, "GOOGLE_AUTH_REQUIRED", "Google authentication is required");
        Map<String, Object> profile = authService.googleProfile(principal.getAttributes());
        securityAudit.event("oauth_profile", "success", "oauth2-user");
        return profile;
    }
    @PostMapping("/auth/google/complete")
    public Map<String, Object> completeGoogleProfile(Authentication authentication, @RequestBody Map<String, Object> body) {
        if (!(authentication.getPrincipal() instanceof org.springframework.security.oauth2.core.user.OAuth2User principal))
            throw new ApiException(HttpStatus.UNAUTHORIZED, "GOOGLE_AUTH_REQUIRED", "Google authentication is required");
        AppUser user = authService.completeGoogleRegistration(principal.getAttributes(), body);
        securityAudit.event("oauth_registration", "success", user.getEmail());
        return authService.principal(user);
    }
    @PostMapping("/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        securityAudit.event("logout", "success",
                authentication == null ? "unknown" : authentication.getName());
        new SecurityContextLogoutHandler().logout(request, response, authentication);
    }
    @GetMapping("/auth/me")
    public Map<String, Object> me() { return principalResponse(tenant.user()); }

    @GetMapping({"/dashboard", "/dashboard/summary"})
    public Map<String, Object> dashboardSummary() { return service.dashboard(); }
    @GetMapping("/customers/{id}")
    public Map<String, Object> customerDetail(@PathVariable Long id) { return service.customerDetail(id); }

    @GetMapping("/customers") public List<?> customers() { return service.list(Customer.class); }
    @PostMapping("/customers") @ResponseStatus(HttpStatus.CREATED) public Object createCustomer(@RequestBody Map<String,Object> b) { return service.create(Customer.class,b); }
    @PutMapping("/customers/{id}") public Object updateCustomer(@PathVariable Long id,@RequestBody Map<String,Object> b) { return service.update(Customer.class,id,b); }
    @DeleteMapping("/customers/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteCustomer(@PathVariable Long id) { service.delete(Customer.class,id); }

    @GetMapping({"/service-templates","/service-catalog/templates","/catalogue"}) public List<?> templates() { return service.list(ServiceTemplate.class); }
    @GetMapping({"/service-templates/{id}","/service-catalog/templates/{id}","/catalogue/{id}"}) public Object template(@PathVariable Long id) { return service.get(ServiceTemplate.class,id); }
    @PostMapping({"/service-templates","/service-catalog/templates","/catalogue"}) @ResponseStatus(HttpStatus.CREATED) public Object createTemplate(@RequestBody Map<String,Object> b) { return service.create(ServiceTemplate.class,b); }
    @PutMapping({"/service-templates/{id}","/service-catalog/templates/{id}","/catalogue/{id}"}) public Object updateTemplate(@PathVariable Long id,@RequestBody Map<String,Object> b) { return service.update(ServiceTemplate.class,id,b); }
    @DeleteMapping({"/service-templates/{id}","/service-catalog/templates/{id}","/catalogue/{id}"}) @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteTemplate(@PathVariable Long id) { service.delete(ServiceTemplate.class,id); }

    @GetMapping("/quotations") public List<?> quotations() { return service.listQuotations(); }
    @GetMapping("/quotations/{id}") public Object quotation(@PathVariable Long id) { return service.getQuotation(id); }
    @PostMapping("/quotations") @ResponseStatus(HttpStatus.CREATED) public Object createQuotation(@RequestBody Map<String,Object> b) { return service.createQuotation(b); }
    @PutMapping("/quotations/{id}") public Object updateQuotation(@PathVariable Long id,@RequestBody Map<String,Object> b) { return service.updateQuotation(id,b); }
    @DeleteMapping("/quotations/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteQuotation(@PathVariable Long id) { service.delete(Quotation.class,id); }
    @PostMapping("/quotations/{id}/convert") public Invoice convert(@PathVariable Long id) { return service.convertQuotation(id); }

    @GetMapping("/jobs") public List<?> jobs() { return service.list(Job.class); }
    @GetMapping("/jobs/{id}") public Object job(@PathVariable Long id) { return service.get(Job.class,id); }
    @PostMapping("/jobs") @ResponseStatus(HttpStatus.CREATED) public Object createJob(@RequestBody Map<String,Object> b) { return service.create(Job.class,b); }
    @PutMapping("/jobs/{id}") public Object updateJob(@PathVariable Long id,@RequestBody Map<String,Object> b) { return service.update(Job.class,id,b); }
    @DeleteMapping("/jobs/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteJob(@PathVariable Long id) { service.delete(Job.class,id); }

    @GetMapping("/service-reports") public List<?> reports() { return service.list(ServiceReport.class); }
    @GetMapping("/service-reports/{id}") public Object report(@PathVariable Long id) { return service.get(ServiceReport.class,id); }
    @PostMapping("/service-reports") @ResponseStatus(HttpStatus.CREATED) public Object createReport(@RequestBody Map<String,Object> b) { return service.create(ServiceReport.class,b); }
    @PutMapping("/service-reports/{id}") public Object updateReport(@PathVariable Long id,@RequestBody Map<String,Object> b) { return service.update(ServiceReport.class,id,b); }
    @DeleteMapping("/service-reports/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteReport(@PathVariable Long id) { service.delete(ServiceReport.class,id); }

    @GetMapping("/invoices") public List<?> invoices() { return service.listInvoices(); }
    @GetMapping("/invoices/{id}") public Object invoice(@PathVariable Long id) { return service.getInvoice(id); }
    @PostMapping("/invoices") @ResponseStatus(HttpStatus.CREATED) public Object createInvoice(@RequestBody Map<String,Object> b) { return service.create(Invoice.class,b); }
    @PutMapping("/invoices/{id}") public Object updateInvoice(@PathVariable Long id,@RequestBody Map<String,Object> b) { return service.update(Invoice.class,id,b); }
    @DeleteMapping("/invoices/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteInvoice(@PathVariable Long id) { service.delete(Invoice.class,id); }

    @GetMapping("/payments") public List<?> payments() { return service.list(Payment.class); }
    @GetMapping("/payments/{id}") public Object payment(@PathVariable Long id) { return service.get(Payment.class,id); }
    @PostMapping("/payments") @ResponseStatus(HttpStatus.CREATED) public Payment createPayment(@RequestBody Map<String,Object> b) { return service.recordPayment(b); }
    @PutMapping("/payments/{id}") public Object updatePayment(@PathVariable Long id,@RequestBody Map<String,Object> b) { return service.updatePayment(id,b); }
    @DeleteMapping("/payments/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deletePayment(@PathVariable Long id) { service.delete(Payment.class,id); }

    @GetMapping("/equipment") public List<?> equipment() { return service.list(Equipment.class); }
    @GetMapping("/equipment/{id}") public Object equipmentItem(@PathVariable Long id) { return service.get(Equipment.class,id); }
    @PostMapping("/equipment") @ResponseStatus(HttpStatus.CREATED) public Object createEquipment(@RequestBody Map<String,Object> b) { return service.create(Equipment.class,b); }
    @PutMapping("/equipment/{id}") public Object updateEquipment(@PathVariable Long id,@RequestBody Map<String,Object> b) { return service.update(Equipment.class,id,b); }
    @DeleteMapping("/equipment/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteEquipment(@PathVariable Long id) { service.delete(Equipment.class,id); }

    @GetMapping("/reminders") public List<?> reminders() { return service.list(Reminder.class); }
    @GetMapping("/reminders/{id}") public Object reminder(@PathVariable Long id) { return service.get(Reminder.class,id); }
    @PostMapping("/reminders") @ResponseStatus(HttpStatus.CREATED) public Object createReminder(@RequestBody Map<String,Object> b) { return service.create(Reminder.class,b); }
    @PutMapping("/reminders/{id}") public Object updateReminder(@PathVariable Long id,@RequestBody Map<String,Object> b) { return service.update(Reminder.class,id,b); }
    @DeleteMapping("/reminders/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteReminder(@PathVariable Long id) { service.delete(Reminder.class,id); }

    @GetMapping({"/recurring-plans","/maintenance-plans"}) public List<?> recurringPlans() { return service.list(RecurringPlan.class); }
    @GetMapping({"/recurring-plans/{id}","/maintenance-plans/{id}"}) public Object recurringPlan(@PathVariable Long id) { return service.get(RecurringPlan.class,id); }
    @PostMapping({"/recurring-plans","/maintenance-plans"}) @ResponseStatus(HttpStatus.CREATED) public Object createRecurringPlan(@RequestBody Map<String,Object> b) { return service.create(RecurringPlan.class,b); }
    @PutMapping({"/recurring-plans/{id}","/maintenance-plans/{id}"}) public Object updateRecurringPlan(@PathVariable Long id,@RequestBody Map<String,Object> b) { return service.update(RecurringPlan.class,id,b); }
    @DeleteMapping({"/recurring-plans/{id}","/maintenance-plans/{id}"}) @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteRecurringPlan(@PathVariable Long id) { service.delete(RecurringPlan.class,id); }

    @GetMapping({"/team-members","/team"}) public List<?> team() { return employeeAccounts.list(); }
    @GetMapping({"/team-members/{id}","/team/{id}"}) public Object teamMember(@PathVariable Long id) { return employeeAccounts.get(id); }
    @PostMapping({"/team-members","/team"}) @ResponseStatus(HttpStatus.CREATED) public Object createTeamMember(@RequestBody Map<String,Object> b) { return employeeAccounts.create(b); }
    @PutMapping({"/team-members/{id}","/team/{id}"}) public Object updateTeamMember(@PathVariable Long id,@RequestBody Map<String,Object> b) { return employeeAccounts.update(id,b); }
    @DeleteMapping({"/team-members/{id}","/team/{id}"}) @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteTeamMember(@PathVariable Long id) { employeeAccounts.deactivate(id); }

    @GetMapping({"/subscriptions/plans","/plans"}) public List<?> subscriptionPlans() { return service.list(SubscriptionPlan.class); }
    @GetMapping("/subscriptions/plans/{id}") public Object subscriptionPlan(@PathVariable Long id) { return service.get(SubscriptionPlan.class,id); }
    @PostMapping("/subscriptions/plans") @ResponseStatus(HttpStatus.CREATED) public Object createSubscriptionPlan(@RequestBody Map<String,Object> b) { return service.create(SubscriptionPlan.class,b); }
    @PutMapping("/subscriptions/plans/{id}") public Object updateSubscriptionPlan(@PathVariable Long id,@RequestBody Map<String,Object> b) { return service.update(SubscriptionPlan.class,id,b); }
    @DeleteMapping("/subscriptions/plans/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteSubscriptionPlan(@PathVariable Long id) { service.delete(SubscriptionPlan.class,id); }

    @GetMapping("/subscriptions") public List<?> subscriptions() { return service.list(Subscription.class); }
    @GetMapping("/subscription") public Subscription currentSubscription() { return service.currentSubscription(); }
    @GetMapping("/subscriptions/{id}") public Object subscription(@PathVariable Long id) { return service.get(Subscription.class,id); }
    @PostMapping("/subscriptions") @ResponseStatus(HttpStatus.CREATED) public Object createSubscription(@RequestBody Map<String,Object> b) { return service.create(Subscription.class,b); }
    @PutMapping("/subscriptions/{id}") public Object updateSubscription(@PathVariable Long id,@RequestBody Map<String,Object> b) { return service.update(Subscription.class,id,b); }
    @DeleteMapping("/subscriptions/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteSubscription(@PathVariable Long id) { service.delete(Subscription.class,id); }

    @GetMapping("/settings") public BusinessSettings settings() { return service.currentSettings(); }
    @PutMapping({"/settings","/settings/{id}"}) public BusinessSettings updateSettings(
            @PathVariable(required = false) String id, @RequestBody Map<String,Object> body) {
        return service.updateSettings(body);
    }

    @GetMapping("/notifications") public List<ReminderNotification> notifications() {
        return reminderNotifications.list();
    }
    @RequestMapping(path = "/notifications/{id}/read", method = {RequestMethod.PUT, RequestMethod.PATCH})
    public ReminderNotification readNotification(@PathVariable Long id) {
        return reminderNotifications.markRead(id);
    }

    @GetMapping("/activity") public List<?> activity() { entitlements.require("EMPLOYEE_ACTIVITY"); return service.list(ActivityEvent.class); }
    @GetMapping("/activity/summary") public List<Map<String,Object>> activitySummary(
            @RequestParam(required = false) String employeeEmail) {
        return employeeAccounts.activitySummary(employeeEmail);
    }
    @GetMapping("/employee-activity") public List<Map<String,Object>> employeeActivity(
            @RequestParam(required = false) String employeeEmail) {
        return employeeAccounts.activitySummary(employeeEmail);
    }
    @GetMapping("/reports") public Map<String,Object> reportAnalytics() { return service.reports(); }
    @GetMapping("/reports/company") public Map<String,Object> companyReports() { entitlements.require("COMPANY_REPORTS"); return service.reports(); }

    private Map<String,Object> principalResponse(AppUser user) {
        return Map.of("id",user.getId(),"fullName",user.getFullName(),"email",user.getEmail(),
                "role",user.getRole(),"business",Map.of("id",user.getBusiness().getId(),
                        "name",user.getBusiness().getName(),"currency",user.getBusiness().getCurrency(),
                        "timezone",user.getBusiness().getTimezone()));
    }
    private static void persistSession(Authentication authentication, HttpServletRequest request,
                                               HttpServletResponse response) {
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        new HttpSessionSecurityContextRepository().saveContext(context, request, response);
    }
    private record LoginRequest(String email, String password) {}
    private record ForgotPasswordRequest(String email) {}
    private record ResetPasswordRequest(String token, String newPassword, String confirmPassword) {}
}
