package fr.skyle.escapy.domain.usecase.session

import fr.skyle.escapy.domain.fake.FakeSessionRepository
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class IsSessionRevokedUseCaseImplTest {

    private val sessionRepository = FakeSessionRepository()

    private val isSessionRevokedUseCase = IsSessionRevokedUseCaseImpl(sessionRepository = sessionRepository)

    @Test
    fun `the server tells whether the session is over`() = runTest {
        // Given
        val whileValid = isSessionRevokedUseCase()

        // When
        sessionRepository.isRevoked = true

        // Then
        assertFalse(whileValid)
        assertTrue(isSessionRevokedUseCase())
    }
}
