package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.domain.model.ScenarioExport

/**
 * A scenario of the user as a zip archive, to keep or give: its settings, missions and hints, the
 * images of its hints and the codes of its QR codes included. Its file is named after its title.
 */
interface ExportScenarioUseCase {
    suspend operator fun invoke(scenarioId: String): ScenarioExport
}
