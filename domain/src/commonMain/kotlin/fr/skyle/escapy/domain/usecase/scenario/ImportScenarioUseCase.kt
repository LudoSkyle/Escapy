package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.domain.model.ImportedScenario

/**
 * Creates a scenario of the user from a zip archive, as one exported by the app or made by hand: its
 * images made as those picked in the app. Fails with InvalidScenarioArchiveException for a file that
 * is no archive of a scenario or whose content is refused, ScenarioArchiveTooNewException for an
 * archive of a newer version, TooManyScenariosException once the user keeps as many as they may.
 */
interface ImportScenarioUseCase {
    suspend operator fun invoke(archive: ByteArray): ImportedScenario
}
