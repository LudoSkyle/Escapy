package fr.skyle.escapy.ui.screen.editmission.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fr.skyle.escapy.designsystem.core.button.ESButton
import fr.skyle.escapy.designsystem.core.button.ESButtonDefaults
import fr.skyle.escapy.designsystem.core.card.ESCard
import fr.skyle.escapy.designsystem.core.card.ESCardDefaults
import fr.skyle.escapy.designsystem.core.choice.ESChoiceRow
import fr.skyle.escapy.designsystem.core.choice.ESChoiceRowDefaults
import fr.skyle.escapy.designsystem.core.dialog.ESDialog
import fr.skyle.escapy.designsystem.core.dialog.ESDialogDefaults
import fr.skyle.escapy.designsystem.core.divider.ESDivider
import fr.skyle.escapy.designsystem.core.iconbutton.ESIconButton
import fr.skyle.escapy.designsystem.core.iconbutton.ESIconButtonDefaults
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicator
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicatorDefaults
import fr.skyle.escapy.designsystem.core.screenstructure.ESScreenStructure
import fr.skyle.escapy.designsystem.core.screenstructure.ESScreenStructureDefaults
import fr.skyle.escapy.designsystem.core.snackbar.ESSnackbarState
import fr.skyle.escapy.designsystem.core.snackbar.rememberESSnackbarState
import fr.skyle.escapy.designsystem.core.stepper.ESStepper
import fr.skyle.escapy.designsystem.core.stepper.ESStepperDefaults
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.core.textfield.ESTextField
import fr.skyle.escapy.designsystem.core.textfield.ESTextFieldDefaults
import fr.skyle.escapy.designsystem.core.topappbar.ESTopAppBar
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.domain.model.MissionTrigger
import fr.skyle.escapy.domain.model.MissionType
import fr.skyle.escapy.domain.validation.MissionRules
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.action_add_answer
import fr.skyle.escapy.resources.action_add_keyword
import fr.skyle.escapy.resources.action_delete_mission
import fr.skyle.escapy.resources.action_keep_mission
import fr.skyle.escapy.resources.action_remove_answer
import fr.skyle.escapy.resources.action_remove_keyword
import fr.skyle.escapy.resources.action_save_mission
import fr.skyle.escapy.resources.action_share_qr_code
import fr.skyle.escapy.resources.create_game_no_limit
import fr.skyle.escapy.resources.delete_mission_dialog_message
import fr.skyle.escapy.resources.delete_mission_dialog_title
import fr.skyle.escapy.resources.edit_mission_answer
import fr.skyle.escapy.resources.edit_mission_answers
import fr.skyle.escapy.resources.edit_mission_code_help
import fr.skyle.escapy.resources.edit_mission_final
import fr.skyle.escapy.resources.edit_mission_final_help
import fr.skyle.escapy.resources.edit_mission_keyword
import fr.skyle.escapy.resources.edit_mission_keywords
import fr.skyle.escapy.resources.edit_mission_new_title
import fr.skyle.escapy.resources.edit_mission_qr_help
import fr.skyle.escapy.resources.edit_mission_qr_pending
import fr.skyle.escapy.resources.edit_mission_qr_reuse
import fr.skyle.escapy.resources.edit_mission_qr_reuse_game
import fr.skyle.escapy.resources.edit_mission_qr_solve
import fr.skyle.escapy.resources.edit_mission_qr_unlock
import fr.skyle.escapy.resources.edit_mission_statement
import fr.skyle.escapy.resources.edit_mission_text_help
import fr.skyle.escapy.resources.edit_mission_title
import fr.skyle.escapy.resources.edit_mission_title_field
import fr.skyle.escapy.resources.edit_mission_trigger
import fr.skyle.escapy.resources.edit_mission_trigger_after
import fr.skyle.escapy.resources.edit_mission_trigger_after_none
import fr.skyle.escapy.resources.edit_mission_trigger_chat
import fr.skyle.escapy.resources.edit_mission_trigger_chat_help
import fr.skyle.escapy.resources.edit_mission_trigger_manual
import fr.skyle.escapy.resources.edit_mission_trigger_qr
import fr.skyle.escapy.resources.edit_mission_trigger_qr_help
import fr.skyle.escapy.resources.edit_mission_trigger_start
import fr.skyle.escapy.resources.edit_mission_type
import fr.skyle.escapy.resources.edit_mission_type_code
import fr.skyle.escapy.resources.edit_mission_type_qr
import fr.skyle.escapy.resources.edit_mission_type_text
import fr.skyle.escapy.resources.edit_mission_unknown
import fr.skyle.escapy.resources.error_mission_not_found
import fr.skyle.escapy.resources.ic_close
import fr.skyle.escapy.resources.max_attempts
import fr.skyle.escapy.resources.max_attempts_fewer
import fr.skyle.escapy.resources.max_attempts_help
import fr.skyle.escapy.resources.max_attempts_more
import fr.skyle.escapy.resources.mission_qr_code_description
import fr.skyle.escapy.ui.core.error.message
import fr.skyle.escapy.ui.core.mission.MissionQrCode
import fr.skyle.escapy.ui.core.mission.MissionQrCodeRole
import fr.skyle.escapy.ui.screen.editmission.ui.EditMissionViewModel.EditMissionUIState
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun EditMissionScreen(
    uiState: EditMissionUIState,
    isDeleteDialogShown: Boolean,
    snackbarState: ESSnackbarState,
    onBackClicked: () -> Unit,
    onTitleChanged: (String) -> Unit,
    onStatementChanged: (String) -> Unit,
    onTypeChanged: (MissionType) -> Unit,
    onAnswerChanged: (index: Int, answer: String) -> Unit,
    onAnswerAdded: () -> Unit,
    onAnswerRemoved: (index: Int) -> Unit,
    onTriggerChanged: (MissionTrigger) -> Unit,
    onKeywordChanged: (index: Int, keyword: String) -> Unit,
    onKeywordAdded: () -> Unit,
    onKeywordRemoved: (index: Int) -> Unit,
    onFinalChanged: (Boolean) -> Unit,
    onMaxAttemptsDecreased: () -> Unit,
    onMaxAttemptsIncreased: () -> Unit,
    onShareQrCodeClicked: (MissionQrCodeRole) -> Unit,
    onSaveClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onDeleteDismissed: () -> Unit,
    onDeleteConfirmed: () -> Unit,
) {
    ESScreenStructure(
        style = ESScreenStructureDefaults.Style.STANDARD,
        topBar = {
            ESTopAppBar(
                title = stringResource(if (uiState.isNew) Res.string.edit_mission_new_title else Res.string.edit_mission_title),
                onBackClick = onBackClicked,
            )
        },
        snackbarState = snackbarState,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(ESTheme.spacing.l),
        ) {
            when {
                !uiState.isLoaded -> Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    ESProgressIndicator(
                        style = ESProgressIndicatorDefaults.Style.PRIMARY,
                        size = ESProgressIndicatorDefaults.Size.LARGE,
                    )
                }

                uiState.isMissing -> ESText(
                    text = stringResource(Res.string.error_mission_not_found),
                    style = ESTheme.typography.body,
                )

                else -> MissionForm(
                    uiState = uiState,
                    onTitleChanged = onTitleChanged,
                    onStatementChanged = onStatementChanged,
                    onTypeChanged = onTypeChanged,
                    onAnswerChanged = onAnswerChanged,
                    onAnswerAdded = onAnswerAdded,
                    onAnswerRemoved = onAnswerRemoved,
                    onTriggerChanged = onTriggerChanged,
                    onKeywordChanged = onKeywordChanged,
                    onKeywordAdded = onKeywordAdded,
                    onKeywordRemoved = onKeywordRemoved,
                    onFinalChanged = onFinalChanged,
                    onMaxAttemptsDecreased = onMaxAttemptsDecreased,
                    onMaxAttemptsIncreased = onMaxAttemptsIncreased,
                    onShareQrCodeClicked = onShareQrCodeClicked,
                    onSaveClicked = onSaveClicked,
                    onDeleteClicked = onDeleteClicked,
                )
            }
        }
    }

    if (isDeleteDialogShown) {
        ESDialog(
            title = stringResource(Res.string.delete_mission_dialog_title),
            message = stringResource(Res.string.delete_mission_dialog_message),
            confirmText = stringResource(Res.string.action_delete_mission),
            onConfirm = onDeleteConfirmed,
            dismissText = stringResource(Res.string.action_keep_mission),
            onDismiss = onDeleteDismissed,
            style = ESDialogDefaults.Style.DESTRUCTIVE,
            isConfirmLoading = uiState.isDeleting,
        )
    }
}

