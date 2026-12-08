package fr.skyle.escapy.ui.screen.scenario.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import fr.skyle.escapy.designsystem.core.bottomsheet.ESBottomSheet
import fr.skyle.escapy.designsystem.core.bottomsheet.ESBottomSheetDefaults
import fr.skyle.escapy.designsystem.core.button.ESButton
import fr.skyle.escapy.designsystem.core.button.ESButtonDefaults
import fr.skyle.escapy.designsystem.core.card.ESCard
import fr.skyle.escapy.designsystem.core.card.ESCardDefaults
import fr.skyle.escapy.designsystem.core.dialog.ESDialog
import fr.skyle.escapy.designsystem.core.dialog.ESDialogDefaults
import fr.skyle.escapy.designsystem.core.divider.ESDivider
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicator
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicatorDefaults
import fr.skyle.escapy.designsystem.core.row.ESRow
import fr.skyle.escapy.designsystem.core.row.ESRowDefaults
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
import fr.skyle.escapy.domain.model.IntroSound
import fr.skyle.escapy.domain.model.Mission
import fr.skyle.escapy.domain.validation.HintRules
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.action_add_mission
import fr.skyle.escapy.resources.action_add_prepared_hint
import fr.skyle.escapy.resources.action_cancel
import fr.skyle.escapy.resources.action_create_game_from_scenario
import fr.skyle.escapy.resources.action_create_scenario
import fr.skyle.escapy.resources.action_delete_hint
import fr.skyle.escapy.resources.action_delete_scenario
import fr.skyle.escapy.resources.action_export_scenario
import fr.skyle.escapy.resources.action_keep_scenario
import fr.skyle.escapy.resources.action_save_scenario
import fr.skyle.escapy.resources.add_prepared_hint_dialog_message
import fr.skyle.escapy.resources.create_game_duration
import fr.skyle.escapy.resources.create_game_longer
import fr.skyle.escapy.resources.create_game_shorter
import fr.skyle.escapy.resources.create_game_title_help
import fr.skyle.escapy.resources.delete_hint_dialog_title
import fr.skyle.escapy.resources.delete_prepared_hint_dialog_message
import fr.skyle.escapy.resources.delete_scenario_dialog_message
import fr.skyle.escapy.resources.delete_scenario_dialog_title
import fr.skyle.escapy.resources.error_scenario_not_found
import fr.skyle.escapy.resources.field_game_title
import fr.skyle.escapy.resources.mission_final
import fr.skyle.escapy.resources.missions_title
import fr.skyle.escapy.resources.scenario_character_avatar_title
import fr.skyle.escapy.resources.scenario_epilogue_lost_field
import fr.skyle.escapy.resources.scenario_epilogue_lost_help
import fr.skyle.escapy.resources.scenario_epilogue_won_field
import fr.skyle.escapy.resources.scenario_epilogue_won_help
import fr.skyle.escapy.resources.scenario_export_help
import fr.skyle.escapy.resources.scenario_intro_field
import fr.skyle.escapy.resources.scenario_intro_help
import fr.skyle.escapy.resources.scenario_missions_empty
import fr.skyle.escapy.resources.scenario_new_title
import fr.skyle.escapy.resources.scenario_title
import fr.skyle.escapy.ui.core.avatar.AvatarPickerSheet
import fr.skyle.escapy.ui.core.game.durationText
import fr.skyle.escapy.ui.core.hint.HintComposer
import fr.skyle.escapy.ui.core.hint.HintImageViewer
import fr.skyle.escapy.ui.core.hint.HintLimitStepper
import fr.skyle.escapy.ui.core.hint.PreparedHintsSection
import fr.skyle.escapy.ui.core.scenario.expiryText
import fr.skyle.escapy.ui.screen.scenario.ui.ScenarioViewModel.ScenarioUIState
import org.jetbrains.compose.resources.stringResource

