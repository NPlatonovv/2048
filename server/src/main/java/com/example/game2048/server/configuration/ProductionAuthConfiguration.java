package com.example.game2048.server.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("prod")
public class ProductionAuthConfiguration {
    public ProductionAuthConfiguration(@Value("${app.auth.google.client-id:}") String googleClient,
            @Value("${app.auth.jwt.secret:}") String secret,
            @Value("${app.auth.google.nonce-required:true}") boolean nonceRequired,
            @Value("${app.auth.jwt.require-session-binding:true}") boolean bindingRequired,
            @Value("${app.auth.score.allow-unverified:false}") boolean unverified) {
        if (googleClient.isBlank() || secret.isBlank() || !nonceRequired || !bindingRequired || unverified) {
            throw new IllegalStateException("Production requires configured authentication, nonce and score verification");
        }
    }
}
