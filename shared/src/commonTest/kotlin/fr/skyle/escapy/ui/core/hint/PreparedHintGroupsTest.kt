package fr.skyle.escapy.ui.core.hint

import fr.skyle.escapy.domain.model.PreparedHint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PreparedHintGroupsTest {

    private fun hint(id: String, missionId: String? = null, isSent: Boolean = false) =
        PreparedHint(id = id, text = "Indice", imagePath = null, isSent = isSent, missionId = missionId)

    @Test
    fun `the hints are grouped by mission in the order of the missions then the hints of no mission or of a mission gone`() {
        // Given
        val hints = listOf(
            hint(id = "general"),
            hint(id = "door1", missionId = "door"),
            hint(id = "safe1", missionId = "safe"),
            hint(id = "gone", missionId = "gone"),
            hint(id = "door2", missionId = "door"),
        )

        // When
        val groups = groupPreparedHints(hints = hints, missionIds = listOf("safe", "door"))

        // Then
        assertEquals(expected = listOf("safe", "door", null), actual = groups.map { group -> group.missionId })
        assertEquals(
            expected = listOf(listOf("safe1"), listOf("door1", "door2"), listOf("general", "gone")),
            actual = groups.map { group -> group.hints.map { hint -> hint.id } },
        )
    }

    @Test
    fun `the next tier is the first not sent yet and none once all are sent`() {
        // Given
        val group = PreparedHintGroup(missionId = "safe", hints = listOf(hint(id = "safe1", isSent = true), hint(id = "safe2"), hint(id = "safe3")))

        // When Then
        assertEquals(expected = "safe2", actual = group.nextHintId)
        assertNull(group.copy(hints = group.hints.map { hint -> hint.copy(isSent = true) }).nextHintId)
    }
}
