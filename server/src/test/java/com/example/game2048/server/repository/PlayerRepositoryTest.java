package com.example.game2048.server.repository;

import java.util.UUID;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.example.game2048.server.entity.Player;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PlayerRepositoryTest {

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldSaveAndLoadPlayer() {

        Player player = new Player(
                UUID.randomUUID().toString(),
                "TestPlayer"
        );

        Player saved =
                playerRepository.saveAndFlush(player);

        UUID id = saved.getId();

        assertNotNull(id);

        entityManager.clear();

        Player loaded = playerRepository.findById(id)
                .orElseThrow();

        assertEquals(id, loaded.getId());

        assertEquals(
                player.getGoogleSubject(),
                loaded.getGoogleSubject()
        );

        assertEquals(
                "TestPlayer",
                loaded.getNickname()
        );

        assertNotNull(loaded.getCreatedAt());
        assertNotNull(loaded.getUpdatedAt());
    }

    @Test
    void shouldFindPlayerByGoogleSubject() {

        String subject = UUID.randomUUID().toString();

        Player saved = playerRepository.saveAndFlush(
                new Player(subject, "TestPlayer")
        );

        entityManager.clear();

        Player loaded = playerRepository
                .findByGoogleSubject(subject)
                .orElseThrow();

        assertEquals(
                saved.getId(),
                loaded.getId()
        );
    }

    @Test
    void shouldReturnEmptyForUnknownGoogleSubject() {

        assertTrue(
                playerRepository.findByGoogleSubject(
                        UUID.randomUUID().toString()
                ).isEmpty()
        );
    }

    @Test
    void shouldCheckPlayerExistenceByGoogleSubject() {

        String subject = UUID.randomUUID().toString();

        assertFalse(
                playerRepository.existsByGoogleSubject(
                        subject
                )
        );

        playerRepository.saveAndFlush(
                new Player(subject, "TestPlayer")
        );

        assertTrue(
                playerRepository.existsByGoogleSubject(
                        subject
                )
        );
    }

    @Test
    void shouldPersistNicknameChange() {

        Player player = playerRepository.saveAndFlush(
                new Player(
                        UUID.randomUUID().toString(),
                        "OldNickname"
                )
        );

        UUID id = player.getId();

        player.changeNickname("NewNickname");

        entityManager.flush();
        entityManager.clear();

        Player loaded = playerRepository.findById(id)
                .orElseThrow();

        assertEquals(
                "NewNickname",
                loaded.getNickname()
        );

        assertFalse(
                loaded.getUpdatedAt()
                        .isBefore(loaded.getCreatedAt())
        );
    }
}