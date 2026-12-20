package com.accident.system.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

// Runs once per request. If the request carries a valid token, it tells Spring Security who the user is.
// If there is no token or it is invalid, it does nothing, and the role rules then answer 401.
// NOTE: this class is deliberately NOT a @Component. SecurityConfig adds it to the security chain,
// and a @Component filter would also be registered a second time by Spring Boot.
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);

            jwtService.validate(token).ifPresent(data -> {
                // Spring Security's hasRole("ADMIN") looks for the authority "ROLE_ADMIN"
                var authority = new SimpleGrantedAuthority("ROLE_" + data.role().name());
                var authentication = new UsernamePasswordAuthenticationToken(data, null, List.of(authority));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            });
        }

        filterChain.doFilter(request, response);
    }
}