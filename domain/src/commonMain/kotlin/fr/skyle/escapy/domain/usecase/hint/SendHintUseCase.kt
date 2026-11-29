package fr.skyle.escapy.domain.usecase.hint

/**
 * Sends a hint to the players of a started game, for its game master; returns its id. Throws
 * InvalidHintException (checked before the call), TooManyHintsException, GameNotStartedException,
 * GameFinishedException, NetworkUnavailableException.
 */
interface SendHintUseCase {
    suspend operator fun invoke(gameId: String, text: String): String
}
