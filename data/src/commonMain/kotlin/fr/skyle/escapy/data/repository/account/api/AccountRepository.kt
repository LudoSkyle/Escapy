package fr.skyle.escapy.data.repository.account.api

interface AccountRepository {

    /**
     * Deletes the account of the signed-in user and all their data, on the server, then signs out
     * on this device. A member signs in again first (AuthRepository.reauthenticate), or the server
     * refuses with RECENT_SIGN_IN_REQUIRED.
     */
    suspend fun deleteAccount()

    /**
     * Asks the server to read the purchases of the signed-in user again, and to write their premium:
     * after a purchase or a restoration, without waiting for the notification of RevenueCat. Gives
     * until when the premium lasts, in milliseconds since 1970, null for none. The server refuses with
     * PURCHASES_UNAVAILABLE when it cannot reach RevenueCat.
     */
    suspend fun refreshPremium(): Long?
}
