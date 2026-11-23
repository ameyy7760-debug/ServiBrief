package com.servibrief;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static com.servibrief.TenantEntities.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:servibrief-test;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@Transactional
class ApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired QuotationRepository quotations;
    @Autowired InvoiceRepository invoices;
    @Autowired CustomerRepository customers;
    @Autowired BusinessRepository businesses;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;

    @Test
    void loginAndMeUseDemoIdentity() throws Exception {
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@servibrief.com\",\"password\":\"password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@servibrief.com"))
                .andExpect(jsonPath("$.business.name").value("ServiBrief Demo Services"));
        mvc.perform(get("/api/v1/auth/me").with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("OWNER"));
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
    void quotationCreatesAndLinksFreeTextCustomer() throws Exception {
        String body = """
                {"title":"Water purifier service","total":1200,"subtotal":1200,"tax":0,
                 "date":"2026-11-23","dueDate":"2026-12-23",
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
                        .content("{\"name\":\"Meera Iyer\",\"email\":\"meera@example.com\",\"mobile\":\"+91 90000 22222\",\"jobTitle\":\"Senior Technician\",\"status\":\"Active\"}"))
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

        String branding = mvc.perform(post("/api/v1/branding")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Blue quote\",\"type\":\"Quotation\",\"accentColor\":\"#245A81\",\"status\":\"ACTIVE\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Blue quote"))
                .andReturn().getResponse().getContentAsString();
        long brandingId = mapper.readTree(branding).get("id").asLong();
        mvc.perform(delete("/api/v1/branding/" + brandingId)
                        .with(httpBasic("admin@servibrief.com", "password")))
                .andExpect(status().isNoContent());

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
}
