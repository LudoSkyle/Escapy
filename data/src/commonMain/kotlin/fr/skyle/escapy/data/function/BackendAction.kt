package fr.skyle.escapy.data.function

import dev.gitlive.firebase.EncodeSettings
import dev.gitlive.firebase.functions.FirebaseFunctions
import dev.gitlive.firebase.functions.HttpsCallableReference
import dev.gitlive.firebase.functions.HttpsCallableResult
import kotlinx.serialization.Serializable

/**
 * An action of the backend: what the app asks one of its Cloud Functions, one per theme, to do. The
 * function of the theme runs it with its data (see docs/adr/0006-une-fonction-par-theme.md).
 */
internal class BackendAction(val function: String, val name: String) {
    companion object {
        // The callables of the backend, one per theme
        const val ACCOUNT = "account"
        const val GAME = "game"
        const val SCENARIO = "scenario"
    }
}

/** What the function of a theme receives: the action to run, and its data. */
@Serializable
internal data class ActionRequest<T>(val action: String, val data: T)

/** The callable that runs [action], called as the callable of the action itself would be. */
internal fun FirebaseFunctions.action(action: BackendAction): ActionCallable =
    ActionCallable(reference = httpsCallable(action.function), action = action.name)

internal class ActionCallable(val reference: HttpsCallableReference, val action: String) {

    suspend inline operator fun <reified T> invoke(data: T, buildSettings: EncodeSettings.Builder.() -> Unit = {}): HttpsCallableResult =
        reference.invoke(ActionRequest(action = action, data = data), buildSettings)

    suspend operator fun invoke(): HttpsCallableResult = invoke(EmptyRequest)
}
