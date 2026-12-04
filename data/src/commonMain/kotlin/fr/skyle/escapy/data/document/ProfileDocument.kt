package fr.skyle.escapy.data.document

import dev.gitlive.firebase.firestore.Timestamp
import kotlinx.serialization.Serializable

/** users/{uid}, as the Cloud Functions write it (see docs/Backend/README.md). */
@Serializable
internal data class ProfileDocument(
    val username: String = "",
    val avatarId: Int = 1,
    // Absent for a free account (ADR-0007)
    val premium: PremiumDocument? = null,
)

/** The premium of a user: until when it lasts. */
@Serializable
internal data class PremiumDocument(
    val until: Timestamp? = null,
)
