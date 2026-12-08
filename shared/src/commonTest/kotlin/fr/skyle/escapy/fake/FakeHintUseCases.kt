package fr.skyle.escapy.fake

import fr.skyle.escapy.domain.model.HintTrigger
import fr.skyle.escapy.domain.usecase.hint.CancelHintTriggerUseCase
import fr.skyle.escapy.domain.usecase.hint.SendDueHintsUseCase
import fr.skyle.escapy.domain.model.Hint
import fr.skyle.escapy.domain.usecase.hint.DeleteHintUseCase
import fr.skyle.escapy.domain.usecase.hint.SendPreparedHintUseCase
import fr.skyle.escapy.domain.usecase.hint.WatchPreparedHintsUseCase
import fr.skyle.escapy.domain.model.PreparedHint
import fr.skyle.escapy.domain.usecase.hint.LoadHintImageUseCase
import fr.skyle.escapy.domain.usecase.hint.SendImageHintUseCase
import fr.skyle.escapy.domain.usecase.hint.SendHintUseCase
import fr.skyle.escapy.domain.usecase.hint.WatchHintsUseCase
import fr.skyle.escapy.platform.alert.GameAlert
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow

class FakeWatchHintsUseCase : WatchHintsUseCase {

    val hints = MutableSharedFlow<List<Hint>>()

    override fun invoke(gameId: String): Flow<List<Hint>> = hints
}

class FakeSendHintUseCase : FakeAction(), SendHintUseCase {
    override suspend fun invoke(gameId: String, text: String): String {
        record(text)
        return "new"
    }
}

class FakeDeleteHintUseCase : FakeAction(), DeleteHintUseCase {
    override suspend fun invoke(gameId: String, hintId: String) = record(hintId)
}

class FakeSendImageHintUseCase : SendImageHintUseCase {

    val calls = mutableListOf<String>()
    /** When set, the transfer waits for it at half the image. */
    var halfway: CompletableDeferred<Unit>? = null

    override fun invoke(gameId: String, caption: String, jpeg: ByteArray): Flow<Float?> = flow {
        calls += "$caption:${jpeg.size}"
        emit(null)
        emit(0.5f)
        halfway?.await()
        emit(1f)
    }
}

class FakeLoadHintImageUseCase : LoadHintImageUseCase {

    val calls = mutableListOf<String>()
    var failure: Exception? = null

    override suspend fun invoke(imagePath: String): ByteArray {
        calls += imagePath
        failure?.let { exception -> throw exception }
        return byteArrayOf(1, 2, 3)
    }
}

class FakeWatchPreparedHintsUseCase : WatchPreparedHintsUseCase {

    val preparedHints = MutableSharedFlow<List<PreparedHint>>()

    /** The games whose prepared hints were asked for. */
    val calls = mutableListOf<String>()

    override fun invoke(gameId: String): Flow<List<PreparedHint>> {
        calls += gameId
        return preparedHints
    }
}

class FakeSendPreparedHintUseCase : FakeAction(), SendPreparedHintUseCase {
    override suspend fun invoke(gameId: String, hintId: String) = record(hintId)
}

class FakeCancelHintTriggerUseCase : FakeAction(), CancelHintTriggerUseCase {
    override suspend fun invoke(gameId: String, hintId: String) = record(hintId)
}

class FakeSendDueHintsUseCase : FakeAction(), SendDueHintsUseCase {
    override suspend fun invoke(gameId: String): List<String> {
        record(gameId)
        return emptyList()
    }
}

fun preparedHint(
    id: String,
    isSent: Boolean = false,
    imagePath: String? = null,
    trigger: HintTrigger? = null,
    isTriggerCancelled: Boolean = false,
): PreparedHint =
    PreparedHint(id = id, text = "Sous le tapis", imagePath = imagePath, isSent = isSent, trigger = trigger, isTriggerCancelled = isTriggerCancelled)

/** Counts the alerts instead of ringing. */
class FakeGameAlert : GameAlert {

    var alerts = 0
    var messageAlerts = 0

    override fun hintReceived() {
        alerts += 1
    }

    override fun messageReceived() {
        messageAlerts += 1
    }
}

fun hint(id: String, text: String = "Regardez sous le tapis", imagePath: String? = null): Hint =
    Hint(id = id, text = text, imagePath = imagePath, sentAtMs = 1_000L)
