package fr.skyle.escapy.ui.screen.chat

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import fr.skyle.escapy.designsystem.core.snackbar.rememberESSnackbarState
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.domain.model.GameState
import fr.skyle.escapy.domain.model.GameStatus
import fr.skyle.escapy.fake.game
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.preset_message_01
import fr.skyle.escapy.resources.preset_messages_title
import fr.skyle.escapy.test.ComposeTest
import fr.skyle.escapy.ui.screen.chat.ui.ChatScreen
import fr.skyle.escapy.ui.screen.chat.ui.ChatViewModel.ChatUIState
import org.jetbrains.compose.resources.stringResource
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
internal class ChatScreenTest : ComposeTest() {

    private var title = ""
    private var firstPreset = ""
    private val presetsSent = mutableListOf<String>()

    private fun ComposeUiTest.chat(isMaster: Boolean) {
        setContent {
            title = stringResource(Res.string.preset_messages_title)
            firstPreset = stringResource(Res.string.preset_message_01)
            ESTheme {
                ChatScreen(
                    uiState = ChatUIState(
                        state = GameState.Available(game = game(isMaster = isMaster, status = GameStatus.RUNNING), players = emptyList()),
                        messages = emptyList(),
                    ),
                    draft = "",
                    newMissionTitle = null,
                    snackbarState = rememberESSnackbarState(),
                    onBackClicked = {},
                    onSeeMissionClicked = {},
                    onDraftChanged = {},
                    onSendClicked = {},
                    onPresetClicked = { text -> presetsSent += text },
                )
            }
        }
    }

    @Test
    fun `the game master sends a ready-made message in one tap`() = runComposeUiTest {
        // Given
        chat(isMaster = true)

        // When
        onNode(hasText(firstPreset) and hasClickAction()).performClick()

        // Then
        onNode(hasText(title)).assertExists()
        assertEquals(expected = listOf(firstPreset), actual = presetsSent)
    }

    @Test
    fun `a player has no ready-made message`() = runComposeUiTest {
        // Given
        chat(isMaster = false)

        // Then
        onNode(hasText(title)).assertDoesNotExist()
    }
}
