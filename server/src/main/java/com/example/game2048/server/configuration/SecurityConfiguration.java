package com.example.game2048.server.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

import com.example.game2048.server.security.SecurityErrorHandler;
import com.example.game2048.server.security.AccessTokenService;
import com.example.game2048.server.security.AccessTokenAuthenticationFilter;

@Configuration
public class SecurityConfiguration {

    @Bean
    AuthenticationManager authenticationManager() {
        return authentication -> {
            throw new BadCredentialsException("Authentication is not available yet");
        };
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
            SecurityErrorHandler errors, AccessTokenService tokens) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .rememberMe(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(errors)
                        .accessDeniedHandler(errors))
                .addFilterBefore(new AccessTokenAuthenticationFilter(tokens, errors),
                        AnonymousAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/google", "/api/v1/auth/refresh", "/api/v1/auth/logout").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/boards/my", "/api/v1/players/me").authenticated()
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/players/me/nickname").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/v1/boards",
                                "/api/v1/boards/{id}/hide", "/api/v1/boards/{id}/publish",
                                "/api/v1/boards/{id}/leaderboard").authenticated()
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/api/v1/boards",
                                "/api/v1/boards/standard", "/api/v1/boards/{id}",
                                "/api/v1/boards/{id}/leaderboard").permitAll()
                        .anyRequest().denyAll())
                .build();
    }
}
