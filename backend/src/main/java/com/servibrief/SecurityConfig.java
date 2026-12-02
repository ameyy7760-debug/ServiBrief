package com.servibrief;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    UserDetailsService userDetailsService(UserRepository users) {
        return username -> users.findByEmailIgnoreCase(username)
                .filter(TenantEntities.AppUser::isActive)
                .map(user -> User.withUsername(user.getEmail())
                        .password(user.getPasswordHash())
                        .authorities("ROLE_" + user.getRole())
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
    }

    @Bean
    DaoAuthenticationProvider authenticationProvider(UserDetailsService userDetailsService, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(encoder);
        return provider;
    }

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
                                            ObjectProvider<ClientRegistrationRepository> registrations,
                                            AuthService authService,
                                            SecurityAuditLogger securityAudit,
                                            CurrentTenant currentTenant,
                                            @Value("${servibrief.frontend-url:http://localhost:5173}") String frontendUrl) throws Exception {
        AuthorizationManager<RequestAuthorizationContext> ownerOrAdmin = (supplier, context) -> {
            var authentication = supplier.get();
            if (authentication == null || !authentication.isAuthenticated())
                return new AuthorizationDecision(false);
            try {
                String role = currentTenant.user(authentication).getRole();
                return new AuthorizationDecision("OWNER".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role));
            } catch (ApiException ex) {
                return new AuthorizationDecision(false);
            }
        };
        HttpSecurity configured = http.csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/v1/auth/login", "/api/v1/auth/register",
                                "/api/v1/auth/forgot-password", "/api/v1/auth/reset-password",
                                "/api/v1/auth/google/config", "/actuator/health", "/actuator/health/**",
                                "/oauth2/**", "/login/oauth2/**").permitAll()
                        .requestMatchers("/api/v1/auth/google/profile", "/api/v1/auth/google/complete",
                                "/api/v1/auth/logout", "/api/v1/auth/me").authenticated()
                        .requestMatchers(
                                "/api/v1/customers/**", "/api/v1/service-templates/**",
                                "/api/v1/service-catalog/**", "/api/v1/catalogue/**",
                                "/api/v1/quotations/**", "/api/v1/invoices/**", "/api/v1/payments/**",
                                "/api/v1/reminders/**", "/api/v1/recurring-plans/**",
                                "/api/v1/maintenance-plans/**", "/api/v1/notifications/**")
                            .authenticated()
                        .requestMatchers("/api/v1/**").access(ownerOrAdmin)
                        .anyRequest().authenticated())
                .httpBasic(basic -> basic.authenticationEntryPoint((request, response, ex) ->
                        writeSecurityError(response, 401, "UNAUTHENTICATED", "Authentication is required")))
                .exceptionHandling(exceptions -> exceptions
                        .accessDeniedHandler((request, response, ex) ->
                                writeSecurityError(response, 403, "FORBIDDEN", "This role cannot access the requested resource")));
        if (GoogleOAuthConfig.isConfigured(registrations)) {
            AuthenticationSuccessHandler successHandler = (request, response, authentication) -> {
                var principal = (org.springframework.security.oauth2.core.user.OAuth2User) authentication.getPrincipal();
                Object email = principal.getAttributes().get("email");
                try {
                    String destination = authService.googleUser(principal.getAttributes()).isPresent()
                            ? "/dashboard" : "/google-onboarding";
                    securityAudit.event("oauth", "success", email == null ? "oauth2-user" : email.toString());
                    response.sendRedirect(frontendUrl + destination);
                } catch (ApiException ex) {
                    org.springframework.security.core.context.SecurityContextHolder.clearContext();
                    var session = request.getSession(false);
                    if (session != null) session.invalidate();
                    securityAudit.event("oauth", "denied", email == null ? "oauth2-user" : email.toString());
                    response.sendRedirect(frontendUrl + "/login?oauthError=account_inactive");
                }

            };
            AuthenticationFailureHandler failureHandler = (request, response, exception) -> {
                securityAudit.event("oauth", "failure", "oauth2-user");
                response.sendRedirect(frontendUrl + "/login?oauthError=authentication_failed");
            };
            configured.oauth2Login(oauth -> oauth
                    .successHandler(successHandler)
                    .failureHandler(failureHandler));
        }
        return configured.build();
    }

    private static void writeSecurityError(jakarta.servlet.http.HttpServletResponse response,
                                           int status, String code, String message) throws java.io.IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("{\"status\":" + status + ",\"code\":\"" + code
                + "\",\"message\":\"" + message + "\"}");
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${servibrief.cors.allowed-origin:http://localhost:5173}") String allowedOrigin) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(allowedOrigin));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        configuration.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }
}
