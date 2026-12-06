package com.example.game2048.data.game

import com.example.game2048.domain.game.SavedGame
import com.example.game2048.domain.game.SavedGameRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class GameSaveCoordinator(
    private val repository: SavedGameRepository,
    scope: CoroutineScope
) {

    private sealed interface Command {

        data class Save(
            val game: SavedGame
        ) : Command

        data object Clear : Command

        data class Barrier(
            val completion: CompletableDeferred<Unit>
        ) : Command
    }

    private val commands =
        Channel<Command>(Channel.UNLIMITED)

    private val _lastError =
        MutableStateFlow<Exception?>(null)

    val lastError = _lastError.asStateFlow()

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

                    is Command.Barrier -> {
                        command.completion.complete(Unit)
                    }
                }

            } catch (exception: CancellationException) {
                throw exception

            } catch (exception: Exception) {
                _lastError.value = exception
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
}
