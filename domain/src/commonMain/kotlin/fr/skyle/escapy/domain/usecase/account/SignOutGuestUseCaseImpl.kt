package fr.skyle.escapy.domain.usecase.account

import fr.skyle.escapy.data.repository.account.api.AccountRepository
import fr.skyle.escapy.data.repository.auth.api.AuthRepository
import fr.skyle.escapy.data.repository.session.api.SessionRepository
import fr.skyle.escapy.domain.mapper.withDomainExceptions
import kotlinx.coroutines.CancellationException

internal class SignOutGuestUseCaseImpl(
    private val accountRepository: AccountRepository,
    private val authRepository: AuthRepository,
    private val sessionRepository: SessionRepository,
) : SignOutGuestUseCase {

    override suspend fun invoke() =
        withDomainExceptions {
            try {
                accountRepository.deleteAccount()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                // A lost network or a failure of the server leaves the session as it is: try again
                if (!sessionRepository.isSessionRevoked()) throw exception
                authRepository.signOut()
            }
        }
}
