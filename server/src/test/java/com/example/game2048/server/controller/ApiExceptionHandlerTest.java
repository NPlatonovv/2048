package com.example.game2048.server.controller;

import java.security.Principal;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.game2048.server.exception.*;
import com.example.game2048.server.security.PlayerAuthenticationInterceptor;
import com.example.game2048.server.service.*;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ApiExceptionHandlerTest {
    private static final String BOARDS = "/api/v1/boards";
    private static final String ME = "/api/v1/players/me";
    private static final UUID PLAYER = UUID.fromString("12345678-1234-1234-1234-123456789abc");
    private static final Principal AUTH = PLAYER::toString;
    private BoardService boards;
    private PlayerService players;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        boards = mock(BoardService.class);
        players = mock(PlayerService.class);
        mvc = MockMvcBuilders.standaloneSetup(new BoardController(boards),
                        new PlayerController(players), new LeaderboardController(mock(LeaderboardService.class)),
                        new ParameterController())
                .addInterceptors(new PlayerAuthenticationInterceptor())
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void boardNotFoundHasStableContract() throws Exception {
        when(boards.getBoard("missing", null)).thenThrow(new BoardNotFoundException("private detail"));
        mvc.perform(get(BOARDS + "/missing"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("BOARD_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Board not found"))
                .andExpect(jsonPath("$.path").value(BOARDS + "/missing"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.fieldErrors").isEmpty());
    }

    @Test
    void playerNotFoundHasStableCode() throws Exception {
        when(players.getProfile(PLAYER)).thenThrow(new PlayerNotFoundException(PLAYER));
        mvc.perform(get(ME).principal(AUTH)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"));
    }

    @Test
    void invalidRequestHasStableCodeAndMessage() throws Exception {
        when(boards.browseBoards("", -1, 20)).thenThrow(new InvalidRequestException("Invalid pagination"));
        mvc.perform(get(BOARDS).param("page", "-1")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.message").value("Invalid pagination"));
    }

    @Test
    void forbiddenHasStableCode() throws Exception {
        when(boards.hideBoard(PLAYER, "custom")).thenThrow(new BoardAccessDeniedException("denied"));
        mvc.perform(post(BOARDS + "/custom/hide").principal(AUTH)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("BOARD_ACCESS_DENIED"));
    }

    @Test
    void conflictHasStableCode() throws Exception {
        when(boards.republishBoard(PLAYER, "square-4")).thenThrow(new BoardConflictException("Conflict"));
        mvc.perform(post(BOARDS + "/square-4/publish").principal(AUTH)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BOARD_CONFLICT"));
    }

    @Test
    void anonymousRequestHasJsonAndBearerChallenge() throws Exception {
        mvc.perform(get(ME).header("X-Player-Id", PLAYER.toString()))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
        verifyNoInteractions(players);
    }

    @Test
    void invalidPrincipalHasSameError() throws Exception {
        mvc.perform(get(ME).principal(() -> "invalid"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
        verifyNoInteractions(players);
    }

    @Test
    void invalidNicknameReportsField() throws Exception {
        mvc.perform(patch(ME + "/nickname").principal(AUTH).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("nickname"));
        verifyNoInteractions(players);
    }

    @Test
    void nestedValidationReportsCoordinate() throws Exception {
        mvc.perform(post(BOARDS).principal(AUTH).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":"550e8400-e29b-41d4-a716-446655440000","name":"Board",
                                "gridType":"SQUARE","cells":[{"x":0},{"x":1,"y":0},
                                {"x":2,"y":0},{"x":3,"y":0},{"x":4,"y":0},{"x":5,"y":0},{"x":6,"y":0}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("cells[0].y"));
        verifyNoInteractions(boards);
    }

    @Test
    void malformedJsonIsSanitized() throws Exception {
        mvc.perform(patch(ME + "/nickname").principal(AUTH).contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_JSON"))
                .andExpect(jsonPath("$.message").value("Request body is missing or invalid JSON"));
    }

    @Test
    void missingBodyHasSameError() throws Exception {
        mvc.perform(patch(ME + "/nickname").principal(AUTH).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_JSON"));
    }

    @Test
    void invalidQueryParameterHasStableCode() throws Exception {
        mvc.perform(get(BOARDS).param("page", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));
        verifyNoInteractions(boards);
    }

    @Test
    void missingRequiredParameterHasStableCode() throws Exception {
        mvc.perform(get("/test/required"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MISSING_PARAMETER"));
    }

    @Test
    void unsupportedMethodPreservesAllowHeader() throws Exception {
        mvc.perform(delete(ME)).andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"))
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    void unsupportedMediaTypeHasStableCode() throws Exception {
        mvc.perform(patch(ME + "/nickname").principal(AUTH).contentType(MediaType.TEXT_PLAIN).content("test"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
    }

    @Test
    void unexpectedExceptionDoesNotLeakInternalDetails() throws Exception {
        when(boards.getStandardBoards()).thenThrow(new IllegalStateException("private SQL and credentials"));
        mvc.perform(get(BOARDS + "/standard"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(jsonPath("$.exception").doesNotExist());
    }

    @RestController
    static class ParameterController {
        @GetMapping("/test/required")
        String required(@RequestParam("value") String value) {
            return value;
        }
    }
}
