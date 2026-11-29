package com.servibrief;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Map;

import static com.servibrief.TenantEntities.AppUser;
import static com.servibrief.TenantEntities.Business;
import static com.servibrief.TenantEntities.BusinessSettings;
import static com.servibrief.TenantEntities.Subscription;

@Service
public class AuthService {
    private final UserRepository users;
    private final BusinessRepository businesses;
    private final BusinessSettingsRepository settings;
    private final SubscriptionRepository subscriptions;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final CurrentTenant tenant;
    private final SecurityAuditLogger audit;

    public AuthService(UserRepository users, BusinessRepository businesses, BusinessSettingsRepository settings,
                       SubscriptionRepository subscriptions, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, CurrentTenant tenant,
                       SecurityAuditLogger audit) {
        this.users = users;
        this.businesses = businesses;
        this.settings = settings;
        this.subscriptions = subscriptions;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.tenant = tenant;
        this.audit = audit;
    }

    public Authentication authenticate(String email, String password) {
        String normalizedEmail = email == null ? "unknown" : email.trim().toLowerCase();
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(normalizedEmail, password));
            audit.event("login", "success", normalizedEmail);
            return authentication;
        } catch (AuthenticationException ex) {
            audit.event("login", "failure", normalizedEmail);
            throw ex;
        }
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
        createBusinessSettings(business, fullName, email);
        createFreeSubscription(business, email);

        AppUser user = new AppUser();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole("OWNER");
        user.setBusiness(business);
        return users.save(user);
    }

    public java.util.Optional<AppUser> googleUser(Map<String, Object> attributes) {
        String email = required(attributes, "email", "Google email").trim().toLowerCase();
        return users.findByEmailIgnoreCase(email).flatMap(user -> {
            if (!user.isActive())
                throw inactiveOAuthUser();
            return java.util.Optional.of(user);
        });
    }

    @Transactional
    public AppUser completeGoogleRegistration(Map<String, Object> attributes, Map<String, Object> payload) {
        String email = required(attributes, "email", "Google email").trim().toLowerCase();
        String googleName = defaultString(attributes, "name", email.substring(0, email.indexOf('@')));
        String name = defaultString(payload, "fullName", googleName);
        final String registrationName = name.trim();
        String password = required(payload, "password", "Password");
        String mobile = required(payload, "mobile", "Mobile number");
        if (password.length() < 8)
            throw new ApiException(org.springframework.http.HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "Password must contain at least 8 characters.");
        java.util.Optional<AppUser> existing = users.findByEmailIgnoreCase(email);
        if (existing.isPresent() && !existing.get().isActive()) throw inactiveOAuthUser();
        return existing.orElseGet(() -> {
            Map<String, Object> registration = new java.util.HashMap<>(payload);
            registration.put("fullName", registrationName);
            registration.put("businessName", registrationName + "'s Service Business");
            registration.put("email", email);
            registration.put("mobile", mobile);
            registration.put("password", password);
            return register(registration);
        });
    }

    public Map<String, Object> googleProfile(Map<String, Object> attributes) {
        String email = required(attributes, "email", "Google email").trim().toLowerCase();
        java.util.Optional<AppUser> existing = users.findByEmailIgnoreCase(email);
        if (existing.isPresent() && !existing.get().isActive()) throw inactiveOAuthUser();
        return Map.of("fullName", defaultString(attributes, "name",
                        email.substring(0, email.indexOf('@'))),
                "email", email,
                "existing", existing.isPresent());
    }

    public Map<String, Object> principal(AppUser user) {
        return Map.of("id", user.getId(), "fullName", user.getFullName(), "email", user.getEmail(),
                "role", user.getRole(), "business", Map.of("id", user.getBusiness().getId(),
                        "name", user.getBusiness().getName(), "currency", user.getBusiness().getCurrency(),
                        "timezone", user.getBusiness().getTimezone()));
    }

    private void createBusinessSettings(Business business, String ownerName, String email) {
        BusinessSettings value = new BusinessSettings();
        value.setBusiness(business);
        value.setBusinessName(business.getName());
        value.setOwnerName(ownerName);
        value.setEmail(email);
        value.setCreatedBy(email);
        value.setUpdatedBy(email);
        settings.save(value);
    }

    private void createFreeSubscription(Business business, String email) {
        Subscription value = new Subscription();
        value.setBusiness(business);
        value.setPlanCode("FREE");
        value.setStatus("ACTIVE");
        value.setBillingCycle("MONTHLY");
        value.setStartedOn(java.time.LocalDate.now());
        value.setSeats(1);
        value.setCreatedBy(email);
        value.setUpdatedBy(email);
        subscriptions.save(value);
    }

    public AppUser currentUser(Authentication authentication) {
        return tenant.user(authentication);
    }

    private static ApiException inactiveOAuthUser() {
        return new ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED, "ACCOUNT_INACTIVE",
                "This account is inactive");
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
