package com.example.game2048.server.controller;

import java.security.Principal;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import com.example.game2048.server.dto.request.PublishBoardRequest;
import com.example.game2048.server.dto.response.*;
import com.example.game2048.server.security.CurrentPlayer;
import com.example.game2048.server.security.RequiresPlayer;
import com.example.game2048.server.service.BoardService;

@RestController
@RequestMapping("/api/v1/boards")
public class BoardController {
    private final BoardService service;

    public BoardController(BoardService service) {
        this.service = service;
    }

    @GetMapping("/standard")
    public List<BoardSummaryResponse> getStandardBoards() {
        return service.getStandardBoards();
    }

    @RequiresPlayer
    @GetMapping("/my")
    public List<BoardSummaryResponse> getMyBoards(Principal principal) {
        return service.getMyBoards(CurrentPlayer.require(principal));
    }

    @GetMapping
    public BoardPageResponse browseBoards(
            @RequestParam(name = "search", defaultValue = "") String search,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        return service.browseBoards(search, page, size);
    }

    @GetMapping("/{id}")
    public BoardDetailsResponse getBoard(@PathVariable("id") String id,
            Principal principal) {
        return service.getBoard(id, CurrentPlayer.optional(principal));
    }

    @RequiresPlayer
    @PostMapping
    public BoardDetailsResponse publishBoard(Principal principal,
            @Valid @RequestBody PublishBoardRequest request) {
        return service.publishBoard(CurrentPlayer.require(principal), request);
    }

    @RequiresPlayer
    @PostMapping("/{id}/hide")
    public BoardDetailsResponse hideBoard(@PathVariable("id") String id,
            Principal principal) {
        return service.hideBoard(CurrentPlayer.require(principal), id);
    }

    @RequiresPlayer
    @PostMapping("/{id}/publish")
    public BoardDetailsResponse republishBoard(@PathVariable("id") String id,
            Principal principal) {
        return service.republishBoard(CurrentPlayer.require(principal), id);
    }
}
