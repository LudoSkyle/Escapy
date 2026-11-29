package fr.skyle.escapy.domain.usecase.hint

import kotlinx.coroutines.flow.Flow

/**
 * Sends an image hint, a JPEG with a caption that may be empty, for the game master of a started
 * game: the server reserves it, the image goes to Storage, then the hint to the players. Emits the
 * part of the image sent, from 0 to 1, or null while the transfer does not tell; completes once the
 * hint is sent. Throws InvalidHintException (checked before any call), TooManyHintsException,
 * HintImageFailedException, GameNotStartedException, GameFinishedException,
 * NetworkUnavailableException.
 */
interface SendImageHintUseCase {
    operator fun invoke(gameId: String, caption: String, jpeg: ByteArray): Flow<Float?>
}
