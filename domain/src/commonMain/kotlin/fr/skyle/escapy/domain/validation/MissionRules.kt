package fr.skyle.escapy.domain.validation

import fr.skyle.escapy.domain.model.MissionDraft
import fr.skyle.escapy.domain.model.MissionTrigger
import fr.skyle.escapy.domain.model.MissionType

/**
 * The rules of a mission, the same the server checks (functions/src/game/mission.ts): the app checks
 * them to help the game master, the server decides.
 */
object MissionRules {

    const val TITLE_MAX_LENGTH = 60
    const val STATEMENT_MAX_LENGTH = 1000
    const val ANSWERS_MAX = 10
    const val TEXT_ANSWER_MAX_LENGTH = 100
    const val CODE_LENGTH_MIN = 3
    const val CODE_LENGTH_MAX = 6
    const val MISSIONS_PER_GAME_LIMIT = 30
    const val KEYWORDS_MAX = 10
    const val KEYWORD_MAX_LENGTH = 50
    const val ATTEMPTS_MIN = 1
    const val ATTEMPTS_MAX = 10

    fun isValidTitle(title: String): Boolean = title.trim().length in 1..TITLE_MAX_LENGTH

    fun isValidCode(code: String): Boolean =
        code.length in CODE_LENGTH_MIN..CODE_LENGTH_MAX && code.all { character -> character in '0'..'9' }

    fun isValidTextAnswer(answer: String): Boolean =
        answer.trim().length in 1..TEXT_ANSWER_MAX_LENGTH && answer.any { character -> character.isLetterOrDigit() }

    fun isValidKeyword(keyword: String): Boolean =
        keyword.trim().length in 1..KEYWORD_MAX_LENGTH && keyword.any { character -> character.isLetterOrDigit() }

    /** The answers [draft] sends: none for a QR mission, which its scan solves. */
    fun answersOf(draft: MissionDraft): List<String> =
        if (draft.type == MissionType.QR) emptyList() else cleanAnswers(draft.answers)

    /** Whether [type] and [isFinal] allow a limit of attempts: not on a final mission, nor on a QR one. */
    fun canLimitAttempts(type: MissionType, isFinal: Boolean): Boolean =
        !isFinal && (type == MissionType.CODE || type == MissionType.TEXT)

    /** The limit of attempts [draft] sends: none where the mission cannot have one. */
    fun maxAttemptsOf(draft: MissionDraft): Int? =
        draft.maxAttempts.takeIf { canLimitAttempts(type = draft.type, isFinal = draft.isFinal) }

    /** The limit one step lower: below the lowest, there is none; none stays none. */
    fun lowerMaxAttempts(maxAttempts: Int?): Int? =
        maxAttempts?.let { if (it > ATTEMPTS_MIN) it - 1 else null }

    /** The limit one step higher: from none, the lowest; never past the highest. */
    fun raiseMaxAttempts(maxAttempts: Int?): Int =
        if (maxAttempts == null) ATTEMPTS_MIN else (maxAttempts + 1).coerceAtMost(ATTEMPTS_MAX)

    /** The answers as sent: trimmed, without the empty ones nor the same one twice. */
    fun cleanAnswers(answers: List<String>): List<String> =
        answers.map { answer -> answer.trim() }.filter { answer -> answer.isNotEmpty() }.distinct()

    /**
     * Whether the server would take [draft]: a title, 1 to 10 answers (none for a QR mission), codes
     * of one length, 1 to 10 keywords for a chat trigger, and 1 to 10 attempts when it has a limit.
     * The keywords are cleaned as the answers are. A type or a trigger of a newer version is never
     * sent.
     */
    fun isValid(draft: MissionDraft): Boolean {
        if (!isValidTitle(draft.title) || draft.statement.trim().length > STATEMENT_MAX_LENGTH) return false
        if (maxAttemptsOf(draft)?.let { limit -> limit in ATTEMPTS_MIN..ATTEMPTS_MAX } == false) return false
        val trigger = draft.trigger
        if (trigger == MissionTrigger.Unknown) return false
        if (trigger is MissionTrigger.ChatKeyword) {
            val keywords = cleanAnswers(trigger.keywords)
            if (keywords.isEmpty() || keywords.size > KEYWORDS_MAX || !keywords.all(::isValidKeyword)) return false
        }
        if (draft.type == MissionType.QR) return true
        val answers = cleanAnswers(draft.answers)
        if (answers.isEmpty() || answers.size > ANSWERS_MAX) return false
        return when (draft.type) {
            MissionType.CODE -> answers.all(::isValidCode) && answers.map { answer -> answer.length }.distinct().size == 1
            MissionType.TEXT -> answers.all(::isValidTextAnswer)
            MissionType.QR -> true
            MissionType.UNKNOWN -> false
        }
    }
}
