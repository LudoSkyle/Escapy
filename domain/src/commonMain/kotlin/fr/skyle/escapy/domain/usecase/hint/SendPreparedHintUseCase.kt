package fr.skyle.escapy.domain.usecase.hint

/**
 * Sends a hint prepared in the scenario of a started game, in one gesture, for its game master.
 * Throws HintNotFoundException, TooManyHintsException, HintImageFailedException,
 * GameNotStartedException, GameFinishedException, NetworkUnavailableException.
 */
interface SendPreparedHintUseCase {
    suspend operator fun invoke(gameId: String, hintId: String)
}
