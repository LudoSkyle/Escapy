package fr.skyle.escapy.ui.core.mission

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fr.skyle.escapy.designsystem.core.button.ESButton
import fr.skyle.escapy.designsystem.core.button.ESButtonDefaults
import fr.skyle.escapy.designsystem.core.card.ESCard
import fr.skyle.escapy.designsystem.core.card.ESCardDefaults
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicator
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicatorDefaults
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.core.textfield.ESTextField
import fr.skyle.escapy.designsystem.core.textfield.ESTextFieldDefaults
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.domain.model.Mission
import fr.skyle.escapy.domain.model.MissionState
import fr.skyle.escapy.domain.model.MissionType
import fr.skyle.escapy.platform.motion.isReduceMotionRequested
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.action_add_mission
import fr.skyle.escapy.resources.action_scan_mission_qr_code
import fr.skyle.escapy.resources.action_submit_answer
import fr.skyle.escapy.resources.action_unlock
import fr.skyle.escapy.resources.action_validate
import fr.skyle.escapy.resources.logo_keyhole
import fr.skyle.escapy.resources.mission_answer_field
import fr.skyle.escapy.resources.mission_answer_wrong
import fr.skyle.escapy.resources.mission_attempts_left
import fr.skyle.escapy.resources.mission_closed
import fr.skyle.escapy.resources.mission_final
import fr.skyle.escapy.resources.mission_state_active
import fr.skyle.escapy.resources.mission_state_closed
import fr.skyle.escapy.resources.mission_state_locked
import fr.skyle.escapy.resources.mission_state_solved_by
import fr.skyle.escapy.resources.mission_unknown_type
import fr.skyle.escapy.resources.missions_empty_master
import fr.skyle.escapy.resources.missions_empty_player
import fr.skyle.escapy.resources.missions_title
import fr.skyle.escapy.resources.waiting_room_you
import fr.skyle.escapy.ui.core.game.memberName
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The missions of a game. A player answers each active one in its card, and sees who solved the
 * others; the game master sees every mission, opens one to change it, adds one, and, once the game
 * started, unlocks and validates them.
 */
@Composable
fun MissionsSection(
    missions: List<Mission>?,
    isMaster: Boolean,
    isStarted: Boolean,
    answerDrafts: Map<String, String>,
    answeringMissionId: String?,
    actionMissionId: String?,
    onAnswerChanged: (missionId: String, answer: String) -> Unit,
    // The answer as shown: a code untouched is its wheels at 0
    onAnswerSubmitted: (missionId: String, answer: String) -> Unit,
    onAddMissionClicked: () -> Unit,
    onMissionClicked: (missionId: String) -> Unit,
    onUnlockClicked: (missionId: String) -> Unit,
    onValidateClicked: (missionId: String) -> Unit,
    modifier: Modifier = Modifier,
    // The last wrong answer of the player, told under its mission until the answer changes
    wrongAnswer: WrongAnswer? = null,
    // Opens the scan of the QR codes, from a QR mission
    onScanClicked: () -> Unit = {},
) {
    // The missions of the first read: one that appears afterwards was just unlocked, and is revealed
    val firstMissionIds = remember(missions == null) { missions?.mapTo(mutableSetOf()) { mission -> mission.id } }

    Column(modifier = modifier.fillMaxWidth()) {
        ESText(
            text = stringResource(Res.string.missions_title),
            style = ESTheme.typography.subtitle,
        )

        Spacer(modifier = Modifier.height(ESTheme.spacing.s))

        when {
            missions == null -> ESProgressIndicator(
                style = ESProgressIndicatorDefaults.Style.PRIMARY,
                size = ESProgressIndicatorDefaults.Size.SMALL,
            )

            missions.isEmpty() -> ESText(
                text = stringResource(if (isMaster) Res.string.missions_empty_master else Res.string.missions_empty_player),
                style = ESTheme.typography.body,
                color = ESTheme.colors.textSecondary,
            )

            else -> Column(verticalArrangement = Arrangement.spacedBy(ESTheme.spacing.s)) {
                missions.forEach { mission ->
                    // By its id: what each card remembers stays with its mission when the list changes
                    key(mission.id) {
                        if (isMaster) {
                            MasterMissionCard(
                                mission = mission,
                                isStarted = isStarted,
                                isActing = actionMissionId == mission.id,
                                onClick = { onMissionClicked(mission.id) },
                                onUnlockClicked = { onUnlockClicked(mission.id) },
                                onValidateClicked = { onValidateClicked(mission.id) },
                            )
                        } else {
                            PlayerMissionCard(
                                mission = mission,
                                isRevealed = firstMissionIds != null && mission.id !in firstMissionIds,
                                answer = answerDrafts[mission.id].orEmpty(),
                                isAnswering = answeringMissionId == mission.id,
                                wrongAttempt = wrongAnswer?.takeIf { wrong -> wrong.missionId == mission.id }?.attempt,
                                onAnswerChanged = { answer -> onAnswerChanged(mission.id, answer) },
                                onAnswerSubmitted = { answer -> onAnswerSubmitted(mission.id, answer) },
                                onScanClicked = onScanClicked,
                            )
                        }
                    }
                }
            }
        }

        if (isMaster) {
            Spacer(modifier = Modifier.height(ESTheme.spacing.m))

            ESButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.action_add_mission),
                onClick = onAddMissionClicked,
                style = ESButtonDefaults.Style.SECONDARY,
                size = ESButtonDefaults.Size.LARGE,
            )
        }
    }
}

