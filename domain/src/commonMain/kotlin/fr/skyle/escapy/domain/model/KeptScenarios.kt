package fr.skyle.escapy.domain.model

import kotlin.time.Instant

/**
 * The scenarios a user keeps at once, free or premium (ADR-0007), as the server counts them: the
 * same numbers, which the server checks anyway.
 */
object ScenarioLimits {
    const val FREE = 2
    const val PREMIUM = 10

    /** The expiry the server gives a scenario kept while its owner is premium. */
    val KEPT_WHILE_PREMIUM: Instant = Instant.parse("9999-01-01T00:00:00Z")

    fun of(isPremium: Boolean): Int = if (isPremium) PREMIUM else FREE
}

/** The scenarios the user keeps, the latest changed first, and whether they are premium. */
data class KeptScenarios(
    val scenarios: List<Scenario>,
    val isPremium: Boolean,
) {
    /** The scenarios the user keeps at most. */
    val limit: Int get() = ScenarioLimits.of(isPremium)

    /** No place left for a new scenario, created or imported. */
    val isFull: Boolean get() = scenarios.size >= limit

    /** More than the limit, kept from a premium that ended: changing them no longer keeps them longer. */
    val isOverLimit: Boolean get() = scenarios.size > limit
}

/**
 * The unfinished games a user runs at once as game master, free or premium (ADR-0007), as the server
 * counts them.
 */
object GameLimits {
    const val FREE = 1
    const val PREMIUM = 5

    fun of(isPremium: Boolean): Int = if (isPremium) PREMIUM else FREE
}
