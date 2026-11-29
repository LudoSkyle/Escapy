package fr.skyle.escapy.domain.usecase.hint

import fr.skyle.escapy.data.repository.hint.api.HintRepository
import fr.skyle.escapy.domain.mapper.withDomainExceptions

internal class SendPreparedHintUseCaseImpl(
    private val hintRepository: HintRepository,
) : SendPreparedHintUseCase {

    override suspend fun invoke(gameId: String, hintId: String) =
        withDomainExceptions { hintRepository.sendPreparedHint(gameId = gameId, hintId = hintId) }
}
