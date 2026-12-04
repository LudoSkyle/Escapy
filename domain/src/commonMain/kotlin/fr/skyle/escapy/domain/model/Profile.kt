package fr.skyle.escapy.domain.model

import kotlin.time.Instant

/**
 * What the other players see of a user: a name and one of the avatars of the app; and, for the user
 * alone, until when their premium lasts, null for none (only on the profile watched).
 */
data class Profile(
    val username: String,
    val avatarId: Int,
    val premiumUntil: Instant? = null,
)
