package com.example.game2048.server.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.example.game2048.server.dto.request.UpdateNicknameRequest;
import com.example.game2048.server.dto.response.PlayerResponse;
import com.example.game2048.server.entity.Player;
import com.example.game2048.server.exception.InvalidRequestException;
import com.example.game2048.server.exception.PlayerNotFoundException;
import com.example.game2048.server.mapper.PlayerMapper;
import com.example.game2048.server.repository.PlayerRepository;

@Service
public class PlayerService {

    private final PlayerRepository playerRepository;
    private final PlayerMapper playerMapper;

    public PlayerService(
            PlayerRepository playerRepository,
            PlayerMapper playerMapper
    ) {
        this.playerRepository = playerRepository;
        this.playerMapper = playerMapper;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PlayerResponse getOrCreatePlayer(String googleSubject) {
        validateGoogleSubject(googleSubject);

        Player player = playerRepository.findByGoogleSubject(googleSubject)
                .orElseGet(() -> {
                    String nickname = "Player_" + UUID.randomUUID()
                            .toString().replace("-", "").substring(0, 12);

                    playerRepository.insertIfAbsent(googleSubject, nickname);

                    return playerRepository.findByGoogleSubject(googleSubject)
                            .orElseThrow(() -> new IllegalStateException(
                                    "Player registration did not produce an account"
                            ));
                });

        return playerMapper.toResponse(player);
    }

    @Transactional(readOnly = true)
    public PlayerResponse getProfile(UUID playerId) {
        return playerMapper.toResponse(requirePlayer(playerId));
    }

    @Transactional
    public PlayerResponse updateNickname(
            UUID playerId,
            UpdateNicknameRequest request
    ) {
        String nickname = normalizeNickname(request);
        Player player = requirePlayer(playerId);
        player.changeNickname(nickname);
        return playerMapper.toResponse(player);
    }

    private Player requirePlayer(UUID playerId) {
        if (playerId == null) {
            throw new InvalidRequestException("Player ID is required");
        }

        return playerRepository.findById(playerId)
                .orElseThrow(() -> new PlayerNotFoundException(playerId));
    }

    private void validateGoogleSubject(String subject) {
        if (subject == null || subject.isBlank() || subject.length() > 255
                || !subject.equals(subject.strip()) || subject.indexOf(0) >= 0) {
            throw new InvalidRequestException("Invalid Google Subject");
        }
    }

    private String normalizeNickname(UpdateNicknameRequest request) {
        if (request == null || request.nickname() == null
                || request.nickname().isBlank() || request.nickname().length() > 50
                || request.nickname().codePoints().anyMatch(Character::isISOControl)) {
            throw new InvalidRequestException(
                    "Nickname must contain 1 to 50 characters without control characters"
            );
        }

        return request.nickname().strip();
    }
}
