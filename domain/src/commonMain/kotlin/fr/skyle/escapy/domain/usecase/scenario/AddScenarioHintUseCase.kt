package fr.skyle.escapy.domain.usecase.scenario

import kotlinx.coroutines.flow.Flow

/**
 * Prepares a hint in a scenario of the user: [text] alone, or the image [jpeg] with [text] as its
 * caption, which the server reserves before the image goes to Storage. Emits the part of the image
 * sent, from 0 to 1, or null while unknown; completes once the hint is in the scenario. Throws
 * InvalidHintException (checked before any call), TooManyHintsException, HintImageFailedException,
 * ScenarioNotFoundException, NetworkUnavailableException.
 */
interface AddScenarioHintUseCase {
    operator fun invoke(scenarioId: String, text: String, jpeg: ByteArray?): Flow<Float?>
}
