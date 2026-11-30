package com.servibrief;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:production-readiness;DB_CLOSE_DELAY=-1;MODE=MSSQLServer",
        "servibrief.cors.allowed-origin=https://app.servibrief.test",
        "server.servlet.session.cookie.secure=true",
        "servibrief.demo.enabled=true",
        "servibrief.demo.email=admin@servibrief.com",
        "servibrief.demo.password=password"
})
@ActiveProfiles("demo")
@AutoConfigureMockMvc
class ProductionReadinessIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired SchedulerLeaseService leases;

    @Test
    void flywaySchemaSupportsJpaValidationDurableSessionsAndSchedulerState() throws Exception {
        assertEquals(1, jdbc.queryForObject(
                "select count(*) from information_schema.tables where upper(table_name) = 'SPRING_SESSION'",
                Integer.class));
        assertEquals(1, jdbc.queryForObject(
                "select count(*) from scheduler_locks where lock_name = 'reminder-notifications'",
                Integer.class));

        var login = mvc.perform(post("/api/v1/auth/login")
                        .header("Origin", "https://app.servibrief.test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@servibrief.com\",\"password\":\"password\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://app.servibrief.test"))
                .andReturn();
        assertTrue(login.getResponse().getCookies()[0].getSecure());
        assertTrue(jdbc.queryForObject("select count(*) from spring_session", Integer.class) > 0);
    }

    @Test
    void schedulerLeaseRejectsASecondOwnerUntilReleased() {
        AtomicInteger runs = new AtomicInteger();
        boolean acquired = leases.executeIfAcquired("reminder-notifications", Duration.ofMinutes(10), () -> {
            runs.incrementAndGet();
            assertFalse(leases.executeIfAcquired(
                    "reminder-notifications", Duration.ofMinutes(10), runs::incrementAndGet));
        });

        assertTrue(acquired);
        assertEquals(1, runs.get());
        assertNull(jdbc.queryForObject(
                "select owner_id from scheduler_locks where lock_name = 'reminder-notifications'",
                String.class));
    }
}
