package fr.skyle.escapy.ui.screen.scanmission.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fr.skyle.escapy.designsystem.core.button.ESButton
import fr.skyle.escapy.designsystem.core.button.ESButtonDefaults
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.domain.model.QrScan
import fr.skyle.escapy.domain.model.QrScanResult
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.action_back_to_game
import fr.skyle.escapy.resources.action_scan_another
import fr.skyle.escapy.resources.ic_check_circle
import fr.skyle.escapy.resources.mission_unlocked_notice
import fr.skyle.escapy.resources.scan_mission_solved
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * What a QR code just did, over the camera: the mission solved, or the new one. Back to the game, to
 * play it, or another code, for a player who found several at once.
 */
@Composable
internal fun ScanResultPanel(
    scan: QrScan,
    onBackToGameClicked: () -> Unit,
    onScanAnotherClicked: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ESTheme.colors.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(ESTheme.spacing.l),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Image(
                modifier = Modifier.size(72.dp),
                painter = painterResource(Res.drawable.ic_check_circle),
                contentDescription = null,
                colorFilter = ColorFilter.tint(ESTheme.colors.success),
            )

            Spacer(modifier = Modifier.height(ESTheme.spacing.m))

            ESText(
                modifier = Modifier
                    .fillMaxWidth()
                    // Told by a screen reader as soon as the code did something
                    .semantics { liveRegion = LiveRegionMode.Polite },
                text = stringResource(
                    if (scan.result == QrScanResult.SOLVED) Res.string.scan_mission_solved else Res.string.mission_unlocked_notice,
                    scan.missionTitle,
                ),
                style = ESTheme.typography.title,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(ESTheme.spacing.xl))

            ESButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.action_back_to_game),
                onClick = onBackToGameClicked,
                style = ESButtonDefaults.Style.PRIMARY,
                size = ESButtonDefaults.Size.LARGE,
            )

            Spacer(modifier = Modifier.height(ESTheme.spacing.s))

            ESButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.action_scan_another),
                onClick = onScanAnotherClicked,
                style = ESButtonDefaults.Style.SECONDARY,
                size = ESButtonDefaults.Size.LARGE,
            )
        }
    }
}

@Preview
@Composable
private fun PreviewScanResultPanel() {
    ESTheme {
        ScanResultPanel(
            scan = QrScan(result = QrScanResult.SOLVED, missionId = "poster", missionTitle = "L’affiche du salon"),
            onBackToGameClicked = {},
            onScanAnotherClicked = {},
        )
    }
}
