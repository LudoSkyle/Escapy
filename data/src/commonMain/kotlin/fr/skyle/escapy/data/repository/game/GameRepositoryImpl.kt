package fr.skyle.escapy.data.repository.game

import dev.gitlive.firebase.firestore.Direction
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.toMilliseconds
import fr.skyle.escapy.data.document.EpilogueDocument
import fr.skyle.escapy.data.document.GameDocument
import fr.skyle.escapy.data.document.MemberDocument
import fr.skyle.escapy.data.document.UserGameDocument
import fr.skyle.escapy.data.document.toStoredCharacter
import fr.skyle.escapy.data.exception.FirebaseUnavailableException
import fr.skyle.escapy.data.exception.functionCall
import fr.skyle.escapy.data.exception.withFirestoreErrors
import fr.skyle.escapy.data.firebase.FirebaseProvider
import fr.skyle.escapy.data.firebase.FirebaseServices
import fr.skyle.escapy.data.function.AddTimeRequest
import fr.skyle.escapy.data.function.BackendAction
import fr.skyle.escapy.data.function.CreateGameRequest
import fr.skyle.escapy.data.function.EndGameRequest
import fr.skyle.escapy.data.function.GameIdResponse
import fr.skyle.escapy.data.function.GameRequest
import fr.skyle.escapy.data.function.JoinGameRequest
import fr.skyle.escapy.data.function.KickPlayerRequest
import fr.skyle.escapy.data.function.action
import fr.skyle.escapy.data.model.StoredEpilogue
import fr.skyle.escapy.data.model.StoredGame
import fr.skyle.escapy.data.model.StoredGameEntry
import fr.skyle.escapy.data.model.StoredMember
import fr.skyle.escapy.data.repository.game.api.GameRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class GameRepositoryImpl(
    private val firebaseProvider: FirebaseProvider,
) : GameRepository {

    private fun services(): FirebaseServices =
        firebaseProvider.services() ?: throw FirebaseUnavailableException()

    override fun watchGamesOf(userId: String): Flow<List<StoredGameEntry>> =
        // Their own list, which the functions keep: a query on the games would keep one the user lost
        // access to, left in its cache by the Android SDK
        services().firestore.collection(USERS).document(userId).collection(USER_GAMES)
            .orderBy(CREATED_AT, Direction.DESCENDING)
            .snapshots
            .map { snapshot ->
                snapshot.documents.map { document -> document.data<UserGameDocument>().toStoredGameEntry(gameId = document.id) }
            }
            .distinctUntilChanged()
            .withFirestoreErrors()

    override fun watchGame(gameId: String): Flow<StoredGame?> =
        services().firestore.collection(GAMES).document(gameId).snapshots
            .map { snapshot -> if (snapshot.exists) snapshot.toStoredGame() else null }
            .distinctUntilChanged()
            .withFirestoreErrors()

    override fun watchPlayers(gameId: String): Flow<List<StoredMember>> =
        services().firestore.collection(GAMES).document(gameId).collection(PLAYERS)
            .orderBy(JOINED_AT)
            .snapshots
            .map { snapshot ->
                snapshot.documents.map { document ->
                    document.data<MemberDocument>().toStoredMember(userId = document.id)
                }
            }
            .distinctUntilChanged()
            .withFirestoreErrors()

    override fun watchEpilogue(gameId: String): Flow<StoredEpilogue?> =
        services().firestore.collection(GAMES).document(gameId).collection(STORY).document(EPILOGUE).snapshots
            .map { snapshot ->
                if (snapshot.exists) snapshot.data<EpilogueDocument>().let { StoredEpilogue(won = it.won, lost = it.lost) } else null
            }
            .distinctUntilChanged()
            .withFirestoreErrors()

    override suspend fun createGame(title: String, durationMinutes: Int, maxPlayers: Int?, hintLimit: Int?, scenarioId: String?): String {
        val callable = services().functions.action(CREATE_GAME)
        val request = CreateGameRequest(
            title = title,
            durationMinutes = durationMinutes,
            maxPlayers = maxPlayers,
            hintLimit = hintLimit,
            scenarioId = scenarioId,
        )
        return functionCall { callable.invoke(request).data<GameIdResponse>() }.gameId
    }

    override suspend fun joinGame(code: String): String {
        val callable = services().functions.action(JOIN_GAME)
        return functionCall { callable.invoke(JoinGameRequest(code = code)).data<GameIdResponse>() }.gameId
    }

    override suspend fun leaveGame(gameId: String) {
        val callable = services().functions.action(LEAVE_GAME)
        functionCall { callable.invoke(GameRequest(gameId = gameId)) }
    }

    override suspend fun kickPlayer(gameId: String, playerId: String) {
        val callable = services().functions.action(KICK_PLAYER)
        functionCall { callable.invoke(KickPlayerRequest(gameId = gameId, playerId = playerId)) }
    }

    override suspend fun cancelGame(gameId: String) = callOnGame(action = CANCEL_GAME, gameId = gameId)

    override suspend fun startGame(gameId: String) = callOnGame(action = START_GAME, gameId = gameId)

    override suspend fun pauseGame(gameId: String) = callOnGame(action = PAUSE_GAME, gameId = gameId)

    override suspend fun resumeGame(gameId: String) = callOnGame(action = RESUME_GAME, gameId = gameId)

    override suspend fun addTime(gameId: String, minutes: Int, addedMinutes: Int) {
        val callable = services().functions.action(ADD_TIME)
        functionCall { callable.invoke(AddTimeRequest(gameId = gameId, minutes = minutes, addedMinutes = addedMinutes)) }
    }

    override suspend fun endGame(gameId: String, isWon: Boolean) {
        val callable = services().functions.action(END_GAME)
        functionCall { callable.invoke(EndGameRequest(gameId = gameId, result = if (isWon) RESULT_WON else RESULT_LOST)) }
    }

    override suspend fun expireGame(gameId: String) = callOnGame(action = EXPIRE_GAME, gameId = gameId)

    // The answer of these calls is the game itself, which the screens already observe
    private suspend fun callOnGame(action: BackendAction, gameId: String) {
        val callable = services().functions.action(action)
        functionCall { callable.invoke(GameRequest(gameId = gameId)) }
    }

    private companion object {
        const val GAMES = "games"
        const val PLAYERS = "players"
        const val STORY = "story"
        const val EPILOGUE = "epilogue"
        const val USERS = "users"
        const val USER_GAMES = "games"
        const val CREATED_AT = "createdAt"
        const val JOINED_AT = "joinedAt"
        val CREATE_GAME = BackendAction(BackendAction.GAME, "createGame")
        val JOIN_GAME = BackendAction(BackendAction.GAME, "joinGame")
        val LEAVE_GAME = BackendAction(BackendAction.GAME, "leaveGame")
        val KICK_PLAYER = BackendAction(BackendAction.GAME, "kickPlayer")
        val CANCEL_GAME = BackendAction(BackendAction.GAME, "cancelGame")
        val START_GAME = BackendAction(BackendAction.GAME, "startGame")
        val PAUSE_GAME = BackendAction(BackendAction.GAME, "pauseGame")
        val RESUME_GAME = BackendAction(BackendAction.GAME, "resumeGame")
        val ADD_TIME = BackendAction(BackendAction.GAME, "addTime")
        val END_GAME = BackendAction(BackendAction.GAME, "endGame")
        val EXPIRE_GAME = BackendAction(BackendAction.GAME, "expireGame")
        const val RESULT_WON = "WON"
        const val RESULT_LOST = "LOST"
    }
}

