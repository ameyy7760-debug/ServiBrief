package com.servibrief;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
public class PasswordResetMailService {
    private static final Logger log = LoggerFactory.getLogger(PasswordResetMailService.class);
    private final PasswordResetEmailSender sender;
    private final SecurityAuditLogger audit;

    public PasswordResetMailService(PasswordResetEmailSender sender, SecurityAuditLogger audit) {
        this.sender = sender;
        this.audit = audit;
    }

    @Async("passwordResetMailExecutor")
    public void send(String recipientEmail, String resetUrl, long ttlMinutes) {
        try {
            sender.sendPasswordReset(recipientEmail, resetUrl, ttlMinutes);
            audit.event("password_reset_email", "success", "redacted");
        } catch (RuntimeException ex) {
            log.warn("Password reset email delivery failed; provider={} cause={}",
                    "resend", ex.getClass().getSimpleName());
            audit.event("password_reset_email", "failed", "redacted");
        }
    }

    @Bean(name = "passwordResetMailExecutor")
    ThreadPoolTaskExecutor passwordResetMailExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("password-reset-mail-");
        executor.setRejectedExecutionHandler((task, pool) ->
        {
            log.warn("Password reset email delivery failed; provider={} cause=queue_rejected", "resend");
            audit.event("password_reset_email", "failed", "redacted");
        });
        executor.initialize();
        return executor;
    }
}
