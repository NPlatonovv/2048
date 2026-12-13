package com.example.game2048.server.dto.request;

import com.example.game2048.core.ReplayTrace;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ScoreProofRequest(@NotNull Integer version,
        @NotBlank @Size(max = 20) String seed,
        @NotNull @Size(max = ReplayTrace.MAX_ACTIONS) String actions) {}
