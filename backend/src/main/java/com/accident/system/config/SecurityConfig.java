package com.accident.system.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    // BCrypt turns "admin123" into a long one-way hash, so a leaked database does not leak passwords
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // STAGE 0 ONLY: everything is open so the team can test. Real role rules come in Stage 2.
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())                         // we use JWT in a header, not cookies
            .headers(h -> h.frameOptions(f -> f.sameOrigin()))    // lets the H2 console open in a frame
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
        return http.build();
    }
}