package fr.skyle.escapy.domain.usecase.premium

import fr.skyle.escapy.data.model.StoredSession
import fr.skyle.escapy.data.repository.session.api.SessionRepository
import fr.skyle.escapy.domain.exception.GuestPurchaseException
import kotlinx.coroutines.flow.first

/** The uid of the member who buys; a guest, or nobody, is refused before the store is reached. */
internal suspend fun SessionRepository.memberIdForPurchase(): String {
    val session = watchSession().first()
    if (session !is StoredSession.SignedIn || session.isAnonymous) throw GuestPurchaseException()
    return session.userId
}
