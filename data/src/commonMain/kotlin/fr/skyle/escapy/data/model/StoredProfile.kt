package fr.skyle.escapy.data.model

/**
 * The profile of a user: the name and the avatar the other players see, and until when their premium
 * lasts, null for none. Only the profile read from Firestore carries the premium: the answer of a
 * callable leaves it null.
 */
data class StoredProfile(
    val username: String,
    val avatarId: Int,
    val premiumUntilMs: Long? = null,
)
