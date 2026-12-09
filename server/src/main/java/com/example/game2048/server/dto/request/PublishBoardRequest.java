package com.example.game2048.server.dto.request;

import java.util.List;

import com.example.game2048.server.entity.GridType;
import com.example.game2048.server.validation.BoardGeometryValidator;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PublishBoardRequest(

        @NotBlank
        @Pattern(
                regexp = "^[0-9a-f]{8}-[0-9a-f]{4}-"
                        + "[0-9a-f]{4}-[0-9a-f]{4}-"
                        + "[0-9a-f]{12}$",
                message = "Board ID must be a lowercase UUID"
        )
        String id,

        @NotBlank
        @Size(max = 50)
        String name,

        @NotNull
        GridType gridType,

        @NotNull
        @Size(
            min = BoardGeometryValidator.MIN_CELLS,
            max = BoardGeometryValidator.MAX_CELLS
        )
        List<@NotNull @Valid CellRequest> cells

) {
}