package com.example.game2048.server.controller;

import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.example.game2048.server.dto.request.*;
import com.example.game2048.server.dto.response.*;
import com.example.game2048.server.entity.*;
import com.example.game2048.server.exception.*;
import com.example.game2048.server.security.PlayerAuthenticationInterceptor;
import com.example.game2048.server.service.*;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ApiControllerTest {
    private static final String BOARDS = "/api/v1/boards";
    private static final String ME = "/api/v1/players/me";
    private static final String RANKING = BOARDS + "/square-4/leaderboard";
    private static final UUID PLAYER = UUID.fromString("12345678-1234-1234-1234-123456789abc");
    private static final Principal AUTH = PLAYER::toString;
    private static final String CUSTOM = "550e8400-e29b-41d4-a716-446655440000";
    private static final Instant TIME = Instant.parse("2026-01-01T00:00:00Z");
    private static final String PUBLICATION = """
            {"id":"550e8400-e29b-41d4-a716-446655440000","name":"Custom Board",
             "gridType":"SQUARE","cells":[{"x":0,"y":0},{"x":1,"y":0},
             {"x":2,"y":0},{"x":3,"y":0},{"x":4,"y":0},{"x":5,"y":0},{"x":6,"y":0}]}
            """;

    private PlayerService players;
    private BoardService boards;
    private LeaderboardService rankings;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        players = mock(PlayerService.class);
        boards = mock(BoardService.class);
        rankings = mock(LeaderboardService.class);
        mvc = MockMvcBuilders.standaloneSetup(new PlayerController(players),
                        new BoardController(boards), new LeaderboardController(rankings))
                .addInterceptors(new PlayerAuthenticationInterceptor())
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void standardBoardsArePublic() throws Exception {
        when(boards.getStandardBoards()).thenReturn(List.of());
        mvc.perform(get(BOARDS + "/standard")).andExpect(status().isOk())
                .andExpect(content().json("[]"));
        verify(boards).getStandardBoards();
    }

    @Test
    void catalogUsesDefaultPagination() throws Exception {
        when(boards.browseBoards("", 0, 20)).thenReturn(new BoardPageResponse(List.of(), 0, 20, 0, 0));
        mvc.perform(get(BOARDS)).andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0)).andExpect(jsonPath("$.size").value(20));
        verify(boards).browseBoards("", 0, 20);
    }

    @Test
    void catalogForwardsSearchAndPagination() throws Exception {
        when(boards.browseBoards("hex", 1, 5)).thenReturn(new BoardPageResponse(List.of(), 1, 5, 0, 0));
        mvc.perform(get(BOARDS).param("search", "hex").param("page", "1").param("size", "5"))
                .andExpect(status().isOk());
        verify(boards).browseBoards("hex", 1, 5);
    }

    @Test
    void rejectsMalformedPagination() throws Exception {
        mvc.perform(get(BOARDS).param("page", "abc")).andExpect(status().isBadRequest());
        verifyNoInteractions(boards);
    }

    @Test
    void mapsInvalidPaginationToBadRequest() throws Exception {
        when(boards.browseBoards("", -1, 20)).thenThrow(new InvalidRequestException("Invalid pagination"));
        mvc.perform(get(BOARDS).param("page", "-1")).andExpect(status().isBadRequest());
    }

    @Test
    void boardDetailsArePublic() throws Exception {
        when(boards.getBoard("square-4", null)).thenReturn(details("square-4"));
        mvc.perform(get(BOARDS + "/square-4")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("square-4"))
                .andExpect(jsonPath("$.cells[0].x").value(0));
        verify(boards).getBoard("square-4", null);
    }

    @Test
    void hiddenOrMissingBoardReturnsNotFound() throws Exception {
        when(boards.getBoard(CUSTOM, null)).thenThrow(new BoardNotFoundException("Not found"));
        mvc.perform(get(BOARDS + "/" + CUSTOM)).andExpect(status().isNotFound());
    }

    @Test
    void boardDetailsForwardAuthenticatedViewer() throws Exception {
        when(boards.getBoard(CUSTOM, PLAYER)).thenReturn(details(CUSTOM));
        mvc.perform(get(BOARDS + "/" + CUSTOM).principal(AUTH)).andExpect(status().isOk());
        verify(boards).getBoard(CUSTOM, PLAYER);
    }

    @Test
    void allProtectedEndpointsRejectAnonymousBeforeBodyValidation() throws Exception {
        for (MockHttpServletRequestBuilder request : List.of(get(ME), patch(ME + "/nickname"),
                get(BOARDS + "/my"), post(BOARDS), post(BOARDS + "/" + CUSTOM + "/hide"),
                post(BOARDS + "/" + CUSTOM + "/publish"), post(RANKING))) {
            mvc.perform(request).andExpect(status().isUnauthorized());
        }
        verifyNoInteractions(players, boards, rankings);
    }

    @Test
    void clientSuppliedIdentityCannotAuthenticate() throws Exception {
        mvc.perform(get(ME).header("X-Player-Id", PLAYER.toString())
                        .header("Authorization", "Bearer " + PLAYER).param("playerId", PLAYER.toString()))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(players);
    }

    @Test
    void malformedPrincipalIsRejected() throws Exception {
        mvc.perform(get(ME).principal(() -> "not-a-uuid")).andExpect(status().isUnauthorized());
        verifyNoInteractions(players);
    }

    @Test
    void profileUsesTrustedPrincipal() throws Exception {
        when(players.getProfile(PLAYER)).thenReturn(profile());
        mvc.perform(get(ME).principal(AUTH)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(PLAYER.toString()))
                .andExpect(jsonPath("$.googleSubject").doesNotExist());
        verify(players).getProfile(PLAYER);
    }

    @Test
    void nicknameUpdateForwardsValidatedRequest() throws Exception {
        when(players.updateNickname(PLAYER, new UpdateNicknameRequest("NewName"))).thenReturn(profile());
        mvc.perform(patch(ME + "/nickname").principal(AUTH).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nickname\":\"NewName\"}")).andExpect(status().isOk());
        verify(players).updateNickname(PLAYER, new UpdateNicknameRequest("NewName"));
    }

    @Test
    void blankNicknameIsRejectedBeforeService() throws Exception {
        mvc.perform(patch(ME + "/nickname").principal(AUTH).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nickname\":\"   \"}")).andExpect(status().isBadRequest());
        verifyNoInteractions(players);
    }

    @Test
    void myBoardsUsesTrustedPrincipal() throws Exception {
        when(boards.getMyBoards(PLAYER)).thenReturn(List.of());
        mvc.perform(get(BOARDS + "/my").principal(AUTH)).andExpect(status().isOk());
        verify(boards).getMyBoards(PLAYER);
    }

    @Test
    void publishForwardsRequestAndOwner() throws Exception {
        when(boards.publishBoard(eq(PLAYER), any(PublishBoardRequest.class))).thenReturn(details(CUSTOM));
        mvc.perform(post(BOARDS).principal(AUTH).contentType(MediaType.APPLICATION_JSON)
                .content(PUBLICATION)).andExpect(status().isOk());
        verify(boards).publishBoard(eq(PLAYER), argThat(r -> r.id().equals(CUSTOM)
                && r.gridType() == GridType.SQUARE && r.cells().size() == 7));
    }

    @Test
    void malformedPublicationIsRejected() throws Exception {
        mvc.perform(post(BOARDS).principal(AUTH).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isBadRequest());
        verifyNoInteractions(boards);
    }

    @Test
    void hideAndRepublishForwardOwner() throws Exception {
        when(boards.hideBoard(PLAYER, CUSTOM)).thenReturn(details(CUSTOM));
        when(boards.republishBoard(PLAYER, CUSTOM)).thenReturn(details(CUSTOM));
        mvc.perform(post(BOARDS + "/" + CUSTOM + "/hide").principal(AUTH)).andExpect(status().isOk());
        mvc.perform(post(BOARDS + "/" + CUSTOM + "/publish").principal(AUTH)).andExpect(status().isOk());
        verify(boards).hideBoard(PLAYER, CUSTOM);
        verify(boards).republishBoard(PLAYER, CUSTOM);
    }

    @Test
    void accessDeniedMapsToForbidden() throws Exception {
        when(boards.hideBoard(PLAYER, CUSTOM)).thenThrow(new BoardAccessDeniedException("Denied"));
        mvc.perform(post(BOARDS + "/" + CUSTOM + "/hide").principal(AUTH)).andExpect(status().isForbidden());
    }

    @Test
    void leaderboardIsPublicAndSupportsAuthenticatedViewer() throws Exception {
        when(rankings.getLeaderboard("square-4", null)).thenReturn(ranking());
        when(rankings.getLeaderboard("square-4", PLAYER)).thenReturn(ranking());
        mvc.perform(get(RANKING)).andExpect(status().isOk()).andExpect(jsonPath("$.totalPlayers").value(0));
        mvc.perform(get(RANKING).principal(AUTH)).andExpect(status().isOk());
        verify(rankings).getLeaderboard("square-4", null);
        verify(rankings).getLeaderboard("square-4", PLAYER);
    }

    @Test
    void scoreSubmissionForwardsLongScore() throws Exception {
        when(rankings.submitScore(PLAYER, "square-4", new SubmitScoreRequest(4294967296L))).thenReturn(ranking());
        mvc.perform(post(RANKING).principal(AUTH).contentType(MediaType.APPLICATION_JSON)
                .content("{\"score\":4294967296}")).andExpect(status().isOk());
        verify(rankings).submitScore(PLAYER, "square-4", new SubmitScoreRequest(4294967296L));
    }

    @Test
    void invalidScoreIsRejectedBeforeService() throws Exception {
        for (String body : List.of("{}", "{\"score\":-1}", "{\"score\":null}")) {
            mvc.perform(post(RANKING).principal(AUTH).contentType(MediaType.APPLICATION_JSON)
                    .content(body)).andExpect(status().isBadRequest());
        }
        verifyNoInteractions(rankings);
    }

    @Test
    void boardConflictMapsToConflict() throws Exception {
        when(rankings.submitScore(PLAYER, "square-4", new SubmitScoreRequest(1L)))
                .thenThrow(new BoardConflictException("Conflict"));
        mvc.perform(post(RANKING).principal(AUTH).contentType(MediaType.APPLICATION_JSON)
                .content("{\"score\":1}")).andExpect(status().isConflict());
    }

    @Test
    void missingPlayerMapsToNotFound() throws Exception {
        when(players.getProfile(PLAYER)).thenThrow(new PlayerNotFoundException(PLAYER));
        mvc.perform(get(ME).principal(AUTH)).andExpect(status().isNotFound());
    }

    private PlayerResponse profile() {
        return new PlayerResponse(PLAYER, "NewName", TIME);
    }

    private BoardDetailsResponse details(String id) {
        return new BoardDetailsResponse(id, "Board", GridType.SQUARE, BoardType.STANDARD,
                BoardStatus.PUBLISHED, null, null, 1, List.of(new CellResponse(0, 0)), TIME, TIME);
    }

    private LeaderboardResponse ranking() {
        return new LeaderboardResponse("square-4", List.of(), null, 0);
    }
}
