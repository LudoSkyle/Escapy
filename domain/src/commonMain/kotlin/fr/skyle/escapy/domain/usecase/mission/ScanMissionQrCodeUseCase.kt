package fr.skyle.escapy.domain.usecase.mission

import fr.skyle.escapy.domain.model.QrScan

/**
 * Sends the content of a QR code of a mission, scanned in a running game, and returns what the server
 * made of it: a mission solved or unlocked, now or before. Throws QrCodeUnknownException (for a
 * content that is no code of a mission too, never sent), GamePausedException, GameFinishedException,
 * GameNotStartedException, NetworkUnavailableException.
 */
interface ScanMissionQrCodeUseCase {
    suspend operator fun invoke(gameId: String, content: String): QrScan
}
