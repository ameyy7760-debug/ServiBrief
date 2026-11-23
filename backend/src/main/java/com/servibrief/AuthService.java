package com.servibrief;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Map;

import static com.servibrief.TenantEntities.AppUser;
import static com.servibrief.TenantEntities.Business;

@Service
public class AuthService {
    private final UserRepository users;
    private final BusinessRepository businesses;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final CurrentTenant tenant;

    public AuthService(UserRepository users, BusinessRepository businesses, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, CurrentTenant tenant) {
        this.users = users;
        this.businesses = businesses;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.tenant = tenant;
    }

    public Authentication authenticate(String email, String password) {
        return authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email.trim().toLowerCase(), password));
    }

    @Transactional
    public AppUser register(Map<String, Object> payload) {
        String fullName = required(payload, "fullName", "Full name");
        String email = required(payload, "email", "Email").trim().toLowerCase();
        String password = required(payload, "password", "Password");
        if (password.length() < 8) {
            throw new ApiException(org.springframework.http.HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "Password must contain at least 8 characters.");
        }
        if (users.findByEmailIgnoreCase(email).isPresent()) {
            throw new ApiException(org.springframework.http.HttpStatus.CONFLICT, "EMAIL_EXISTS",
                    "An account with this email already exists.");
        }

        Business business = new Business();
        business.setName(StringUtils.hasText(string(payload, "businessName"))
                ? string(payload, "businessName").trim() : fullName + "'s Service Business");
        business.setEmail(email);
        business.setPhone(string(payload, "mobile"));
        business.setCountry(defaultString(payload, "country", "IN"));
        business.setCurrency(defaultString(payload, "currency", "INR"));
        business.setTimezone(defaultString(payload, "timezone", "Asia/Kolkata"));
        businesses.save(business);

        AppUser user = new AppUser();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole("OWNER");
        user.setBusiness(business);
        return users.save(user);
    }

    public AppUser googleUser(Map<String, Object> attributes) {
        String email = required(attributes, "email", "Google email").trim().toLowerCase();
        return users.findByEmailIgnoreCase(email).orElseGet(() -> registerGoogleUser(email,
                defaultString(attributes, "name", email.substring(0, email.indexOf('@')))));
    }

    @Transactional
    AppUser registerGoogleUser(String email, String name) {
        if (!users.findByEmailIgnoreCase(email).isPresent()) {
            Business business = new Business();
            business.setName(name + "'s Service Business");
            business.setEmail(email);
            businesses.save(business);

            AppUser user = new AppUser();
            user.setFullName(name);
            user.setEmail(email);
            user.setPasswordHash(passwordEncoder.encode(java.util.UUID.randomUUID().toString()));
            user.setRole("OWNER");
            user.setBusiness(business);
            return users.save(user);
        }
        return users.findByEmailIgnoreCase(email).orElseThrow();
    }

    public Map<String, Object> principal(AppUser user) {
        return Map.of("id", user.getId(), "fullName", user.getFullName(), "email", user.getEmail(),
                "role", user.getRole(), "business", Map.of("id", user.getBusiness().getId(),
                        "name", user.getBusiness().getName(), "currency", user.getBusiness().getCurrency(),
                        "timezone", user.getBusiness().getTimezone()));
    }

    public AppUser currentUser(Authentication authentication) {
        return tenant.user(authentication);
    }

    private static String required(Map<String, Object> values, String key, String label) {
        String value = string(values, key);
        if (!StringUtils.hasText(value)) {
            throw new ApiException(org.springframework.http.HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    label + " is required.");
        }
        return value;
    }

    private static String defaultString(Map<String, Object> values, String key, String fallback) {
        String value = string(values, key);
        return StringUtils.hasText(value) ? value : fallback;
    }

    private static String string(Map<String, Object> values, String key) {
        Object value = values.get(key);
        return value == null ? "" : value.toString();
    }
}
