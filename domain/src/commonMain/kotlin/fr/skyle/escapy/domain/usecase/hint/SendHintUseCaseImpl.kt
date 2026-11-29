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
        val hintId = newHintId()
        withDomainExceptions {
            hintRepository.sendHint(gameId = gameId, hintId = hintId, text = text.trim(), hasImage = false)
        }
        return hintId
    }

}

private const val ID_LENGTH = 20
private const val ID_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"

/** The id of a new hint, chosen by the app: a call sent again sends the same hint. */
internal fun newHintId(): String = (1..ID_LENGTH).map { ID_ALPHABET[Random.nextInt(ID_ALPHABET.length)] }.joinToString("")
