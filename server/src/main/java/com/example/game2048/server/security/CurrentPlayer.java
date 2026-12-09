package com.example.game2048.server.security;

import java.security.Principal;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class CurrentPlayer {
    private CurrentPlayer() {}

    public static UUID optional(Principal principal) {
        if (principal == null) return null;
        String name = principal.getName();
        try {
            UUID id = UUID.fromString(name);
            if (!id.toString().equals(name)) throw unauthorized();
            return id;
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw unauthorized();
        }
    }

    public static UUID require(Principal principal) {
        UUID id = optional(principal);
        if (id == null) throw unauthorized();
        return id;
    }

    private static ResponseStatusException unauthorized() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
    }
}
