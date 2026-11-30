package fr.skyle.escapy.domain.usecase.session

import fr.skyle.escapy.data.repository.session.api.SessionRepository

internal class IsSessionRevokedUseCaseImpl(
    private val sessionRepository: SessionRepository,
) : IsSessionRevokedUseCase {

    override suspend fun invoke(): Boolean = sessionRepository.isSessionRevoked()
}
