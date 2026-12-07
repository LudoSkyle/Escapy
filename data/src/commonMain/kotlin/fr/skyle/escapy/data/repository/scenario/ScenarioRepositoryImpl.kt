package fr.skyle.escapy.data.repository.scenario

import dev.gitlive.firebase.firestore.Direction
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.toMilliseconds
import dev.gitlive.firebase.storage.toByteArray
import fr.skyle.escapy.data.archive.ArchiveCharacter
import fr.skyle.escapy.data.archive.ArchiveHint
import fr.skyle.escapy.data.archive.ArchiveHintTrigger
import fr.skyle.escapy.data.archive.ArchiveMission
import fr.skyle.escapy.data.archive.ArchiveMissionTrigger
import fr.skyle.escapy.data.archive.ScenarioArchive
import fr.skyle.escapy.data.archive.ScenarioArchiveFile
import fr.skyle.escapy.data.document.ScenarioDocument
import fr.skyle.escapy.data.document.ScenarioMissionDocument
import fr.skyle.escapy.data.document.toStoredCharacter
import fr.skyle.escapy.data.document.toStoredHintTrigger
import fr.skyle.escapy.data.exception.FirebaseUnavailableException
import fr.skyle.escapy.data.exception.firestoreWrite
import fr.skyle.escapy.data.exception.functionCall
import fr.skyle.escapy.data.exception.storageExceptionOf
import fr.skyle.escapy.data.exception.withFirestoreErrors
import fr.skyle.escapy.data.firebase.FirebaseProvider
import fr.skyle.escapy.data.firebase.FirebaseServices
import fr.skyle.escapy.data.function.BackendAction
import fr.skyle.escapy.data.function.CharacterRequest
import fr.skyle.escapy.data.function.CompleteScenarioImportResponse
import fr.skyle.escapy.data.function.HintTriggerRequest
import fr.skyle.escapy.data.function.ImportHintRequest
import fr.skyle.escapy.data.function.ImportMissionRequest
import fr.skyle.escapy.data.function.ImportScenarioRequest
import fr.skyle.escapy.data.function.SaveScenarioHintRequest
import fr.skyle.escapy.data.function.SaveScenarioHintSettingsRequest
import fr.skyle.escapy.data.function.SaveScenarioMissionRequest
import fr.skyle.escapy.data.function.SaveScenarioRequest
import fr.skyle.escapy.data.function.ScenarioHintRequest
import fr.skyle.escapy.data.function.ScenarioMissionRequest
import fr.skyle.escapy.data.function.ScenarioRequest
import fr.skyle.escapy.data.function.TriggerRequest
import fr.skyle.escapy.data.function.action
import fr.skyle.escapy.data.model.StoredCharacter
import fr.skyle.escapy.data.model.StoredHintTrigger
import fr.skyle.escapy.data.model.StoredMission
import fr.skyle.escapy.data.model.StoredPreparedHint
import fr.skyle.escapy.data.model.StoredScenario
import fr.skyle.escapy.data.model.StoredScenarioArchive
import fr.skyle.escapy.data.repository.hint.uploadJpeg
import fr.skyle.escapy.data.repository.scenario.api.ScenarioRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal class ScenarioRepositoryImpl(
    private val firebaseProvider: FirebaseProvider,
) : ScenarioRepository {

    private fun services(): FirebaseServices =
        firebaseProvider.services() ?: throw FirebaseUnavailableException()

    private fun scenarios() = services().firestore.collection(SCENARIOS)

    override fun watchScenarios(ownerId: String): Flow<List<StoredScenario>> =
        // The owner in the query: the rules let a user list their own scenarios only
        scenarios()
            .where { OWNER_ID equalTo ownerId }
            .orderBy(EXPIRES_AT, Direction.DESCENDING)
            .snapshots
            .map { snapshot -> snapshot.documents.map { document -> document.toStoredScenario() } }
            .distinctUntilChanged()
            .withFirestoreErrors()

    override fun watchScenario(scenarioId: String): Flow<StoredScenario?> =
        scenarios().document(scenarioId).snapshots
            .map { snapshot -> if (snapshot.exists) snapshot.toStoredScenario() else null }
            .distinctUntilChanged()
            .withFirestoreErrors()

    override suspend fun saveScenario(
        scenarioId: String,
        title: String,
        durationMinutes: Int,
        intro: String,
        hintLimit: Int?,
        introSound: String?,
        epilogueWon: String,
        epilogueLost: String,
        character: StoredCharacter?,
    ) {
        val callable = services().functions.action(SAVE_SCENARIO)
        val request = SaveScenarioRequest(
            scenarioId = scenarioId,
            title = title,
            durationMinutes = durationMinutes,
            intro = intro,
            hintLimit = hintLimit,
            introSound = introSound,
            epilogueWon = epilogueWon,
            epilogueLost = epilogueLost,
            character = character?.let { CharacterRequest(name = it.name, avatarId = it.avatarId) },
        )
        functionCall { callable.invoke(request) }
    }

    override suspend fun exportScenario(scenarioId: String): StoredScenarioArchive? {
        val snapshot = firestoreWrite { scenarios().document(scenarioId).get() }
        if (!snapshot.exists) return null
        val scenario = snapshot.data<ScenarioDocument>()
        val images = scenario.hints.filter { hint -> hint.hasImage }.associate { hint ->
            val bytes = try {
                services().storage.reference(imagePathOf(scenarioId = scenarioId, hintId = hint.id)).getData(IMAGE_MAX_BYTES).toByteArray()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                throw storageExceptionOf(exception)
            }
            hint.id to bytes
        }
        return StoredScenarioArchive(title = scenario.title, bytes = ScenarioArchive.encode(file = scenario.toArchiveFile(), images = images))
    }

    override suspend fun importScenario(scenarioId: String, archive: ScenarioArchive): List<String> {
        val callable = services().functions.action(IMPORT_SCENARIO)
        functionCall { callable.invoke(archive.file.toImportRequest(scenarioId = scenarioId)) }
        try {
            // One after the other: a phone sends them as fast, with less memory at once
            for ((hintId, jpeg) in archive.images) {
                uploadScenarioHintImage(scenarioId = scenarioId, hintId = hintId, jpeg = jpeg).collect {}
            }
            val complete = services().functions.action(COMPLETE_SCENARIO_IMPORT)
            return functionCall { complete.invoke(ScenarioRequest(scenarioId = scenarioId)).data<CompleteScenarioImportResponse>() }
                .missingHintIds
        } catch (exception: CancellationException) {
            withContext(NonCancellable) { deleteQuietly(scenarioId) }
            throw exception
        } catch (exception: Exception) {
            deleteQuietly(scenarioId)
            throw exception
        }
    }

    // Best effort: a scenario left behind still expires within 48 hours
    private suspend fun deleteQuietly(scenarioId: String) {
        try {
            deleteScenario(scenarioId)
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
        }
    }

    private fun imagePathOf(scenarioId: String, hintId: String): String = "$SCENARIOS/$scenarioId/$HINTS/$hintId$JPEG_EXTENSION"

    override suspend fun deleteScenario(scenarioId: String) {
        val callable = services().functions.action(DELETE_SCENARIO)
        functionCall { callable.invoke(ScenarioRequest(scenarioId = scenarioId)) }
    }

    override suspend fun saveScenarioMission(
        scenarioId: String,
        missionId: String,
        title: String,
        statement: String,
        type: String,
        answers: List<String>,
        triggerType: String,
        triggerMissionId: String?,
        triggerKeywords: List<String>,
        isFinal: Boolean,
        maxAttempts: Int?,
    ) {
        val callable = services().functions.action(SAVE_SCENARIO_MISSION)
        val request = SaveScenarioMissionRequest(
            scenarioId = scenarioId,
            missionId = missionId,
            title = title,
            statement = statement,
            type = type,
            answers = answers,
            trigger = TriggerRequest(
                type = triggerType,
                missionId = triggerMissionId,
                keywords = triggerKeywords.takeIf { keywords -> keywords.isNotEmpty() },
            ),
            isFinal = isFinal,
            maxAttempts = maxAttempts,
        )
        functionCall { callable.invoke(request) }
    }

    override suspend fun reserveScenarioHintImage(scenarioId: String, hintId: String) {
        val callable = services().functions.action(RESERVE_SCENARIO_HINT_IMAGE)
        functionCall { callable.invoke(ScenarioHintRequest(scenarioId = scenarioId, hintId = hintId)) }
    }

    override fun uploadScenarioHintImage(scenarioId: String, hintId: String, jpeg: ByteArray): Flow<Float?> =
        services().storage.reference("$SCENARIOS/$scenarioId/$HINTS/$hintId$JPEG_EXTENSION").uploadJpeg(jpeg = jpeg)

    override suspend fun saveScenarioHint(scenarioId: String, hintId: String, text: String, hasImage: Boolean) {
        val callable = services().functions.action(SAVE_SCENARIO_HINT)
        functionCall { callable.invoke(SaveScenarioHintRequest(scenarioId = scenarioId, hintId = hintId, text = text, hasImage = hasImage)) }
    }

    override suspend fun saveScenarioHintSettings(scenarioId: String, hintId: String, missionId: String?, trigger: StoredHintTrigger?) {
        val callable = services().functions.action(SAVE_SCENARIO_HINT_SETTINGS)
        val request = SaveScenarioHintSettingsRequest(
            scenarioId = scenarioId,
            hintId = hintId,
            missionId = missionId,
            trigger = trigger?.let { HintTriggerRequest(type = it.type, minutes = it.minutes, missionId = it.missionId, unlessMissionId = it.unlessMissionId) },
        )
        functionCall { callable.invoke(request) }
    }

    override suspend fun deleteScenarioHint(scenarioId: String, hintId: String) {
        val callable = services().functions.action(DELETE_SCENARIO_HINT)
        functionCall { callable.invoke(ScenarioHintRequest(scenarioId = scenarioId, hintId = hintId)) }
    }

    override suspend fun deleteScenarioMission(scenarioId: String, missionId: String) {
        val callable = services().functions.action(DELETE_SCENARIO_MISSION)
        functionCall { callable.invoke(ScenarioMissionRequest(scenarioId = scenarioId, missionId = missionId)) }
    }

    private companion object {
        const val OWNER_ID = "ownerId"
        const val EXPIRES_AT = "expiresAt"
        val SAVE_SCENARIO = BackendAction(BackendAction.SCENARIO, "saveScenario")
        val DELETE_SCENARIO = BackendAction(BackendAction.SCENARIO, "deleteScenario")
        val SAVE_SCENARIO_MISSION = BackendAction(BackendAction.SCENARIO, "saveScenarioMission")
        val DELETE_SCENARIO_MISSION = BackendAction(BackendAction.SCENARIO, "deleteScenarioMission")
        val RESERVE_SCENARIO_HINT_IMAGE = BackendAction(BackendAction.SCENARIO, "reserveScenarioHintImage")
        val SAVE_SCENARIO_HINT = BackendAction(BackendAction.SCENARIO, "saveScenarioHint")
        val SAVE_SCENARIO_HINT_SETTINGS = BackendAction(BackendAction.SCENARIO, "saveScenarioHintSettings")
        val DELETE_SCENARIO_HINT = BackendAction(BackendAction.SCENARIO, "deleteScenarioHint")
        val IMPORT_SCENARIO = BackendAction(BackendAction.SCENARIO, "importScenario")
        val COMPLETE_SCENARIO_IMPORT = BackendAction(BackendAction.SCENARIO, "completeScenarioImport")
        const val IMAGE_MAX_BYTES = 3L * 1024 * 1024
    }
}

