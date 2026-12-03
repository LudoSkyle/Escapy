package fr.skyle.escapy.data.function

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class ActionRequestTest {

    @Test
    fun `an action goes to the function of its theme with its data as an object`() {
        // When
        val withData = Json.encodeToString(ActionRequest(action = "pauseGame", data = GameRequest(gameId = "game")))
        val withoutData = Json.encodeToString(ActionRequest(action = "getServerTime", data = EmptyRequest))

        // Then
        assertEquals(expected = """{"action":"pauseGame","data":{"gameId":"game"}}""", actual = withData)
        assertEquals(expected = """{"action":"getServerTime","data":{}}""", actual = withoutData)
    }
}