@Composable
fun ScenarioScreen(
    uiState: ScenarioUIState,
    isDeleteDialogShown: Boolean,
    // The text of the hint being prepared, or null when its dialog is closed
    hintDraft: String?,
    // The hint the removal dialog is about, or null when it is closed
    hintIdToRemove: String?,
    isCharacterAvatarSheetShown: Boolean,
    // The image of a hint shown full screen, or null
    hintImageToView: ByteArray?,
    canTakePhoto: Boolean,
    hintImageError: String?,
    snackbarState: ESSnackbarState,
    onBackClicked: () -> Unit,
    onTitleChanged: (String) -> Unit,
    onIntroChanged: (String) -> Unit,
    onEpilogueWonChanged: (String) -> Unit,
    onEpilogueLostChanged: (String) -> Unit,
    onCharacterNameChanged: (String) -> Unit,
    onCharacterAvatarClicked: () -> Unit,
    onCharacterAvatarChosen: (avatarId: Int) -> Unit,
    onCharacterAvatarDismissed: () -> Unit,
    onDurationDecreased: () -> Unit,
    onDurationIncreased: () -> Unit,
    onHintLimitDecreased: () -> Unit,
    onHintLimitIncreased: () -> Unit,
    onIntroSoundChosen: (IntroSound?) -> Unit,
    onSaveClicked: () -> Unit,
    onMissionClicked: (missionId: String) -> Unit,
    onAddMissionClicked: () -> Unit,
    onCreateGameClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onExportClicked: () -> Unit,
    onDeleteDismissed: () -> Unit,
    onDeleteConfirmed: () -> Unit,
    onAddHintClicked: () -> Unit,
    onHintDraftChanged: (String) -> Unit,
    onPickImageClicked: () -> Unit,
    onTakePhotoClicked: () -> Unit,
    onHintImageRemoved: () -> Unit,
    onAddHintDismissed: () -> Unit,
    onAddHintConfirmed: () -> Unit,
    onRemoveHintClicked: (hintId: String) -> Unit,
    onRemoveHintDismissed: () -> Unit,
    onRemoveHintConfirmed: () -> Unit,
    onHintImageClicked: (hintId: String) -> Unit,
    onHintImageRetried: (hintId: String) -> Unit,
    onHintImageDismissed: () -> Unit,
    onHintTriggerClicked: (hintId: String) -> Unit,
    onHintMissionChosen: (missionId: String?) -> Unit,
    onTriggerManualChosen: () -> Unit,
    onTriggerAfterPlayChosen: () -> Unit,
    onTriggerBeforeEndChosen: () -> Unit,
    onTriggerMissionChosen: (missionId: String) -> Unit,
    onTriggerMinutesDecreased: () -> Unit,
    onTriggerMinutesIncreased: () -> Unit,
    onTriggerConditionChosen: (missionId: String?) -> Unit,
    onTriggerConfirmed: () -> Unit,
    onTriggerDismissed: () -> Unit,
) {
    ESScreenStructure(
        style = ESScreenStructureDefaults.Style.STANDARD,
        topBar = {
            ESTopAppBar(
                title = stringResource(if (uiState.isNew) Res.string.scenario_new_title else Res.string.scenario_title),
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
                    text = stringResource(Res.string.error_scenario_not_found),
                    style = ESTheme.typography.body,
                )

                else -> ScenarioForm(
                    uiState = uiState,
                    onTitleChanged = onTitleChanged,
                    onIntroChanged = onIntroChanged,
                    onEpilogueWonChanged = onEpilogueWonChanged,
                    onEpilogueLostChanged = onEpilogueLostChanged,
                    onCharacterNameChanged = onCharacterNameChanged,
                    onCharacterAvatarClicked = onCharacterAvatarClicked,
                    onDurationDecreased = onDurationDecreased,
                    onDurationIncreased = onDurationIncreased,
                    onHintLimitDecreased = onHintLimitDecreased,
                    onHintLimitIncreased = onHintLimitIncreased,
                    onIntroSoundChosen = onIntroSoundChosen,
                    onSaveClicked = onSaveClicked,
                    onMissionClicked = onMissionClicked,
                    onAddMissionClicked = onAddMissionClicked,
                    onCreateGameClicked = onCreateGameClicked,
                    onDeleteClicked = onDeleteClicked,
                    onExportClicked = onExportClicked,
                    onAddHintClicked = onAddHintClicked,
                    onRemoveHintClicked = onRemoveHintClicked,
                    onHintImageClicked = onHintImageClicked,
                    onHintImageRetried = onHintImageRetried,
                    onHintTriggerClicked = onHintTriggerClicked,
                )
            }
        }
    }

    if (isCharacterAvatarSheetShown) {
        AvatarPickerSheet(
            title = stringResource(Res.string.scenario_character_avatar_title),
            avatarId = uiState.characterAvatarId,
            onAvatarChosen = onCharacterAvatarChosen,
            onDismiss = onCharacterAvatarDismissed,
        )
    }

    uiState.triggerEditor?.let { editor ->
        HintSettingsSheet(
            missionId = editor.missionId,
            trigger = editor.trigger,
            missions = uiState.missions,
            minutesMax = uiState.triggerMinutesMax,
            isSaving = editor.isSaving,
            canSave = uiState.canSaveTrigger,
            onMissionChosen = onHintMissionChosen,
            onManualChosen = onTriggerManualChosen,
            onAfterPlayChosen = onTriggerAfterPlayChosen,
            onBeforeEndChosen = onTriggerBeforeEndChosen,
            onAfterMissionChosen = onTriggerMissionChosen,
            onMinutesDecreased = onTriggerMinutesDecreased,
            onMinutesIncreased = onTriggerMinutesIncreased,
            onConditionChosen = onTriggerConditionChosen,
            onConfirm = onTriggerConfirmed,
            onDismiss = onTriggerDismissed,
        )
    }

    if (isDeleteDialogShown) {
        ESDialog(
            title = stringResource(Res.string.delete_scenario_dialog_title),
            message = stringResource(Res.string.delete_scenario_dialog_message),
            confirmText = stringResource(Res.string.action_delete_scenario),
            onConfirm = onDeleteConfirmed,
            dismissText = stringResource(Res.string.action_keep_scenario),
            onDismiss = onDeleteDismissed,
            style = ESDialogDefaults.Style.DESTRUCTIVE,
            isConfirmLoading = uiState.isDeleting,
        )
    }

    if (hintDraft != null) {
        val hasImage = uiState.hintImage != null
        // From the bottom, over the keyboard: a short task with a text to type
        ESBottomSheet(
            title = stringResource(Res.string.action_add_prepared_hint),
            message = stringResource(Res.string.add_prepared_hint_dialog_message),
            confirmText = stringResource(Res.string.action_add_prepared_hint),
            onConfirm = onAddHintConfirmed,
            dismissText = stringResource(Res.string.action_cancel),
            onDismiss = onAddHintDismissed,
            style = ESBottomSheetDefaults.Style.STANDARD,
            isConfirmLoading = uiState.isAddingHint,
            isConfirmEnabled = if (hasImage) HintRules.isValidCaption(hintDraft) else HintRules.isValidText(hintDraft),
        ) {
            HintComposer(
                draft = hintDraft,
                image = uiState.hintImage,
                uploadProgress = uiState.hintUploadProgress,
                isSending = uiState.isAddingHint,
                canTakePhoto = canTakePhoto,
                error = hintImageError,
                onDraftChanged = onHintDraftChanged,
                onPickImageClicked = onPickImageClicked,
                onTakePhotoClicked = onTakePhotoClicked,
                onImageRemoved = onHintImageRemoved,
            )
        }
    }

    if (hintIdToRemove != null) {
        ESDialog(
            title = stringResource(Res.string.delete_hint_dialog_title),
            message = stringResource(Res.string.delete_prepared_hint_dialog_message),
            confirmText = stringResource(Res.string.action_delete_hint),
            onConfirm = onRemoveHintConfirmed,
            dismissText = stringResource(Res.string.action_cancel),
            onDismiss = onRemoveHintDismissed,
            style = ESDialogDefaults.Style.DESTRUCTIVE,
            isConfirmLoading = uiState.removingHintId == hintIdToRemove,
        )
    }

    if (hintImageToView != null) {
        HintImageViewer(jpeg = hintImageToView, onDismiss = onHintImageDismissed)
    }
}