private fun DocumentSnapshot.toStoredScenario(): StoredScenario {
    val scenario = data<ScenarioDocument>()
    return StoredScenario(
        id = id,
        title = scenario.title,
        durationMinutes = scenario.durationMinutes,
        intro = scenario.intro,
        hintLimit = scenario.hintLimit,
        introSound = scenario.introSound,
        epilogueWon = scenario.epilogueWon,
        epilogueLost = scenario.epilogueLost,
        character = scenario.character?.toStoredCharacter(),
        missions = scenario.missions.map { mission -> mission.toStoredMission() },
        hints = scenario.hints.map { hint ->
            StoredPreparedHint(
                id = hint.id,
                text = hint.text,
                imagePath = if (hint.hasImage) "$SCENARIOS/$id/$HINTS/${hint.id}$JPEG_EXTENSION" else null,
                isSent = false,
                missionId = hint.missionId,
                trigger = hint.trigger?.toStoredHintTrigger(),
            )
        },
        expiresAtMs = scenario.expiresAt?.toMilliseconds()?.toLong(),
    )
}

// A mission of a scenario reads as the locked mission of a game, for its owner, who sees everything
private fun ScenarioMissionDocument.toStoredMission(): StoredMission =
    StoredMission(
        id = id,
        title = title,
        statement = statement,
        type = type,
        codeLength = codeLength,
        isFinal = isFinal,
        state = "LOCKED",
        solverId = null,
        solverUsername = null,
        answers = answers,
        triggerType = trigger.type,
        triggerMissionId = trigger.missionId,
        triggerKeywords = trigger.keywords,
        solveQrToken = solveQrToken,
        unlockQrToken = unlockQrToken,
        maxAttempts = maxAttempts,
    )