private fun DocumentSnapshot.toStoredGame(): StoredGame {
    val document = data<GameDocument>()
    return StoredGame(
        id = id,
        title = document.title,
        durationMinutes = document.durationMinutes,
        maxPlayers = document.maxPlayers,
        status = document.status,
        masterId = document.masterId,
        master = document.master.toStoredMember(userId = document.masterId),
        playerCount = document.playerCount,
        joinCode = document.joinCode,
        endsAtMs = document.endsAt?.toMilliseconds()?.toLong(),
        remainingMs = document.remainingMs,
        addedMinutes = document.addedMinutes,
        result = document.result,
        playedMs = document.playedMs,
        intro = document.intro?.takeIf { intro -> intro.isNotEmpty() },
        hintLimit = document.hintLimit,
        sentHintCount = document.sentHintCount,
        introSound = document.introSound,
        character = document.character?.toStoredCharacter(),
    )
}

private fun UserGameDocument.toStoredGameEntry(gameId: String): StoredGameEntry =
    StoredGameEntry(
        gameId = gameId,
        title = title,
        isMaster = isMaster,
        masterUsername = master.username,
        masterAvatarId = master.avatarId,
        status = status,
        durationMinutes = durationMinutes,
        playerCount = playerCount,
        result = result,
        finishedAtMs = finishedAt?.toMilliseconds()?.toLong(),
    )

private fun MemberDocument.toStoredMember(userId: String): StoredMember =
    StoredMember(
        userId = userId,
        username = username,
        avatarId = avatarId,
    )
