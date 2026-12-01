package fr.skyle.escapy.domain.usecase.hint

/**
 * Cancels for good the sending on its own of a prepared hint of a game, for its game master: it goes
 * by hand only. Throws HintNotFoundException, NotGameMasterException, GameFinishedException,
 * NetworkUnavailableException.
 */
interface CancelHintTriggerUseCase {
    suspend operator fun invoke(gameId: String, hintId: String)
}
