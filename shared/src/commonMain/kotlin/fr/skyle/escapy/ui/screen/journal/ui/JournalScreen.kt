package fr.skyle.escapy.ui.screen.journal.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import fr.skyle.escapy.designsystem.core.card.ESCard
import fr.skyle.escapy.designsystem.core.card.ESCardDefaults
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicator
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicatorDefaults
import fr.skyle.escapy.designsystem.core.screenstructure.ESScreenStructure
import fr.skyle.escapy.designsystem.core.screenstructure.ESScreenStructureDefaults
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.core.topappbar.ESTopAppBar
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.domain.model.JournalEntry
import fr.skyle.escapy.domain.model.JournalEvent
import fr.skyle.escapy.domain.model.JournalUser
import fr.skyle.escapy.domain.model.UnlockCause
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.journal_answer_right
import fr.skyle.escapy.resources.journal_answer_wrong
import fr.skyle.escapy.resources.journal_empty
import fr.skyle.escapy.resources.journal_title
import fr.skyle.escapy.ui.core.journal.journalEntryText
import fr.skyle.escapy.ui.core.journal.timeOfDay
import fr.skyle.escapy.ui.screen.journal.ui.JournalViewModel.JournalUIState
import org.jetbrains.compose.resources.stringResource

@Composable
fun JournalScreen(
    uiState: JournalUIState,
    onBackClicked: () -> Unit,
) {
    ESScreenStructure(
        style = ESScreenStructureDefaults.Style.STANDARD,
        topBar = {
            ESTopAppBar(
                title = stringResource(Res.string.journal_title),
                onBackClick = onBackClicked,
            )
        },
    ) { padding ->
        val entries = uiState.entries
        when {
            entries == null -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                ESProgressIndicator(
                    style = ESProgressIndicatorDefaults.Style.PRIMARY,
                    size = ESProgressIndicatorDefaults.Size.LARGE,
                )
            }

            entries.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(ESTheme.spacing.l),
                contentAlignment = Alignment.Center,
            ) {
                ESText(
                    text = stringResource(Res.string.journal_empty),
                    style = ESTheme.typography.body,
                    color = ESTheme.colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }

            // The newest first, at the top
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(ESTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(ESTheme.spacing.s),
            ) {
                items(items = entries, key = { entry -> entry.id }) { entry ->
                    JournalEntryCard(entry = entry)
                }
            }
        }
    }
}

@Composable
private fun JournalEntryCard(entry: JournalEntry) {
    val answer = entry.event as? JournalEvent.Answer
    ESCard(
        modifier = Modifier.fillMaxWidth(),
        style = ESCardDefaults.Style.STANDARD,
    ) {
        Column(modifier = Modifier.padding(ESTheme.spacing.m)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ESText(
                    modifier = Modifier.weight(1f),
                    text = entry.atMs?.let { atMs -> timeOfDay(atMs = atMs) }.orEmpty(),
                    style = ESTheme.typography.caption,
                    color = ESTheme.colors.textSecondary,
                )
                if (answer != null) {
                    ESText(
                        text = stringResource(if (answer.isCorrect) Res.string.journal_answer_right else Res.string.journal_answer_wrong),
                        style = ESTheme.typography.caption,
                        color = if (answer.isCorrect) ESTheme.colors.success else ESTheme.colors.error,
                    )
                }
            }
            ESText(
                text = journalEntryText(entry = entry),
                style = ESTheme.typography.body,
            )
        }
    }
}

@Preview
@Composable
private fun PreviewJournalScreen() {
    val player = JournalUser(userId = "player", username = "Player_7ACZSN", isCurrentUser = false)
    ESTheme {
        JournalScreen(
            uiState = JournalUIState(
                entries = listOf(
                    JournalEntry(
                        id = "2",
                        atMs = 1_764_000_060_000L,
                        missionId = "stairs",
                        missionTitle = "L'escalier",
                        event = JournalEvent.Unlocked(cause = UnlockCause.ChatKeyword(user = player, keyword = "escalier")),
                    ),
                    JournalEntry(
                        id = "1",
                        atMs = 1_764_000_000_000L,
                        missionId = "safe",
                        missionTitle = "Le coffre",
                        event = JournalEvent.Answer(user = player, answer = "1234", isCorrect = false),
                    ),
                ),
            ),
            onBackClicked = {},
        )
    }
}
