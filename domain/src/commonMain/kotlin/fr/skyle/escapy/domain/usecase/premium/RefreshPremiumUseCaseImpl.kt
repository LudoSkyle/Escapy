package fr.skyle.escapy.domain.usecase.premium

import fr.skyle.escapy.data.repository.account.api.AccountRepository
import fr.skyle.escapy.domain.mapper.withDomainExceptions
import kotlin.time.Instant

internal class RefreshPremiumUseCaseImpl(
    private val accountRepository: AccountRepository,
) : RefreshPremiumUseCase {

    override suspend fun invoke(): Instant? =
        withDomainExceptions {
            accountRepository.refreshPremium()?.let(Instant::fromEpochMilliseconds)
        }
}
