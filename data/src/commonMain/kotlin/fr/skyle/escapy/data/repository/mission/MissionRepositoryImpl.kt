package fr.skyle.escapy.data.repository.mission

import fr.skyle.escapy.data.document.MasterMissionDocument
import fr.skyle.escapy.data.document.MissionDocument
import fr.skyle.escapy.data.exception.FirebaseUnavailableException
import fr.skyle.escapy.data.exception.functionCall
import fr.skyle.escapy.data.exception.withFirestoreErrors
import fr.skyle.escapy.data.firebase.FirebaseProvider
import fr.skyle.escapy.data.firebase.FirebaseServices
import fr.skyle.escapy.data.function.BackendAction
import fr.skyle.escapy.data.function.MissionRequest
import fr.skyle.escapy.data.function.SaveMissionRequest
import fr.skyle.escapy.data.function.ScanQrCodeRequest
import fr.skyle.escapy.data.function.ScanQrCodeResponse
import fr.skyle.escapy.data.function.SubmitAnswerRequest
import fr.skyle.escapy.data.function.SubmitAnswerResponse
import fr.skyle.escapy.data.function.TriggerRequest
import fr.skyle.escapy.data.function.action
import fr.skyle.escapy.data.model.StoredMission
import fr.skyle.escapy.data.model.StoredQrScan
import fr.skyle.escapy.data.repository.mission.api.MissionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class MissionRepositoryImpl(
    private val firebaseProvider: FirebaseProvider,
) : MissionRepository {

    private fun services(): FirebaseServices =
        firebaseProvider.services() ?: throw FirebaseUnavailableException()

    private fun game(gameId: String) = services().firestore.collection(GAMES).document(gameId)

    override fun watchMissions(gameId: String): Flow<List<StoredMission>> =
        game(gameId).collection(MISSIONS).orderBy(CREATED_AT).snapshots
            .map { snapshot ->
                snapshot.documents.map { document ->
                    val mission = document.data<MissionDocument>()
                    StoredMission(
                        id = document.id,
                        title = mission.title,
                        statement = mission.statement,
                        type = mission.type,
                        codeLength = mission.codeLength,
                        isFinal = mission.isFinal,
                        state = mission.state,
                        solverId = mission.solvedBy?.userId,
                        solverUsername = mission.solvedBy?.username,
                        answers = emptyList(),
                        triggerType = null,
                        triggerMissionId = null,
                        triggerKeywords = emptyList(),
                        unlockedPlayedMs = mission.unlockedPlayedMs,
                        solvedPlayedMs = mission.solvedPlayedMs,
                        wrongAnswerCount = mission.wrongAnswerCount,
                        maxAttempts = mission.maxAttempts,
                    )
                }
            }
            .distinctUntilChanged()
            .withFirestoreErrors()

    override fun watchMasterMissions(gameId: String): Flow<List<StoredMission>> =
        game(gameId).collection(MASTER_MISSIONS).orderBy(CREATED_AT).snapshots
            .map { snapshot ->
                snapshot.documents.map { document ->
                    val mission = document.data<MasterMissionDocument>()
                    StoredMission(
                        id = document.id,
                        title = mission.title,
                        statement = mission.statement,
                        type = mission.type,
                        codeLength = mission.codeLength,
                        isFinal = mission.isFinal,
                        state = mission.state,
                        solverId = mission.solvedBy?.userId,
                        solverUsername = mission.solvedBy?.username,
                        answers = mission.answers,
                        triggerType = mission.trigger.type,
                        triggerMissionId = mission.trigger.missionId,
                        triggerKeywords = mission.trigger.keywords,
                        solveQrToken = mission.solveQrToken,
                        unlockQrToken = mission.unlockQrToken,
                        unlockedPlayedMs = mission.unlockedPlayedMs,
                        solvedPlayedMs = mission.solvedPlayedMs,
                        wrongAnswerCount = mission.wrongAnswerCount,
                        maxAttempts = mission.maxAttempts,
                    )
                }
            }
            .distinctUntilChanged()
            .withFirestoreErrors()

    override suspend fun saveMission(
        gameId: String,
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
        val callable = services().functions.action(SAVE_MISSION)
        val request = SaveMissionRequest(
            gameId = gameId,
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

    override suspend fun deleteMission(gameId: String, missionId: String) =
        callOnMission(action = DELETE_MISSION, gameId = gameId, missionId = missionId)

    override suspend fun unlockMission(gameId: String, missionId: String) =
        callOnMission(action = UNLOCK_MISSION, gameId = gameId, missionId = missionId)

    override suspend fun validateMission(gameId: String, missionId: String) =
        callOnMission(action = VALIDATE_MISSION, gameId = gameId, missionId = missionId)

    override suspend fun submitAnswer(gameId: String, missionId: String, answer: String): Boolean {
        val callable = services().functions.action(SUBMIT_ANSWER)
        val request = SubmitAnswerRequest(gameId = gameId, missionId = missionId, answer = answer)
        return functionCall { callable.invoke(request).data<SubmitAnswerResponse>() }.correct
    }

    override suspend fun scanQrCode(gameId: String, code: String): StoredQrScan {
        val callable = services().functions.action(SCAN_QR_CODE)
        val response = functionCall { callable.invoke(ScanQrCodeRequest(gameId = gameId, code = code)).data<ScanQrCodeResponse>() }
        return StoredQrScan(result = response.result, missionId = response.missionId, missionTitle = response.missionTitle)
    }

    private suspend fun callOnMission(action: BackendAction, gameId: String, missionId: String) {
        val callable = services().functions.action(action)
        functionCall { callable.invoke(MissionRequest(gameId = gameId, missionId = missionId)) }
    }

    private companion object {
        const val GAMES = "games"
        const val MISSIONS = "missions"
        const val MASTER_MISSIONS = "masterMissions"
        const val CREATED_AT = "createdAt"
        val SAVE_MISSION = BackendAction(BackendAction.GAME, "saveMission")
        val DELETE_MISSION = BackendAction(BackendAction.GAME, "deleteMission")
        val UNLOCK_MISSION = BackendAction(BackendAction.GAME, "unlockMission")
        val VALIDATE_MISSION = BackendAction(BackendAction.GAME, "validateMission")
        val SUBMIT_ANSWER = BackendAction(BackendAction.GAME, "submitAnswer")
        val SCAN_QR_CODE = BackendAction(BackendAction.GAME, "scanQrCode")
    }
}
