package com.example.game2048.server.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateNicknameRequest(

        @NotBlank
        @Size(max = 50)
        String nickname

) {
}