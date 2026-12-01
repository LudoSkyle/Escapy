package fr.skyle.escapy.domain.validation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MissionQrCodeTest {

    @Test
    fun `the QR code of a mission holds its token after a prefix`() {
        assertEquals(expected = "ESCAPY-MISSION:ABCDEFGH23456789", actual = MissionQrCode.contentOf(token = "ABCDEFGH23456789"))
    }

    @Test
    fun `only a code of a mission reads as one`() {
        assertTrue(MissionQrCode.isMissionQrCode(" ESCAPY-MISSION:ABCDEFGH23456789 "))
        assertFalse(MissionQrCode.isMissionQrCode("ABC234"))
        assertFalse(MissionQrCode.isMissionQrCode("https://escapy.app/ABC234"))
        assertFalse(MissionQrCode.isMissionQrCode("escapy-mission:abc"))
    }

    @Test
    fun `the code of a mission is never the code of a game`() {
        assertNull(JoinCodeQr.joinCodeOf(MissionQrCode.contentOf(token = "ABCDEFGH23456789")))
    }
}
