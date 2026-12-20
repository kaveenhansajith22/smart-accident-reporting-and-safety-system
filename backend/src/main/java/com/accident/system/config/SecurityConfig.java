package com.accident.system.config;

import com.accident.system.security.JwtAuthenticationFilter;
import com.accident.system.security.JwtService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;

@Configuration
public class SecurityConfig {

    // BCrypt turns "admin123" into a long one-way hash, so a leaked database does not leak passwords
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtService jwtService) throws Exception {
        http
            .csrf(csrf -> csrf.disable())                              // we use a token in a header, not cookies
            .headers(h -> h.frameOptions(f -> f.sameOrigin()))         // lets the H2 console open in a frame
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))  // the token is the login
            .authorizeHttpRequests(auth -> auth
                // PUBLIC: register, login, public map data, first aid, WebSocket handshakes
                .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/accidents/active", "/api/firstaid").permitAll()
                .requestMatchers("/ws/**").permitAll()   // the private WebSockets check the token themselves

                // ADMIN only
                .requestMatchers("/api/admin/**").hasRole("ADMIN")

                // SERVICE only
                .requestMatchers("/api/services/**").hasRole("SERVICE")
                .requestMatchers(HttpMethod.PATCH, "/api/accidents/*/accept", "/api/accidents/*/status").hasRole("SERVICE")

                // CITIZEN only (a volunteer is a citizen; the volunteer code checks the approval)
                .requestMatchers(HttpMethod.POST, "/api/accidents", "/api/accidents/*/photo",
                        "/api/accidents/*/confirm", "/api/accidents/*/volunteer/accept").hasRole("CITIZEN")
                .requestMatchers(HttpMethod.PATCH, "/api/accidents/*/volunteer/arrived").hasRole("CITIZEN")
                .requestMatchers(HttpMethod.GET, "/api/accidents/mine", "/api/accidents/*/photo").hasRole("CITIZEN")
                .requestMatchers("/api/volunteers/**").hasRole("CITIZEN")

                // any other API call needs a valid login
                .requestMatchers("/api/**").authenticated()

                // everything else: the static pages, scripts and styles
                .anyRequest().permitAll())
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, e) ->
                        writeError(response, 401, "Please log in"))
                .accessDeniedHandler((request, response, e) ->
                        writeError(response, 403, "You are not allowed to do this")))
            .addFilterBefore(new JwtAuthenticationFilter(jwtService), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    // Errors use the agreed format: { "message": "..." }
    private static void writeError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"message\":\"" + message + "\"}");
    }
}