package fr.skyle.escapy.domain.usecase.premium

import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/**
 * Until when the premium of [userId] lasts, null for none, live: read in the profile the server
 * writes, and over at its time even while shown. A premium whose time has passed makes the server
 * read the purchases again, once: a renewal reaches it a little after the store took it.
 */
interface WatchPremiumUseCase {
    operator fun invoke(userId: String): Flow<Instant?>
}
