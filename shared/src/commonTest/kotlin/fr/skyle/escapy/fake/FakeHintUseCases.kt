package fr.skyle.escapy.fake

import fr.skyle.escapy.domain.model.Hint
import fr.skyle.escapy.domain.usecase.hint.DeleteHintUseCase
import fr.skyle.escapy.domain.usecase.hint.SendHintUseCase
import fr.skyle.escapy.domain.usecase.hint.WatchHintsUseCase
import fr.skyle.escapy.platform.alert.HintAlert
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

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

/** Counts the alerts instead of ringing. */
class FakeHintAlert : HintAlert {

    var alerts = 0

    override fun alert() {
        alerts += 1
    }
}

fun hint(id: String, text: String = "Regardez sous le tapis"): Hint = Hint(id = id, text = text, sentAtMs = 1_000L)