private const val SCENARIOS = "scenarios"
private const val HINTS = "hints"
private const val JPEG_EXTENSION = ".jpg"

/** A scenario as its archive writes it, the image of each hint at its place in the archive. */
private fun ScenarioDocument.toArchiveFile(): ScenarioArchiveFile =
    ScenarioArchiveFile(
        format = ScenarioArchive.FORMAT,
        version = ScenarioArchive.VERSION,
        title = title,
        durationMinutes = durationMinutes,
        hintLimit = hintLimit,
        intro = intro,
        introSound = introSound,
        epilogueWon = epilogueWon,
        epilogueLost = epilogueLost,
        character = character?.let { ArchiveCharacter(name = it.name, avatarId = it.avatarId) },
        missions = missions.map { mission ->
            ArchiveMission(
                id = mission.id,
                title = mission.title,
                statement = mission.statement,
                type = mission.type,
                answers = mission.answers,
                trigger = ArchiveMissionTrigger(
                    type = mission.trigger.type,
                    missionId = mission.trigger.missionId,
                    keywords = mission.trigger.keywords.takeIf { keywords -> keywords.isNotEmpty() },
                ),
                isFinal = mission.isFinal,
                maxAttempts = mission.maxAttempts,
                solveQrToken = mission.solveQrToken,
                unlockQrToken = mission.unlockQrToken,
            )
        },
        hints = hints.map { hint ->
            ArchiveHint(
                id = hint.id,
                text = hint.text,
                image = if (hint.hasImage) ScenarioArchive.imagePathOf(hint.id) else null,
                missionId = hint.missionId,
                trigger = hint.trigger?.let {
                    ArchiveHintTrigger(type = it.type, minutes = it.minutes, missionId = it.missionId, unlessMissionId = it.unlessMissionId)
                },
            )
        },
    )

