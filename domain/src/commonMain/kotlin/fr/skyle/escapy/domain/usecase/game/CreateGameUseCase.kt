package fr.skyle.escapy.domain.usecase.game

/**
 * Creates a waiting game run by the user, and returns its id; from [scenarioId], a scenario of the
 * user, the game takes a copy of its missions and intro. Throws InvalidGameTitleException,
 * TooManyGamesException or ScenarioNotFoundException when the server refuses it.
 */
interface CreateGameUseCase {
    suspend operator fun invoke(title: String, durationMinutes: Int, maxPlayers: Int?, scenarioId: String?): String
}
