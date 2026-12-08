package fr.skyle.escapy.ui.core.hint

import androidx.compose.runtime.Composable
import fr.skyle.escapy.domain.model.HintTrigger
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.hint_trigger_label_after_mission
import fr.skyle.escapy.resources.hint_trigger_label_after_mission_gone
import fr.skyle.escapy.resources.hint_trigger_label_after_play
import fr.skyle.escapy.resources.hint_trigger_label_before_end
import fr.skyle.escapy.resources.hint_trigger_label_manual
import fr.skyle.escapy.resources.hint_trigger_label_unknown
import fr.skyle.escapy.resources.hint_trigger_unless
import fr.skyle.escapy.ui.core.game.durationText
import org.jetbrains.compose.resources.stringResource

/**
 * What sends a prepared hint, in a line: by hand only (null), or its trigger, with the title of its
 * mission among [missionTitles], or without it once the mission is gone.
 */
@Composable
fun hintTriggerText(trigger: HintTrigger?, missionTitles: Map<String, String>): String =
    when (trigger) {
        null -> stringResource(Res.string.hint_trigger_label_manual)
        is HintTrigger.AfterPlay -> stringResource(Res.string.hint_trigger_label_after_play, durationText(minutes = trigger.minutes))
        is HintTrigger.BeforeEnd -> stringResource(Res.string.hint_trigger_label_before_end, durationText(minutes = trigger.minutes))
        is HintTrigger.AfterMission -> missionTitles[trigger.missionId]
            ?.let { title -> stringResource(Res.string.hint_trigger_label_after_mission, title) }
            ?: stringResource(Res.string.hint_trigger_label_after_mission_gone)
        HintTrigger.Unknown -> stringResource(Res.string.hint_trigger_label_unknown)
    }

/**
 * The condition of a trigger of time, in a line: the mission that holds it back once solved, among
 * [missionTitles]; none without condition, or once its mission is gone, when it holds nothing back.
 */
@Composable
fun hintConditionText(trigger: HintTrigger?, missionTitles: Map<String, String>): String? {
    val missionId = (trigger as? HintTrigger.Timed)?.unlessMissionId ?: return null
    val title = missionTitles[missionId] ?: return null
    return stringResource(Res.string.hint_trigger_unless, title)
}
