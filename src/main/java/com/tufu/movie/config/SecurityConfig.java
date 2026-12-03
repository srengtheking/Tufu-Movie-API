package com.tufu.movie.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfigurationSource;

import com.tufu.movie.security.Principals;

/**
 * Three kinds of callers:
 * <ul>
 * <li>anyone: sign-in endpoints, the published catalog and media files;</li>
 * <li>clients (authority {@code CLIENT}): profile, library, wallet, playback;</li>
 * <li>staff (authority {@code ADMIN}): everything under {@code /admin}, further narrowed by
 * permission codes with {@code @PreAuthorize} on each admin controller.</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            CorsConfigurationSource corsConfigurationSource) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource))
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                    .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                    .requestMatchers("/error").permitAll()

                    // Sign-in
                    .requestMatchers(HttpMethod.POST,
                            "/auth/register", "/auth/login", "/auth/social-login", "/auth/refresh",
                            "/auth/logout", "/auth/verify-email", "/auth/forgot-password", "/auth/reset-password",
                            "/admin/auth/login", "/admin/auth/refresh", "/admin/auth/logout").permitAll()

                    // Staff
                    .requestMatchers("/admin/**").hasAuthority(Principals.ADMIN)

                    // Public catalog. A client token, when sent, adds per-viewer fields.
                    .requestMatchers(HttpMethod.GET,
                            "/catalog/**", "/movies/**", "/series/**", "/seasons/**", "/genres/**",
                            "/coin-packages/**").permitAll()
                    // Images are public; video URLs carry their own signature, checked by MediaController.
                    .requestMatchers(HttpMethod.GET, "/media/**").permitAll()
                    .requestMatchers(HttpMethod.HEAD, "/media/**").permitAll()
                    // Payment provider callback, authenticated by HMAC signature.
                    .requestMatchers(HttpMethod.POST, "/payments/webhook").permitAll()

                    // Everything else belongs to a signed-in client.
                    .anyRequest().hasAuthority(Principals.CLIENT))
            .oauth2ResourceServer(oauth2 -> oauth2
                    .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));

        return http.build();
    }

    /**
     * Reads granted authorities from the token's "authorities" claim as-is
     * (e.g. "ADMIN", "ROLE_Admin", "CONTENT_MANAGE", "CLIENT"), so controllers can use
     * {@code @PreAuthorize("hasAuthority('CONTENT_MANAGE')")}.
     */
    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName(Principals.AUTHORITIES_CLAIM);
        authorities.setAuthorityPrefix("");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
