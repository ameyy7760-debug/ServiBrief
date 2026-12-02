package com.servibrief;

import java.net.URI;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ResendPasswordResetEmailSender implements PasswordResetEmailSender {
    private final RestClient client;
    private final String apiKey;
    private final String fromEmail;

    public ResendPasswordResetEmailSender(
            @Value("${servibrief.resend.api-key:}") String apiKey,
            @Value("${servibrief.resend.from-email:ServiBrief Support <support@servibrief.com>}") String fromEmail) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(5_000);
        requestFactory.setReadTimeout(10_000);
        this.client = RestClient.builder()
                .requestFactory(requestFactory)
                .baseUrl("https://api.resend.com")
                .build();
        this.apiKey = apiKey;
        this.fromEmail = fromEmail;
    }

    @Override
    public void sendPasswordReset(String recipientEmail, String resetUrl, long ttlMinutes) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("Resend email is not configured");
        }
        URI parsed = URI.create(resetUrl);
        String htmlResetUrl = htmlEscape(parsed.toString());
        String html = """
                <div style="font-family:Arial,sans-serif;color:#172554;line-height:1.6">
                  <h2>ServiBrief password reset</h2>
                  <p>We received a request to reset your ServiBrief password.</p>
                  <p><a href="%s" style="display:inline-block;padding:12px 20px;background:#123a63;color:#fff;text-decoration:none;border-radius:8px">Reset your password</a></p>
                  <p>This link expires in %d minutes and can be used only once.</p>
                  <p>If you did not request this, you can safely ignore this email.</p>
                  <p>— ServiBrief Support</p>
                </div>
                """.formatted(htmlResetUrl, ttlMinutes);

        client.post()
                .uri("/emails")
                .header("Authorization", "Bearer " + apiKey)
                .body(Map.of(
                        "from", fromEmail,
                        "to", recipientEmail,
                        "subject", "Reset your ServiBrief password",
                        "html", html))
                .retrieve()
                .toBodilessEntity();
    }

    private static String htmlEscape(String value) {
        return value.replace("&", "&amp;").replace("\"", "&quot;")
                .replace("<", "&lt;").replace(">", "&gt;");
    }
}