@Composable
private fun MissionForm(
    uiState: EditMissionUIState,
    onTitleChanged: (String) -> Unit,
    onStatementChanged: (String) -> Unit,
    onTypeChanged: (MissionType) -> Unit,
    onAnswerChanged: (index: Int, answer: String) -> Unit,
    onAnswerAdded: () -> Unit,
    onAnswerRemoved: (index: Int) -> Unit,
    onTriggerChanged: (MissionTrigger) -> Unit,
    onKeywordChanged: (index: Int, keyword: String) -> Unit,
    onKeywordAdded: () -> Unit,
    onKeywordRemoved: (index: Int) -> Unit,
    onFinalChanged: (Boolean) -> Unit,
    onMaxAttemptsDecreased: () -> Unit,
    onMaxAttemptsIncreased: () -> Unit,
    onShareQrCodeClicked: (MissionQrCodeRole) -> Unit,
    onSaveClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
) {
    // Written with a newer version: shown as it is, never saved here
    if (uiState.isUnknown) {
        ESText(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.edit_mission_unknown),
            style = ESTheme.typography.body,
            color = ESTheme.colors.error,
        )

        Spacer(modifier = Modifier.height(ESTheme.spacing.l))
    }

    ESTextField(
        modifier = Modifier.fillMaxWidth(),
        value = uiState.title,
        onValueChange = onTitleChanged,
        label = stringResource(Res.string.edit_mission_title_field),
        kind = ESTextFieldDefaults.Kind.TEXT,
        style = ESTextFieldDefaults.Style.STANDARD,
        errorMessage = uiState.titleError?.message(),
        imeAction = ImeAction.Next,
    )

    Spacer(modifier = Modifier.height(ESTheme.spacing.s))

    ESTextField(
        modifier = Modifier.fillMaxWidth(),
        value = uiState.statement,
        onValueChange = onStatementChanged,
        label = stringResource(Res.string.edit_mission_statement),
        kind = ESTextFieldDefaults.Kind.MESSAGE,
        style = ESTextFieldDefaults.Style.STANDARD,
    )

    Spacer(modifier = Modifier.height(ESTheme.spacing.l))

    SectionTitle(text = stringResource(Res.string.edit_mission_type))

    ESCard(modifier = Modifier.fillMaxWidth(), style = ESCardDefaults.Style.STANDARD) {
        Column(modifier = Modifier.selectableGroup()) {
            ESChoiceRow(
                label = stringResource(Res.string.edit_mission_type_code),
                supportingText = stringResource(Res.string.edit_mission_code_help),
                isSelected = uiState.type == MissionType.CODE,
                onClick = { onTypeChanged(MissionType.CODE) },
                kind = ESChoiceRowDefaults.Kind.SINGLE,
            )
            ESDivider()
            ESChoiceRow(
                label = stringResource(Res.string.edit_mission_type_text),
                supportingText = stringResource(Res.string.edit_mission_text_help),
                isSelected = uiState.type == MissionType.TEXT,
                onClick = { onTypeChanged(MissionType.TEXT) },
                kind = ESChoiceRowDefaults.Kind.SINGLE,
            )
            ESDivider()
            ESChoiceRow(
                label = stringResource(Res.string.edit_mission_type_qr),
                supportingText = stringResource(Res.string.edit_mission_qr_help),
                isSelected = uiState.type == MissionType.QR,
                onClick = { onTypeChanged(MissionType.QR) },
                kind = ESChoiceRowDefaults.Kind.SINGLE,
            )
        }
    }

    Spacer(modifier = Modifier.height(ESTheme.spacing.l))

    // A QR mission has no answer to write: its code, once saved, takes the place of the answers
    if (uiState.type == MissionType.QR) {
        SectionTitle(text = stringResource(Res.string.edit_mission_qr_solve))

        QrCodePanel(
            content = uiState.solveQrCode,
            title = uiState.title,
            isScenario = uiState.isScenario,
            onShareClicked = { onShareQrCodeClicked(MissionQrCodeRole.SOLVE) },
        )
    } else {
        SectionTitle(text = stringResource(Res.string.edit_mission_answers))

        AnswersList(uiState = uiState, onAnswerChanged = onAnswerChanged, onAnswerAdded = onAnswerAdded, onAnswerRemoved = onAnswerRemoved)
    }

    Spacer(modifier = Modifier.height(ESTheme.spacing.l))

    TriggerSection(
        uiState = uiState,
        onTriggerChanged = onTriggerChanged,
        onKeywordChanged = onKeywordChanged,
        onKeywordAdded = onKeywordAdded,
        onKeywordRemoved = onKeywordRemoved,
        onShareQrCodeClicked = onShareQrCodeClicked,
    )

    Spacer(modifier = Modifier.height(ESTheme.spacing.l))

    ESCard(modifier = Modifier.fillMaxWidth(), style = ESCardDefaults.Style.STANDARD) {
        ESChoiceRow(
            label = stringResource(Res.string.edit_mission_final),
            supportingText = stringResource(Res.string.edit_mission_final_help),
            isSelected = uiState.isFinal,
            onClick = { onFinalChanged(!uiState.isFinal) },
            kind = ESChoiceRowDefaults.Kind.MULTIPLE,
        )

        // Not for a final mission, which the story needs, nor a QR one, whose scans are no attempts
        if (uiState.canLimitAttempts) {
            ESDivider()

            ESStepper(
                label = stringResource(Res.string.max_attempts),
                supportingText = stringResource(Res.string.max_attempts_help),
                value = uiState.maxAttempts?.toString() ?: stringResource(Res.string.create_game_no_limit),
                onDecrease = onMaxAttemptsDecreased,
                onIncrease = onMaxAttemptsIncreased,
                decreaseContentDescription = stringResource(Res.string.max_attempts_fewer),
                increaseContentDescription = stringResource(Res.string.max_attempts_more),
                style = ESStepperDefaults.Style.STANDARD,
                size = ESStepperDefaults.Size.MEDIUM,
                isDecreaseEnabled = uiState.maxAttempts != null,
                isIncreaseEnabled = uiState.maxAttempts.let { limit -> limit == null || limit < MissionRules.ATTEMPTS_MAX },
            )
        }
    }

    Spacer(modifier = Modifier.height(ESTheme.spacing.xl))

    ESButton(
        modifier = Modifier.fillMaxWidth(),
        text = stringResource(Res.string.action_save_mission),
        onClick = onSaveClicked,
        style = ESButtonDefaults.Style.PRIMARY,
        size = ESButtonDefaults.Size.LARGE,
        isLoading = uiState.isSaving,
    )

    if (!uiState.isNew) {
        Spacer(modifier = Modifier.height(ESTheme.spacing.m))

        ESButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.action_delete_mission),
            onClick = onDeleteClicked,
            style = ESButtonDefaults.Style.DESTRUCTIVE_TEXT,
            size = ESButtonDefaults.Size.MEDIUM,
        )
    }
}

