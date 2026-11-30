package fr.skyle.escapy.domain.usecase.hint

import fr.skyle.escapy.data.repository.hint.api.HintRepository
import fr.skyle.escapy.domain.exception.InvalidHintException
import fr.skyle.escapy.domain.mapper.toDomainException
import fr.skyle.escapy.domain.mapper.withDomainExceptions
import fr.skyle.escapy.domain.usecase.newId
import fr.skyle.escapy.domain.validation.HintRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

internal class SendImageHintUseCaseImpl(
    private val hintRepository: HintRepository,
) : SendImageHintUseCase {

    override fun invoke(gameId: String, caption: String, jpeg: ByteArray): Flow<Float?> =
        flow {
            if (!HintRules.isValidCaption(caption) || jpeg.isEmpty() || jpeg.size > HintRules.IMAGE_MAX_BYTES) {
                throw InvalidHintException()
            }
            val hintId = newId()
            withDomainExceptions { hintRepository.reserveHintImage(gameId = gameId, hintId = hintId) }
            emitAll(hintRepository.uploadHintImage(gameId = gameId, hintId = hintId, jpeg = jpeg).catch { exception -> throw exception.toDomainException() })
            withDomainExceptions {
                hintRepository.sendHint(gameId = gameId, hintId = hintId, text = caption.trim(), hasImage = true)
            }
        }
}
