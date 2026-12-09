package com.example.game2048.server.dto.request;

import com.example.game2048.server.validation.BoardGeometryValidator;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

public record CellRequest(

        @NotNull
        @Min(BoardGeometryValidator.MIN_COORDINATE)
        @Max(BoardGeometryValidator.MAX_COORDINATE)
        Integer x,

        @NotNull
        @Min(BoardGeometryValidator.MIN_COORDINATE)
        @Max(BoardGeometryValidator.MAX_COORDINATE)
        Integer y

) {
}