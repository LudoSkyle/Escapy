package fr.skyle.escapy.domain.fake

import fr.skyle.escapy.data.repository.account.api.AccountRepository

class FakeAccountRepository(
    // Shares the calls of the auth repository, to check their order
    private val calls: MutableList<String>,
) : AccountRepository {

    var failure: Exception? = null

    override suspend fun deleteAccount() {
        calls += "deleteAccount"
        failure?.let { exception -> throw exception }
    }

    // Until when the server says the premium lasts, in milliseconds since 1970
    var premiumUntilMs: Long? = null
    var refreshFailure: Exception? = null

    override suspend fun refreshPremium(): Long? {
        calls += "refreshPremium"
        refreshFailure?.let { exception -> throw exception }
        return premiumUntilMs
    }
}
