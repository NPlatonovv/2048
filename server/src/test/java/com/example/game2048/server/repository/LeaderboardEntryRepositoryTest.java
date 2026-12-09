package com.example.game2048.server.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.example.game2048.server.entity.Board;
import com.example.game2048.server.entity.GridType;
import com.example.game2048.server.entity.LeaderboardEntry;
import com.example.game2048.server.entity.LeaderboardEntryId;
import com.example.game2048.server.entity.Player;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class LeaderboardEntryRepositoryTest {

    @Autowired
    private LeaderboardEntryRepository leaderboardRepository;

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private BoardRepository boardRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldSaveAndLoadLeaderboardEntry() {

        Player player = createPlayer("TestPlayer");

        Board board = createBoard(player);

        Instant achievedAt = Instant.parse(
                "2026-01-01T12:00:00Z"
        );

        LeaderboardEntry entry = createEntry(
                player,
                board,
                2048L,
                achievedAt
        );

        entityManager.clear();

        LeaderboardEntry loaded = leaderboardRepository
                .findById(entry.getId())
                .orElseThrow();

        assertEquals(2048L, loaded.getBestScore());

        assertEquals(
                achievedAt,
                loaded.getAchievedAt()
        );

        assertEquals(
                player.getId(),
                loaded.getPlayer().getId()
        );

        assertEquals(
                board.getId(),
                loaded.getBoard().getId()
        );
    }

    @Test
    void shouldSupportLongScores() {

        Player player = createPlayer("TestPlayer");

        Board board = createBoard(player);

        long score = 4_294_967_296L;

        LeaderboardEntry entry = createEntry(
                player,
                board,
                score,
                Instant.now()
        );

        entityManager.clear();

        LeaderboardEntry loaded = leaderboardRepository
                .findById(entry.getId())
                .orElseThrow();

        assertEquals(score, loaded.getBestScore());
    }

    @Test
    void shouldRejectNegativeScore() {

        Player player = createPlayer("TestPlayer");

        Board board = createBoard(player);

        assertThrows(
                IllegalArgumentException.class,
                () -> new LeaderboardEntry(
                        player,
                        board,
                        -1L,
                        Instant.now()
                )
        );
    }

    @Test
    void shouldSortRankingByScoreDescending() {

        Player first = createPlayer("First");
        Player second = createPlayer("Second");
        Player third = createPlayer("Third");

        Board board = createBoard(first);

        Instant time = Instant.parse(
                "2026-01-01T12:00:00Z"
        );

        createEntry(first, board, 128L, time);
        createEntry(second, board, 512L, time);
        createEntry(third, board, 256L, time);

        entityManager.clear();

        List<LeaderboardEntry> ranking =
                leaderboardRepository.findRanking(
                        board.getId(),
                        PageRequest.of(0, 10)
                );

        assertEquals(3, ranking.size());

        assertEquals(
                List.of(512L, 256L, 128L),
                ranking.stream()
                        .map(LeaderboardEntry::getBestScore)
                        .toList()
        );

        assertEquals(
                "Second",
                ranking.getFirst()
                        .getPlayer()
                        .getNickname()
        );
    }

    @Test
    void shouldPreferEarlierResultForEqualScores() {

        Player first = createPlayer("First");
        Player second = createPlayer("Second");

        Board board = createBoard(first);

        Instant earlier = Instant.parse(
                "2026-01-01T12:00:00Z"
        );

        Instant later = earlier.plusSeconds(60);

        createEntry(first, board, 512L, later);
        createEntry(second, board, 512L, earlier);

        entityManager.clear();

        List<LeaderboardEntry> ranking =
                leaderboardRepository.findRanking(
                        board.getId(),
                        PageRequest.of(0, 10)
                );

        assertEquals(2, ranking.size());

        assertEquals(
                second.getId(),
                ranking.get(0).getPlayer().getId()
        );

        assertEquals(
                first.getId(),
                ranking.get(1).getPlayer().getId()
        );
    }

    @Test
    void shouldSortEqualResultsByPlayerIdentifier() {

        Player first = createPlayer("First");
        Player second = createPlayer("Second");

        Board board = createBoard(first);

        Instant time = Instant.parse(
                "2026-01-01T12:00:00Z"
        );

        createEntry(first, board, 512L, time);
        createEntry(second, board, 512L, time);

        entityManager.clear();

        List<String> expected = List.of(
                first.getId().toString(),
                second.getId().toString()
        ).stream().sorted().toList();

        List<String> actual = leaderboardRepository
                .findRanking(
                        board.getId(),
                        PageRequest.of(0, 10)
                )
                .stream()
                .map(entry ->
                        entry.getId()
                                .getPlayerId()
                                .toString()
                )
                .toList();

        assertEquals(expected, actual);
    }

    @Test
    void shouldLimitRankingToTopTen() {

        Player owner = createPlayer("Owner");

        Board board = createBoard(owner);

        Instant time = Instant.parse(
                "2026-01-01T12:00:00Z"
        );

        for (int i = 1; i <= 12; i++) {

            Player player = createPlayer(
                    "Player " + i
            );

            createEntry(
                    player,
                    board,
                    i * 100L,
                    time
            );
        }

        entityManager.clear();

        List<LeaderboardEntry> ranking =
                leaderboardRepository.findRanking(
                        board.getId(),
                        PageRequest.of(0, 10)
                );

        assertEquals(10, ranking.size());

        assertEquals(
                1200L,
                ranking.getFirst().getBestScore()
        );

        assertEquals(
                300L,
                ranking.getLast().getBestScore()
        );

        assertEquals(
                12L,
                leaderboardRepository.countById_BoardId(
                        board.getId()
                )
        );
    }

    @Test
    void shouldKeepIndependentRankingsForDifferentBoards() {

        Player player = createPlayer("TestPlayer");

        Board first = createBoard(player);
        Board second = createBoard(player);

        createEntry(
                player,
                first,
                128L,
                Instant.now()
        );

        createEntry(
                player,
                second,
                1024L,
                Instant.now()
        );

        entityManager.clear();

        List<LeaderboardEntry> firstRanking =
                leaderboardRepository.findRanking(
                        first.getId(),
                        PageRequest.of(0, 10)
                );

        List<LeaderboardEntry> secondRanking =
                leaderboardRepository.findRanking(
                        second.getId(),
                        PageRequest.of(0, 10)
                );

        assertEquals(1, firstRanking.size());
        assertEquals(1, secondRanking.size());

        assertEquals(
                128L,
                firstRanking.getFirst().getBestScore()
        );

        assertEquals(
                1024L,
                secondRanking.getFirst().getBestScore()
        );
    }

    private Player createPlayer(String nickname) {

        return playerRepository.saveAndFlush(
                new Player(
                        UUID.randomUUID().toString(),
                        nickname
                )
        );
    }

    private Board createBoard(Player owner) {

        return boardRepository.saveAndFlush(
                new Board(
                        UUID.randomUUID().toString(),
                        owner,
                        "Leaderboard Test Board",
                        GridType.SQUARE
                )
        );
    }

    private LeaderboardEntry createEntry(
            Player player,
            Board board,
            long score,
            Instant achievedAt
    ) {

        LeaderboardEntry entry =
                new LeaderboardEntry(
                        player,
                        board,
                        score,
                        achievedAt
                );

        entityManager.persist(entry);
        entityManager.flush();

        return entry;
    }
}