package fr.skyle.escapy.ui.core.hint

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import fr.skyle.escapy.designsystem.core.button.ESButton
import fr.skyle.escapy.designsystem.core.button.ESButtonDefaults
import fr.skyle.escapy.designsystem.core.card.ESCard
import fr.skyle.escapy.designsystem.core.card.ESCardDefaults
import fr.skyle.escapy.designsystem.core.iconbutton.ESIconButton
import fr.skyle.escapy.designsystem.core.iconbutton.ESIconButtonDefaults
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicator
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicatorDefaults
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.domain.model.HintTrigger
import fr.skyle.escapy.domain.model.PreparedHint
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.action_add_prepared_hint
import fr.skyle.escapy.resources.action_cancel_hint_trigger
import fr.skyle.escapy.resources.action_edit_hint_settings
import fr.skyle.escapy.resources.action_remove_hint
import fr.skyle.escapy.resources.action_send_prepared_hint
import fr.skyle.escapy.resources.ic_close
import fr.skyle.escapy.resources.hint_tier
import fr.skyle.escapy.resources.hint_tier_next
import fr.skyle.escapy.resources.hint_trigger_label_cancelled
import fr.skyle.escapy.resources.hint_trigger_label_held_back
import fr.skyle.escapy.resources.ic_edit
import fr.skyle.escapy.resources.prepared_hint_sent
import fr.skyle.escapy.resources.prepared_hints_empty
import fr.skyle.escapy.resources.prepared_hints_general
import fr.skyle.escapy.resources.prepared_hints_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The hints prepared ahead, in their order and by mission, the hints of a mission its tiers, each with
 * what sends it: in a scenario, its owner adds and
 * removes them and changes what sends them ([onAddClicked], [onRemoveClicked], [onTriggerClicked]); in
 * a game, its game master sends each in one gesture ([onSendClicked]), sees when it goes on its own,
 * and may cancel that ([onCancelTriggerClicked]).
 */
@Composable
fun PreparedHintsSection(
    hints: List<PreparedHint>?,
    // The images read, by hint, and the hints whose image failed
    hintImages: Map<String, ByteArray>,
    failedHintImageIds: Set<String>,
    // The hint the action under way is about, if any
    actingHintId: String?,
    onImageClicked: (hintId: String) -> Unit,
    onImageRetried: (hintId: String) -> Unit,
    modifier: Modifier = Modifier,
    // The titles of the missions, by id and in their order: the groups of tiers, and a hint a mission sends
    missionTitles: Map<String, String> = emptyMap(),
    // In a game: the missions solved, which hold back the hints of their condition
    solvedMissionIds: Set<String> = emptySet(),
    // In a game: false once it sent all the hints its game master allowed
    isSendEnabled: Boolean = true,
    onAddClicked: (() -> Unit)? = null,
    onCancelTriggerClicked: ((hintId: String) -> Unit)? = null,
    onTriggerClicked: ((hintId: String) -> Unit)? = null,
    onRemoveClicked: ((hintId: String) -> Unit)? = null,
    onSendClicked: ((hintId: String) -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        ESText(
            text = stringResource(Res.string.prepared_hints_title),
            style = ESTheme.typography.subtitle,
        )

        Spacer(modifier = Modifier.height(ESTheme.spacing.s))

        when {
            hints == null -> ESProgressIndicator(
                style = ESProgressIndicatorDefaults.Style.PRIMARY,
                size = ESProgressIndicatorDefaults.Size.SMALL,
            )

            hints.isEmpty() -> ESText(
                text = stringResource(Res.string.prepared_hints_empty),
                style = ESTheme.typography.body,
                color = ESTheme.colors.textSecondary,
            )

            else -> Column(verticalArrangement = Arrangement.spacedBy(ESTheme.spacing.s)) {
                val groups = groupPreparedHints(hints = hints, missionIds = missionTitles.keys.toList())
                // Without any mission, a list as it is, without titles nor tiers
                val showsGroups = groups.any { group -> group.missionId != null }
                groups.forEach { group ->
                    if (showsGroups) {
                        ESText(
                            modifier = Modifier.padding(top = ESTheme.spacing.xs),
                            text = group.missionId?.let { missionId -> missionTitles[missionId] }
                                ?: stringResource(Res.string.prepared_hints_general),
                            style = ESTheme.typography.body,
                            color = ESTheme.colors.textSecondary,
                        )
                    }
                    group.hints.forEachIndexed { index, hint ->
                    PreparedHintCard(
                        hint = hint,
                        tier = (index + 1).takeIf { group.missionId != null },
                        // In a game only: the tier to send next
                        isNextTier = onSendClicked != null && group.missionId != null && group.nextHintId == hint.id,
                        isSendEnabled = isSendEnabled,
                        image = hintImages[hint.id],
                        isImageFailed = hint.id in failedHintImageIds,
                        isActing = actingHintId == hint.id,
                        missionTitles = missionTitles,
                        solvedMissionIds = solvedMissionIds,
                        onImageClicked = { onImageClicked(hint.id) },
                        onImageRetried = { onImageRetried(hint.id) },
                        onRemoveClicked = onRemoveClicked?.let { remove -> { remove(hint.id) } },
                        onSendClicked = onSendClicked?.let { send -> { send(hint.id) } },
                        onTriggerClicked = onTriggerClicked?.let { change -> { change(hint.id) } },
                        onCancelTriggerClicked = onCancelTriggerClicked?.let { cancel -> { cancel(hint.id) } },
                    )
                    }
                }
            }
        }

        if (onAddClicked != null) {
            Spacer(modifier = Modifier.height(ESTheme.spacing.m))

            ESButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.action_add_prepared_hint),
                onClick = onAddClicked,
                style = ESButtonDefaults.Style.SECONDARY,
                size = ESButtonDefaults.Size.LARGE,
            )
        }
    }
}

