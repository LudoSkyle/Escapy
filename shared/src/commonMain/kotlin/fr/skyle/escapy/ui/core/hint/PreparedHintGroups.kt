package fr.skyle.escapy.ui.core.hint

import fr.skyle.escapy.domain.model.PreparedHint

/**
 * The prepared hints of a mission, its tiers in their order, or the hints of no mission ([missionId]
 * null).
 */
data class PreparedHintGroup(
    val missionId: String?,
    val hints: List<PreparedHint>,
) {
    /** The first tier not sent yet: the one the game master is told to send next, without obligation. */
    val nextHintId: String?
        get() = hints.firstOrNull { hint -> !hint.isSent }?.id
}

/**
 * The prepared hints by mission, the missions in their order ([missionIds]), then the hints of no
 * mission, or of a mission gone, in a last group. Within a group, the hints keep their order.
 */
fun groupPreparedHints(hints: List<PreparedHint>, missionIds: List<String>): List<PreparedHintGroup> {
    val byMission = hints.groupBy { hint -> hint.missionId?.takeIf { missionId -> missionId in missionIds } }
    val missionGroups = missionIds.mapNotNull { missionId -> byMission[missionId]?.let { PreparedHintGroup(missionId = missionId, hints = it) } }
    val general = byMission[null]?.let { PreparedHintGroup(missionId = null, hints = it) }
    return missionGroups + listOfNotNull(general)
}
