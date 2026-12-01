package fr.skyle.escapy.domain.usecase.account

import fr.skyle.escapy.domain.model.Reauthentication

/**
 * Deletes the account and all its data, then signs out. A member signs in again first, with their
 * password or with Google; a guest, who has nothing to sign in with, gives Reauthentication.None.
 * Signing a guest out deletes their account too, by SignOutGuestUseCase.
 */
interface DeleteAccountUseCase {
    suspend operator fun invoke(reauthentication: Reauthentication)
}
