package com.servibrief;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import static com.servibrief.TenantEntities.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:servibrief-test;DB_CLOSE_DELAY=-1",
        "servibrief.demo.enabled=true",
        "servibrief.demo.email=admin@servibrief.com",
        "servibrief.demo.password=password"
})
@ActiveProfiles("demo")
@AutoConfigureMockMvc
@Transactional
@ExtendWith(OutputCaptureExtension.class)
class ApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired QuotationRepository quotations;
    @Autowired InvoiceRepository invoices;
    @Autowired PaymentRepository payments;
    @Autowired CustomerRepository customers;
    @Autowired ReminderRepository reminders;
    @Autowired ReminderNotificationRepository notifications;
    @Autowired BusinessSettingsRepository settings;
    @Autowired ReminderNotificationService notificationService;
    @Autowired BusinessRepository businesses;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    @Autowired SubscriptionRepository subscriptions;
    @Autowired TeamMemberRepository teamMembers;

    @Test
    void employeeAccountLoginAuthorizationAttributionAndDeactivation() throws Exception {
        String email = "employee-" + System.nanoTime() + "@example.com";
        String created = mvc.perform(post("/api/v1/team")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Runtime Employee\",\"email\":\"" + email
                                + "\",\"role\":\"Technician\",\"password\":\"employee-pass-1\",\"confirmPassword\":\"employee-pass-1\",\"status\":\"Active\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.appUserId").isNumber())
                .andExpect(jsonPath("$.employeeId").isNumber())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        long teamId = mapper.readTree(created).get("id").asLong();

        var login = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"employee-pass-1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("EMPLOYEE"))
                .andExpect(jsonPath("$.fullName").value("Runtime Employee"))
                .andReturn();
        var session = login.getRequest().getSession(false);
        org.junit.jupiter.api.Assertions.assertNotNull(session);

        String customer = mvc.perform(post("/api/v1/customers")
                        .session((org.springframework.mock.web.MockHttpSession) session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Employee Customer\",\"email\":\"employee-customer@example.com\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.createdBy").value(email))
                .andExpect(jsonPath("$.employeeEmail").value(email))
                .andReturn().getResponse().getContentAsString();
        long customerId = mapper.readTree(customer).get("id").asLong();
        mvc.perform(put("/api/v1/customers/" + customerId)
                        .session((org.springframework.mock.web.MockHttpSession) session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notes\":\"Updated by employee\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updatedBy").value(email));
        mvc.perform(get("/api/v1/dashboard").session((org.springframework.mock.web.MockHttpSession) session))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mvc.perform(get("/api/v1/settings").session((org.springframework.mock.web.MockHttpSession) session))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/activity/summary").session((org.springframework.mock.web.MockHttpSession) session))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/activity/summary")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .param("employeeEmail", email))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].employeeEmail").value(email))
                .andExpect(jsonPath("$[0].totalActions").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$[0].records[?(@.entityType == 'Customer')]",
                        org.hamcrest.Matchers.hasSize(2)));

        mvc.perform(put("/api/v1/team/" + teamId)
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"employee-pass-2\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"employee-pass-1\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/v1/team/" + teamId)
                        .with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"employee-pass-2\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/customers").session((org.springframework.mock.web.MockHttpSession) session))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void employeeEmailAndSeatLimitsAreEnforcedTransactionally() throws Exception {
        AppUser owner = users.findByEmailIgnoreCase("admin@servibrief.com").orElseThrow();
        Subscription subscription = subscriptions.findAllByBusinessIdOrderByIdDesc(owner.getBusiness().getId()).getFirst();
        int originalSeats = subscription.getSeats();
        long active = teamMembers.countByBusinessIdAndActiveTrue(owner.getBusiness().getId());
        subscription.setSeats((int) active + 1);
        subscriptions.saveAndFlush(subscription);

        String first = "seat-" + System.nanoTime() + "@example.com";
        mvc.perform(post("/api/v1/team")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Seat One\",\"email\":\"" + first + "\",\"password\":\"securepass123\"}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/team")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Duplicate\",\"email\":\"" + first + "\",\"password\":\"securepass123\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/v1/team")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Seat Two\",\"email\":\"seat-two-" + System.nanoTime()
                                + "@example.com\",\"password\":\"securepass123\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SEAT_LIMIT_REACHED"));
        subscription.setSeats(originalSeats);
        subscriptions.saveAndFlush(subscription);
    }

    @Test
    void newBusinessSettingsInsertSupportsLegacyEmailNotificationsColumn() throws Exception {
        String email = "settings-compat-" + System.nanoTime() + "@example.com";
        mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Settings Compat\",\"businessName\":\"Settings Compatibility\","
                                + "\"email\":\"" + email + "\",\"password\":\"securepass123\"}"))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/v1/settings").with(httpBasic(email, "securepass123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.businessName").value("Settings Compatibility"))
                .andExpect(jsonPath("$.emailNotifications").doesNotExist());
        mvc.perform(put("/api/v1/settings/current").with(httpBasic(email, "securepass123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"businessName\":\"Letterhead Compatible\",\"ownerName\":\"Runtime Provider\","
                                + "\"email\":\"" + email + "\",\"mobile\":\"+91 90000 55555\","
                                + "\"website\":\"https://letterhead.example\",\"taxNumber\":\"TAX-1\","
                                + "\"address\":\"101 Runtime Avenue\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.businessName").value("Letterhead Compatible"))
                .andExpect(jsonPath("$.ownerName").value("Runtime Provider"))
                .andExpect(jsonPath("$.address").value("101 Runtime Avenue"))
                .andExpect(jsonPath("$.emailNotifications").doesNotExist());
    }

    @Test
    void loginAndMeUseDemoIdentity() throws Exception {
        var login = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@servibrief.com\",\"password\":\"password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@servibrief.com"))
                .andExpect(jsonPath("$.business.name").value("ServiBrief Demo Services"))
                .andReturn();
        var session = login.getRequest().getSession(false);
        org.junit.jupiter.api.Assertions.assertNotNull(session);
        mvc.perform(get("/api/v1/auth/me").session((org.springframework.mock.web.MockHttpSession) session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("OWNER"));
    }

    @Test
    void customerReServiceDateMaintainsOneAutoReminderWithoutTouchingManualOnes() throws Exception {
        String created = mvc.perform(post("/api/v1/customers")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Re-service Customer","email":"reservice@example.com",
                                 "mobile":"+919876543210","reServiceDate":"2027-02-10"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reServiceDate").value("2027-02-10"))
                .andReturn().getResponse().getContentAsString();
        long customerId = mapper.readTree(created).get("id").asLong();
        List<Reminder> generated = reminders.findAllByBusinessIdOrderByIdDesc(
                users.findByEmailIgnoreCase("admin@servibrief.com").orElseThrow().getBusiness().getId());
        Reminder auto = generated.stream().filter(value -> value.getCustomerId().equals(customerId)
                && value.isAutoGenerated()).findFirst().orElseThrow();
        org.junit.jupiter.api.Assertions.assertTrue(auto.getNotes().contains("+919876543210"));
        org.junit.jupiter.api.Assertions.assertTrue(auto.getNotes().contains("reservice@example.com"));

        mvc.perform(put("/api/v1/customers/" + customerId)
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notes\":\"edited\",\"reServiceDate\":\"2027-02-15\"}"))
                .andExpect(status().isOk());
        mvc.perform(put("/api/v1/customers/" + customerId)
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notes\":\"edited again\",\"reServiceDate\":\"2027-02-15\"}"))
                .andExpect(status().isOk());
        List<Reminder> matching = reminders.findAllByBusinessIdOrderByIdDesc(
                users.findByEmailIgnoreCase("admin@servibrief.com").orElseThrow().getBusiness().getId())
                .stream().filter(value -> customerId == value.getCustomerId()
                        && value.isAutoGenerated()).toList();
        org.junit.jupiter.api.Assertions.assertEquals(1, matching.size());
        org.junit.jupiter.api.Assertions.assertEquals(LocalDate.of(2027, 2, 15), matching.getFirst().getDueDate());

        mvc.perform(post("/api/v1/reminders")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":" + customerId + ",\"title\":\"Manual follow-up\",\"dueDate\":\"2027-03-01\"}"))
                .andExpect(status().isCreated());
        mvc.perform(put("/api/v1/customers/" + customerId)
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reServiceDate\":null}"))
                .andExpect(status().isOk());
        List<Reminder> remaining = reminders.findAllByBusinessIdOrderByIdDesc(
                users.findByEmailIgnoreCase("admin@servibrief.com").orElseThrow().getBusiness().getId());
        org.junit.jupiter.api.Assertions.assertFalse(remaining.stream()
                .anyMatch(value -> customerId == value.getCustomerId() && value.isAutoGenerated()));
        org.junit.jupiter.api.Assertions.assertTrue(remaining.stream()
                .anyMatch(value -> customerId == value.getCustomerId() && "Manual follow-up".equals(value.getTitle())));
        mvc.perform(get("/api/v1/reminders")
                        .with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.title == 'Manual follow-up')].customerName").value(
                        org.hamcrest.Matchers.hasItem("Re-service Customer")));
    }

    @Test
    void notificationOffsetsAreExactIdempotentAndRespectBusinessSetting() throws Exception {
        AppUser admin = users.findByEmailIgnoreCase("admin@servibrief.com").orElseThrow();
        Customer customer = customers.findAllByBusinessIdOrderByIdDesc(admin.getBusiness().getId()).getFirst();
        LocalDate today = LocalDate.of(2027, 4, 1);
        for (long offset : List.of(10L, 5L, 3L, 1L, 2L)) {
            Reminder reminder = new Reminder();
            reminder.setBusiness(admin.getBusiness());
            reminder.setCustomerId(customer.getId());
            reminder.setTitle("Offset " + offset);
            reminder.setDueDate(today.plusDays(offset));
            reminder.setCreatedBy(admin.getEmail());
            reminder.setUpdatedBy(admin.getEmail());
            reminders.saveAndFlush(reminder);
        }
        int first = notificationService.generateNotificationsForDate(today);
        int second = notificationService.generateNotificationsForDate(today);
        org.junit.jupiter.api.Assertions.assertEquals(4, first);
        org.junit.jupiter.api.Assertions.assertEquals(0, second);
        org.junit.jupiter.api.Assertions.assertEquals(4, notifications.findAllByBusinessIdOrderByIdDesc(
                admin.getBusiness().getId()).size());
        BusinessSettings value = settings.findAllByBusinessIdOrderByIdDesc(admin.getBusiness().getId()).getFirst();
        value.setReminderNotifications(false);
        settings.saveAndFlush(value);
        Reminder disabled = new Reminder();
        disabled.setBusiness(admin.getBusiness());
        disabled.setCustomerId(customer.getId());
        disabled.setTitle("Disabled business");
        disabled.setDueDate(today.plusDays(10));
        disabled.setCreatedBy(admin.getEmail());
        disabled.setUpdatedBy(admin.getEmail());
        reminders.saveAndFlush(disabled);
        org.junit.jupiter.api.Assertions.assertEquals(0, notificationService.generateNotificationsForDate(today));
    }

    @Test
    void notificationsAreTenantScopedAndCanBeMarkedRead() throws Exception {
        AppUser admin = users.findByEmailIgnoreCase("admin@servibrief.com").orElseThrow();
        Customer customer = customers.findAllByBusinessIdOrderByIdDesc(admin.getBusiness().getId()).getFirst();
        Reminder reminder = new Reminder();
        reminder.setBusiness(admin.getBusiness());
        reminder.setCustomerId(customer.getId());
        reminder.setTitle("Tenant notification");
        reminder.setDueDate(LocalDate.of(2027, 6, 11));
        reminders.saveAndFlush(reminder);
        org.junit.jupiter.api.Assertions.assertEquals(1,
                notificationService.generateNotificationsForDate(LocalDate.of(2027, 6, 1)));

        mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Other Owner","businessName":"Other Business","email":"other-owner@example.com",
                                 "password":"securepass123","mobile":"+919111111111"}
                                """))
                .andExpect(status().isCreated());
        long notificationId = notifications.findAllByBusinessIdOrderByIdDesc(admin.getBusiness().getId())
                .getFirst().getId();
        mvc.perform(get("/api/v1/notifications")
                        .with(httpBasic("other-owner@example.com", "securepass123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
        mvc.perform(put("/api/v1/notifications/" + notificationId + "/read")
                        .with(httpBasic("other-owner@example.com", "securepass123")))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/v1/notifications/" + notificationId + "/read")
                        .with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read").value(true))
                .andExpect(jsonPath("$.customerName").value(customer.getName()));
    }

    @Test
    void registrationCreatesAnIndependentBusinessAndOwner() throws Exception {
        mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Nisha Kapoor","businessName":"Nisha Services","email":"nisha@example.com",
                                 "password":"securepass123","mobile":"+91 90000 11111","currency":"INR"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("nisha@example.com"))
                .andExpect(jsonPath("$.role").value("OWNER"))
                .andExpect(jsonPath("$.business.name").value("Nisha Services"));

        mvc.perform(get("/api/v1/auth/me").with(httpBasic("nisha@example.com", "securepass123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Nisha Kapoor"));
        mvc.perform(get("/api/v1/subscription").with(httpBasic("nisha@example.com", "securepass123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plan").value("FREE"));

        mvc.perform(get("/api/v1/recurring-plans").with(httpBasic("nisha@example.com", "securepass123")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PLAN_REQUIRED"));
        mvc.perform(get("/api/v1/team").with(httpBasic("nisha@example.com", "securepass123")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PLAN_REQUIRED"));
    }

    @Test
    void authenticationAuditLoggingContainsEventsButNotCredentials(CapturedOutput output) throws Exception {
        String secret = "never-log-this-password";
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"audit-user@example.com\",\"password\":\"" + secret + "\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@servibrief.com\",\"password\":\"password\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/auth/logout")
                        .with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Audit User\",\"email\":\"audit-registration@example.com\","
                                + "\"password\":\"" + secret + "\",\"mobile\":\"+91 90000 99999\"}"))
                .andExpect(status().isCreated());
        org.junit.jupiter.api.Assertions.assertTrue(output.getOut().contains("event=login"));
        org.junit.jupiter.api.Assertions.assertTrue(output.getOut().contains("event=registration"));
        org.junit.jupiter.api.Assertions.assertTrue(output.getOut().contains("event=logout"));
        org.junit.jupiter.api.Assertions.assertFalse(output.getAll().contains(secret));
    }

    @Test
    void quotationCreatesAndLinksFreeTextCustomer() throws Exception {
        String body = """
                {"title":"Water purifier service","total":1200,"subtotal":1200,"tax":0,
                 "date":"2026-11-23",
                 "lineItems":[{"name":"Filter service","description":"Replace cartridge","quantity":2,"unitPrice":600}],
                 "customerDetails":{"customerName":"Kavya Menon","email":"kavya.menon@example.com",
                 "mobile":"+91 98888 12345","serviceAddress":"14 Lake Road, Kochi"}}
                """;
        String quotation = mvc.perform(post("/api/v1/quotations")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").isNumber())
                .andExpect(jsonPath("$.number").value(org.hamcrest.Matchers.matchesPattern("QT-\\d{6}")))
                .andExpect(jsonPath("$.issueDate").value("2026-11-23"))
                .andExpect(jsonPath("$.lineItems.length()").value(1))
                .andReturn().getResponse().getContentAsString();
        long customerId = mapper.readTree(quotation).get("customerId").asLong();
        mvc.perform(get("/api/v1/customers/" + customerId)
                        .with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.customer.name").value("Kavya Menon"))
                .andExpect(jsonPath("$.timeline[0].type").value("quotation"));
        mvc.perform(get("/api/v1/quotations/" + mapper.readTree(quotation).get("id").asLong())
                        .with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerName").value("Kavya Menon"))
                .andExpect(jsonPath("$.lineItems[0].unitPrice").value(600.0));
    }

    @Test
    void invoiceCanCreateOtherCustomerAndSchedulesReService() throws Exception {
        String invoice = mvc.perform(post("/api/v1/invoices")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":"other","date":"2026-11-28","reServiceDate":"2027-02-28",
                                 "description":"Manual invoice","subtotal":500,"tax":0,"total":500,
                                 "lineItems":[{"name":"Annual service","quantity":1,"unitPrice":500}],
                                 "customerDetails":{"customerName":"Manual Customer",
                                   "email":"manual.customer@example.com","mobile":"+919999999999",
                                   "billingAddress":"1 Manual Road","serviceAddress":"1 Manual Road"}}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").isNumber())
                .andExpect(jsonPath("$.issueDate").value("2026-11-28"))
                .andExpect(jsonPath("$.reServiceDate").value("2027-02-28"))
                .andReturn().getResponse().getContentAsString();
        long customerId = mapper.readTree(invoice).get("customerId").asLong();
        mvc.perform(get("/api/v1/customers/" + customerId)
                        .with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customer.name").value("Manual Customer"))
                .andExpect(jsonPath("$.customer.reServiceDate").value("2027-02-28"));
        List<Reminder> generated = reminders.findAllByBusinessIdOrderByIdDesc(
                users.findByEmailIgnoreCase("admin@servibrief.com").orElseThrow().getBusiness().getId());
        org.junit.jupiter.api.Assertions.assertTrue(generated.stream().anyMatch(reminder ->
                reminder.getCustomerId().equals(customerId) && reminder.isAutoGenerated()
                        && reminder.getDueDate().equals(LocalDate.of(2027, 2, 28))));

        long invoiceId = mapper.readTree(invoice).get("id").asLong();
        mvc.perform(put("/api/v1/invoices/" + invoiceId)
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":%d,"reServiceDate":"2027-03-10",
                                 "description":"Updated manual invoice","subtotal":500,"tax":0,"total":500}
                                """.formatted(customerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reServiceDate").value("2027-03-10"));
        mvc.perform(get("/api/v1/invoices/" + invoiceId)
                        .with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reServiceDate").value("2027-03-10"));
        mvc.perform(get("/api/v1/invoices")
                        .with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + invoiceId + ")].reServiceDate").value("2027-03-10"));
        mvc.perform(get("/api/v1/customers/" + customerId)
                        .with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customer.reServiceDate").value("2027-03-10"));
    }

    @Test
    void documentNumbersAreGeneratedAndClientValuesAreIgnored() throws Exception {
        AppUser admin = users.findByEmailIgnoreCase("admin@servibrief.com").orElseThrow();
        Customer customer = customers.findAllByBusinessIdOrderByIdDesc(admin.getBusiness().getId()).getFirst();
        String first = mvc.perform(post("/api/v1/quotations")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"number\":\"MANUAL-1\",\"title\":\"First generated quote\",\"customerId\":" +
                                customer.getId() + ",\"subtotal\":10,\"tax\":0,\"total\":10}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.number").value(org.hamcrest.Matchers.matchesPattern("QT-\\d{6}")))
                .andReturn().getResponse().getContentAsString();
        String second = mvc.perform(post("/api/v1/quotations")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"number\":\"MANUAL-2\",\"title\":\"Second generated quote\",\"customerId\":" +
                                customer.getId() + ",\"subtotal\":10,\"tax\":0,\"total\":10}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String firstNumber = mapper.readTree(first).get("number").asText();
        String secondNumber = mapper.readTree(second).get("number").asText();
        org.junit.jupiter.api.Assertions.assertNotEquals(firstNumber, secondNumber);

        mvc.perform(post("/api/v1/invoices")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"number\":\"MANUAL-INVOICE\",\"description\":\"Generated invoice\",\"customerId\":" +
                                customer.getId() + ",\"subtotal\":10,\"tax\":0,\"total\":10}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.number").value(org.hamcrest.Matchers.matchesPattern("INV-\\d{6}")));
    }

    @Test
    void catalogueServicesPersistAsInvoiceAndQuotationLineItems() throws Exception {
        AppUser admin = users.findByEmailIgnoreCase("admin@servibrief.com").orElseThrow();
        Customer customer = customers.findAllByBusinessIdOrderByIdDesc(admin.getBusiness().getId()).getFirst();
        mvc.perform(post("/api/v1/invoices")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Catalogue invoice\",\"customerId\":" + customer.getId() +
                                ",\"subtotal\":1499,\"tax\":0,\"total\":1499," +
                                "\"lineItems\":[{\"name\":\"Air conditioner preventive service\",\"description\":\"Filter and coil service\",\"quantity\":1,\"unitPrice\":1499}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.lineItems[0].name").value("Air conditioner preventive service"))
                .andExpect(jsonPath("$.lineItems[0].unitPrice").value(1499.0));
    }

    @Test
    void newDocumentsUseBusinessSettingsCurrency() throws Exception {
        mvc.perform(put("/api/v1/settings/current")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currency\":\"EUR\"}"))
                .andExpect(status().isOk());
        Customer customer = customers.findAllByBusinessIdOrderByIdDesc(
                users.findByEmailIgnoreCase("admin@servibrief.com").orElseThrow().getBusiness().getId()).getFirst();
        mvc.perform(post("/api/v1/quotations")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Currency test\",\"customerId\":" + customer.getId()
                                + ",\"subtotal\":10,\"tax\":0,\"total\":10}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currency").value("EUR"));
        mvc.perform(post("/api/v1/invoices")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Currency test\",\"customerId\":" + customer.getId()
                                + ",\"subtotal\":10,\"tax\":0,\"total\":10}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currency").value("EUR"));
    }

    @Test
    void zeroValueDocumentsAreRejected() throws Exception {
        Customer customer = customers.findAllByBusinessIdOrderByIdDesc(
                users.findByEmailIgnoreCase("admin@servibrief.com").orElseThrow().getBusiness().getId()).getFirst();
        String payload = "{\"customerId\":" + customer.getId()
                + ",\"subtotal\":0,\"tax\":0,\"total\":0,\"lineItems\":[{\"name\":\"Zero service\",\"quantity\":1,\"unitPrice\":0}]}";
        mvc.perform(post("/api/v1/quotations")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.replaceFirst("\\{", "{\"title\":\"Zero quote\",")))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(post("/api/v1/invoices")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.replaceFirst("\\{", "{\"description\":\"Zero invoice\",")))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void googleNewUserCompletesWithMobileAndPassword(CapturedOutput output) throws Exception {
        var google = oauth2Login()
                .attributes(attributes -> {
                    attributes.put("sub", "google-test-user");
                    attributes.put("email", "new.google.user@example.com");
                    attributes.put("name", "New Google User");
                });
        mvc.perform(get("/api/v1/auth/google/profile").with(google))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("new.google.user@example.com"))
                .andExpect(jsonPath("$.existing").value(false));
        mvc.perform(post("/api/v1/auth/google/complete").with(google)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"New Google User\",\"mobile\":\"+919999988888\",\"password\":\"securepass123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("new.google.user@example.com"))
                .andExpect(jsonPath("$.fullName").value("New Google User"));
        mvc.perform(get("/api/v1/auth/me")
                        .with(httpBasic("new.google.user@example.com", "securepass123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.business.name").value("New Google User's Service Business"));
        org.junit.jupiter.api.Assertions.assertTrue(output.getAll().contains("event=oauth_profile outcome=success"));
        org.junit.jupiter.api.Assertions.assertTrue(output.getAll().contains("event=oauth_registration outcome=success"));
        org.junit.jupiter.api.Assertions.assertFalse(output.getAll().contains("securepass123"));
    }

    @Test
    void deactivatedOauthMatchingUserIsDeniedEverywhere(CapturedOutput output) throws Exception {
        AppUser admin = users.findByEmailIgnoreCase("admin@servibrief.com").orElseThrow();
        AppUser inactive = new AppUser();
        inactive.setFullName("Inactive OAuth User");
        inactive.setEmail("inactive.oauth@example.com");
        inactive.setPasswordHash(encoder.encode("unused-password"));
        inactive.setRole("OWNER");
        inactive.setBusiness(admin.getBusiness());
        inactive.setActive(false);
        users.saveAndFlush(inactive);
        var google = oauth2Login()
                .attributes(attributes -> {
                    attributes.put("sub", "inactive-google-user");
                    attributes.put("email", "inactive.oauth@example.com");
                    attributes.put("name", "Inactive OAuth User");
                });

        mvc.perform(get("/api/v1/auth/google/profile").with(google))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ACCOUNT_INACTIVE"));
        mvc.perform(post("/api/v1/auth/google/complete").with(google)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mobile\":\"+919999900000\",\"password\":\"do-not-log-oauth-password\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ACCOUNT_INACTIVE"));
        mvc.perform(get("/api/v1/auth/me").with(google))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        mvc.perform(get("/api/v1/invoices").with(google))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        mvc.perform(get("/api/v1/auth/me").with(httpBasic("inactive.oauth@example.com", "unused-password")))
                .andExpect(status().isUnauthorized());
        org.junit.jupiter.api.Assertions.assertTrue(output.getAll().contains("event=oauth_profile outcome=failure"));
        org.junit.jupiter.api.Assertions.assertTrue(output.getAll().contains("event=oauth_registration outcome=failure"));
        org.junit.jupiter.api.Assertions.assertFalse(output.getAll().contains("do-not-log-oauth-password"));
    }

    @Test
    void partialPaymentUpdatesBalanceAndStatus() throws Exception {
        Customer customer = customers.findAllByBusinessIdOrderByIdDesc(
                users.findByEmailIgnoreCase("admin@servibrief.com").orElseThrow().getBusiness().getId()).getFirst();
        String invoiceJson = mvc.perform(post("/api/v1/invoices")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Partial payment test\",\"customerId\":" + customer.getId()
                                + ",\"subtotal\":1000,\"tax\":0,\"total\":1000}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long invoiceId = mapper.readTree(invoiceJson).get("id").asLong();
        mvc.perform(post("/api/v1/payments")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invoiceId\":" + invoiceId + ",\"amount\":350,\"method\":\"UPI\"}"))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/v1/invoices/" + invoiceId)
                        .with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PARTIALLY_PAID"))
                .andExpect(jsonPath("$.balance").value(650.0));
    }

    @Test
    void paymentAmountUsesExactDecimalStringsAndRejectsExcessScale() throws Exception {
        Customer customer = customers.findAllByBusinessIdOrderByIdDesc(
                users.findByEmailIgnoreCase("admin@servibrief.com").orElseThrow().getBusiness().getId()).getFirst();
        String invoiceJson = mvc.perform(post("/api/v1/invoices")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Precision test\",\"customerId\":" + customer.getId()
                                + ",\"subtotal\":0.30,\"tax\":0,\"total\":0.30}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long invoiceId = mapper.readTree(invoiceJson).get("id").asLong();
        mvc.perform(post("/api/v1/payments")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invoiceId\":" + invoiceId + ",\"amount\":\"0.10\",\"method\":\"CASH\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(0.10));
        mvc.perform(post("/api/v1/payments")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invoiceId\":" + invoiceId + ",\"amount\":\"0.001\",\"method\":\"CASH\"}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void monetaryFieldsRejectExcessScaleAndLineExtensionsRoundExactly() throws Exception {
        AppUser admin = users.findByEmailIgnoreCase("admin@servibrief.com").orElseThrow();
        Customer customer = customers.findAllByBusinessIdOrderByIdDesc(admin.getBusiness().getId()).getFirst();

        mvc.perform(post("/api/v1/catalogue")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Invalid price\",\"category\":\"Test\",\"price\":\"1.001\"}"))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(post("/api/v1/quotations")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Invalid unit price\",\"customerId\":" + customer.getId()
                                + ",\"lineItems\":[{\"name\":\"Service\",\"quantity\":1,\"unitPrice\":\"1.001\"}]}"))
                .andExpect(status().isUnprocessableEntity());

        mvc.perform(post("/api/v1/invoices")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Rounded extension\",\"customerId\":" + customer.getId()
                                + ",\"tax\":\"0.00\",\"lineItems\":[{\"name\":\"Service\",\"quantity\":\"1.005\",\"unitPrice\":\"1.00\"}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subtotal").value(1.01))
                .andExpect(jsonPath("$.total").value(1.01))
                .andExpect(jsonPath("$.balance").value(1.01));
    }

    @Test
    void legacyOverpaymentIsClampedAndMarkedPaid() throws Exception {
        AppUser admin = users.findByEmailIgnoreCase("admin@servibrief.com").orElseThrow();
        Customer customer = customers.findAllByBusinessIdOrderByIdDesc(admin.getBusiness().getId()).getFirst();
        Invoice invoice = new Invoice();
        invoice.setBusiness(admin.getBusiness());
        invoice.setCustomerId(customer.getId());
        invoice.setNumber("INV-OVERPAID-" + System.nanoTime());
        invoice.setDescription("Legacy overpayment");
        invoice.setSubtotal(new BigDecimal("10"));
        invoice.setTax(BigDecimal.ZERO);
        invoice.setTotal(new BigDecimal("10"));
        invoice.setBalance(new BigDecimal("-1"));
        invoice.setStatus("PARTIALLY_PAID");
        invoice.setCreatedBy(admin.getEmail());
        invoice.setUpdatedBy(admin.getEmail());
        invoices.saveAndFlush(invoice);
        Payment overpayment = new Payment();
        overpayment.setBusiness(admin.getBusiness());
        overpayment.setInvoiceId(invoice.getId());
        overpayment.setAmount(new BigDecimal("11"));
        overpayment.setCreatedBy(admin.getEmail());
        overpayment.setUpdatedBy(admin.getEmail());
        payments.saveAndFlush(overpayment);
        mvc.perform(get("/api/v1/invoices").with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isOk());
        Invoice repaired = invoices.findById(invoice.getId()).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals(0, repaired.getBalance().compareTo(BigDecimal.ZERO));
        org.junit.jupiter.api.Assertions.assertEquals("PAID", repaired.getStatus());
    }

    @Test
    void invoiceStatusIsDerivedAndUnpaidInvoicesCannotBeMarkedPaid() throws Exception {
        Customer customer = customers.findAllByBusinessIdOrderByIdDesc(
                users.findByEmailIgnoreCase("admin@servibrief.com").orElseThrow().getBusiness().getId()).getFirst();
        String created = mvc.perform(post("/api/v1/invoices")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Status integrity\",\"customerId\":" + customer.getId()
                                + ",\"subtotal\":100,\"tax\":0,\"total\":100,\"balance\":0,\"status\":\"PAID\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.balance").value(100.0))
                .andExpect(jsonPath("$.status").value("DUE"))
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(created).get("id").asLong();

        mvc.perform(put("/api/v1/invoices/" + id)
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":" + customer.getId()
                                + ",\"description\":\"Still unpaid\",\"total\":100,\"balance\":0,\"status\":\"PAID\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(100.0))
                .andExpect(jsonPath("$.status").value("DUE"));

        Invoice persisted = invoices.findById(id).orElseThrow();
        persisted.setBalance(BigDecimal.ZERO);
        persisted.setStatus("PAID");
        invoices.saveAndFlush(persisted);
        mvc.perform(get("/api/v1/invoices/" + id).with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(100.0))
                .andExpect(jsonPath("$.status").value("DUE"));

        corruptInvoice(id);
        mvc.perform(get("/api/v1/invoices").with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + id + ")].balance").value(org.hamcrest.Matchers.contains(100.0)))
                .andExpect(jsonPath("$[?(@.id == " + id + ")].status").value(org.hamcrest.Matchers.contains("DUE")));

        corruptInvoice(id);
        mvc.perform(get("/api/v1/dashboard").with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recentInvoices[?(@.id == " + id + ")].balance").value(org.hamcrest.Matchers.contains(100.0)))
                .andExpect(jsonPath("$.recentInvoices[?(@.id == " + id + ")].status").value(org.hamcrest.Matchers.contains("DUE")));

        corruptInvoice(id);
        mvc.perform(get("/api/v1/customers/" + customer.getId()).with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timeline[?(@.id == " + id + " && @.type == 'invoice')].status")
                        .value(org.hamcrest.Matchers.contains("DUE")));
    }

    @Test
    void customerCrudPersists() throws Exception {
        String body = """
                {"name":"Anita Desai","email":"anita@example.com","phone":"+91 90000 12345","address":"Bengaluru"}
                """;
        String response = mvc.perform(post("/api/v1/customers")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(response).get("id").asLong();
        mvc.perform(get("/api/v1/customers/" + id)
                        .with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customer.name").value("Anita Desai"));
        mvc.perform(put("/api/v1/customers/" + id)
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"INACTIVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"));
    }

    @Test
    void convertingQuoteAndRecordingPaymentUpdateFinancialState() throws Exception {
        AppUser admin = users.findByEmailIgnoreCase("admin@servibrief.com").orElseThrow();
        Customer customer = customers.findAllByBusinessIdOrderByIdDesc(admin.getBusiness().getId()).getFirst();
        Quotation quote = new Quotation();
        quote.setBusiness(admin.getBusiness()); quote.setCustomerId(customer.getId()); quote.setNumber("QT-TEST-1");
        quote.setTitle("Test conversion"); quote.setSubtotal(new BigDecimal("100"));
        quote.setTax(new BigDecimal("18")); quote.setTotal(new BigDecimal("118")); quote.setStatus("APPROVED");
        quote.setLineItems(List.of(lineItem("Inspection", "Full inspection", new BigDecimal("2"), new BigDecimal("50"))));
        quote.setCreatedBy(admin.getEmail()); quote.setUpdatedBy(admin.getEmail()); quotations.save(quote);

        String converted = mvc.perform(post("/api/v1/quotations/" + quote.getId() + "/convert")
                        .with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(118.0))
                .andExpect(jsonPath("$.quotationId").value(quote.getId()))
                .andExpect(jsonPath("$.issueDate").isNotEmpty())
                .andExpect(jsonPath("$.lineItems[0].name").value("Inspection"))
                .andReturn().getResponse().getContentAsString();
        long invoiceId = mapper.readTree(converted).get("id").asLong();
        String payment = "{\"invoiceId\":" + invoiceId + ",\"amount\":118,\"method\":\"CARD\",\"paidOn\":\"" + LocalDate.now() + "\"}";
        mvc.perform(post("/api/v1/payments")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON).content(payment))
                .andExpect(status().isCreated());
        Invoice invoice = invoices.findById(invoiceId).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals(0, invoice.getBalance().compareTo(BigDecimal.ZERO));
        org.junit.jupiter.api.Assertions.assertEquals("PAID", invoice.getStatus());
        mvc.perform(put("/api/v1/invoices/" + invoiceId)
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":" + customer.getId() + ",\"quotationId\":" + quote.getId()
                                + ",\"description\":\"Updated converted invoice\",\"total\":118,\"lineItems\":[{\"name\":\"Inspection\",\"quantity\":2,\"unitPrice\":59}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Updated converted invoice"));
        mvc.perform(get("/api/v1/dashboard/summary")
                        .with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPayments").isNumber());
    }

    private static QuotationLineItem lineItem(String name, String description, BigDecimal quantity, BigDecimal unitPrice) {
        QuotationLineItem item = new QuotationLineItem();
        item.setName(name); item.setDescription(description); item.setQuantity(quantity); item.setUnitPrice(unitPrice);
        return item;
    }

    private void corruptInvoice(long id) {
        Invoice invoice = invoices.findById(id).orElseThrow();
        invoice.setBalance(BigDecimal.ZERO);
        invoice.setStatus("PAID");
        invoices.saveAndFlush(invoice);
    }

    @Test
    void customerDetailCannotEscapeTenant() throws Exception {
        Business other = new Business();
        other.setName("Other Business"); other.setEmail("other@example.com");
        businesses.save(other);
        AppUser user = new AppUser();
        user.setFullName("Other Admin"); user.setEmail("other@servibrief.com");
        user.setPasswordHash(encoder.encode("secret")); user.setRole("OWNER"); user.setBusiness(other);
        users.save(user);
        Customer foreign = new Customer();
        foreign.setBusiness(other); foreign.setName("Private Person"); customers.save(foreign);
        mvc.perform(get("/api/v1/customers/" + foreign.getId())
                        .with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void frontendCompatibilityRoutesPersistTheirPayloads() throws Exception {
        String catalogue = """
                {"name":"Pump inspection","industry":"Equipment Maintenance","category":"Pumps",
                 "price":750.50,"unit":"visit","estimatedDuration":"45 minutes",
                 "nextServiceInterval":"6 months","status":"Active"}
                """;
        String created = mvc.perform(post("/api/v1/catalogue")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON).content(catalogue))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.price").value(750.50))
                .andExpect(jsonPath("$.industry").value("Equipment Maintenance"))
                .andReturn().getResponse().getContentAsString();
        long catalogueId = mapper.readTree(created).get("id").asLong();
        mvc.perform(put("/api/v1/catalogue/" + catalogueId)
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"price\":800}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(800.0));

        mvc.perform(post("/api/v1/team")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Meera Iyer\",\"email\":\"meera@example.com\",\"mobile\":\"+91 90000 22222\",\"jobTitle\":\"Senior Technician\",\"status\":\"Active\",\"password\":\"securepass123\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Meera Iyer"))
                .andExpect(jsonPath("$.mobile").value("+91 90000 22222"));

        mvc.perform(get("/api/v1/subscription")
                        .with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plan").value("MAX"))
                .andExpect(jsonPath("$.renewalDate").isNotEmpty());

        mvc.perform(put("/api/v1/settings/current")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"businessName\":\"ServiBrief Field Services\",\"currency\":\"INR\",\"validityDays\":45}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.businessName").value("ServiBrief Field Services"))
                .andExpect(jsonPath("$.validityDays").value(45));
        mvc.perform(get("/api/v1/settings")
                        .with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currency").value("INR"));

        mvc.perform(get("/api/v1/reports")
                        .with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.revenue").isNumber())
                .andExpect(jsonPath("$.approvedQuotations").isNumber())
                .andExpect(jsonPath("$.completedJobs").isNumber())
                .andExpect(jsonPath("$.retention").isNumber())
                .andExpect(jsonPath("$.series").isArray())
                .andExpect(jsonPath("$.series.length()").value(6));
        mvc.perform(get("/api/v1/reports/company")
                        .with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/activity")
                        .with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].employeeName").isNotEmpty());
    }

    @Test
    void employeesAreResourceIsolatedAndAdminTrackingUsesExactCreatorCounts() throws Exception {
        String emailA = "isolation-a-" + System.nanoTime() + "@example.com";
        String emailB = "isolation-b-" + System.nanoTime() + "@example.com";
        for (String[] employee : List.of(new String[]{emailA, "Employee A"}, new String[]{emailB, "Employee B"})) {
            mvc.perform(post("/api/v1/team").with(httpBasic("admin@servibrief.com", "password"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"" + employee[1] + "\",\"email\":\"" + employee[0]
                                    + "\",\"password\":\"employee-pass-1\",\"confirmPassword\":\"employee-pass-1\"}"))
                    .andExpect(status().isCreated());
        }

        long customerA = createId("/customers", "{\"name\":\"A customer\",\"createdBy\":\"forged@example.com\"}", emailA);
        long customerB = createId("/customers", "{\"name\":\"B customer\"}", emailB);
        mvc.perform(get("/api/v1/customers/" + customerA).with(httpBasic(emailA, "employee-pass-1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customer.createdBy").value(emailA));
        mvc.perform(get("/api/v1/customers/" + customerB).with(httpBasic(emailA, "employee-pass-1")))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/v1/customers/" + customerB).with(httpBasic(emailA, "employee-pass-1"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"hacked\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/customers/" + customerB).with(httpBasic(emailA, "employee-pass-1")))
                .andExpect(status().isNotFound());

        long quoteA = createId("/quotations", "{\"title\":\"A quote\",\"customerId\":" + customerA
                + ",\"lineItems\":[{\"name\":\"Service\",\"quantity\":1,\"unitPrice\":100}]}", emailA);
        long quoteB = createId("/quotations", "{\"title\":\"B quote\",\"customerId\":" + customerB
                + ",\"lineItems\":[{\"name\":\"Service\",\"quantity\":1,\"unitPrice\":200}]}", emailB);
        long invoiceA = createId("/invoices", "{\"description\":\"A invoice\",\"customerId\":" + customerA
                + ",\"subtotal\":100,\"tax\":0,\"total\":100}", emailA);
        long invoiceB = createId("/invoices", "{\"description\":\"B invoice\",\"customerId\":" + customerB
                + ",\"subtotal\":200,\"tax\":0,\"total\":200}", emailB);
        long recurringA = createId("/recurring-plans", "{\"customerId\":" + customerA
                + ",\"name\":\"A recurring\",\"startDate\":\"2027-01-01\"}", emailA);
        long recurringB = createId("/recurring-plans", "{\"customerId\":" + customerB
                + ",\"name\":\"B recurring\",\"startDate\":\"2027-01-01\"}", emailB);
        long reminderA = createId("/reminders", "{\"customerId\":" + customerA
                + ",\"title\":\"A reminder\",\"dueDate\":\"2027-02-01\"}", emailA);
        long reminderB = createId("/reminders", "{\"customerId\":" + customerB
                + ",\"title\":\"B reminder\",\"dueDate\":\"2027-02-01\"}", emailB);
        long adminReminderForA = createId("/reminders", "{\"customerId\":" + customerA
                + ",\"title\":\"Admin reminder for A\",\"dueDate\":\"2027-03-01\"}", "admin@servibrief.com");

        mvc.perform(get("/api/v1/customers").with(httpBasic(emailA, "employee-pass-1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + customerB + ")]").doesNotExist());
        mvc.perform(get("/api/v1/quotations/" + quoteB).with(httpBasic(emailA, "employee-pass-1")))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/v1/quotations/" + quoteB).with(httpBasic(emailA, "employee-pass-1"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"hacked\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/quotations/" + quoteB + "/convert").with(httpBasic(emailA, "employee-pass-1")))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/quotations/" + quoteB).with(httpBasic(emailA, "employee-pass-1")))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/quotations").with(httpBasic(emailA, "employee-pass-1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + quoteB + ")]").doesNotExist());
        mvc.perform(get("/api/v1/invoices/" + invoiceB).with(httpBasic(emailA, "employee-pass-1")))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/payments").with(httpBasic(emailA, "employee-pass-1"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invoiceId\":" + invoiceB + ",\"amount\":10}"))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/v1/invoices/" + invoiceB).with(httpBasic(emailA, "employee-pass-1"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"description\":\"hacked\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/invoices/" + invoiceB).with(httpBasic(emailA, "employee-pass-1")))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/recurring-plans/" + recurringB).with(httpBasic(emailA, "employee-pass-1")))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/recurring-plans").with(httpBasic(emailA, "employee-pass-1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + recurringB + ")]").doesNotExist());
        mvc.perform(delete("/api/v1/recurring-plans/" + recurringB).with(httpBasic(emailA, "employee-pass-1")))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/v1/recurring-plans/" + recurringA).with(httpBasic(emailA, "employee-pass-1"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"customerId\":" + customerB + "}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("IMMUTABLE_RECORD_RELATION"));
        mvc.perform(get("/api/v1/reminders/" + reminderB).with(httpBasic(emailA, "employee-pass-1")))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/reminders/" + reminderB).with(httpBasic(emailA, "employee-pass-1")))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/reminders").with(httpBasic(emailA, "employee-pass-1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + reminderA + ")]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.id == " + adminReminderForA + ")]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.id == " + reminderB + ")]").doesNotExist());
        mvc.perform(put("/api/v1/reminders/" + adminReminderForA).with(httpBasic(emailA, "employee-pass-1"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notes\":\"updated by customer owner\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdBy").value("admin@servibrief.com"))
                .andExpect(jsonPath("$.updatedBy").value(emailA));

        long serviceA = createId("/catalogue", "{\"name\":\"A catalogue\",\"category\":\"Test\",\"price\":10}", emailA);
        long serviceB = createId("/catalogue", "{\"name\":\"B catalogue\",\"category\":\"Test\",\"price\":20}", emailB);
        mvc.perform(get("/api/v1/catalogue").with(httpBasic(emailA, "employee-pass-1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + serviceA + ")]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.id == " + serviceB + ")]").isNotEmpty());
        mvc.perform(put("/api/v1/catalogue/" + serviceB).with(httpBasic(emailA, "employee-pass-1"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"hacked\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/catalogue/" + serviceB).with(httpBasic(emailA, "employee-pass-1")))
                .andExpect(status().isNotFound());

        String converted = mvc.perform(post("/api/v1/quotations/" + quoteA + "/convert")
                        .with(httpBasic(emailA, "employee-pass-1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdBy").value(emailA))
                .andExpect(jsonPath("$.customerId").value(customerA))
                .andReturn().getResponse().getContentAsString();
        long convertedId = mapper.readTree(converted).get("id").asLong();
        mvc.perform(post("/api/v1/payments").with(httpBasic(emailA, "employee-pass-1"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invoiceId\":" + convertedId + ",\"amount\":25,\"method\":\"CASH\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.createdBy").value(emailA));

        mvc.perform(get("/api/v1/invoices").with(httpBasic(emailA, "employee-pass-1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + invoiceB + ")]").doesNotExist())
                .andExpect(jsonPath("$[?(@.id == " + invoiceA + ")]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.id == " + convertedId + ")]").isNotEmpty());
        mvc.perform(get("/api/v1/activity/summary").with(httpBasic(emailA, "employee-pass-1")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/activity").with(httpBasic(emailA, "employee-pass-1")))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/customers").with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + customerA + ")].creatorName").value(org.hamcrest.Matchers.contains("Employee A")))
                .andExpect(jsonPath("$[?(@.id == " + customerB + ")].createdBy").value(org.hamcrest.Matchers.contains(emailB)));
        mvc.perform(get("/api/v1/employee-activity").with(httpBasic("admin@servibrief.com", "password"))
                        .param("employeeEmail", emailA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].customerCount").value(1))
                .andExpect(jsonPath("$[0].quotationCount").value(1))
                .andExpect(jsonPath("$[0].invoiceCount").value(2))
                .andExpect(jsonPath("$[0].serviceTemplateCount").value(1))
                .andExpect(jsonPath("$[0].recurringServiceCount").value(1))
                .andExpect(jsonPath("$[0].reminderCount").value(2))
                .andExpect(jsonPath("$[0].records").isArray());
    }

    private long createId(String path, String content, String email) throws Exception {
        String password = email.equals("admin@servibrief.com") ? "password" : "employee-pass-1";
        String response = mvc.perform(post("/api/v1" + path).with(httpBasic(email, password))
                        .contentType(MediaType.APPLICATION_JSON).content(content))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(response).get("id").asLong();
    }
}