@Composable
private fun PreparedHintCard(
    hint: PreparedHint,
    // Its tier in the hints of its mission, if it has one; and whether it is the one to send next
    tier: Int?,
    isNextTier: Boolean,
    isSendEnabled: Boolean,
    image: ByteArray?,
    isImageFailed: Boolean,
    isActing: Boolean,
    missionTitles: Map<String, String>,
    solvedMissionIds: Set<String>,
    onImageClicked: () -> Unit,
    onImageRetried: () -> Unit,
    onRemoveClicked: (() -> Unit)?,
    onSendClicked: (() -> Unit)?,
    onTriggerClicked: (() -> Unit)?,
    onCancelTriggerClicked: (() -> Unit)?,
) {
    ESCard(
        modifier = Modifier.fillMaxWidth(),
        style = ESCardDefaults.Style.STANDARD,
    ) {
        Column(modifier = Modifier.padding(ESTheme.spacing.m)) {
            if (tier != null) {
                ESText(
                    modifier = Modifier.padding(bottom = ESTheme.spacing.xxs),
                    text = if (isNextTier) stringResource(Res.string.hint_tier_next, tier) else stringResource(Res.string.hint_tier, tier),
                    style = ESTheme.typography.caption,
                    color = if (isNextTier) ESTheme.colors.primary else ESTheme.colors.textSecondary,
                )
            }
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    if (hint.imagePath != null) {
                        HintImage(jpeg = image, isFailed = isImageFailed, onClick = onImageClicked, onRetryClicked = onImageRetried)
                    }
                    if (hint.text.isNotEmpty()) {
                        ESText(
                            modifier = Modifier.padding(top = if (hint.imagePath != null) ESTheme.spacing.xs else ESTheme.spacing.xxs),
                            text = hint.text,
                            style = ESTheme.typography.body,
                        )
                    }
                }
                if (onRemoveClicked != null) {
                    if (isActing) {
                        ESProgressIndicator(
                            modifier = Modifier.padding(ESTheme.spacing.s),
                            style = ESProgressIndicatorDefaults.Style.PRIMARY,
                            size = ESProgressIndicatorDefaults.Size.SMALL,
                        )
                    } else {
                        ESIconButton(
                            icon = painterResource(Res.drawable.ic_close),
                            contentDescription = stringResource(Res.string.action_remove_hint),
                            onClick = onRemoveClicked,
                            style = ESIconButtonDefaults.Style.STANDARD,
                            size = ESIconButtonDefaults.Size.MEDIUM,
                        )
                    }
                }
            }
            if (onTriggerClicked != null) {
                Spacer(modifier = Modifier.height(ESTheme.spacing.xs))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TriggerLines(modifier = Modifier.weight(1f), trigger = hint.trigger, missionTitles = missionTitles)
                    // An icon, named for the screen readers: the line stays for the label at any font size
                    ESIconButton(
                        icon = painterResource(Res.drawable.ic_edit),
                        contentDescription = stringResource(Res.string.action_edit_hint_settings),
                        onClick = onTriggerClicked,
                        style = ESIconButtonDefaults.Style.STANDARD,
                        size = ESIconButtonDefaults.Size.MEDIUM,
                    )
                }
            } else if (hint.trigger != null && !hint.isSent) {
                // In a game: when it goes, unless sent before, cancelled or held back
                GameTrigger(hint = hint, missionTitles = missionTitles, solvedMissionIds = solvedMissionIds, onCancelClicked = onCancelTriggerClicked)
            }
            if (onSendClicked != null) {
                Spacer(modifier = Modifier.height(ESTheme.spacing.s))

                if (hint.isSent) {
                    ESText(
                        text = stringResource(Res.string.prepared_hint_sent),
                        style = ESTheme.typography.bodySmall,
                        color = ESTheme.colors.success,
                    )
                } else {
                    ESButton(
                        modifier = Modifier.fillMaxWidth(),
                        text = stringResource(Res.string.action_send_prepared_hint),
                        onClick = onSendClicked,
                        // Outlined, one per hint: the accent stays for the main action of the screen
                        style = ESButtonDefaults.Style.SECONDARY,
                        size = ESButtonDefaults.Size.MEDIUM,
                        isEnabled = isSendEnabled,
                        isLoading = isActing,
                    )
                }
            }
        }
    }
}

