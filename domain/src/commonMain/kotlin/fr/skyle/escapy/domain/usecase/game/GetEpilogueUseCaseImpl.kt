package fr.skyle.escapy.domain.usecase.game

import fr.skyle.escapy.data.repository.game.api.GameRepository
import fr.skyle.escapy.domain.model.GameResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

internal class GetEpilogueUseCaseImpl(
    private val gameRepository: GameRepository,
) : GetEpilogueUseCase {

    override suspend fun invoke(gameId: String, result: GameResult): String? {
        val epilogue = try {
            gameRepository.watchEpilogue(gameId = gameId).first()
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            // Refused or unreachable: the end shows without it
            null
        } ?: return null
        val text = when (result) {
            GameResult.WON -> epilogue.won
            GameResult.TIME_UP, GameResult.LOST -> epilogue.lost
        }
        return text.trim().takeIf { it.isNotEmpty() }
    }
}