@Composable
private fun AnswersList(
    uiState: EditMissionUIState,
    onAnswerChanged: (index: Int, answer: String) -> Unit,
    onAnswerAdded: () -> Unit,
    onAnswerRemoved: (index: Int) -> Unit,
) {
    TextList(
        values = uiState.answers,
        maxSize = MissionRules.ANSWERS_MAX,
        label = { position -> stringResource(Res.string.edit_mission_answer, position) },
        removeDescription = { position -> stringResource(Res.string.action_remove_answer, position) },
        addText = stringResource(Res.string.action_add_answer),
        kind = if (uiState.type == MissionType.CODE) ESTextFieldDefaults.Kind.DIGITS else ESTextFieldDefaults.Kind.TEXT,
        onChanged = onAnswerChanged,
        onAdded = onAnswerAdded,
        onRemoved = onAnswerRemoved,
    )
}

@Composable
private fun TriggerSection(
    uiState: EditMissionUIState,
    onTriggerChanged: (MissionTrigger) -> Unit,
    onKeywordChanged: (index: Int, keyword: String) -> Unit,
    onKeywordAdded: () -> Unit,
    onKeywordRemoved: (index: Int) -> Unit,
    onShareQrCodeClicked: (MissionQrCodeRole) -> Unit,
) {
    SectionTitle(text = stringResource(Res.string.edit_mission_trigger))

    ESCard(modifier = Modifier.fillMaxWidth(), style = ESCardDefaults.Style.STANDARD) {
        Column(modifier = Modifier.selectableGroup()) {
            ESChoiceRow(
                label = stringResource(Res.string.edit_mission_trigger_start),
                isSelected = uiState.trigger == MissionTrigger.OnStart,
                onClick = { onTriggerChanged(MissionTrigger.OnStart) },
                kind = ESChoiceRowDefaults.Kind.SINGLE,
            )
            ESDivider()
            ESChoiceRow(
                label = stringResource(Res.string.edit_mission_trigger_manual),
                isSelected = uiState.trigger == MissionTrigger.Manual,
                onClick = { onTriggerChanged(MissionTrigger.Manual) },
                kind = ESChoiceRowDefaults.Kind.SINGLE,
            )
            ESDivider()
            // One row per mission it may follow: the choice is the trigger and its mission at once
            if (uiState.followableMissions.isEmpty()) {
                ESChoiceRow(
                    label = stringResource(Res.string.edit_mission_trigger_after),
                    supportingText = stringResource(Res.string.edit_mission_trigger_after_none),
                    isSelected = false,
                    onClick = {},
                    kind = ESChoiceRowDefaults.Kind.SINGLE,
                    isEnabled = false,
                )
            } else {
                uiState.followableMissions.forEachIndexed { index, other ->
                    if (index > 0) ESDivider()
                    ESChoiceRow(
                        label = stringResource(Res.string.edit_mission_trigger_after),
                        supportingText = other.title,
                        isSelected = uiState.trigger == MissionTrigger.AfterMission(missionId = other.id),
                        onClick = { onTriggerChanged(MissionTrigger.AfterMission(missionId = other.id)) },
                        kind = ESChoiceRowDefaults.Kind.SINGLE,
                    )
                }
            }
            ESDivider()
            ESChoiceRow(
                label = stringResource(Res.string.edit_mission_trigger_chat),
                supportingText = stringResource(Res.string.edit_mission_trigger_chat_help),
                isSelected = uiState.trigger is MissionTrigger.ChatKeyword,
                onClick = { onTriggerChanged(MissionTrigger.ChatKeyword(keywords = emptyList())) },
                kind = ESChoiceRowDefaults.Kind.SINGLE,
            )
            ESDivider()
            ESChoiceRow(
                label = stringResource(Res.string.edit_mission_trigger_qr),
                supportingText = stringResource(Res.string.edit_mission_trigger_qr_help),
                isSelected = uiState.trigger == MissionTrigger.QrScan,
                onClick = { onTriggerChanged(MissionTrigger.QrScan) },
                kind = ESChoiceRowDefaults.Kind.SINGLE,
            )
        }
    }

    if (uiState.trigger == MissionTrigger.QrScan) {
        Spacer(modifier = Modifier.height(ESTheme.spacing.l))

        SectionTitle(text = stringResource(Res.string.edit_mission_qr_unlock))

        QrCodePanel(
            content = uiState.unlockQrCode,
            title = uiState.title,
            isScenario = uiState.isScenario,
            onShareClicked = { onShareQrCodeClicked(MissionQrCodeRole.UNLOCK) },
        )
    }

    if (uiState.trigger is MissionTrigger.ChatKeyword) {
        Spacer(modifier = Modifier.height(ESTheme.spacing.l))

        SectionTitle(text = stringResource(Res.string.edit_mission_keywords))

        TextList(
            values = uiState.keywords,
            maxSize = MissionRules.KEYWORDS_MAX,
            label = { position -> stringResource(Res.string.edit_mission_keyword, position) },
            removeDescription = { position -> stringResource(Res.string.action_remove_keyword, position) },
            addText = stringResource(Res.string.action_add_keyword),
            kind = ESTextFieldDefaults.Kind.TEXT,
            onChanged = onKeywordChanged,
            onAdded = onKeywordAdded,
            onRemoved = onKeywordRemoved,
        )
    }
}

