package com.servibrief;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Locale;
import java.util.UUID;

@Component
public class SecurityAuditLogger {
    private static final Logger log = LoggerFactory.getLogger(SecurityAuditLogger.class);

    public void event(String event, String outcome, String subject) {
        log.info("security_audit event={} outcome={} subject={} request_id={}",
                token(event), token(outcome), token(subject), requestId());
    }

    public String requestId() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            HttpServletRequest request = attributes.getRequest();
            String supplied = request.getHeader("X-Request-Id");
            if (supplied != null && supplied.matches("[A-Za-z0-9._:-]{1,64}"))
                return supplied;
            Object generated = request.getAttribute("servibrief.requestId");
            if (generated != null) return generated.toString();
            String id = UUID.randomUUID().toString();
            request.setAttribute("servibrief.requestId", id);
            return id;
        }
        return UUID.randomUUID().toString();
    }

    private static String token(String value) {
        if (value == null || value.isBlank()) return "unknown";
        String normalized = value.replaceAll("[^A-Za-z0-9@._:+-]", "_");
        return normalized.toLowerCase(Locale.ROOT);
    }
}
