package fr.skyle.escapy.domain.validation

import fr.skyle.escapy.domain.model.ScenarioDraft

/**
 * The rules of a scenario, the same the server checks (functions/src/scenario/scenario.ts): its title
 * and duration are those of a game, which it becomes, and so is its limit of hints, if any.
 */
object ScenarioRules {

    const val INTRO_MAX_LENGTH = 3000
    const val SCENARIOS_PER_USER = 10
    const val CHARACTER_NAME_MAX_LENGTH = 30

    /** Whether the name of a character is one the server takes: 1 to 30 characters once trimmed. */
    fun isCharacterNameValid(name: String): Boolean =
        cleanCharacterName(name).length in 1..CHARACTER_NAME_MAX_LENGTH

    /** The name of a character as the server keeps it: trimmed, its inner spaces collapsed. */
    fun cleanCharacterName(name: String): String =
        name.trim().replace(WHITESPACES, " ")

    private val WHITESPACES = Regex("\\s+")

    fun isValid(draft: ScenarioDraft): Boolean {
        val title = draft.title.trim()
        return title.length in GameRules.TITLE_MIN_LENGTH..GameRules.TITLE_MAX_LENGTH &&
            draft.durationMinutes in GameRules.DURATION_MIN_MINUTES..GameRules.DURATION_MAX_MINUTES &&
            draft.durationMinutes % GameRules.DURATION_STEP_MINUTES == 0 &&
            draft.intro.trim().length <= INTRO_MAX_LENGTH &&
            draft.epilogueWon.trim().length <= INTRO_MAX_LENGTH &&
            draft.epilogueLost.trim().length <= INTRO_MAX_LENGTH &&
            (draft.character == null || isCharacterNameValid(draft.character.name)) &&
            (draft.hintLimit == null || draft.hintLimit in GameRules.HINT_LIMIT_MIN..GameRules.HINT_LIMIT_MAX)
    }
}
