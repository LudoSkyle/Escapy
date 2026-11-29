package fr.skyle.escapy.domain.usecase.hint

import fr.skyle.escapy.data.repository.hint.api.HintRepository
import fr.skyle.escapy.domain.exception.InvalidHintException
import fr.skyle.escapy.domain.mapper.withDomainExceptions
import fr.skyle.escapy.domain.validation.HintRules
import fr.skyle.escapy.domain.usecase.newId

internal class SendHintUseCaseImpl(
    private val hintRepository: HintRepository,
) : SendHintUseCase {

    override suspend fun invoke(gameId: String, text: String): String {
        if (!HintRules.isValidText(text)) throw InvalidHintException()
        // Chosen here: a call sent again after a lost answer sends the same hint, once
        val hintId = newId()
        withDomainExceptions {
            hintRepository.sendHint(gameId = gameId, hintId = hintId, text = text.trim(), hasImage = false)
        }
        return hintId
    }

}