@Composable
private fun ScenarioForm(
    uiState: ScenarioUIState,
    onTitleChanged: (String) -> Unit,
    onIntroChanged: (String) -> Unit,
    onEpilogueWonChanged: (String) -> Unit,
    onEpilogueLostChanged: (String) -> Unit,
    onCharacterNameChanged: (String) -> Unit,
    onCharacterAvatarClicked: () -> Unit,
    onDurationDecreased: () -> Unit,
    onDurationIncreased: () -> Unit,
    onHintLimitDecreased: () -> Unit,
    onHintLimitIncreased: () -> Unit,
    onIntroSoundChosen: (IntroSound?) -> Unit,
    onSaveClicked: () -> Unit,
    onMissionClicked: (missionId: String) -> Unit,
    onAddMissionClicked: () -> Unit,
    onCreateGameClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onExportClicked: () -> Unit,
    onAddHintClicked: () -> Unit,
    onRemoveHintClicked: (hintId: String) -> Unit,
    onHintImageClicked: (hintId: String) -> Unit,
    onHintImageRetried: (hintId: String) -> Unit,
    onHintTriggerClicked: (hintId: String) -> Unit,
) {
    expiryText(hoursLeft = uiState.hoursLeft, isKeptWhilePremium = uiState.isKeptWhilePremium)?.let { expiry ->
        ESText(
            modifier = Modifier.padding(bottom = ESTheme.spacing.m),
            text = expiry,
            style = ESTheme.typography.bodySmall,
            color = ESTheme.colors.textSecondary,
        )
    }

    ESTextField(
        modifier = Modifier.fillMaxWidth(),
        value = uiState.title,
        onValueChange = onTitleChanged,
        label = stringResource(Res.string.field_game_title),
        kind = ESTextFieldDefaults.Kind.TEXT,
        style = ESTextFieldDefaults.Style.STANDARD,
        supportingText = stringResource(Res.string.create_game_title_help),
        imeAction = ImeAction.Next,
    )

    Spacer(modifier = Modifier.height(ESTheme.spacing.m))

    ESCard(modifier = Modifier.fillMaxWidth(), style = ESCardDefaults.Style.STANDARD) {
        ESStepper(
            label = stringResource(Res.string.create_game_duration),
            value = durationText(minutes = uiState.durationMinutes),
            onDecrease = onDurationDecreased,
            onIncrease = onDurationIncreased,
            decreaseContentDescription = stringResource(Res.string.create_game_shorter),
            increaseContentDescription = stringResource(Res.string.create_game_longer),
            style = ESStepperDefaults.Style.STANDARD,
            size = ESStepperDefaults.Size.MEDIUM,
            isDecreaseEnabled = uiState.canShorten,
            isIncreaseEnabled = uiState.canLengthen,
        )

        ESDivider()

        HintLimitStepper(limit = uiState.hintLimit, onDecrease = onHintLimitDecreased, onIncrease = onHintLimitIncreased)
    }

    Spacer(modifier = Modifier.height(ESTheme.spacing.m))

    ESTextField(
        modifier = Modifier.fillMaxWidth(),
        value = uiState.intro,
        onValueChange = onIntroChanged,
        label = stringResource(Res.string.scenario_intro_field),
        kind = ESTextFieldDefaults.Kind.MESSAGE,
        style = ESTextFieldDefaults.Style.STANDARD,
        supportingText = stringResource(Res.string.scenario_intro_help),
    )

    Spacer(modifier = Modifier.height(ESTheme.spacing.l))

    IntroSoundChoices(introSound = uiState.introSound, onIntroSoundChosen = onIntroSoundChosen)

    Spacer(modifier = Modifier.height(ESTheme.spacing.l))

    ScenarioCharacterSection(
        name = uiState.characterName,
        avatarId = uiState.characterAvatarId,
        onNameChanged = onCharacterNameChanged,
        onAvatarClicked = onCharacterAvatarClicked,
    )

    Spacer(modifier = Modifier.height(ESTheme.spacing.l))

    ESTextField(
        modifier = Modifier.fillMaxWidth(),
        value = uiState.epilogueWon,
        onValueChange = onEpilogueWonChanged,
        label = stringResource(Res.string.scenario_epilogue_won_field),
        kind = ESTextFieldDefaults.Kind.MESSAGE,
        style = ESTextFieldDefaults.Style.STANDARD,
        supportingText = stringResource(Res.string.scenario_epilogue_won_help),
    )

    Spacer(modifier = Modifier.height(ESTheme.spacing.m))

    ESTextField(
        modifier = Modifier.fillMaxWidth(),
        value = uiState.epilogueLost,
        onValueChange = onEpilogueLostChanged,
        label = stringResource(Res.string.scenario_epilogue_lost_field),
        kind = ESTextFieldDefaults.Kind.MESSAGE,
        style = ESTextFieldDefaults.Style.STANDARD,
        supportingText = stringResource(Res.string.scenario_epilogue_lost_help),
    )

    Spacer(modifier = Modifier.height(ESTheme.spacing.l))

    ESButton(
        modifier = Modifier.fillMaxWidth(),
        text = stringResource(if (uiState.isNew) Res.string.action_create_scenario else Res.string.action_save_scenario),
        onClick = onSaveClicked,
        style = if (uiState.isNew) ESButtonDefaults.Style.PRIMARY else ESButtonDefaults.Style.SECONDARY,
        size = ESButtonDefaults.Size.LARGE,
        isEnabled = uiState.canSave || uiState.isSaving,
        isLoading = uiState.isSaving,
    )

    // The missions, and the games, need the scenario on the server first
    if (uiState.isNew) return

    Spacer(modifier = Modifier.height(ESTheme.spacing.xl))

    ScenarioMissions(missions = uiState.missions, onMissionClicked = onMissionClicked, onAddMissionClicked = onAddMissionClicked)

    Spacer(modifier = Modifier.height(ESTheme.spacing.xl))

    PreparedHintsSection(
        hints = uiState.hints,
        hintImages = uiState.hintImages,
        failedHintImageIds = uiState.failedHintImageIds,
        actingHintId = uiState.removingHintId,
        onImageClicked = onHintImageClicked,
        onImageRetried = onHintImageRetried,
        onAddClicked = onAddHintClicked,
        onRemoveClicked = onRemoveHintClicked,
        missionTitles = uiState.missions.associate { mission -> mission.id to mission.title },
        onTriggerClicked = onHintTriggerClicked,
    )

    Spacer(modifier = Modifier.height(ESTheme.spacing.xl))

    ESButton(
        modifier = Modifier.fillMaxWidth(),
        text = stringResource(Res.string.action_create_game_from_scenario),
        onClick = onCreateGameClicked,
        style = ESButtonDefaults.Style.PRIMARY,
        size = ESButtonDefaults.Size.LARGE,
    )

    Spacer(modifier = Modifier.height(ESTheme.spacing.m))

    ESButton(
        modifier = Modifier.fillMaxWidth(),
        text = stringResource(Res.string.action_export_scenario),
        onClick = onExportClicked,
        style = ESButtonDefaults.Style.SECONDARY,
        size = ESButtonDefaults.Size.LARGE,
        isEnabled = !uiState.isExporting,
        isLoading = uiState.isExporting,
    )

    ESText(
        modifier = Modifier.padding(top = ESTheme.spacing.xs),
        text = stringResource(Res.string.scenario_export_help),
        style = ESTheme.typography.bodySmall,
        color = ESTheme.colors.textSecondary,
    )

    Spacer(modifier = Modifier.height(ESTheme.spacing.m))

    ESButton(
        modifier = Modifier.fillMaxWidth(),
        text = stringResource(Res.string.action_delete_scenario),
        onClick = onDeleteClicked,
        style = ESButtonDefaults.Style.DESTRUCTIVE_TEXT,
        size = ESButtonDefaults.Size.MEDIUM,
    )
}

