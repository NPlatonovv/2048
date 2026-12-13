package com.example.game2048.server.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record SubmitScoreRequest(

        @NotNull
        @PositiveOrZero
        Long score,
        @Valid ScoreProofRequest proof

) {
    public SubmitScoreRequest(Long score) { this(score, null); }
}