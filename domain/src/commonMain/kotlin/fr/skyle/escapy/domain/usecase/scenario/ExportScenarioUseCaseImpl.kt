package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.data.repository.scenario.api.ScenarioRepository
import fr.skyle.escapy.domain.exception.ScenarioNotFoundException
import fr.skyle.escapy.domain.mapper.withDomainExceptions
import fr.skyle.escapy.domain.model.ScenarioExport

internal class ExportScenarioUseCaseImpl(
    private val scenarioRepository: ScenarioRepository,
) : ExportScenarioUseCase {

    override suspend fun invoke(scenarioId: String): ScenarioExport {
        val archive = withDomainExceptions { scenarioRepository.exportScenario(scenarioId = scenarioId) } ?: throw ScenarioNotFoundException()
        return ScenarioExport(fileName = fileNameOf(title = archive.title), bytes = archive.bytes)
    }
}

/** A name of file from a title: its letters, digits, spaces and dashes, never empty. */
internal fun fileNameOf(title: String): String {
    val name = title.filter { char -> char.isLetterOrDigit() || char == ' ' || char == '-' || char == '_' }
        .trim()
        .replace(Regex("\\s+"), " ")
        .take(FILE_NAME_MAX_LENGTH)
        .trim()
    return "${name.ifEmpty { DEFAULT_FILE_NAME }}.zip"
}

private const val FILE_NAME_MAX_LENGTH = 60
private const val DEFAULT_FILE_NAME = "scenario"
