package fr.skyle.escapy.ui.core.mission

import kotlin.test.Test
import kotlin.test.assertEquals

class MissionQrCodeFileNameTest {

    @Test
    fun `a printed code is named by its mission and what it does`() {
        assertEquals(expected = "L affiche du salon - Résout la mission.png", actual = missionQrCodeFileName(title = "L’affiche du salon", role = "Résout la mission"))
    }

    @Test
    fun `what a file name refuses is left out and an empty name falls back on the app`() {
        assertEquals(expected = "a b - c.png", actual = missionQrCodeFileName(title = "a/b:", role = "c"))
        assertEquals(expected = "Escapy.png", actual = missionQrCodeFileName(title = " ", role = ""))
    }
}
