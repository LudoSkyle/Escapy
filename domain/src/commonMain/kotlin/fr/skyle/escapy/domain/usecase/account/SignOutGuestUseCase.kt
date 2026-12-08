package fr.skyle.escapy.domain.usecase.account

/**
 * Signs a guest out: their account, which nobody can sign in to again, is deleted rather than left
 * on the server. An account the server already refuses (deleted, disabled, its token refused) cannot
 * be deleted from here: the session ends on this device all the same.
 */
interface SignOutGuestUseCase {
    suspend operator fun invoke()
}
