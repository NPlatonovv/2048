package com.example.game2048.server.dto;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.example.game2048.server.dto.request.CellRequest;
import com.example.game2048.server.dto.request.PublishBoardRequest;
import com.example.game2048.server.dto.request.SubmitScoreRequest;
import com.example.game2048.server.dto.request.UpdateNicknameRequest;
import com.example.game2048.server.entity.GridType;

import static org.junit.jupiter.api.Assertions.*;

class RequestValidationTest {

    private static ValidatorFactory validatorFactory;

    private static Validator validator;

    @BeforeAll
    static void setUp() {

        validatorFactory =
                Validation.buildDefaultValidatorFactory();

        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDown() {

        validatorFactory.close();
    }

    @Test
    void shouldAcceptValidNickname() {

        assertValid(
                new UpdateNicknameRequest("HexMaster")
        );
    }

    @Test
    void shouldRejectNullNickname() {

        assertInvalid(
                new UpdateNicknameRequest(null),
                "nickname"
        );
    }

    @Test
    void shouldRejectBlankNickname() {

        assertInvalid(
                new UpdateNicknameRequest("   "),
                "nickname"
        );
    }

    @Test
    void shouldAcceptMaximumNicknameLength() {

        assertValid(
                new UpdateNicknameRequest(
                        "a".repeat(50)
                )
        );
    }

    @Test
    void shouldRejectLongNickname() {

        assertInvalid(
                new UpdateNicknameRequest(
                        "a".repeat(51)
                ),
                "nickname"
        );
    }

    @Test
    void shouldAcceptValidPublishRequest() {

        assertValid(
                createPublishRequest(
                        createCells(9)
                )
        );
    }

    @Test
    void shouldRejectStandardBoardIdentifier() {

        PublishBoardRequest request =
                new PublishBoardRequest(
                        "square-4",
                        "Custom Board",
                        GridType.SQUARE,
                        createCells(9)
                );

        assertInvalid(request, "id");
    }

    @Test
    void shouldRejectMissingBoardIdentifier() {

        PublishBoardRequest request =
                new PublishBoardRequest(
                        null,
                        "Custom Board",
                        GridType.SQUARE,
                        createCells(9)
                );

        assertInvalid(request, "id");
    }

    @Test
    void shouldRejectBlankBoardName() {

        PublishBoardRequest request =
                new PublishBoardRequest(
                        UUID.randomUUID().toString(),
                        "   ",
                        GridType.SQUARE,
                        createCells(9)
                );

        assertInvalid(request, "name");
    }

    @Test
    void shouldRejectLongBoardName() {

        PublishBoardRequest request =
                new PublishBoardRequest(
                        UUID.randomUUID().toString(),
                        "a".repeat(51),
                        GridType.SQUARE,
                        createCells(9)
                );

        assertInvalid(request, "name");
    }

    @Test
    void shouldRejectMissingGridType() {

        PublishBoardRequest request =
                new PublishBoardRequest(
                        UUID.randomUUID().toString(),
                        "Custom Board",
                        null,
                        createCells(9)
                );

        assertInvalid(request, "gridType");
    }

    @Test
    void shouldRejectMissingCells() {

        assertInvalid(
                createPublishRequest(null),
                "cells"
        );
    }

    @Test
    void shouldRejectTooFewCells() {

        assertInvalid(
                createPublishRequest(createCells(6)),
                "cells"
        );
    }

    @Test
    void shouldRejectTooManyCells() {

        assertInvalid(
                createPublishRequest(createCells(62)),
                "cells"
        );
    }

    @Test
    void shouldAcceptMinimumCellCount() {

        assertValid(
                createPublishRequest(createCells(7))
        );
    }

    @Test
    void shouldAcceptMaximumCellCount() {

        assertValid(
                createPublishRequest(createCells(61))
        );
    }

    @Test
    void shouldValidateNestedCellCoordinates() {

        List<CellRequest> cells =
                new ArrayList<>(createCells(8));

        cells.add(new CellRequest(null, 0));

        assertInvalid(
                createPublishRequest(cells),
                "cells"
        );
    }

    @Test
    void shouldRejectNullCellElement() {

        List<CellRequest> cells =
                new ArrayList<>(createCells(8));

        cells.add(null);

        assertInvalid(
                createPublishRequest(cells),
                "cells"
        );
    }

    @Test
    void shouldRejectCoordinateOutsideAllowedRange() {

        assertInvalid(
                new CellRequest(61, 0),
                "x"
        );

        assertInvalid(
                new CellRequest(0, -61),
                "y"
        );
    }

    @Test
    void shouldAcceptBoundaryCoordinates() {

        assertValid(
                new CellRequest(-60, 60)
        );

        assertValid(
                new CellRequest(60, -60)
        );
    }

    @Test
    void shouldAcceptPositiveScore() {

        assertValid(
                new SubmitScoreRequest(2048L)
        );
    }

    @Test
    void shouldAcceptZeroScore() {

        assertValid(
                new SubmitScoreRequest(0L)
        );
    }

    @Test
    void shouldRejectNegativeScore() {

        assertInvalid(
                new SubmitScoreRequest(-1L),
                "score"
        );
    }

    @Test
    void shouldRejectMissingScore() {

        assertInvalid(
                new SubmitScoreRequest(null),
                "score"
        );
    }

    @Test
    void shouldAcceptLongScore() {

        assertValid(
                new SubmitScoreRequest(
                        4_294_967_296L
                )
        );
    }

    private PublishBoardRequest createPublishRequest(
            List<CellRequest> cells
    ) {

        return new PublishBoardRequest(
                UUID.randomUUID().toString(),
                "Custom Board",
                GridType.SQUARE,
                cells
        );
    }

    private List<CellRequest> createCells(int count) {

        List<CellRequest> cells = new ArrayList<>();

        for (int i = 0; i < count; i++) {

            cells.add(
                    new CellRequest(
                            i % 9,
                            i / 9
                    )
            );
        }

        return cells;
    }

    private void assertValid(Object request) {

        assertTrue(
                validator.validate(request).isEmpty()
        );
    }

    private void assertInvalid(
            Object request,
            String property
    ) {

        assertTrue(
                validator.validate(request)
                        .stream()
                        .anyMatch(violation ->
                                violation.getPropertyPath()
                                        .toString()
                                        .startsWith(property)
                        )
        );
    }
}