package com.example.Nurse.security;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Value("${allowed.origins:http://localhost:5173}")
    private String allowedOriginsRaw;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // 1. Disable CSRF (Stateless APIs don't usually need it)
                .csrf(csrf -> csrf.disable())

                // 2. Enable CORS and link it to our configuration source
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))

                // 3. Set session management to stateless
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // 4. Request Authorization
                .authorizeHttpRequests(auth -> auth
                        // Preflight requests
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // Public authentication endpoints
                        .requestMatchers("/api/auth/login").permitAll()
                        .requestMatchers("/api/auth/login/verify-mfa").permitAll()
                        .requestMatchers("/api/auth/student/login").permitAll()

                        // Public health card QR scan endpoint (for emergency use - no auth required)
                        .requestMatchers("/api/health-card/scan").permitAll()

                        // Public Contact form endpoint
                        .requestMatchers("/api/contact").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/tickets").permitAll()

                        // Public screening questions endpoint (frontend needs this to render form)
                        .requestMatchers(HttpMethod.GET, "/api/screening/questions").permitAll()

                        // Permissions for APEX Protocol
                        .requestMatchers(HttpMethod.POST, "/apex/handshake").permitAll()

                        // Admin endpoints - require authentication (role check in service layer)
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/admin/audit-logs/**").hasRole("ADMIN")
                        .requestMatchers("/api/admin/active-sessions/**").hasRole("ADMIN")
                        .requestMatchers("/api/auth/register/nurse").hasRole("ADMIN")
                        .requestMatchers("/api/auth/register/school").hasRole("ADMIN")
                        .requestMatchers("/api/auth/logout").authenticated()

                        // All other endpoints require authentication
                        .anyRequest().authenticated())

                // 5. Add JWT Filter
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        // Parse allowed origins from application.properties (allowed.origins)
        // Trims spaces to avoid silent CORS failures
        List<String> allowedOrigins = Arrays.stream(allowedOriginsRaw.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();

        configuration.setAllowedOrigins(allowedOrigins);

        // Allowed HTTP methods
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));

        // Allowed Headers
        configuration.setAllowedHeaders(Arrays.asList(
                "Authorization",
                "Content-Type",
                "X-Requested-With",
                "Accept",
                "X-Apex-Session",
                "x-apex-session"
        ));

        // Allow cookies/auth headers to be sent
        configuration.setAllowCredentials(true);

        // How long the browser should cache the preflight response (1 hour)
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}