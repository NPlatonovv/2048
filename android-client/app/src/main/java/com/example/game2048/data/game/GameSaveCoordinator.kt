package com.example.game2048.data.game

import com.example.game2048.domain.board.BoardRecordKey
import com.example.game2048.domain.game.LocalRecordRepository
import com.example.game2048.domain.game.SavedGame
import com.example.game2048.domain.game.SavedGameRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

class GameSaveCoordinator(
    private val repository: SavedGameRepository,
    scope: CoroutineScope,
    private val recordRepository: LocalRecordRepository? = null
) {

    private sealed interface Command {

        data class Save(
            val game: SavedGame
        ) : Command

        data object Clear : Command

        data class RecordBest(
            val key: BoardRecordKey,
            val score: Long,
            val achievedAt: Long
        ) : Command

        data class Barrier(
            val completion: CompletableDeferred<Unit>
        ) : Command
    }

    private val commands =
        Channel<Command>(Channel.UNLIMITED)

    private val _lastError =
        MutableStateFlow<Exception?>(null)

    val lastError = _lastError.asStateFlow()

    private val _lastRecordError =
        MutableStateFlow<Exception?>(null)

    val lastRecordError =
        _lastRecordError.asStateFlow()

    private val worker = scope.launch {

        for (command in commands) {

            try {
                when (command) {

                    is Command.Save -> {
                        repository.save(command.game)
                        _lastError.value = null
                    }

                    Command.Clear -> {
                        repository.clear()
                        _lastError.value = null
                    }

                    is Command.RecordBest -> {
                        recordRepository?.recordBest(
                            key = command.key,
                            score = command.score,
                            achievedAt = command.achievedAt
                        )

                        _lastRecordError.value = null
                    }

                    is Command.Barrier -> {
                        command.completion.complete(Unit)
                    }
                }

            } catch (exception: CancellationException) {
                throw exception

            } catch (exception: Exception) {

                if (command is Command.RecordBest) {
                    _lastRecordError.value = exception
                } else {
                    _lastError.value = exception
                }
            }
        }
    }

    init {
        worker.invokeOnCompletion { cause ->
            commands.close(cause)
        }
    }

    fun save(
        game: SavedGame
    ) {
        commands.trySend(
            Command.Save(game)
        ).getOrThrow()
    }

    fun clear() {
        commands.trySend(
            Command.Clear
        ).getOrThrow()
    }

    fun recordBest(
        key: BoardRecordKey,
        score: Long
    ) {
        require(score >= 0L)

        if (recordRepository == null || score == 0L) {
            return
        }

        commands.trySend(
            Command.RecordBest(
                key = key,
                score = score,
                achievedAt = System.currentTimeMillis()
            )
        ).getOrThrow()
    }

    fun observeBestScore(
        key: BoardRecordKey
    ): Flow<Long> {

        return recordRepository
            ?.observeBestScore(key)
            ?: flowOf(0L)
    }

    suspend fun load(): SavedGame? {
        awaitIdle()
        return repository.load()
    }

    suspend fun clearAndAwait() {
        clear()
        awaitIdle()

        lastError.value?.let {
            throw it
        }
    }

    suspend fun awaitIdle() {

        val completion = CompletableDeferred<Unit>()

        val handle = worker.invokeOnCompletion { cause ->
            completion.completeExceptionally(
                cause ?: IllegalStateException(
                    "Game save coordinator has stopped"
                )
            )
        }

        try {
            commands.send(
                Command.Barrier(completion)
            )

            completion.await()

        } finally {
            handle.dispose()
        }
    }
}