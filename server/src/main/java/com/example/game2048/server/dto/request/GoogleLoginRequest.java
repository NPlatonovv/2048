package com.example.game2048.server.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GoogleLoginRequest(@NotBlank @Size(max = 16384) String idToken, @Size(max = 43) String nonce) {
    public GoogleLoginRequest(String idToken) { this(idToken, null); }
    @Override
    public String toString() {
        return "GoogleLoginRequest[idToken=REDACTED]";
    }
}
