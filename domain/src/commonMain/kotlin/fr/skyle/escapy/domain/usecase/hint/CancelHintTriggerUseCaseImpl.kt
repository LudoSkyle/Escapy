package fr.skyle.escapy.domain.usecase.hint

import fr.skyle.escapy.data.repository.hint.api.HintRepository
import fr.skyle.escapy.domain.mapper.withDomainExceptions

internal class CancelHintTriggerUseCaseImpl(
    private val hintRepository: HintRepository,
) : CancelHintTriggerUseCase {

    override suspend fun invoke(gameId: String, hintId: String) =
        withDomainExceptions { hintRepository.cancelHintTrigger(gameId = gameId, hintId = hintId) }
}
