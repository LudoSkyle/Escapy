package fr.skyle.escapy.domain.model

import kotlin.time.Instant

/** A game prepared ahead by the user: what a game created from it starts with. */
data class Scenario(
    val id: String,
    val title: String,
    val durationMinutes: Int,
    // The hints a game made from it may send at most, null for none
    val hintLimit: Int? = null,
    // The ambience of its games and the sound of their intro: ids of the app, maybe of a newer version,
    // kept as read so that saving the scenario never erases them
    val ambience: String? = null,
    val introSound: String? = null,
    // Shown to every member when the game starts; may be empty
    val intro: String,
    // In their order, answers and triggers included
    val missions: List<Mission>,
    // The hints prepared, in their order
    val hints: List<PreparedHint>,
    // When it expires, unless changed before
    val expiresAt: Instant?,
)

/** A scenario as the user writes it: [scenarioId] is null for a new one. */
data class ScenarioDraft(
    val scenarioId: String?,
    val title: String,
    val durationMinutes: Int,
    val intro: String,
    // The hints a game made from it may send at most, null for none
    val hintLimit: Int? = null,
    // Its sounds, ids of the app or as read
    val ambience: String? = null,
    val introSound: String? = null,
)
