package fr.skyle.escapy.ui.core.mission

import fr.skyle.escapy.domain.model.QrScan
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What a QR code did in the game [gameId]. */
data class ScannedMission(
    val gameId: String,
    val scan: QrScan,
)

/**
 * The mission the last QR code solved or unlocked, until the game screen tells it: the scan closes as
 * soon as a code does something, and the game screen under it shows what.
 */
class ScannedMissions {

    private val _latest = MutableStateFlow<ScannedMission?>(null)
    val latest: StateFlow<ScannedMission?> = _latest.asStateFlow()

    fun post(gameId: String, scan: QrScan) {
        _latest.value = ScannedMission(gameId = gameId, scan = scan)
    }

    /** [scanned] was told: done with, unless a newer scan came. */
    fun consume(scanned: ScannedMission) {
        _latest.compareAndSet(expect = scanned, update = null)
    }
}
