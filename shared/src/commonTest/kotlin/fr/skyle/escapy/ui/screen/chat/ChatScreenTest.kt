package fr.skyle.escapy.ui.screen.chat

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import fr.skyle.escapy.designsystem.core.snackbar.rememberESSnackbarState
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.domain.model.ChatMessage
import fr.skyle.escapy.domain.model.GameState
import fr.skyle.escapy.domain.model.GameStatus
import fr.skyle.escapy.domain.model.StoryCharacter
import fr.skyle.escapy.fake.game
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.chat_sent_as_character
import fr.skyle.escapy.resources.preset_message_01
import fr.skyle.escapy.resources.preset_messages_title
import fr.skyle.escapy.test.ComposeTest
import fr.skyle.escapy.ui.screen.chat.ui.ChatScreen
import fr.skyle.escapy.ui.screen.chat.ui.ChatViewModel.ChatUIState
import kotlin.test.Test
import kotlin.test.assertEquals
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalTestApi::class)
internal class ChatScreenTest : ComposeTest() {

    private var title = ""
    private var firstPreset = ""
    private var sentAs = ""
    private val presetsSent = mutableListOf<String>()

    private fun ComposeUiTest.chat(
        isMaster: Boolean,
        character: StoryCharacter? = null,
        messages: List<ChatMessage> = emptyList(),
    ) {
        setContent {
            title = stringResource(Res.string.preset_messages_title)
            firstPreset = stringResource(Res.string.preset_message_01)
            sentAs = stringResource(Res.string.chat_sent_as_character, CHARACTER.name)
            ESTheme {
                ChatScreen(
                    uiState = ChatUIState(
                        state = GameState.Available(
                            game = game(isMaster = isMaster, status = GameStatus.RUNNING, character = character),
                            players = emptyList(),
                        ),
                        messages = messages,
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
    fun `a player reads the messages of the game master in the name of the character`() = runComposeUiTest {
        // Given
        chat(isMaster = false, character = CHARACTER, messages = listOf(message(isMine = false)))

        // Then
        onNode(hasText("Le Professeur")).assertExists()
        onNode(hasText("Name of master", substring = true)).assertDoesNotExist()
    }

    @Test
    fun `the game master sees in whose name the players read their messages`() = runComposeUiTest {
        // Given
        chat(isMaster = true, character = CHARACTER, messages = listOf(message(isMine = true)))

        // Then
        onNode(hasText(sentAs)).assertExists()
    }

    @Test
    fun `a player has no ready-made message`() = runComposeUiTest {
        // Given
        chat(isMaster = false)

        // Then
        onNode(hasText(title)).assertDoesNotExist()
    }

    private fun message(isMine: Boolean): ChatMessage =
        ChatMessage(
            id = "first",
            authorId = "master",
            authorUsername = "Name of master",
            authorAvatarId = 3,
            text = "Cherchez sous le tapis",
            sentAt = null,
            isMine = isMine,
            isPending = false,
        )

    private companion object {
        val CHARACTER = StoryCharacter(name = "Le Professeur", avatarId = 7)
    }
}
