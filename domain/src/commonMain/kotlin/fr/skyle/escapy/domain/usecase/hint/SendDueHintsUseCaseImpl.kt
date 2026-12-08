package fr.skyle.escapy.domain.usecase.hint

import fr.skyle.escapy.data.repository.hint.api.HintRepository
import fr.skyle.escapy.domain.mapper.withDomainExceptions

internal class SendDueHintsUseCaseImpl(
    private val hintRepository: HintRepository,
) : SendDueHintsUseCase {

    override suspend fun invoke(gameId: String): List<String> =
        withDomainExceptions { hintRepository.sendDueHints(gameId = gameId) }
}
