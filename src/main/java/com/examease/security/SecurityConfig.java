package com.examease.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

import java.time.LocalDateTime;
import java.util.Map;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final ObjectMapper objectMapper;

    public SecurityConfig(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // Session-based REST API using SameSite=Lax HttpOnly cookies (Postman & SPA friendly)
            .csrf(csrf -> csrf.disable())
            .securityContext(sc -> sc.securityContextRepository(securityContextRepository()))
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
            .exceptionHandling(eh -> eh
                .authenticationEntryPoint((req, res, ex) -> writeJsonError(res, HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized", "Please sign in to access this resource.", req.getRequestURI()))
                .accessDeniedHandler((req, res, ex) -> writeJsonError(res, HttpServletResponse.SC_FORBIDDEN, "Forbidden", "You do not have permission to perform this action.", req.getRequestURI()))
            )
            .authorizeHttpRequests(auth -> auth
                // Static frontend resources & pages (API endpoints enforce strict RBAC)
                .requestMatchers(
                    "/", "/index.html", "/login.html", "/register.html",
                    "/admin/**", "/teacher/**", "/student/**",
                    "/css/**", "/js/**", "/images/**", "/favicon.ico"
                ).permitAll()
                // Health & public APIs
                .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                .requestMatchers("/api/public/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                // Role-based API rules
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/exams").hasRole("TEACHER")
                .requestMatchers(HttpMethod.GET, "/api/exams/access-code/generate").hasRole("TEACHER")
                .requestMatchers(HttpMethod.POST, "/api/exams/*/access-code/generate").hasRole("TEACHER")
                .requestMatchers(HttpMethod.PUT, "/api/exams/*").hasRole("TEACHER")
                .requestMatchers(HttpMethod.PATCH, "/api/exams/*/availability", "/api/exams/*/access-code", "/api/exams/*/results-visibility").hasRole("TEACHER")
                .requestMatchers(HttpMethod.DELETE, "/api/exams/*").hasRole("TEACHER")
                .requestMatchers("/api/exams/teacher").hasRole("TEACHER")
                .requestMatchers("/api/exams/available").hasRole("STUDENT")
                .requestMatchers("/api/exams/*/questions/**").hasRole("TEACHER")
                .requestMatchers("/api/attempts/exams/*/start", "/api/attempts/*/submit", "/api/attempts/*/answer", "/api/attempts/*/questions/*/flag", "/api/attempts/*/flagged").hasRole("STUDENT")
                .requestMatchers(HttpMethod.GET, "/api/attempts/*").hasRole("STUDENT")
                .requestMatchers("/api/attempts/exam/*").hasAnyRole("TEACHER", "ADMIN")
                .requestMatchers("/api/results/my-history").hasRole("STUDENT")
                .requestMatchers("/api/results/exam/*").hasAnyRole("TEACHER", "ADMIN")
                .requestMatchers("/api/results/**").authenticated()
                .requestMatchers("/api/auth/me", "/api/auth/logout").authenticated()
                .anyRequest().authenticated()
            );

        return http.build();
    }

    private void writeJsonError(HttpServletResponse res, int status, String error, String message, String path) throws java.io.IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(res.getOutputStream(), Map.of(
            "timestamp", LocalDateTime.now().toString(),
            "status", status,
            "error", error,
            "message", message,
            "path", path
        ));
    }
}
