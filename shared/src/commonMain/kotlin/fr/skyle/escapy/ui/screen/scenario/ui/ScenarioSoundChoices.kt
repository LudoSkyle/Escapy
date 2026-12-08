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
import fr.skyle.escapy.domain.model.IntroSound
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.scenario_intro_sound
import fr.skyle.escapy.resources.scenario_intro_sound_bells
import fr.skyle.escapy.resources.scenario_intro_sound_gong
import fr.skyle.escapy.resources.scenario_intro_sound_help
import fr.skyle.escapy.resources.scenario_intro_sound_none
import fr.skyle.escapy.resources.scenario_intro_sound_suspense
import org.jetbrains.compose.resources.stringResource

/**
 * The sound of the intro of the games made from a scenario, [introSound] as stored: none, or one of
 * the app. A name of a newer version ticks no row; a row chosen again is heard again.
 */
@Composable
fun IntroSoundChoices(introSound: String?, onIntroSoundChosen: (IntroSound?) -> Unit) {
    ESText(
        text = stringResource(Res.string.scenario_intro_sound),
        style = ESTheme.typography.subtitle,
    )

    ESText(
        text = stringResource(Res.string.scenario_intro_sound_help),
        style = ESTheme.typography.bodySmall,
        color = ESTheme.colors.textSecondary,
    )

    Spacer(modifier = Modifier.height(ESTheme.spacing.s))

    ESCard(modifier = Modifier.fillMaxWidth(), style = ESCardDefaults.Style.STANDARD) {
        Column(modifier = Modifier.selectableGroup()) {
            ESChoiceRow(
                label = stringResource(Res.string.scenario_intro_sound_none),
                isSelected = introSound == null,
                onClick = { onIntroSoundChosen(null) },
                kind = ESChoiceRowDefaults.Kind.SINGLE,
            )
            IntroSound.entries.forEach { sound ->
                ESDivider()
                ESChoiceRow(
                    label = stringResource(
                        when (sound) {
                            IntroSound.GONG -> Res.string.scenario_intro_sound_gong
                            IntroSound.SUSPENSE -> Res.string.scenario_intro_sound_suspense
                            IntroSound.BELLS -> Res.string.scenario_intro_sound_bells
                        },
                    ),
                    isSelected = introSound == sound.name,
                    onClick = { onIntroSoundChosen(sound) },
                    kind = ESChoiceRowDefaults.Kind.SINGLE,
                )
            }
        }
    }
}
