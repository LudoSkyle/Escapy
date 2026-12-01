package fr.skyle.escapy.domain.usecase.account

import fr.skyle.escapy.data.exception.FunctionFailureException
import fr.skyle.escapy.domain.exception.NetworkUnavailableException
import fr.skyle.escapy.domain.fake.FakeAccountRepository
import fr.skyle.escapy.domain.fake.FakeAuthRepository
import fr.skyle.escapy.domain.fake.FakeSessionRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import fr.skyle.escapy.data.exception.NetworkUnavailableException as DataNetworkUnavailableException

class SignOutGuestUseCaseImplTest {

    private val authRepository = FakeAuthRepository()
    private val accountRepository = FakeAccountRepository(calls = authRepository.calls)
    private val sessionRepository = FakeSessionRepository()

    private val signOutGuestUseCase = SignOutGuestUseCaseImpl(
        accountRepository = accountRepository,
        authRepository = authRepository,
        sessionRepository = sessionRepository,
    )

    @Test
    fun `the account of the guest is deleted`() = runTest {
        // When
        signOutGuestUseCase()

        // Then
        assertEquals(
            expected = listOf("deleteAccount"),
            actual = authRepository.calls,
        )
    }

    @Test
    fun `an account the server refuses ends the session on the device`() = runTest {
        // Given
        accountRepository.failure = FunctionFailureException(reason = null)
        sessionRepository.isRevoked = true

        // When
        signOutGuestUseCase()

        // Then
        assertEquals(
            expected = listOf("deleteAccount", "signOut"),
            actual = authRepository.calls,
        )
    }

    @Test
    fun `a deletion that fails with a valid session keeps the guest signed in`() = runTest {
        // Given
        accountRepository.failure = DataNetworkUnavailableException()
        sessionRepository.isRevoked = false

        // When / Then
        assertFailsWith<NetworkUnavailableException> {
            signOutGuestUseCase()
        }
        assertEquals(
            expected = listOf("deleteAccount"),
            actual = authRepository.calls,
        )
    }
}
