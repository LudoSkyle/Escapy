package fr.skyle.escapy.data.repository.account

import fr.skyle.escapy.data.exception.FirebaseUnavailableException
import fr.skyle.escapy.data.exception.authCall
import fr.skyle.escapy.data.exception.functionCall
import fr.skyle.escapy.data.firebase.FirebaseProvider
import fr.skyle.escapy.data.function.BackendAction
import fr.skyle.escapy.data.function.EmptyRequest
import fr.skyle.escapy.data.function.RefreshPremiumResponse
import fr.skyle.escapy.data.function.action
import fr.skyle.escapy.data.repository.account.api.AccountRepository

internal class AccountRepositoryImpl(
    private val firebaseProvider: FirebaseProvider,
) : AccountRepository {

    override suspend fun deleteAccount() {
        val services = firebaseProvider.services() ?: throw FirebaseUnavailableException()
        val callable = services.functions.action(DELETE_ACCOUNT)
        functionCall { callable.invoke(EmptyRequest) }
        // The account is gone on the server, but its token stays valid on this device until it
        // expires: the session ends here, at once
        authCall { services.auth.signOut() }
    }

    override suspend fun refreshPremium(): Long? {
        val services = firebaseProvider.services() ?: throw FirebaseUnavailableException()
        val callable = services.functions.action(REFRESH_PREMIUM)
        return functionCall { callable.invoke(EmptyRequest).data<RefreshPremiumResponse>() }.premiumUntilMs
    }

    private companion object {
        val DELETE_ACCOUNT = BackendAction(BackendAction.ACCOUNT, "deleteAccount")
        val REFRESH_PREMIUM = BackendAction(BackendAction.ACCOUNT, "refreshPremium")
    }
}
