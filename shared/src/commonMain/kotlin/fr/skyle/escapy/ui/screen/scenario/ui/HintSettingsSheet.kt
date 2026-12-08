package fr.skyle.escapy.ui.screen.scenario.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import fr.skyle.escapy.designsystem.core.bottomsheet.ESBottomSheet
import fr.skyle.escapy.designsystem.core.bottomsheet.ESBottomSheetDefaults
import fr.skyle.escapy.designsystem.core.card.ESCard
import fr.skyle.escapy.designsystem.core.card.ESCardDefaults
import fr.skyle.escapy.designsystem.core.choice.ESChoiceRow
import fr.skyle.escapy.designsystem.core.choice.ESChoiceRowDefaults
import fr.skyle.escapy.designsystem.core.divider.ESDivider
import fr.skyle.escapy.designsystem.core.stepper.ESStepper
import fr.skyle.escapy.designsystem.core.stepper.ESStepperDefaults
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.domain.model.HintTrigger
import fr.skyle.escapy.domain.model.Mission
import fr.skyle.escapy.domain.validation.HintRules
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.action_cancel
import fr.skyle.escapy.resources.action_save
import fr.skyle.escapy.resources.add_time_fewer
import fr.skyle.escapy.resources.add_time_more
import fr.skyle.escapy.resources.hint_trigger_after_mission
import fr.skyle.escapy.resources.hint_trigger_after_mission_none
import fr.skyle.escapy.resources.hint_trigger_after_play
import fr.skyle.escapy.resources.hint_trigger_after_play_help
import fr.skyle.escapy.resources.hint_trigger_before_end
import fr.skyle.escapy.resources.hint_trigger_before_end_help
import fr.skyle.escapy.resources.hint_trigger_condition
import fr.skyle.escapy.resources.hint_trigger_condition_none
import fr.skyle.escapy.resources.hint_trigger_delay_end
import fr.skyle.escapy.resources.hint_trigger_delay_play
import fr.skyle.escapy.resources.hint_trigger_manual
import fr.skyle.escapy.resources.hint_trigger_message
import fr.skyle.escapy.resources.hint_trigger_title
import fr.skyle.escapy.resources.hint_settings_message
import fr.skyle.escapy.resources.hint_settings_mission
import fr.skyle.escapy.resources.hint_settings_mission_none
import fr.skyle.escapy.resources.hint_settings_title
import fr.skyle.escapy.ui.core.game.durationText
import org.jetbrains.compose.resources.stringResource

/**
 * The settings of a prepared hint of a scenario: the mission it helps with, if any, whose hints are its
 * tiers; then what sends it: by hand only, after a time of play, some time before the end, or once a
 * mission is solved, one row per mission; under a trigger of time, its minutes and the mission that
 * holds it back once solved, if any.
 */
@Composable
fun HintSettingsSheet(
    missionId: String?,
    trigger: HintTrigger?,
    missions: List<Mission>,
    // The most minutes a trigger of time waits
    minutesMax: Int,
    isSaving: Boolean,
    // Why it cannot be saved, once tried: a mission gone since, or a trigger of a newer version
    error: String?,
    onMissionChosen: (missionId: String?) -> Unit,
    onManualChosen: () -> Unit,
    onAfterPlayChosen: () -> Unit,
    onBeforeEndChosen: () -> Unit,
    onAfterMissionChosen: (missionId: String) -> Unit,
    onMinutesDecreased: () -> Unit,
    onMinutesIncreased: () -> Unit,
    onConditionChosen: (missionId: String?) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ESBottomSheet(
        modifier = modifier,
        title = stringResource(Res.string.hint_settings_title),
        message = stringResource(Res.string.hint_settings_message),
        confirmText = stringResource(Res.string.action_save),
        onConfirm = onConfirm,
        dismissText = stringResource(Res.string.action_cancel),
        onDismiss = onDismiss,
        style = ESBottomSheetDefaults.Style.STANDARD,
        isConfirmLoading = isSaving,
    ) {

        if (missions.isNotEmpty()) {
            HintMissionChoices(missionId = missionId, missions = missions, onMissionChosen = onMissionChosen)

            Spacer(modifier = Modifier.height(ESTheme.spacing.l))
        }

        ESText(
            text = stringResource(Res.string.hint_trigger_title),
            style = ESTheme.typography.subtitle,
        )

        Spacer(modifier = Modifier.height(ESTheme.spacing.xs))

        ESText(
            text = stringResource(Res.string.hint_trigger_message),
            style = ESTheme.typography.bodySmall,
            color = ESTheme.colors.textSecondary,
        )

        Spacer(modifier = Modifier.height(ESTheme.spacing.s))

        HintTriggerChoices(
            trigger = trigger,
            missions = missions,
            onManualChosen = onManualChosen,
            onAfterPlayChosen = onAfterPlayChosen,
            onBeforeEndChosen = onBeforeEndChosen,
            onMissionChosen = onAfterMissionChosen,
        )

        if (trigger is HintTrigger.Timed) {
            val minutes = trigger.minutes
            Spacer(modifier = Modifier.height(ESTheme.spacing.m))

            ESStepper(
                label = stringResource(if (trigger is HintTrigger.AfterPlay) Res.string.hint_trigger_delay_play else Res.string.hint_trigger_delay_end),
                value = durationText(minutes = minutes),
                onDecrease = onMinutesDecreased,
                onIncrease = onMinutesIncreased,
                decreaseContentDescription = stringResource(Res.string.add_time_fewer),
                increaseContentDescription = stringResource(Res.string.add_time_more),
                style = ESStepperDefaults.Style.STANDARD,
                size = ESStepperDefaults.Size.MEDIUM,
                isDecreaseEnabled = minutes > HintRules.TRIGGER_MINUTES_MIN,
                isIncreaseEnabled = minutes < minutesMax,
            )

            if (missions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(ESTheme.spacing.m))

                HintConditionChoices(unlessMissionId = trigger.unlessMissionId, missions = missions, onConditionChosen = onConditionChosen)
            }
        }

        // Last, by the action it answers: the choices above may run longer than the screen
        if (error != null) {
            Spacer(modifier = Modifier.height(ESTheme.spacing.m))

            ESText(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite },
                text = error,
                style = ESTheme.typography.bodySmall,
                color = ESTheme.colors.error,
            )
        }
    }
}

