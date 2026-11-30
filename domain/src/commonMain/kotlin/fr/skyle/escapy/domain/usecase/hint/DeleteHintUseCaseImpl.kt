package fr.skyle.escapy.domain.usecase.hint

import fr.skyle.escapy.data.repository.hint.api.HintRepository
import fr.skyle.escapy.domain.mapper.withDomainExceptions

internal class DeleteHintUseCaseImpl(
    private val hintRepository: HintRepository,
) : DeleteHintUseCase {

    override suspend fun invoke(gameId: String, hintId: String) =
        withDomainExceptions {
            hintRepository.deleteHint(gameId = gameId, hintId = hintId)
        }
}
