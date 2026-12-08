package fr.skyle.escapy.domain.usecase.game

import fr.skyle.escapy.domain.model.GameResult

/**
 * The epilogue of the scenario of a finished game that tells its [result]: the one of a victory, or
 * the one of a defeat for a time up as for a defeat declared. Null when the game has none, or when it
 * could not be read: an epilogue never stops the end from showing.
 */
interface GetEpilogueUseCase {
    suspend operator fun invoke(gameId: String, result: GameResult): String?
}
