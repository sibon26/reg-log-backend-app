package com.auth.backend.config;

import com.auth.backend.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * Spring Security configuration.
 *
 * CSRF Note: This application uses JWT tokens delivered via HttpOnly cookies.
 * Because the frontend is a separate SPA origin (cross-origin), and we use
 * SameSite=Lax cookies, CSRF risk is mitigated for most attack vectors.
 * For production deployments where the SPA and API share the same site, enable
 * CsrfTokenRepository-based protection. For simplicity in a cross-origin SPA
 * setup, CSRF is disabled here and documented as an acceptable trade-off when
 * combined with SameSite cookie policy, CORS allowlist, and HTTPS.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final UserDetailsService userDetailsService;

    @Value("${cors.allowed-origins}")
    private String allowedOrigins;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // CSRF disabled – SPA uses SameSite=Lax HttpOnly cookie + strict CORS allowlist
            .csrf(AbstractHttpConfigurer::disable)
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // Public authentication endpoints
                .requestMatchers(HttpMethod.POST,
                    "/api/auth/register",
                    "/api/auth/signup",
                    "/api/auth/login",
                    "/api/auth/admin/login",
                    "/api/auth/forgot-password",
                    "/api/auth/verify-otp",
                    "/api/auth/reset-password"
                ).permitAll()
                // Logout is allowed (cookie is read server-side)
                .requestMatchers(HttpMethod.POST, "/api/auth/logout").permitAll()
                // Allow H2 Web Console
                .requestMatchers("/h2-console/**").permitAll()
                // Public Toy catalog browsing & storefront metadata
                .requestMatchers(HttpMethod.GET,
                    "/api/toys/**",
                    "/api/products/*/reviews",
                    "/api/categories/**",
                    "/api/reviews/**",
                    "/api/coupons/validate"
                ).permitAll()
                // Strict Role-Based Access Control for Admin Console
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/toys/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/toys/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/toys/**").hasRole("ADMIN")
                // Authenticated Customer Endpoints (Orders, Payments, Reviews, Wishlist, Stock Alerts, RAG Chatbot)
                .requestMatchers("/api/payments/**", "/api/orders/**", "/api/products/**", "/api/wishlist/**", "/api/stock-alerts/**", "/api/chat/**").authenticated()
                // All other endpoints require authentication
                .anyRequest().authenticated()
            )
            .headers(headers -> headers.frameOptions(frame -> frame.disable()))
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        // Supports exact origins and Vercel preview/production patterns alongside allowCredentials=true
        List<String> origins = Arrays.asList(allowedOrigins.split(",\\s*"));
        configuration.setAllowedOriginPatterns(origins);
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        configuration.setAllowedHeaders(Arrays.asList("*"));
        configuration.setAllowCredentials(true);   // required for cookie-based auth
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
