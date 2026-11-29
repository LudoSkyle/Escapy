package fr.skyle.escapy.domain.usecase.hint

/**
 * The bytes of the image of a hint, a JPEG, for a member of its game: read once, then kept while the
 * app runs. Throws HintImageFailedException, NetworkUnavailableException, or AccessDeniedException
 * once the user lost the game, which the game itself tells.
 */
interface LoadHintImageUseCase {
    suspend operator fun invoke(imagePath: String): ByteArray
}