/** What sends a hint, and its condition under it, if any. */
@Composable
private fun TriggerLines(trigger: HintTrigger?, missionTitles: Map<String, String>, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        ESText(
            text = hintTriggerText(trigger = trigger, missionTitles = missionTitles),
            style = ESTheme.typography.bodySmall,
            color = ESTheme.colors.textSecondary,
        )
        hintConditionText(trigger = trigger, missionTitles = missionTitles)?.let { condition ->
            ESText(
                text = condition,
                style = ESTheme.typography.bodySmall,
                color = ESTheme.colors.textSecondary,
            )
        }
    }
}

/**
 * What becomes of a hint of a game not sent yet: cancelled, held back by its mission solved, or going
 * on its own, which its game master may cancel ([onCancelClicked]).
 */
@Composable
private fun GameTrigger(
    hint: PreparedHint,
    missionTitles: Map<String, String>,
    solvedMissionIds: Set<String>,
    onCancelClicked: (() -> Unit)?,
) {
    val heldBackBy = (hint.trigger as? HintTrigger.Timed)?.unlessMissionId?.takeIf { missionId -> missionId in solvedMissionIds }
    when {
        hint.isTriggerCancelled -> ESText(
            modifier = Modifier.padding(top = ESTheme.spacing.xs),
            text = stringResource(Res.string.hint_trigger_label_cancelled),
            style = ESTheme.typography.bodySmall,
            color = ESTheme.colors.textSecondary,
        )

        heldBackBy != null -> ESText(
            modifier = Modifier.padding(top = ESTheme.spacing.xs),
            text = stringResource(Res.string.hint_trigger_label_held_back, missionTitles[heldBackBy].orEmpty()),
            style = ESTheme.typography.bodySmall,
            color = ESTheme.colors.textSecondary,
        )

        else -> Column {
            TriggerLines(modifier = Modifier.padding(top = ESTheme.spacing.xs), trigger = hint.trigger, missionTitles = missionTitles)
            if (onCancelClicked != null && hint.trigger != HintTrigger.Unknown) {
                ESButton(
                    text = stringResource(Res.string.action_cancel_hint_trigger),
                    onClick = onCancelClicked,
                    style = ESButtonDefaults.Style.TEXT,
                    size = ESButtonDefaults.Size.MEDIUM,
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewPreparedHintsSectionInAGame() {
    ESTheme {
        PreparedHintsSection(
            hints = listOf(
                PreparedHint(id = "carpet", text = "Regardez sous le tapis.", imagePath = null, isSent = true),
                PreparedHint(
                    id = "clock",
                    text = "L'horloge retarde de dix minutes.",
                    imagePath = null,
                    isSent = false,
                    trigger = HintTrigger.BeforeEnd(minutes = 10, unlessMissionId = "safe"),
                ),
            ),
            hintImages = emptyMap(),
            failedHintImageIds = emptySet(),
            actingHintId = null,
            onImageClicked = {},
            onImageRetried = {},
            onSendClicked = {},
        )
    }
}
