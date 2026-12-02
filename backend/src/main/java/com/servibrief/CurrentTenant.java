package com.servibrief;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import static com.servibrief.TenantEntities.AppUser;
import static com.servibrief.TenantEntities.Business;

@Service
public class CurrentTenant {
    private final UserRepository users;
    public CurrentTenant(UserRepository users) { this.users = users; }
    public AppUser user() {
        return user(SecurityContextHolder.getContext().getAuthentication());
    }
    public AppUser user(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) {
            throw new ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Authentication is required");
        }
        String identity = auth.getPrincipal() instanceof OAuth2User oauth
                && oauth.getAttribute("email") != null
                ? oauth.getAttribute("email").toString()
                : auth.getName();
        return users.findByEmailIgnoreCase(identity)
                .filter(AppUser::isActive)
                .orElseThrow(() -> new ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "User not found"));
    }
    public Business business() { return user().getBusiness(); }
    public String email() { return user().getEmail(); }
}