private fun ScenarioArchiveFile.toImportRequest(scenarioId: String): ImportScenarioRequest =
    ImportScenarioRequest(
        scenarioId = scenarioId,
        title = title,
        durationMinutes = durationMinutes,
        hintLimit = hintLimit,
        intro = intro,
        introSound = introSound,
        epilogueWon = epilogueWon,
        epilogueLost = epilogueLost,
        character = character?.let { CharacterRequest(name = it.name, avatarId = it.avatarId) },
        missions = missions.map { mission ->
            ImportMissionRequest(
                id = mission.id,
                title = mission.title,
                statement = mission.statement,
                type = mission.type,
                answers = mission.answers,
                trigger = TriggerRequest(type = mission.trigger.type, missionId = mission.trigger.missionId, keywords = mission.trigger.keywords),
                isFinal = mission.isFinal,
                maxAttempts = mission.maxAttempts,
                solveQrToken = mission.solveQrToken,
                unlockQrToken = mission.unlockQrToken,
            )
        },
        hints = hints.map { hint ->
            ImportHintRequest(
                id = hint.id,
                text = hint.text,
                hasImage = hint.image != null,
                missionId = hint.missionId,
                trigger = hint.trigger?.let {
                    HintTriggerRequest(type = it.type, minutes = it.minutes, missionId = it.missionId, unlessMissionId = it.unlessMissionId)
                },
            )
        },
    )
