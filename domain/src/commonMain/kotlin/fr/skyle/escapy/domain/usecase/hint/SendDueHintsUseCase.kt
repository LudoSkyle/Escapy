package fr.skyle.escapy.domain.usecase.hint

/**
 * Asks the server to send the prepared hints of a game whose trigger happened, for its game master,
 * when a trigger of time comes by the estimated clock of the server: the server decides by its own.
 * Returns the hints sent. Throws NotGameMasterException, GameNotFoundException,
 * NetworkUnavailableException.
 */
interface SendDueHintsUseCase {
    suspend operator fun invoke(gameId: String): List<String>
}
