package com.example.game2048.server.service;

import com.example.game2048.core.BoardDefinition;
import com.example.game2048.core.CellPosition;
import com.example.game2048.core.GameStatus;
import com.example.game2048.core.GridType;
import com.example.game2048.core.ReplayTrace;
import com.example.game2048.server.dto.request.SubmitScoreRequest;
import com.example.game2048.server.entity.Board;
import com.example.game2048.server.exception.InvalidRequestException;
import com.example.game2048.server.repository.BoardCellRepository;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ScoreProofVerifier {
    private final BoardCellRepository cells;
    private final boolean allowUnverified;

    public ScoreProofVerifier(BoardCellRepository cells,
            @Value("${app.auth.score.allow-unverified:false}") boolean allowUnverified) {
        this.cells = cells;
        this.allowUnverified = allowUnverified;
    }

    public void verify(Board board, SubmitScoreRequest request) {
        var proof = request.proof();
        if (proof == null) {
            if (allowUnverified) return;
            throw new InvalidRequestException("A completed game replay is required");
        }
        if (proof.version() == null || proof.seed() == null || proof.seed().length() > 20 || proof.actions() == null
                || request.score() == null || request.score() < 0 || request.score() % 4 != 0) {
            throw invalid();
        }
        final ReplayTrace trace;
        try {
            long seed = Long.parseLong(proof.seed());
            if (!Long.toString(seed).equals(proof.seed())) throw new IllegalArgumentException("Invalid seed");
            trace = new ReplayTrace(proof.version(), seed, proof.actions());
        } catch (IllegalArgumentException ex) { throw invalid(); }

        var positions = cells.findAllById_BoardIdOrderById_XAscId_YAsc(board.getId()).stream()
                .map(cell -> new CellPosition(cell.getX(), cell.getY())).collect(Collectors.toSet());
        var definition = new BoardDefinition(GridType.valueOf(board.getGridType().name()), positions);
        try {
            var state = trace.reconstruct(definition).getState();
            if ((state.getStatus() != GameStatus.GAME_OVER && state.getStatus() != GameStatus.FINISHED)
                    || state.getScore() != request.score()) throw invalid();
        } catch (IllegalArgumentException | ArithmeticException ex) { throw invalid(); }
    }

    private static InvalidRequestException invalid() { return new InvalidRequestException("Invalid game replay or score"); }
}
