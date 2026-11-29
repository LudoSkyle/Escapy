package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.data.repository.scenario.api.ScenarioRepository
import fr.skyle.escapy.domain.exception.InvalidHintException
import fr.skyle.escapy.domain.mapper.toDomainException
import fr.skyle.escapy.domain.mapper.withDomainExceptions
import fr.skyle.escapy.domain.usecase.newId
import fr.skyle.escapy.domain.validation.HintRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

internal class AddScenarioHintUseCaseImpl(
    private val scenarioRepository: ScenarioRepository,
) : AddScenarioHintUseCase {

    override fun invoke(scenarioId: String, text: String, jpeg: ByteArray?): Flow<Float?> =
        flow {
            val isValid = if (jpeg == null) {
                HintRules.isValidText(text)
            } else {
                HintRules.isValidCaption(text) && jpeg.isNotEmpty() && jpeg.size <= HintRules.IMAGE_MAX_BYTES
            }
            if (!isValid) throw InvalidHintException()
            val hintId = newId()
            if (jpeg != null) {
                withDomainExceptions { scenarioRepository.reserveScenarioHintImage(scenarioId = scenarioId, hintId = hintId) }
                emitAll(
                    scenarioRepository.uploadScenarioHintImage(scenarioId = scenarioId, hintId = hintId, jpeg = jpeg)
                        .catch { exception -> throw exception.toDomainException() },
                )
            }
            withDomainExceptions {
                scenarioRepository.saveScenarioHint(scenarioId = scenarioId, hintId = hintId, text = text.trim(), hasImage = jpeg != null)
            }
        }
}
