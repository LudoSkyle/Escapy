package fr.skyle.escapy.domain.usecase.premium

import fr.skyle.escapy.data.exception.NetworkUnavailableException
import fr.skyle.escapy.data.model.StoredProfile
import fr.skyle.escapy.domain.fake.FakeAccountRepository
import fr.skyle.escapy.domain.fake.FakeProfileRepository
import fr.skyle.escapy.domain.usecase.profile.WatchProfileUseCaseImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class WatchPremiumUseCaseImplTest {

    private val calls = mutableListOf<String>()
    private val profileRepository = FakeProfileRepository()
    private val accountRepository = FakeAccountRepository(calls = calls)

    private val start = Instant.parse("2026-12-07T10:00:00Z")

    // The time of the test scheduler: a delay moves it
    private fun TestScope.useCase() = WatchPremiumUseCaseImpl(
        watchProfileUseCase = WatchProfileUseCaseImpl(profileRepository = profileRepository),
        refreshPremiumUseCase = RefreshPremiumUseCaseImpl(accountRepository = accountRepository),
        clock = object : Clock {
            override fun now(): Instant = start + testScheduler.currentTime.milliseconds
        },
    )

    private fun profileUntil(until: Instant?) =
        StoredProfile(username = "Player_ABC234", avatarId = 7, premiumUntilMs = until?.toEpochMilliseconds())

    @Test
    fun `a premium is shown until its time then over and the server reads the purchases again`() = runTest {
        // Given
        profileRepository.profiles = MutableStateFlow(profileUntil(start + 5.minutes))
        val shown = mutableListOf<Instant?>()

        // When
        val job = launch { useCase()(userId = "member").toList(shown) }
        runCurrent()
        val before = shown.toList()
        advanceTimeBy(5.minutes)
        runCurrent()
        job.cancel()

        // Then
        assertEquals(listOf<Instant?>(start + 5.minutes), before)
        assertEquals(listOf(start + 5.minutes, null), shown)
        assertEquals(listOf("refreshPremium"), calls)
    }

    @Test
    fun `a premium already past is not shown and the server reads the purchases again once`() = runTest {
        // Given
        profileRepository.profiles = MutableStateFlow(profileUntil(start - 1.minutes))
        val shown = mutableListOf<Instant?>()

        // When
        val job = launch { useCase()(userId = "member").toList(shown) }
        runCurrent()
        job.cancel()

        // Then
        assertEquals(listOf<Instant?>(null), shown)
        assertEquals(listOf("refreshPremium"), calls)
    }

    @Test
    fun `no premium is not shown and the server is not asked`() = runTest {
        // Given
        profileRepository.profiles = MutableStateFlow(profileUntil(null))
        val shown = mutableListOf<Instant?>()

        // When
        val job = launch { useCase()(userId = "member").toList(shown) }
        runCurrent()
        job.cancel()

        // Then
        assertEquals(listOf<Instant?>(null), shown)
        assertEquals(emptyList(), calls)
    }

    @Test
    fun `a renewal the server writes after its time is shown again`() = runTest {
        // Given
        val profiles = MutableStateFlow(profileUntil(start + 5.minutes))
        profileRepository.profiles = profiles
        val shown = mutableListOf<Instant?>()
        val job = launch { useCase()(userId = "member").toList(shown) }
        runCurrent()
        advanceTimeBy(5.minutes)
        runCurrent()

        // When
        profiles.value = profileUntil(start + 10.minutes)
        runCurrent()
        job.cancel()

        // Then
        assertEquals(listOf(start + 5.minutes, null, start + 10.minutes), shown)
    }

    @Test
    fun `a refresh that fails leaves the premium over without failing`() = runTest {
        // Given
        profileRepository.profiles = MutableStateFlow(profileUntil(start - 1.minutes))
        accountRepository.refreshFailure = NetworkUnavailableException()
        val shown = mutableListOf<Instant?>()

        // When
        val job = launch { useCase()(userId = "member").toList(shown) }
        runCurrent()
        job.cancel()

        // Then
        assertEquals(listOf<Instant?>(null), shown)
        assertEquals(listOf("refreshPremium"), calls)
    }
}