@Composable
private fun ScenarioMissions(missions: List<Mission>, onMissionClicked: (missionId: String) -> Unit, onAddMissionClicked: () -> Unit) {
    ESText(
        modifier = Modifier.padding(bottom = ESTheme.spacing.s),
        text = stringResource(Res.string.missions_title),
        style = ESTheme.typography.subtitle,
    )

    if (missions.isEmpty()) {
        ESText(
            text = stringResource(Res.string.scenario_missions_empty),
            style = ESTheme.typography.body,
            color = ESTheme.colors.textSecondary,
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(ESTheme.spacing.s)) {
            missions.forEach { mission ->
                ESCard(modifier = Modifier.fillMaxWidth(), style = ESCardDefaults.Style.STANDARD) {
                    ESRow(
                        label = mission.title,
                        supportingText = if (mission.isFinal) stringResource(Res.string.mission_final) else null,
                        onClick = { onMissionClicked(mission.id) },
                        style = ESRowDefaults.Style.STANDARD,
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(ESTheme.spacing.m))

    ESButton(
        modifier = Modifier.fillMaxWidth(),
        text = stringResource(Res.string.action_add_mission),
        onClick = onAddMissionClicked,
        style = ESButtonDefaults.Style.SECONDARY,
        size = ESButtonDefaults.Size.LARGE,
    )
}

@Preview
@Composable
private fun PreviewScenarioScreen() {
    ESTheme {
        ScenarioScreen(
            uiState = ScenarioUIState(
                isNew = false,
                isLoaded = true,
                title = "Le manoir",
                intro = "Minuit sonne.",
                characterName = "Le Professeur",
                characterAvatarId = 7,
                hoursLeft = 47,
            ),
            isDeleteDialogShown = false,
            isCharacterAvatarSheetShown = false,
            snackbarState = rememberESSnackbarState(),
            onBackClicked = {},
            onTitleChanged = {},
            onIntroChanged = {},
            onEpilogueWonChanged = {},
            onEpilogueLostChanged = {},
            onCharacterNameChanged = {},
            onCharacterAvatarClicked = {},
            onCharacterAvatarChosen = {},
            onCharacterAvatarDismissed = {},
            onDurationDecreased = {},
            onDurationIncreased = {},
            onHintLimitDecreased = {},
            onHintLimitIncreased = {},
            onIntroSoundChosen = {},
            onSaveClicked = {},
            onMissionClicked = {},
            onAddMissionClicked = {},
            onCreateGameClicked = {},
            onDeleteClicked = {},
            onExportClicked = {},
            onDeleteDismissed = {},
            onDeleteConfirmed = {},
            hintDraft = null,
            hintIdToRemove = null,
            hintImageToView = null,
            canTakePhoto = true,
            hintImageError = null,
            onAddHintClicked = {},
            onHintDraftChanged = {},
            onPickImageClicked = {},
            onTakePhotoClicked = {},
            onHintImageRemoved = {},
            onAddHintDismissed = {},
            onAddHintConfirmed = {},
            onRemoveHintClicked = {},
            onRemoveHintDismissed = {},
            onRemoveHintConfirmed = {},
            onHintImageClicked = {},
            onHintImageRetried = {},
            onHintTriggerClicked = {},
            onHintMissionChosen = {},
            onTriggerManualChosen = {},
            onTriggerAfterPlayChosen = {},
            onTriggerBeforeEndChosen = {},
            onTriggerMissionChosen = {},
            onTriggerMinutesDecreased = {},
            onTriggerMinutesIncreased = {},
            onTriggerConditionChosen = {},
            onTriggerConfirmed = {},
            onTriggerDismissed = {},
            onHintImageDismissed = {},
        )
    }
}