@Composable
private fun HintTriggerChoices(
    trigger: HintTrigger?,
    missions: List<Mission>,
    onManualChosen: () -> Unit,
    onAfterPlayChosen: () -> Unit,
    onBeforeEndChosen: () -> Unit,
    onMissionChosen: (missionId: String) -> Unit,
) {
    ESCard(modifier = Modifier.fillMaxWidth(), style = ESCardDefaults.Style.STANDARD) {
        Column(modifier = Modifier.selectableGroup()) {
            ESChoiceRow(
                label = stringResource(Res.string.hint_trigger_manual),
                isSelected = trigger == null,
                onClick = onManualChosen,
                kind = ESChoiceRowDefaults.Kind.SINGLE,
            )
            ESDivider()
            ESChoiceRow(
                label = stringResource(Res.string.hint_trigger_after_play),
                supportingText = stringResource(Res.string.hint_trigger_after_play_help),
                isSelected = trigger is HintTrigger.AfterPlay,
                onClick = onAfterPlayChosen,
                kind = ESChoiceRowDefaults.Kind.SINGLE,
            )
            ESDivider()
            ESChoiceRow(
                label = stringResource(Res.string.hint_trigger_before_end),
                supportingText = stringResource(Res.string.hint_trigger_before_end_help),
                isSelected = trigger is HintTrigger.BeforeEnd,
                onClick = onBeforeEndChosen,
                kind = ESChoiceRowDefaults.Kind.SINGLE,
            )
            ESDivider()
            // One row per mission: the choice is the trigger and its mission at once
            if (missions.isEmpty()) {
                ESChoiceRow(
                    label = stringResource(Res.string.hint_trigger_after_mission),
                    supportingText = stringResource(Res.string.hint_trigger_after_mission_none),
                    isSelected = false,
                    onClick = {},
                    kind = ESChoiceRowDefaults.Kind.SINGLE,
                    isEnabled = false,
                )
            } else {
                missions.forEachIndexed { index, mission ->
                    if (index > 0) ESDivider()
                    ESChoiceRow(
                        label = stringResource(Res.string.hint_trigger_after_mission),
                        supportingText = mission.title,
                        isSelected = trigger == HintTrigger.AfterMission(missionId = mission.id),
                        onClick = { onMissionChosen(mission.id) },
                        kind = ESChoiceRowDefaults.Kind.SINGLE,
                    )
                }
            }
        }
    }
}

/** The mission a hint helps with, whose hints are its tiers: none, or one row per mission. */
@Composable
private fun HintMissionChoices(missionId: String?, missions: List<Mission>, onMissionChosen: (missionId: String?) -> Unit) {
    ESText(
        text = stringResource(Res.string.hint_settings_mission),
        style = ESTheme.typography.subtitle,
    )

    Spacer(modifier = Modifier.height(ESTheme.spacing.s))

    ESCard(modifier = Modifier.fillMaxWidth(), style = ESCardDefaults.Style.STANDARD) {
        Column(modifier = Modifier.selectableGroup()) {
            ESChoiceRow(
                label = stringResource(Res.string.hint_settings_mission_none),
                isSelected = missionId == null,
                onClick = { onMissionChosen(null) },
                kind = ESChoiceRowDefaults.Kind.SINGLE,
            )
            missions.forEach { mission ->
                ESDivider()
                ESChoiceRow(
                    label = mission.title,
                    isSelected = missionId == mission.id,
                    onClick = { onMissionChosen(mission.id) },
                    kind = ESChoiceRowDefaults.Kind.SINGLE,
                )
            }
        }
    }
}

/** The mission that holds back a trigger of time once solved: none, or one row per mission. */
@Composable
private fun HintConditionChoices(unlessMissionId: String?, missions: List<Mission>, onConditionChosen: (missionId: String?) -> Unit) {
    ESText(
        text = stringResource(Res.string.hint_trigger_condition),
        style = ESTheme.typography.subtitle,
    )

    Spacer(modifier = Modifier.height(ESTheme.spacing.s))

    ESCard(modifier = Modifier.fillMaxWidth(), style = ESCardDefaults.Style.STANDARD) {
        Column(modifier = Modifier.selectableGroup()) {
            ESChoiceRow(
                label = stringResource(Res.string.hint_trigger_condition_none),
                isSelected = unlessMissionId == null,
                onClick = { onConditionChosen(null) },
                kind = ESChoiceRowDefaults.Kind.SINGLE,
            )
            missions.forEach { mission ->
                ESDivider()
                ESChoiceRow(
                    label = mission.title,
                    isSelected = unlessMissionId == mission.id,
                    onClick = { onConditionChosen(mission.id) },
                    kind = ESChoiceRowDefaults.Kind.SINGLE,
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewHintTriggerChoices() {
    ESTheme {
        HintTriggerChoices(
            trigger = HintTrigger.AfterPlay(minutes = 10),
            missions = emptyList(),
            onManualChosen = {},
            onAfterPlayChosen = {},
            onBeforeEndChosen = {},
            onMissionChosen = {},
        )
    }
}
