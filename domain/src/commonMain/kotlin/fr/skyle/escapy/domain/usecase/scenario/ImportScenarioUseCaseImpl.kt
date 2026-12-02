package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.data.archive.ScenarioArchive
import fr.skyle.escapy.data.exception.ArchiveTooNewException
import fr.skyle.escapy.data.exception.FunctionFailureException
import fr.skyle.escapy.data.exception.InvalidArchiveException
import fr.skyle.escapy.data.repository.scenario.api.ScenarioRepository
import fr.skyle.escapy.domain.exception.InvalidScenarioArchiveException
import fr.skyle.escapy.domain.exception.ScenarioArchiveTooNewException
import fr.skyle.escapy.domain.image.HintImageNormalizer
import fr.skyle.escapy.domain.mapper.withDomainExceptions
import fr.skyle.escapy.domain.model.ImportedScenario
import fr.skyle.escapy.domain.usecase.newId

internal class ImportScenarioUseCaseImpl(
    private val scenarioRepository: ScenarioRepository,
    private val hintImageNormalizer: HintImageNormalizer,
) : ImportScenarioUseCase {

    override suspend fun invoke(archive: ByteArray): ImportedScenario {
        val read = try {
            ScenarioArchive.decode(archive)
        } catch (exception: InvalidArchiveException) {
            throw InvalidScenarioArchiveException(cause = exception)
        } catch (exception: ArchiveTooNewException) {
            throw ScenarioArchiveTooNewException(cause = exception)
        }
        val images = read.images.mapValues { (_, jpeg) ->
            hintImageNormalizer.normalize(jpeg = jpeg) ?: throw InvalidScenarioArchiveException()
        }
        val scenarioId = newId()
        val dropped = try {
            withDomainExceptions { scenarioRepository.importScenario(scenarioId = scenarioId, archive = read.withImages(images)) }
        } catch (exception: Exception) {
            // What the server refuses in an archive is the archive's fault, whichever part it is
            val reason = generateSequence<Throwable>(exception) { it.cause }.filterIsInstance<FunctionFailureException>().firstOrNull()?.reason
            if (reason in REFUSED_CONTENT) throw InvalidScenarioArchiveException(cause = exception)
            throw exception
        }
        return ImportedScenario(scenarioId = scenarioId, droppedImageCount = dropped.size)
    }

    private companion object {
        val REFUSED_CONTENT = setOf("INVALID_REQUEST", "SCENARIO_INVALID", "MISSION_INVALID", "HINT_INVALID", "GAME_TITLE_INVALID", "GAME_DURATION_INVALID")
    }
}