/**
 * A QR code of the mission, to print and hide: the code, that it stays the same, and the way to the
 * share sheet; before the first save, that it comes then.
 */
@Composable
private fun QrCodePanel(
    content: String?,
    title: String,
    isScenario: Boolean,
    onShareClicked: () -> Unit,
) {
    ESCard(modifier = Modifier.fillMaxWidth(), style = ESCardDefaults.Style.STANDARD) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ESTheme.spacing.m),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (content == null) {
                ESText(
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(Res.string.edit_mission_qr_pending),
                    style = ESTheme.typography.body,
                    color = ESTheme.colors.textSecondary,
                )
                return@Column
            }

            MissionQrCode(
                content = content,
                contentDescription = stringResource(Res.string.mission_qr_code_description, title.trim()),
                size = 200.dp,
            )

            Spacer(modifier = Modifier.height(ESTheme.spacing.s))

            ESText(
                modifier = Modifier.fillMaxWidth(),
                // Printed once for a scenario: each game made from it takes its codes
                text = stringResource(if (isScenario) Res.string.edit_mission_qr_reuse else Res.string.edit_mission_qr_reuse_game),
                style = ESTheme.typography.bodySmall,
                color = ESTheme.colors.textSecondary,
            )

            Spacer(modifier = Modifier.height(ESTheme.spacing.s))

            ESButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.action_share_qr_code),
                onClick = onShareClicked,
                style = ESButtonDefaults.Style.SECONDARY,
                size = ESButtonDefaults.Size.MEDIUM,
            )
        }
    }
}

