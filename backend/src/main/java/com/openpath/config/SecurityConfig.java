package com.openpath.config;

import com.openpath.exception.ApiErrorResponse; // Reused from com.openpath.exception for consistent 401/403 JSON format
import com.openpath.security.JwtAuthenticationFilter;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, authException) ->
                    writeErrorResponse(response, HttpStatus.UNAUTHORIZED, "Authentication required", request.getRequestURI())
                )
                .accessDeniedHandler((request, response, accessDeniedException) ->
                    writeErrorResponse(response, HttpStatus.FORBIDDEN, "Access denied", request.getRequestURI())
                )
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/resources/mine").hasRole("CONTRIBUTOR")
                .requestMatchers(HttpMethod.GET, "/api/resources/review-queue").hasRole("REVIEWER")
                .requestMatchers(HttpMethod.GET, "/api/resources/*/file").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/resources", "/api/resources/*").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/learning-paths/**").permitAll()
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/resources").hasRole("CONTRIBUTOR")
                .requestMatchers(HttpMethod.POST, "/api/resources/upload").hasRole("CONTRIBUTOR")
                .requestMatchers(HttpMethod.PATCH, "/api/resources/*/review").hasRole("REVIEWER")
                .requestMatchers(HttpMethod.POST, "/api/resources/*/publish").hasRole("REVIEWER")
                .requestMatchers(HttpMethod.POST, "/api/resources/*/submit").hasRole("CONTRIBUTOR")
                .requestMatchers(HttpMethod.POST, "/api/learning-paths").hasRole("CONTRIBUTOR")
                .requestMatchers(HttpMethod.POST, "/api/learning-paths/*/publish").hasRole("CONTRIBUTOR")
                .requestMatchers(HttpMethod.POST, "/api/learning-paths/*/enroll").hasRole("LEARNER")
                .requestMatchers(HttpMethod.PATCH, "/api/enrollments/*/progress/*").hasRole("LEARNER")
                .requestMatchers(HttpMethod.POST, "/api/resources/*/bookmarks").hasRole("LEARNER")
                .requestMatchers("/api/bookmarks/**").hasRole("LEARNER")
                .requestMatchers("/api/notifications/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/reports/**").hasRole("REVIEWER")
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:3000", "http://localhost:5173"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    private void writeErrorResponse(
            HttpServletResponse response,
            HttpStatus status,
            String message,
            String path) throws IOException {
        // Build using ApiErrorResponse from com.openpath.exception so filter errors match GlobalExceptionHandler
        ApiErrorResponse body = ApiErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .path(path)
                .build();
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        String json = String.format(
                "{\"timestamp\":\"%s\",\"status\":%d,\"error\":\"%s\",\"message\":\"%s\",\"path\":\"%s\"}",
                body.getTimestamp(),
                body.getStatus(),
                body.getError(),
                body.getMessage(),
                body.getPath()
        );
        response.getWriter().write(json);
    }
}
