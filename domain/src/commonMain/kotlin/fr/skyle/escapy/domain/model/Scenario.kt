package fr.skyle.escapy.domain.model

import kotlin.time.Instant

/** A game prepared ahead by the user: what a game created from it starts with. */
data class Scenario(
    val id: String,
    val title: String,
    val durationMinutes: Int,
    // The hints a game made from it may send at most, null for none
    val hintLimit: Int? = null,
    // The sound of the intro of its games: an id of the app, maybe of a newer version, kept as read so
    // that saving the scenario never erases it
    val introSound: String? = null,
    // Shown to every member when the game starts; may be empty
    val intro: String,
    // Shown at the end of its games, after a victory or a defeat; maybe empty
    val epilogueWon: String = "",
    val epilogueLost: String = "",
    // Who speaks to the players of its games in place of the game master, if anyone
    val character: StoryCharacter? = null,
    // In their order, answers and triggers included
    val missions: List<Mission>,
    // The hints prepared, in their order
    val hints: List<PreparedHint>,
    // When it expires, unless changed before
    val expiresAt: Instant?,
) {
    /** Kept as long as its owner is premium, rather than until a time. */
    val isKeptWhilePremium: Boolean
        get() = expiresAt?.let { expiry -> expiry >= ScenarioLimits.KEPT_WHILE_PREMIUM } ?: false
}

/** A scenario as the user writes it: [scenarioId] is null for a new one. */
data class ScenarioDraft(
    val scenarioId: String?,
    val title: String,
    val durationMinutes: Int,
    val intro: String,
    // The hints a game made from it may send at most, null for none
    val hintLimit: Int? = null,
    // The sound of its intro, an id of the app or as read
    val introSound: String? = null,
    val epilogueWon: String = "",
    val epilogueLost: String = "",
    val character: StoryCharacter? = null,
)

/**
 * The character of a scenario and of its games: who speaks to the players in place of the game
 * master, in the chat and in the hints. A name and one of the avatars of the app.
 */
data class StoryCharacter(
    val name: String,
    val avatarId: Int,
)
