package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.data.exception.AccessDeniedException
import fr.skyle.escapy.data.model.StoredHintTrigger
import fr.skyle.escapy.data.model.StoredPreparedHint
import fr.skyle.escapy.data.model.StoredSession
import fr.skyle.escapy.data.model.StoredProfile
import fr.skyle.escapy.domain.fake.FakeProfileRepository
import fr.skyle.escapy.domain.fake.FakeScenarioRepository
import fr.skyle.escapy.domain.fake.FakeSessionRepository
import fr.skyle.escapy.domain.fake.storedMission
import fr.skyle.escapy.domain.fake.storedScenario
import fr.skyle.escapy.domain.model.HintTrigger
import fr.skyle.escapy.domain.model.MissionTrigger
import fr.skyle.escapy.domain.model.MissionType
import fr.skyle.escapy.domain.model.ScenarioLimits
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class WatchScenariosUseCaseImplTest {

    private val scenarioRepository = FakeScenarioRepository()

    private val profileRepository = FakeProfileRepository().apply {
        profiles = flowOf(StoredProfile(username = "Joueuse", avatarId = 8))
    }

    private val sessionRepository = FakeSessionRepository().apply {
        sessions = flowOf(StoredSession.SignedIn(userId = "owner", isAnonymous = true, email = null, hasPassword = false))
    }

    private val clock = object : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(NOW_MS)
    }

    @Test
    fun `the scenarios of the user are read and those past their time are left out`() = runTest {
        // Given
        scenarioRepository.scenarios = flowOf(
            listOf(storedScenario(id = "kept", expiresAtMs = NOW_MS + 1), storedScenario(id = "expired", expiresAtMs = NOW_MS - 1)),
        )

        // When
        val kept = WatchScenariosUseCaseImpl(sessionRepository, scenarioRepository, profileRepository, clock)().toList().single()

        // Then
        assertEquals(expected = listOf("watchScenarios:owner"), actual = scenarioRepository.calls)
        assertEquals(expected = listOf("kept"), actual = kept.scenarios.map { scenario -> scenario.id })
        assertEquals(expected = MissionTrigger.OnStart, actual = kept.scenarios.single().missions.single().trigger)
        assertFalse(kept.isPremium)
        assertEquals(expected = ScenarioLimits.FREE, actual = kept.limit)
        assertFalse(kept.scenarios.single().isKeptWhilePremium)
    }

    @Test
    fun `a premium still running keeps the scenarios of the user and one past its time no longer counts`() = runTest {
        // Given
        val keptWhilePremium = ScenarioLimits.KEPT_WHILE_PREMIUM.toEpochMilliseconds()
        scenarioRepository.scenarios = flowOf(listOf(storedScenario(id = "manor", expiresAtMs = keptWhilePremium)))
        val watchScenariosUseCase = WatchScenariosUseCaseImpl(sessionRepository, scenarioRepository, profileRepository, clock)
        profileRepository.profiles = flowOf(StoredProfile(username = "Joueuse", avatarId = 8, premiumUntilMs = NOW_MS + 1))
        val premium = watchScenariosUseCase().toList().single()
        profileRepository.profiles = flowOf(StoredProfile(username = "Joueuse", avatarId = 8, premiumUntilMs = NOW_MS))

        // When
        val ended = watchScenariosUseCase().toList().single()

        // Then
        assertTrue(premium.isPremium)
        assertEquals(expected = ScenarioLimits.PREMIUM, actual = premium.limit)
        assertTrue(premium.scenarios.single().isKeptWhilePremium)
        assertFalse(ended.isPremium)
    }

    @Test
    fun `the scenarios kept fill the places of the user and more than them is over the limit`() = runTest {
        // Given
        val places = List(ScenarioLimits.FREE) { index -> storedScenario(id = "s$index", expiresAtMs = NOW_MS + 1) }
        val watchScenariosUseCase = WatchScenariosUseCaseImpl(sessionRepository, scenarioRepository, profileRepository, clock)
        scenarioRepository.scenarios = flowOf(places.drop(1))
        val roomLeft = watchScenariosUseCase().toList().single()
        scenarioRepository.scenarios = flowOf(places)
        val full = watchScenariosUseCase().toList().single()
        scenarioRepository.scenarios = flowOf(places + storedScenario(id = "more", expiresAtMs = NOW_MS + 1))

        // When
        val over = watchScenariosUseCase().toList().single()

        // Then
        assertFalse(roomLeft.isFull)
        assertTrue(full.isFull)
        assertFalse(full.isOverLimit)
        assertTrue(over.isOverLimit)
    }

    @Test
    fun `a QR mission of a scenario shows its codes to the owner`() = runTest {
        // Given
        val poster = storedMission(id = "poster", state = "LOCKED", triggerType = "QR_SCAN")
            .copy(type = "QR", solveQrToken = "ABCDEFGH23456789", unlockQrToken = "BCDEFGH234567892")
        scenarioRepository.scenario = flowOf(storedScenario(id = "manor", expiresAtMs = NOW_MS + 1).copy(missions = listOf(poster)))

        // When
        val scenario = WatchScenarioUseCaseImpl(sessionRepository, scenarioRepository, clock)(scenarioId = "manor").toList().single()

        // Then
        val mission = scenario!!.missions.single()
        assertEquals(expected = MissionType.QR, actual = mission.type)
        assertEquals(expected = "ESCAPY-MISSION:ABCDEFGH23456789", actual = mission.solveQrCode)
        assertEquals(expected = "ESCAPY-MISSION:BCDEFGH234567892", actual = mission.unlockQrCode)
    }

    @Test
    fun `the missions and triggers of the hints of a scenario are read and a trigger this version does not know reads as unknown`() = runTest {
        // Given
        val hints = listOf(
            StoredHintTrigger(type = "AFTER_PLAY", minutes = 10, missionId = null),
            StoredHintTrigger(type = "BEFORE_END", minutes = 5, missionId = null, unlessMissionId = "safe"),
            StoredHintTrigger(type = "AFTER_MISSION", minutes = null, missionId = "safe"),
            StoredHintTrigger(type = "WHEN_STUCK", minutes = 3, missionId = null),
            StoredHintTrigger(type = "AFTER_PLAY", minutes = null, missionId = null),
            null,
        ).mapIndexed { index, trigger ->
            StoredPreparedHint(id = "h$index", text = "Indice", imagePath = null, isSent = false, missionId = "safe".takeIf { index == 0 }, trigger = trigger)
        }
        scenarioRepository.scenario = flowOf(storedScenario(id = "manor", expiresAtMs = NOW_MS + 1).copy(hints = hints))

        // When
        val scenario = WatchScenarioUseCaseImpl(sessionRepository, scenarioRepository, clock)(scenarioId = "manor").toList().single()

        // Then
        assertEquals(
            expected = listOf(
                HintTrigger.AfterPlay(minutes = 10),
                HintTrigger.BeforeEnd(minutes = 5, unlessMissionId = "safe"),
                HintTrigger.AfterMission(missionId = "safe"),
                HintTrigger.Unknown,
                HintTrigger.Unknown,
                null,
            ),
            actual = scenario!!.hints.map { hint -> hint.trigger },
        )
        assertEquals(expected = listOf("safe", null), actual = scenario.hints.take(2).map { hint -> hint.missionId })
    }

    @Test
    fun `a scenario of another user or expired reads as none`() = runTest {
        // Given
        val watchScenarioUseCase = WatchScenarioUseCaseImpl(sessionRepository, scenarioRepository, clock)
        scenarioRepository.scenario = flowOf(storedScenario(id = "expired", expiresAtMs = NOW_MS - 1))
        val expired = watchScenarioUseCase(scenarioId = "expired").toList().single()
        scenarioRepository.scenario = flow { throw AccessDeniedException() }

        // When
        val other = watchScenarioUseCase(scenarioId = "other").toList().single()

        // Then
        assertNull(expired)
        assertNull(other)
    }

    private companion object {
        const val NOW_MS = 1_000_000_000L
    }
}