/** Texts typed one per field, each removable while more than one, and one more added up to [maxSize]. */
@Composable
private fun TextList(
    values: List<String>,
    maxSize: Int,
    label: @Composable (position: String) -> String,
    removeDescription: @Composable (position: String) -> String,
    addText: String,
    kind: ESTextFieldDefaults.Kind,
    onChanged: (index: Int, text: String) -> Unit,
    onAdded: () -> Unit,
    onRemoved: (index: Int) -> Unit,
) {
    values.forEachIndexed { index, value ->
        val position = (index + 1).toString()
        Row(verticalAlignment = Alignment.CenterVertically) {
            ESTextField(
                modifier = Modifier.weight(1f),
                value = value,
                onValueChange = { text -> onChanged(index, text) },
                label = label(position),
                kind = kind,
                style = ESTextFieldDefaults.Style.STANDARD,
                // The last one closes the keyboard: Next would go back up to the first field of the screen
                imeAction = if (index == values.lastIndex) ImeAction.Done else ImeAction.Next,
            )
            if (values.size > 1) {
                Spacer(modifier = Modifier.width(ESTheme.spacing.xs))

                ESIconButton(
                    icon = painterResource(Res.drawable.ic_close),
                    contentDescription = removeDescription(position),
                    onClick = { onRemoved(index) },
                    style = ESIconButtonDefaults.Style.STANDARD,
                    size = ESIconButtonDefaults.Size.MEDIUM,
                )
            }
        }

        Spacer(modifier = Modifier.height(ESTheme.spacing.xs))
    }

    if (values.size < maxSize) {
        ESButton(
            text = addText,
            onClick = onAdded,
            style = ESButtonDefaults.Style.TEXT,
            size = ESButtonDefaults.Size.MEDIUM,
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    ESText(
        modifier = Modifier.padding(bottom = ESTheme.spacing.s),
        text = text,
        style = ESTheme.typography.subtitle,
    )
}

@Preview
@Composable
private fun PreviewEditMissionScreen() {
    ESTheme {
        EditMissionScreen(
            uiState = EditMissionUIState(
                isNew = true,
                isLoaded = true,
                title = "Le coffre",
                codeAnswers = listOf("0427"),
            ),
            isDeleteDialogShown = false,
            snackbarState = rememberESSnackbarState(),
            onBackClicked = {},
            onTitleChanged = {},
            onStatementChanged = {},
            onTypeChanged = {},
            onAnswerChanged = { _, _ -> },
            onAnswerAdded = {},
            onAnswerRemoved = {},
            onTriggerChanged = {},
            onKeywordChanged = { _, _ -> },
            onKeywordAdded = {},
            onKeywordRemoved = {},
            onFinalChanged = {},
            onMaxAttemptsDecreased = {},
            onMaxAttemptsIncreased = {},
            onShareQrCodeClicked = {},
            onSaveClicked = {},
            onDeleteClicked = {},
            onDeleteDismissed = {},
            onDeleteConfirmed = {},
        )
    }
}
