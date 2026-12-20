package com.accident.system.security;

import com.accident.system.enums.Role;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

// Reads who is logged in from the Spring Security context that JwtAuthenticationFilter filled.
// Only call it in endpoints that need a login. For others it throws, because there is nobody to return.
@Component
public class CurrentUserImpl implements CurrentUser {

    private JwtService.TokenData data() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof JwtService.TokenData data) {
            return data;
        }
        throw new IllegalStateException("No logged-in user for this request");
    }

    @Override
    public Long userId() {
        return data().userId();
    }

    @Override
    public Role role() {
        return data().role();
    }

    @Override
    public Long serviceId() {
        return data().serviceId();
    }
}