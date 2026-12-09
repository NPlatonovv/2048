package com.example.game2048.server.service;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import com.example.game2048.server.dto.request.UpdateNicknameRequest;
import com.example.game2048.server.dto.response.PlayerResponse;
import com.example.game2048.server.entity.Player;
import com.example.game2048.server.exception.InvalidRequestException;
import com.example.game2048.server.exception.PlayerNotFoundException;
import com.example.game2048.server.mapper.PlayerMapper;
import com.example.game2048.server.repository.PlayerRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class PlayerServiceTest {

    private final PlayerRepository repository = mock(PlayerRepository.class);
    private final PlayerService service = new PlayerService(repository, new PlayerMapper());

    @Test
    void shouldReturnExistingPlayerWithoutInsert() {
        Player player = new Player("subject", "Existing");
        when(repository.findByGoogleSubject("subject")).thenReturn(Optional.of(player));

        assertEquals("Existing", service.getOrCreatePlayer("subject").nickname());
        verify(repository, never()).insertIfAbsent(anyString(), anyString());
    }

    @Test
    void shouldCreatePlayerWithGeneratedNickname() {
        Player player = new Player("subject", "Player_created");
        when(repository.findByGoogleSubject("subject"))
                .thenReturn(Optional.empty(), Optional.of(player));
        when(repository.insertIfAbsent(eq("subject"), anyString())).thenReturn(1);

        assertEquals("Player_created", service.getOrCreatePlayer("subject").nickname());
        verify(repository).insertIfAbsent(eq("subject"), matches("Player_[0-9a-f]{12}"));
    }

    @Test
    void shouldReturnWinningAccountAfterConcurrentInsert() {
        Player winner = new Player("subject", "Winner");
        when(repository.findByGoogleSubject("subject"))
                .thenReturn(Optional.empty(), Optional.of(winner));
        when(repository.insertIfAbsent(eq("subject"), anyString())).thenReturn(0);

        assertEquals("Winner", service.getOrCreatePlayer("subject").nickname());
        verify(repository, times(2)).findByGoogleSubject("subject");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", " subject", "subject ", "\u0000"})
    void shouldRejectInvalidSubject(String subject) {
        assertThrows(InvalidRequestException.class, () -> service.getOrCreatePlayer(subject));
        verifyNoInteractions(repository);
    }

    @Test
    void shouldRejectLongSubject() {
        assertThrows(InvalidRequestException.class, () -> service.getOrCreatePlayer("a".repeat(256)));
        verifyNoInteractions(repository);
    }

    @Test
    void shouldLoadProfile() {
        UUID id = UUID.randomUUID();
        Player player = mock(Player.class);
        when(player.getId()).thenReturn(id);
        when(player.getNickname()).thenReturn("Existing");
        when(repository.findById(id)).thenReturn(Optional.of(player));

        PlayerResponse response = service.getProfile(id);
        assertEquals(id, response.id());
        assertEquals("Existing", response.nickname());
    }

    @Test
    void shouldRejectMissingPlayer() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());
        assertThrows(PlayerNotFoundException.class, () -> service.getProfile(id));
        assertThrows(PlayerNotFoundException.class,
                () -> service.updateNickname(id, new UpdateNicknameRequest("New")));
    }

    @Test
    void shouldRejectNullPlayerId() {
        assertThrows(InvalidRequestException.class, () -> service.getProfile(null));
        verifyNoInteractions(repository);
    }

    @Test
    void shouldNormalizeAndUpdateNickname() {
        UUID id = UUID.randomUUID();
        Player player = new Player("subject", "Old");
        when(repository.findById(id)).thenReturn(Optional.of(player));

        assertEquals("New Name", service.updateNickname(id,
                new UpdateNicknameRequest("  New Name  ")).nickname());
        assertEquals("New Name", player.getNickname());
        verify(repository, never()).save(any(Player.class));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "Bad\nName", "\u0000"})
    void shouldRejectInvalidNickname(String nickname) {
        assertThrows(InvalidRequestException.class, () -> service.updateNickname(
                UUID.randomUUID(), new UpdateNicknameRequest(nickname)));
        verifyNoInteractions(repository);
    }

    @Test
    void shouldRejectLongNickname() {
        assertThrows(InvalidRequestException.class, () -> service.updateNickname(
                UUID.randomUUID(), new UpdateNicknameRequest("a".repeat(51))));
        verifyNoInteractions(repository);
    }

    @Test
    void shouldRejectNullRequest() {
        assertThrows(InvalidRequestException.class,
                () -> service.updateNickname(UUID.randomUUID(), null));
        verifyNoInteractions(repository);
    }
}