/**
 * Where a mission is, for the game master: locked, in progress with the attempts left when it has a
 * limit, solved by someone, or closed.
 */
@Composable
private fun missionStateText(mission: Mission): String {
    val attemptsLeft = mission.attemptsLeft
    val state = when (mission.state) {
        MissionState.LOCKED -> stringResource(Res.string.mission_state_locked)
        MissionState.ACTIVE -> if (attemptsLeft != null) {
            "${stringResource(Res.string.mission_state_active)} · ${pluralStringResource(Res.plurals.mission_attempts_left, attemptsLeft, attemptsLeft)}"
        } else {
            stringResource(Res.string.mission_state_active)
        }
        MissionState.SOLVED -> stringResource(Res.string.mission_state_solved_by, solverName(mission))
        MissionState.CLOSED -> stringResource(Res.string.mission_state_closed)
    }
    return if (mission.isFinal) "$state · ${stringResource(Res.string.mission_final)}" else state
}

@Composable
private fun solverName(mission: Mission): String {
    val solver = mission.solver ?: return ""
    return if (solver.isCurrentUser) stringResource(Res.string.waiting_room_you, solver.username) else memberName(username = solver.username)
}

@Composable
private fun MasterMissionCard(
    mission: Mission,
    isStarted: Boolean,
    isActing: Boolean,
    onClick: () -> Unit,
    onUnlockClicked: () -> Unit,
    onValidateClicked: () -> Unit,
) {
    ESCard(
        modifier = Modifier.fillMaxWidth(),
        style = ESCardDefaults.Style.STANDARD,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(ESTheme.spacing.m),
        ) {
            ESText(text = mission.title, style = ESTheme.typography.subtitle)
            ESText(
                text = missionStateText(mission),
                style = ESTheme.typography.bodySmall,
                color = if (mission.state == MissionState.SOLVED) ESTheme.colors.success else ESTheme.colors.textSecondary,
            )

            if (isStarted && mission.state != MissionState.SOLVED) {
                Spacer(modifier = Modifier.height(ESTheme.spacing.s))

                Row(horizontalArrangement = Arrangement.spacedBy(ESTheme.spacing.s)) {
                    if (mission.state == MissionState.LOCKED) {
                        ESButton(
                            text = stringResource(Res.string.action_unlock),
                            onClick = onUnlockClicked,
                            style = ESButtonDefaults.Style.SECONDARY,
                            size = ESButtonDefaults.Size.MEDIUM,
                            isLoading = isActing,
                        )
                    }
                    ESButton(
                        text = stringResource(Res.string.action_validate),
                        onClick = onValidateClicked,
                        style = ESButtonDefaults.Style.SECONDARY,
                        size = ESButtonDefaults.Size.MEDIUM,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerMissionCard(
    mission: Mission,
    // Just unlocked while the player looks: it turns over into view, once
    isRevealed: Boolean,
    answer: String,
    isAnswering: Boolean,
    // Raised by each wrong answer to this mission, null once the answer changes
    wrongAttempt: Int?,
    onAnswerChanged: (String) -> Unit,
    onAnswerSubmitted: (String) -> Unit,
    onScanClicked: () -> Unit,
) {
    // A code shows its wheels at 0 until turned: that is the answer then
    val shownAnswer = if (mission.type == MissionType.CODE) answer.padEnd(mission.codeLength ?: 0, '0') else answer
    // Solved while the player looks: its keyhole opens, which a mission solved before does not
    val wasSolvedWhenShown = remember(mission.id) { mission.state == MissionState.SOLVED }
    // The lock, or the field, shakes its head at a wrong answer; the text under the button says it
    // when the animations are off, or less motion is asked
    val shake = remember { Animatable(0f) }
    val shakeDistance = with(LocalDensity.current) { ESTheme.spacing.xs.toPx() }
    LaunchedEffect(wrongAttempt) {
        // Less motion asked on iOS: the text under the button says it alone
        if (wrongAttempt != null && !isReduceMotionRequested()) {
            shake.snapTo(0f)
            shake.animateTo(targetValue = 0f, animationSpec = wrongAnswerShake(distance = shakeDistance))
        }
    }
    // A mission just unlocked turns over like a card dealt, and the phone tells it: rare in a game,
    // the moment a new puzzle opens. Less motion asked, it is there at once
    val reveal = remember { Animatable(if (isRevealed && !isReduceMotionRequested()) 0f else 1f) }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(reveal) {
        if (isRevealed) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        reveal.animateTo(targetValue = 1f, animationSpec = tween(durationMillis = REVEAL_MS))
    }
    ESCard(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                rotationY = REVEAL_START_ROTATION * (1f - reveal.value)
                alpha = reveal.value
                cameraDistance = REVEAL_CAMERA_DISTANCE * density
            },
        style = ESCardDefaults.Style.STANDARD,
    ) {
        Column(modifier = Modifier.padding(ESTheme.spacing.m)) {
            ESText(text = mission.title, style = ESTheme.typography.subtitle)
            if (mission.isFinal) {
                ESText(
                    text = stringResource(Res.string.mission_final),
                    style = ESTheme.typography.caption,
                    color = ESTheme.colors.primary,
                )
            }

            if (mission.state == MissionState.SOLVED) {
                Spacer(modifier = Modifier.height(ESTheme.spacing.xs))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    SolvedKeyhole(isOpening = !wasSolvedWhenShown)

                    Spacer(modifier = Modifier.width(ESTheme.spacing.xs))

                    ESText(
                        modifier = Modifier.weight(1f),
                        text = stringResource(Res.string.mission_state_solved_by, solverName(mission)),
                        style = ESTheme.typography.bodySmall,
                        color = ESTheme.colors.success,
                    )
                }
                return@Column
            }

            // Its attempts ran out: nothing to answer any more, the story goes on without it
            if (mission.state == MissionState.CLOSED) {
                Spacer(modifier = Modifier.height(ESTheme.spacing.xs))

                ESText(
                    text = stringResource(Res.string.mission_closed),
                    style = ESTheme.typography.bodySmall,
                    color = ESTheme.colors.textSecondary,
                )
                return@Column
            }

            if (mission.statement.isNotEmpty()) {
                Spacer(modifier = Modifier.height(ESTheme.spacing.xs))

                ESText(text = mission.statement, style = ESTheme.typography.body)
            }

            Spacer(modifier = Modifier.height(ESTheme.spacing.m))

            val maxAttempts = mission.maxAttempts
            val attemptsLeft = mission.attemptsLeft
            if (maxAttempts != null && attemptsLeft != null) {
                MissionAttempts(
                    maxAttempts = maxAttempts,
                    attemptsLeft = attemptsLeft,
                )

                Spacer(modifier = Modifier.height(ESTheme.spacing.s))
            }

            // Nothing to write: its QR code, found in the house, solves it
            if (mission.type == MissionType.QR) {
                ESButton(
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(Res.string.action_scan_mission_qr_code),
                    onClick = onScanClicked,
                    style = ESButtonDefaults.Style.PRIMARY,
                    size = ESButtonDefaults.Size.LARGE,
                )
                return@Column
            }
            // A mission of a newer version: this one cannot answer it
            if (mission.type == MissionType.UNKNOWN) {
                ESText(
                    text = stringResource(Res.string.mission_unknown_type),
                    style = ESTheme.typography.bodySmall,
                    color = ESTheme.colors.textSecondary,
                )
                return@Column
            }

            Box(modifier = Modifier.graphicsLayer { translationX = shake.value }) {
                when (mission.type) {
                    MissionType.CODE -> CombinationLock(
                        digits = shownAnswer,
                        length = mission.codeLength ?: shownAnswer.length.coerceAtLeast(1),
                        onDigitsChange = onAnswerChanged,
                        isEnabled = !isAnswering,
                    )
                    MissionType.TEXT, MissionType.QR, MissionType.UNKNOWN -> ESTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = answer,
                        onValueChange = onAnswerChanged,
                        label = stringResource(Res.string.mission_answer_field),
                        kind = ESTextFieldDefaults.Kind.TEXT,
                        style = ESTextFieldDefaults.Style.STANDARD,
                        isEnabled = !isAnswering,
                        imeAction = ImeAction.Send,
                        onImeAction = { onAnswerSubmitted(shownAnswer) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(ESTheme.spacing.s))

            ESButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.action_submit_answer),
                onClick = { onAnswerSubmitted(shownAnswer) },
                style = ESButtonDefaults.Style.PRIMARY,
                size = ESButtonDefaults.Size.LARGE,
                isEnabled = mission.type == MissionType.CODE || answer.isNotBlank(),
                isLoading = isAnswering,
            )

            if (wrongAttempt != null) {
                Spacer(modifier = Modifier.height(ESTheme.spacing.xs))

                ESText(
                    modifier = Modifier
                        .fillMaxWidth()
                        // Told by a screen reader as soon as the answer comes back wrong
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    text = stringResource(Res.string.mission_answer_wrong),
                    style = ESTheme.typography.bodySmall,
                    color = ESTheme.colors.error,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * The keyhole of Escapy, in the color of a success, at a mission solved. Solved while the player
 * looks ([isOpening]), it springs open, once: the moment a lock gives way. A mission solved before, or
 * less motion asked, shows it at rest.
 */
@Composable
private fun SolvedKeyhole(isOpening: Boolean) {
    val opening = remember { Animatable(if (isOpening && !isReduceMotionRequested()) 0f else 1f) }
    LaunchedEffect(opening) {
        opening.animateTo(targetValue = 1f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }
    // A decoration: the text beside it says the mission is solved
    Image(
        modifier = Modifier
            .size(SOLVED_KEYHOLE_SIZE)
            .graphicsLayer {
                val scale = SOLVED_KEYHOLE_START_SCALE + (1f - SOLVED_KEYHOLE_START_SCALE) * opening.value
                scaleX = scale
                scaleY = scale
                alpha = opening.value.coerceIn(0f, 1f)
            },
        painter = painterResource(Res.drawable.logo_keyhole),
        contentDescription = null,
        colorFilter = ColorFilter.tint(ESTheme.colors.success),
    )
}

// A mission revealed turns from its edge, seen from far enough not to distort
private const val REVEAL_MS = 500
private const val REVEAL_START_ROTATION = 90f
private const val REVEAL_CAMERA_DISTANCE = 16f

// The drawable keeps a margin around the keyhole: drawn larger than the text it stands beside
private val SOLVED_KEYHOLE_SIZE = 44.dp
private const val SOLVED_KEYHOLE_START_SCALE = 0.4f

/**
 * Three quick swings around the place of the lock, of [distance] at most, shorter each time: a head
 * shaken at a wrong answer. Rare enough in a game to be noticed, short enough not to delay the next
 * try.
 */
private fun wrongAnswerShake(distance: Float): AnimationSpec<Float> =
    keyframes {
        durationMillis = WRONG_ANSWER_SHAKE_MILLIS
        -distance at WRONG_ANSWER_SHAKE_MILLIS / 6
        distance at WRONG_ANSWER_SHAKE_MILLIS * 2 / 6
        -distance * 2 / 3 at WRONG_ANSWER_SHAKE_MILLIS * 3 / 6
        distance * 2 / 3 at WRONG_ANSWER_SHAKE_MILLIS * 4 / 6
        -distance / 3 at WRONG_ANSWER_SHAKE_MILLIS * 5 / 6
    }

// Under the 400 ms where a feedback starts to feel slow
private const val WRONG_ANSWER_SHAKE_MILLIS = 360

/** A wrong answer of the player to a mission; [attempt] tells two wrong answers in a row apart. */
data class WrongAnswer(val missionId: String, val attempt: Int)

@Preview
@Composable
private fun PreviewMissionsSectionForAPlayer() {
    ESTheme {
        MissionsSection(
            missions = listOf(
                Mission(
                    id = "safe",
                    title = "Le coffre",
                    statement = "Le code est caché derrière le tableau.",
                    type = MissionType.CODE,
                    codeLength = 4,
                    isFinal = true,
                    state = MissionState.ACTIVE,
                    solver = null,
                    answers = emptyList(),
                    trigger = null,
                ),
                Mission(
                    id = "bonus",
                    title = "Le tiroir",
                    statement = "Un mot de cinq lettres.",
                    type = MissionType.TEXT,
                    codeLength = null,
                    isFinal = false,
                    state = MissionState.ACTIVE,
                    solver = null,
                    answers = emptyList(),
                    trigger = null,
                    wrongAnswerCount = 2,
                    maxAttempts = 3,
                ),
            ),
            isMaster = false,
            isStarted = true,
            answerDrafts = mapOf("safe" to "0420"),
            answeringMissionId = null,
            actionMissionId = null,
            onAnswerChanged = { _, _ -> },
            onAnswerSubmitted = { _, _ -> },
            onAddMissionClicked = {},
            onMissionClicked = {},
            onUnlockClicked = {},
            onValidateClicked = {},
        )
    }
}
