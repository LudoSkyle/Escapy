package fr.skyle.escapy.ui.core.hint

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.runComposeUiTest
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.action_send_hint
import fr.skyle.escapy.resources.hint_counter
import fr.skyle.escapy.resources.hint_limit_reached
import fr.skyle.escapy.test.ComposeTest
import org.jetbrains.compose.resources.stringResource
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
internal class HintsSectionTest : ComposeTest() {

    private var sendLabel = ""
    private var counter = ""
    private var reached = ""

    private fun androidx.compose.ui.test.ComposeUiTest.section(hintLimit: Int?, sentHintCount: Int) {
        setContent {
            sendLabel = stringResource(Res.string.action_send_hint)
            counter = stringResource(Res.string.hint_counter, sentHintCount, hintLimit ?: 0)
            reached = stringResource(Res.string.hint_limit_reached)
            ESTheme {
                HintsSection(
                    hints = emptyList(),
                    isMaster = true,
                    canSend = true,
                    deletingHintId = null,
                    hintImages = emptyMap(),
                    failedHintImageIds = emptySet(),
                    onSendHintClicked = {},
                    onDeleteHintClicked = {},
                    onHintImageClicked = {},
                    onHintImageRetried = {},
                    hintLimit = hintLimit,
                    sentHintCount = sentHintCount,
                )
            }
        }
    }

    @Test
    fun `the counter tells the hints sent out of the limit and a hint can still be sent`() = runComposeUiTest {
        // Given
        section(hintLimit = 5, sentHintCount = 2)

        // Then
        onNode(hasText(counter)).assertExists()
        onNode(hasText(sendLabel) and hasClickAction()).assertIsEnabled()
    }

    @Test
    fun `at the limit no hint can be sent and the game master is told why`() = runComposeUiTest {
        // Given
        section(hintLimit = 2, sentHintCount = 2)

        // Then
        onNode(hasText(sendLabel) and hasClickAction()).assertIsNotEnabled()
        onNode(hasText(reached)).assertExists()
    }
}
