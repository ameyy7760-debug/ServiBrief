package com.servibrief;

public interface PasswordResetEmailSender {
    void sendPasswordReset(String recipientEmail, String resetUrl, long ttlMinutes);
}
