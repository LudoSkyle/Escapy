package fr.skyle.escapy.data.model

/** What the scan of a QR code of a mission did: SOLVED, UNLOCKED, ALREADY_SOLVED or ALREADY_UNLOCKED. */
data class StoredQrScan(
    val result: String,
    val missionId: String,
    val missionTitle: String,
)
