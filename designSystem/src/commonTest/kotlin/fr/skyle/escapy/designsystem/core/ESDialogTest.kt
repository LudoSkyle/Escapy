package fr.skyle.escapy.designsystem.core

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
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
    fun `the confirm button answers every touch and ignores them while its action runs`() = runComposeUiTest {
        // Given
        var confirms = 0
        var isConfirmLoading by mutableStateOf(false)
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
                    isConfirmLoading = isConfirmLoading,
                )
            }
        }

        // When
        onNodeWithText("Send").assertIsEnabled().performClick()
        isConfirmLoading = true
        onNodeWithText("Send").performClick()

        // Then
        assertEquals(expected = 1, actual = confirms)
    }
}
