package fr.skyle.escapy.domain.usecase.hint

import fr.skyle.escapy.data.repository.hint.api.HintRepository
import fr.skyle.escapy.domain.exception.InvalidHintException
import fr.skyle.escapy.domain.mapper.withDomainExceptions
import fr.skyle.escapy.domain.validation.HintRules
import kotlin.random.Random

internal class SendHintUseCaseImpl(
    private val hintRepository: HintRepository,
) : SendHintUseCase {

    override suspend fun invoke(gameId: String, text: String): String {
        if (!HintRules.isValidText(text)) throw InvalidHintException()
        // Chosen here: a call sent again after a lost answer sends the same hint, once
        val hintId = (1..ID_LENGTH).map { ID_ALPHABET[Random.nextInt(ID_ALPHABET.length)] }.joinToString("")
        withDomainExceptions {
            hintRepository.sendHint(gameId = gameId, hintId = hintId, text = text.trim())
        }
        return hintId
    }

    private companion object {
        const val ID_LENGTH = 20
        const val ID_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
    }
}
