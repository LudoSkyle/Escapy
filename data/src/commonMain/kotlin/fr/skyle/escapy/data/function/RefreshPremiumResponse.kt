package fr.skyle.escapy.data.function

import kotlinx.serialization.Serializable

/** The answer of refreshPremium: until when the premium lasts, in milliseconds since 1970, null for none. */
@Serializable
internal data class RefreshPremiumResponse(
    val premiumUntilMs: Long? = null,
)
