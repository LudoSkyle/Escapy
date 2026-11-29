package fr.skyle.escapy.domain.usecase.hint

/** Removes a hint for every member, for the game master; a hint already removed is no error. */
interface DeleteHintUseCase {
    suspend operator fun invoke(gameId: String, hintId: String)
}
