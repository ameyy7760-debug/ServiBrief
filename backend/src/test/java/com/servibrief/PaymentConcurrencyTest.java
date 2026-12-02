package com.servibrief;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static com.servibrief.TenantEntities.Customer;
import static com.servibrief.TenantEntities.Invoice;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:servibrief-concurrency;DB_CLOSE_DELAY=-1",
        "servibrief.demo.enabled=true",
        "servibrief.demo.email=admin@servibrief.com",
        "servibrief.demo.password=password"
})
@AutoConfigureMockMvc
@ActiveProfiles("demo")
class PaymentConcurrencyTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired UserRepository users;
    @Autowired CustomerRepository customers;
    @Autowired InvoiceRepository invoices;
    @Autowired PaymentRepository payments;

    @Test
    void concurrentPaymentsCannotExceedBalance() throws Exception {
        var admin = users.findByEmailIgnoreCase("admin@servibrief.com").orElseThrow();
        List<Customer> seeded = customers.findAllByBusinessIdOrderByIdDesc(admin.getBusiness().getId());
        long customerId = seeded.getFirst().getId();
        String created = mvc.perform(post("/api/v1/invoices")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Concurrency test\",\"customerId\":" + customerId
                                + ",\"subtotal\":100,\"tax\":0,\"total\":100}"))
                .andReturn().getResponse().getContentAsString();
        long invoiceId = mapper.readTree(created).get("id").asLong();
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger createdPayments = new AtomicInteger();
        try (var executor = Executors.newFixedThreadPool(2)) {
            for (int i = 0; i < 2; i++) {
                executor.submit(() -> {
                    start.await();
                    int status = mvc.perform(post("/api/v1/payments")
                                    .with(httpBasic("admin@servibrief.com", "password"))
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("{\"invoiceId\":" + invoiceId
                                            + ",\"amount\":\"60.00\",\"method\":\"CARD\"}"))
                            .andReturn().getResponse().getStatus();
                    if (status == 201) createdPayments.incrementAndGet();
                    return status;
                });
            }
            start.countDown();
        }
        assertEquals(1, createdPayments.get());
        assertEquals(0, invoices.findById(invoiceId).orElseThrow().getBalance().compareTo(new java.math.BigDecimal("40.00")));
    }

    @Test
    void concurrentPaymentUpdateAndDeleteLeaveConsistentBalance() throws Exception {
        long invoiceId = createInvoice("100.00");
        long paymentId = createPayment(invoiceId, "40.00");
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var update = executor.submit(() -> {
                start.await();
                return mvc.perform(put("/api/v1/payments/" + paymentId)
                                .with(httpBasic("admin@servibrief.com", "password"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"amount\":\"70.00\"}"))
                        .andReturn().getResponse().getStatus();
            });
            var delete = executor.submit(() -> {
                start.await();
                return mvc.perform(delete("/api/v1/payments/" + paymentId)
                                .with(httpBasic("admin@servibrief.com", "password")))
                        .andReturn().getResponse().getStatus();
            });
            start.countDown();
            int updateStatus = update.get();
            int deleteStatus = delete.get();
            assertTrue(updateStatus == 200 || updateStatus == 404);
            assertTrue(deleteStatus == 204 || deleteStatus == 404);
        }
        Invoice invoice = invoices.findById(invoiceId).orElseThrow();
        assertEquals(0, invoice.getBalance().compareTo(new java.math.BigDecimal("100.00")));
        assertEquals("DUE", invoice.getStatus());
        org.junit.jupiter.api.Assertions.assertFalse(payments.findById(paymentId).isPresent());
    }

    @Test
    void invoiceUpdateAndPaymentCannotCreateAnInconsistentBalance() throws Exception {
        long invoiceId = createInvoice("100.00");
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var invoiceUpdate = executor.submit(() -> {
                start.await();
                return mvc.perform(put("/api/v1/invoices/" + invoiceId)
                                .with(httpBasic("admin@servibrief.com", "password"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"description\":\"Concurrent invoice update\","
                                        + "\"total\":\"50.00\",\"tax\":\"0.00\",\"lineItems\":[]}"))
                        .andReturn().getResponse().getStatus();
            });
            var payment = executor.submit(() -> {
                start.await();
                return mvc.perform(post("/api/v1/payments")
                                .with(httpBasic("admin@servibrief.com", "password"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"invoiceId\":" + invoiceId
                                        + ",\"amount\":\"60.00\",\"method\":\"CARD\"}"))
                        .andReturn().getResponse().getStatus();
            });
            start.countDown();
            assertTrue(invoiceUpdate.get() == 200 || invoiceUpdate.get() == 422);
            assertTrue(payment.get() == 201 || payment.get() == 422);
        }
        Invoice invoice = invoices.findById(invoiceId).orElseThrow();
        assertTrue(invoice.getBalance().signum() >= 0);
        if (payments.findAllByBusinessIdOrderByIdDesc(invoice.getBusiness().getId()).stream()
                .anyMatch(payment -> payment.getInvoiceId().equals(invoice.getId()))) {
            assertEquals("PARTIALLY_PAID", invoice.getStatus());
            assertEquals(0, invoice.getBalance().compareTo(new java.math.BigDecimal("40.00")));
        } else {
            assertEquals("DUE", invoice.getStatus());
            assertEquals(0, invoice.getBalance().compareTo(new java.math.BigDecimal("50.00")));
        }
    }

    private long createInvoice(String amount) throws Exception {
        var admin = users.findByEmailIgnoreCase("admin@servibrief.com").orElseThrow();
        long customerId = customers.findAllByBusinessIdOrderByIdDesc(admin.getBusiness().getId()).getFirst().getId();
        String created = mvc.perform(post("/api/v1/invoices")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Race test\",\"customerId\":" + customerId
                                + ",\"subtotal\":\"" + amount + "\",\"tax\":\"0.00\",\"total\":\"" + amount + "\"}"))
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(created).get("id").asLong();
    }

    private long createPayment(long invoiceId, String amount) throws Exception {
        String created = mvc.perform(post("/api/v1/payments")
                        .with(httpBasic("admin@servibrief.com", "password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invoiceId\":" + invoiceId + ",\"amount\":\"" + amount + "\",\"method\":\"CARD\"}"))
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(created).get("id").asLong();
    }

}
