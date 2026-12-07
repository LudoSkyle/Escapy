package fr.skyle.escapy.domain.usecase.premium

import kotlin.time.Instant

/**
 * Asks the server to read the purchases of the signed-in user again and to write their premium, when
 * the premium is shown: a renewal or a refund may not have reached it yet. Gives until when the
 * premium lasts, null for none; the profile watched shows it too.
 */
interface RefreshPremiumUseCase {
    suspend operator fun invoke(): Instant?
}
