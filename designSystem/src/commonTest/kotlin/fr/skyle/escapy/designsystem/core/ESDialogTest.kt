package fr.skyle.escapy.designsystem.core

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import fr.skyle.escapy.designsystem.core.dialog.ESDialog
import fr.skyle.escapy.designsystem.core.dialog.ESDialogDefaults
import fr.skyle.escapy.designsystem.test.ComposeTest
import fr.skyle.escapy.designsystem.theme.ESTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
internal class ESDialogTest : ComposeTest() {

    @Test
    fun `a dialog whose content cannot be confirmed ignores its confirm button until it can`() = runComposeUiTest {
        // Given
        var confirms = 0
        var isConfirmEnabled by mutableStateOf(false)
        setContent {
            ESTheme {
                ESDialog(
                    title = "Send a hint",
                    message = "Every player reads it at once.",
                    confirmText = "Send",
                    onConfirm = { confirms++ },
                    dismissText = "Cancel",
                    onDismiss = {},
                    style = ESDialogDefaults.Style.STANDARD,
                    isConfirmEnabled = isConfirmEnabled,
                )
            }
        }

        // When
        onNodeWithText("Send").performClick()
        onNodeWithText("Send").assertIsNotEnabled()
        isConfirmEnabled = true
        onNodeWithText("Send").assertIsEnabled().performClick()

        // Then
        assertEquals(expected = 1, actual = confirms)
    }
}
