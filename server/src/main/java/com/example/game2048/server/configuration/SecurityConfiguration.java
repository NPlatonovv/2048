package com.example.game2048.server.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.beans.factory.annotation.Value;
import com.example.game2048.server.security.AuthRateLimiter;
import com.example.game2048.server.service.RefreshSessionService;
import com.example.game2048.server.security.AuthRateLimitFilter;
import com.example.game2048.server.security.ScoreRateLimitFilter;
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
            SecurityErrorHandler errors, AccessTokenService tokens, RefreshSessionService sessions,
            @Value("${app.auth.jwt.require-session-binding:true}") boolean requireBinding,
            @Value("${app.security.score-rate-limit.enabled:false}") boolean scoreLimitEnabled,
            @Value("${app.security.score-rate-limit.per-address:20}") int scorePerAddress,
            @Value("${app.security.score-rate-limit.global:120}") int scoreGlobal,
            @Value("${app.security.auth-rate-limit.enabled:false}") boolean rateLimitEnabled,
            @Value("${app.security.auth-rate-limit.per-address:30}") int perAddress,
            @Value("${app.security.auth-rate-limit.global:300}") int global,
            @Value("${app.security.auth-rate-limit.max-addresses:10000}") int maxAddresses) throws Exception {
        if (rateLimitEnabled) {
            http.addFilterBefore(new AuthRateLimitFilter(
                    new AuthRateLimiter(perAddress, global, maxAddresses), errors),
                    org.springframework.security.web.context.SecurityContextHolderFilter.class);
        }
        if (scoreLimitEnabled) {
            http.addFilterBefore(new ScoreRateLimitFilter(
                    new AuthRateLimiter(scorePerAddress, scoreGlobal, maxAddresses), errors),
                    org.springframework.security.web.context.SecurityContextHolderFilter.class);
        }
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
                .addFilterBefore(new AccessTokenAuthenticationFilter(tokens, errors, sessions, requireBinding),
                        AnonymousAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/challenge", "/api/v1/auth/google", "/api/v1/auth/refresh", "/api/v1/auth/logout").permitAll()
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
