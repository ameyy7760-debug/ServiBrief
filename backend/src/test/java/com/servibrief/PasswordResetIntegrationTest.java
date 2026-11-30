package com.servibrief;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.servibrief.TenantEntities.AppUser;
import com.servibrief.TenantEntities.Business;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:servibrief-password-reset;DB_CLOSE_DELAY=-1",
        "servibrief.frontend-url=https://app.servibrief.test"
})
@AutoConfigureMockMvc
@Import(PasswordResetIntegrationTest.EmailTestConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
@Transactional
class PasswordResetIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired BusinessRepository businesses;
    @Autowired PasswordResetTokenRepository tokens;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired RecordingEmailSender mail;

    @BeforeEach
    void resetMail() {
        mail.reset();
    }

    @Test
    void allActiveRolesReceiveHashedSingleUseTokensButUnknownAndInactiveAccountsDoNot() throws Exception {
        for (String role : List.of("OWNER", "ADMIN", "EMPLOYEE")) {
            String email = "reset-" + role.toLowerCase() + System.nanoTime() + "@example.com";
            createUser(email, role, true);
            String unknownResponse = mvc.perform(post("/api/v1/auth/forgot-password")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"missing" + System.nanoTime() + "@example.com\"}"))
                    .andExpect(status().isAccepted())
                    .andReturn().getResponse().getContentAsString();
            String knownResponse = mvc.perform(post("/api/v1/auth/forgot-password")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"  " + email.toUpperCase() + "  \"}"))
                    .andExpect(status().isAccepted())
                    .andReturn().getResponse().getContentAsString();
            assertEquals(unknownResponse, knownResponse);
            awaitMailAttempts(roleNumber(role));

            MailMessage message = mail.messages.getLast();
            String rawToken = rawToken(message.resetUrl());
            PasswordResetToken saved = tokens.findAll().stream()
                    .filter(token -> token.getUser().getEmail().equals(email))
                    .findFirst().orElseThrow();
            assertEquals(email, message.recipient());
            assertEquals("https", URI.create(message.resetUrl()).getScheme());
            assertTrue(message.resetUrl().startsWith("https://app.servibrief.test/reset-password?token="));
            assertNotEquals(rawToken, saved.getTokenHash());
            assertEquals(PasswordResetService.hash(rawToken), saved.getTokenHash());
            assertFalse(saved.getTokenHash().contains(rawToken));
        }

        String inactiveEmail = "inactive-reset-" + System.nanoTime() + "@example.com";
        createUser(inactiveEmail, "OWNER", false);
        int sentBefore = mail.messages.size();
        mvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + inactiveEmail + "\"}"))
                .andExpect(status().isAccepted());
        assertEquals(sentBefore, mail.messages.size());
    }

    @Test
    void resetUpdatesBcryptPasswordRevokesTokensAndCannotBeReused() throws Exception {
        String email = "reset-once-" + System.nanoTime() + "@example.com";
        AppUser user = createUser(email, "EMPLOYEE", true);
        forgot(email);
        String first = rawToken(mail.messages.getFirst().resetUrl());
        forgot(email);
        String second = rawToken(mail.messages.getLast().resetUrl());

        mvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(first, "NewPassword!9", "NewPassword!9")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_RESET_TOKEN"));
        mvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(second, "NewPassword!9", "NewPassword!9")))
                .andExpect(status().isNoContent());
        AppUser updated = users.findById(user.getId()).orElseThrow();
        assertTrue(passwordEncoder.matches("NewPassword!9", updated.getPasswordHash()));
        assertNotEquals("NewPassword!9", updated.getPasswordHash());

        mvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(second, "AnotherPassword!9", "AnotherPassword!9")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_RESET_TOKEN"));
    }

    @Test
    void expiredMismatchedAndInactiveTokensFailGenerically() throws Exception {
        String email = "expired-" + System.nanoTime() + "@example.com";
        AppUser user = createUser(email, "ADMIN", true);
        forgot(email);
        String raw = rawToken(mail.messages.getFirst().resetUrl());
        PasswordResetToken saved = tokens.findByTokenHash(PasswordResetService.hash(raw)).orElseThrow();
        saved.setExpiresAt(Instant.now().minusSeconds(1));
        tokens.saveAndFlush(saved);

        mvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(raw, "NewPassword!9", "NewPassword!9")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The reset link is invalid or has expired."));
        mvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("not-a-token", "NewPassword!9", "different-password")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The reset link is invalid or has expired."));

        String inactiveEmail = "deactivated-" + System.nanoTime() + "@example.com";
        AppUser inactive = createUser(inactiveEmail, "EMPLOYEE", true);
        forgot(inactiveEmail);
        String inactiveToken = rawToken(mail.messages.getLast().resetUrl());
        inactive.setActive(false);
        users.saveAndFlush(inactive);
        mvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(inactiveToken, "NewPassword!9", "NewPassword!9")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_RESET_TOKEN"));
        assertTrue(users.findById(user.getId()).isPresent());
    }

    @Test
    void providerFailureRemainsGenericAndNeverLogsSecretsOrRecipient(CapturedOutput output) throws Exception {
        String email = "provider-failure-" + System.nanoTime() + "@example.com";
        createUser(email, "OWNER", true);
        mail.fail = true;
        mvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\"}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("If an active account")));
        awaitMailAttempts(1);
        assertFalse(output.getOut().contains(email));
        assertFalse(output.getOut().contains("token="));
    }

    @Test
    void perEmailRateLimitIsSilentAndReturnsGenericSuccess() throws Exception {
        String email = "limited-" + System.nanoTime() + "@example.com";
        createUser(email, "OWNER", true);
        for (int i = 0; i < 6; i++) {
            mvc.perform(post("/api/v1/auth/forgot-password")
                            .with(request -> {
                                request.setRemoteAddr("198.51.100.42");
                                return request;
                            })
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"" + email + "\"}"))
                    .andExpect(status().isAccepted());
        }
        awaitMailAttempts(5);
        assertEquals(5, mail.messages.size());
    }

    private void forgot(String email) throws Exception {
        int expected = mail.attempts.get() + 1;
        mvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\"}"))
                .andExpect(status().isAccepted());
        awaitMailAttempts(expected);
    }

    private void awaitMailAttempts(int expected) {
        long deadline = System.nanoTime() + java.time.Duration.ofSeconds(5).toNanos();
        while (mail.attempts.get() < expected && System.nanoTime() < deadline) {
            Thread.onSpinWait();
        }
        assertEquals(expected, mail.attempts.get());
    }

    private static int roleNumber(String role) {
        return List.of("OWNER", "ADMIN", "EMPLOYEE").indexOf(role) + 1;
    }

    private AppUser createUser(String email, String role, boolean active) {
        Business business = new Business();
        business.setName("Reset test " + email);
        business.setEmail(email);
        businesses.save(business);
        AppUser user = new AppUser();
        user.setFullName("Reset Test");
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode("OriginalPassword!"));
        user.setRole(role);
        user.setActive(active);
        user.setBusiness(business);
        return users.saveAndFlush(user);
    }

    private static String json(String token, String password, String confirm) {
        return "{\"token\":\"" + token + "\",\"newPassword\":\"" + password
                + "\",\"confirmPassword\":\"" + confirm + "\"}";
    }

    private static String rawToken(String resetUrl) {
        return URI.create(resetUrl).getRawQuery().substring("token=".length());
    }

    @TestConfiguration
    static class EmailTestConfiguration {
        @Bean
        @Primary
        RecordingEmailSender recordingEmailSender() {
            return new RecordingEmailSender();
        }
    }

    static final class RecordingEmailSender implements PasswordResetEmailSender {
        final List<MailMessage> messages = new CopyOnWriteArrayList<>();
        final AtomicInteger attempts = new AtomicInteger();
        volatile boolean fail;

        @Override
        public void sendPasswordReset(String recipientEmail, String resetUrl, long ttlMinutes) {
            attempts.incrementAndGet();
            if (fail) throw new IllegalStateException("simulated provider failure");
            messages.add(new MailMessage(recipientEmail, resetUrl, ttlMinutes));
        }

        void reset() {
            fail = false;
            attempts.set(0);
            messages.clear();
        }
    }

    record MailMessage(String recipient, String resetUrl, long ttlMinutes) {}
}
