package fr.skyle.escapy.ui.screen.scanmission.ui

import androidx.compose.runtime.Composable
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.scan_mission_camera_denied
import fr.skyle.escapy.resources.scan_mission_camera_needed
import fr.skyle.escapy.resources.scan_mission_camera_unavailable
import fr.skyle.escapy.resources.scan_mission_help
import fr.skyle.escapy.resources.scan_qr_code_title
import fr.skyle.escapy.ui.core.scan.QrScanTexts
import org.jetbrains.compose.resources.stringResource

/** The texts of the scan of the QR codes of missions, in a game. */
@Composable
internal fun missionQrScanTexts(): QrScanTexts =
    QrScanTexts(
        title = stringResource(Res.string.scan_qr_code_title),
        help = stringResource(Res.string.scan_mission_help),
        cameraNeeded = stringResource(Res.string.scan_mission_camera_needed),
        cameraDenied = stringResource(Res.string.scan_mission_camera_denied),
        cameraUnavailable = stringResource(Res.string.scan_mission_camera_unavailable),
    )
