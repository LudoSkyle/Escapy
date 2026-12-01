package fr.skyle.escapy.ui.screen.scenario.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import fr.skyle.escapy.designsystem.core.card.ESCard
import fr.skyle.escapy.designsystem.core.card.ESCardDefaults
import fr.skyle.escapy.designsystem.core.choice.ESChoiceRow
import fr.skyle.escapy.designsystem.core.choice.ESChoiceRowDefaults
import fr.skyle.escapy.designsystem.core.divider.ESDivider
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.domain.model.GameAmbience
import fr.skyle.escapy.domain.model.IntroSound
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.scenario_ambience
import fr.skyle.escapy.resources.scenario_ambience_clockwork
import fr.skyle.escapy.resources.scenario_ambience_help
import fr.skyle.escapy.resources.scenario_ambience_mystery
import fr.skyle.escapy.resources.scenario_ambience_none
import fr.skyle.escapy.resources.scenario_ambience_tension
import fr.skyle.escapy.resources.scenario_intro_sound
import fr.skyle.escapy.resources.scenario_intro_sound_bells
import fr.skyle.escapy.resources.scenario_intro_sound_gong
import fr.skyle.escapy.resources.scenario_intro_sound_help
import fr.skyle.escapy.resources.scenario_intro_sound_none
import fr.skyle.escapy.resources.scenario_intro_sound_suspense
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The ambience of the games made from a scenario, [ambience] as stored: none, or one of the app. A
 * name of a newer version ticks no row.
 */
@Composable
fun AmbienceChoices(ambience: String?, onAmbienceChosen: (GameAmbience?) -> Unit) {
    SoundChoices(
        title = Res.string.scenario_ambience,
        help = Res.string.scenario_ambience_help,
        none = Res.string.scenario_ambience_none,
        sounds = GameAmbience.entries,
        label = { sound ->
            when (sound) {
                GameAmbience.MYSTERY -> Res.string.scenario_ambience_mystery
                GameAmbience.TENSION -> Res.string.scenario_ambience_tension
                GameAmbience.CLOCKWORK -> Res.string.scenario_ambience_clockwork
            }
        },
        chosen = ambience,
        onChosen = onAmbienceChosen,
    )
}

/**
 * The sound of the intro of the games made from a scenario, [introSound] as stored: none, or one of
 * the app. A name of a newer version ticks no row.
 */
@Composable
fun IntroSoundChoices(introSound: String?, onIntroSoundChosen: (IntroSound?) -> Unit) {
    SoundChoices(
        title = Res.string.scenario_intro_sound,
        help = Res.string.scenario_intro_sound_help,
        none = Res.string.scenario_intro_sound_none,
        sounds = IntroSound.entries,
        label = { sound ->
            when (sound) {
                IntroSound.GONG -> Res.string.scenario_intro_sound_gong
                IntroSound.SUSPENSE -> Res.string.scenario_intro_sound_suspense
                IntroSound.BELLS -> Res.string.scenario_intro_sound_bells
            }
        },
        chosen = introSound,
        onChosen = onIntroSoundChosen,
    )
}

// A row chosen again is heard again
@Composable
private fun <T : Enum<T>> SoundChoices(
    title: StringResource,
    help: StringResource,
    none: StringResource,
    sounds: List<T>,
    label: (T) -> StringResource,
    chosen: String?,
    onChosen: (T?) -> Unit,
) {
    ESText(
        text = stringResource(title),
        style = ESTheme.typography.subtitle,
    )

    ESText(
        text = stringResource(help),
        style = ESTheme.typography.bodySmall,
        color = ESTheme.colors.textSecondary,
    )

    Spacer(modifier = Modifier.height(ESTheme.spacing.s))

    ESCard(modifier = Modifier.fillMaxWidth(), style = ESCardDefaults.Style.STANDARD) {
        Column(modifier = Modifier.selectableGroup()) {
            ESChoiceRow(
                label = stringResource(none),
                isSelected = chosen == null,
                onClick = { onChosen(null) },
                kind = ESChoiceRowDefaults.Kind.SINGLE,
            )
            sounds.forEach { sound ->
                ESDivider()
                ESChoiceRow(
                    label = stringResource(label(sound)),
                    isSelected = chosen == sound.name,
                    onClick = { onChosen(sound) },
                    kind = ESChoiceRowDefaults.Kind.SINGLE,
                )
            }
        }
    }
}
