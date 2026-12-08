package fr.skyle.escapy.ui.core.hint

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import fr.skyle.escapy.designsystem.core.stepper.ESStepper
import fr.skyle.escapy.designsystem.core.stepper.ESStepperDefaults
import fr.skyle.escapy.domain.validation.GameRules
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.create_game_no_limit
import fr.skyle.escapy.resources.hint_limit
import fr.skyle.escapy.resources.hint_limit_fewer
import fr.skyle.escapy.resources.hint_limit_help
import fr.skyle.escapy.resources.hint_limit_more
import org.jetbrains.compose.resources.stringResource

/** The limit one step lower: below the lowest, there is none; none stays none. */
fun lowerHintLimit(limit: Int?): Int? =
    limit?.let { if (it > GameRules.HINT_LIMIT_MIN) it - 1 else null }

/** The limit one step higher: from none, the lowest; never past the highest. */
fun raiseHintLimit(limit: Int?): Int =
    if (limit == null) GameRules.HINT_LIMIT_MIN else (limit + 1).coerceAtMost(GameRules.HINT_LIMIT_MAX)

/** The hints a game may send at most, none or 1 to 20, in a scenario or when a game is created. */
@Composable
fun HintLimitStepper(
    limit: Int?,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
) {
    ESStepper(
        modifier = modifier,
        label = stringResource(Res.string.hint_limit),
        supportingText = stringResource(Res.string.hint_limit_help),
        value = limit?.toString() ?: stringResource(Res.string.create_game_no_limit),
        onDecrease = onDecrease,
        onIncrease = onIncrease,
        decreaseContentDescription = stringResource(Res.string.hint_limit_fewer),
        increaseContentDescription = stringResource(Res.string.hint_limit_more),
        style = ESStepperDefaults.Style.STANDARD,
        size = ESStepperDefaults.Size.MEDIUM,
        isDecreaseEnabled = isEnabled && limit != null,
        isIncreaseEnabled = isEnabled && (limit == null || limit < GameRules.HINT_LIMIT_MAX),
    )
}
