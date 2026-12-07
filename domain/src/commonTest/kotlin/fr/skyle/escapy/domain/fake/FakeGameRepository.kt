package fr.skyle.escapy.domain.fake

import fr.skyle.escapy.data.model.StoredCharacter
import fr.skyle.escapy.data.model.StoredEpilogue
import fr.skyle.escapy.data.model.StoredGame
import fr.skyle.escapy.data.model.StoredGameEntry
import fr.skyle.escapy.data.model.StoredMember
import fr.skyle.escapy.data.repository.game.api.GameRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

class FakeGameRepository : GameRepository {

    var gamesOf: Flow<List<StoredGameEntry>> = emptyFlow()
    var game: Flow<StoredGame?> = emptyFlow()
    var players: Flow<List<StoredMember>> = emptyFlow()
    var epilogue: Flow<StoredEpilogue?> = emptyFlow()

    /** The id createGame and joinGame return. */
    var gameId = "game"

    /** Thrown by the next actions when set. */
    var failure: Exception? = null

    val calls = mutableListOf<String>()

    override fun watchGamesOf(userId: String): Flow<List<StoredGameEntry>> {
        calls += "watchGamesOf:$userId"
        return gamesOf
    }

    override fun watchGame(gameId: String): Flow<StoredGame?> = game

    override fun watchPlayers(gameId: String): Flow<List<StoredMember>> = players

    override fun watchEpilogue(gameId: String): Flow<StoredEpilogue?> {
        calls += "watchEpilogue:$gameId"
        return epilogue
    }

    override suspend fun createGame(title: String, durationMinutes: Int, maxPlayers: Int?, hintLimit: Int?, scenarioId: String?): String {
        record("create:$title:$durationMinutes:$maxPlayers" + (if (hintLimit == null) "" else ":hints=$hintLimit") + if (scenarioId == null) "" else ":$scenarioId")
        return gameId
    }

    override suspend fun joinGame(code: String): String {
        record("join:$code")
        return gameId
    }

    override suspend fun leaveGame(gameId: String) = record("leave:$gameId")

    override suspend fun kickPlayer(gameId: String, playerId: String) = record("kick:$gameId:$playerId")

    override suspend fun cancelGame(gameId: String) = record("cancel:$gameId")

    override suspend fun startGame(gameId: String) = record("start:$gameId")

    override suspend fun pauseGame(gameId: String) = record("pause:$gameId")

    override suspend fun resumeGame(gameId: String) = record("resume:$gameId")

    override suspend fun addTime(gameId: String, minutes: Int, addedMinutes: Int) =
        record("addTime:$gameId:$minutes:$addedMinutes")

    override suspend fun endGame(gameId: String, isWon: Boolean) = record("end:$gameId:" + if (isWon) "won" else "lost")

    override suspend fun expireGame(gameId: String) = record("expire:$gameId")

    private fun record(call: String) {
        calls += call
        failure?.let { exception -> throw exception }
    }
}

fun storedGame(
    masterId: String = "master",
    playerCount: Int = 1,
    status: String = "WAITING",
    endsAtMs: Long? = null,
    remainingMs: Long? = null,
    addedMinutes: Int = 0,
    result: String? = null,
    playedMs: Long? = null,
    intro: String? = null,
    character: StoredCharacter? = null,
): StoredGame =
    StoredGame(
        id = "game",
        title = "Le manoir",
        durationMinutes = 60,
        maxPlayers = null,
        status = status,
        masterId = masterId,
        master = StoredMember(userId = masterId, username = "Maître", avatarId = 3),
        playerCount = playerCount,
        joinCode = "ABC234",
        endsAtMs = endsAtMs,
        remainingMs = remainingMs,
        addedMinutes = addedMinutes,
        result = result,
        playedMs = playedMs,
        intro = intro,
        character = character,
    )

fun storedGameEntry(
    gameId: String,
    isMaster: Boolean,
    status: String = "WAITING",
    durationMinutes: Int? = null,
    playerCount: Int? = null,
    result: String? = null,
    finishedAtMs: Long? = null,
): StoredGameEntry =
    StoredGameEntry(
        gameId = gameId,
        title = "Le manoir",
        isMaster = isMaster,
        masterUsername = "Maître",
        masterAvatarId = 3,
        status = status,
        durationMinutes = durationMinutes,
        playerCount = playerCount,
        result = result,
        finishedAtMs = finishedAtMs,
    )
