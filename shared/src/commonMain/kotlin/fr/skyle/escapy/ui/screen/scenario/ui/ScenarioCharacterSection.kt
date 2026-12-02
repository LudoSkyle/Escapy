package fr.skyle.escapy.ui.screen.scenario.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.core.textfield.ESTextField
import fr.skyle.escapy.designsystem.core.textfield.ESTextFieldDefaults
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.scenario_character
import fr.skyle.escapy.resources.scenario_character_avatar_change
import fr.skyle.escapy.resources.scenario_character_help
import fr.skyle.escapy.resources.scenario_character_name_field
import fr.skyle.escapy.ui.core.avatar.AvatarImage
import org.jetbrains.compose.resources.stringResource

/**
 * The character of a scenario: who speaks to the players of its games in place of the game master.
 * Its avatar opens the choice of another; an empty [name] leaves the scenario without.
 */
@Composable
fun ScenarioCharacterSection(
    name: String,
    avatarId: Int,
    onNameChanged: (String) -> Unit,
    onAvatarClicked: () -> Unit,
) {
    ESText(
        text = stringResource(Res.string.scenario_character),
        style = ESTheme.typography.subtitle,
    )

    ESText(
        text = stringResource(Res.string.scenario_character_help),
        style = ESTheme.typography.bodySmall,
        color = ESTheme.colors.textSecondary,
    )

    Spacer(modifier = Modifier.height(ESTheme.spacing.s))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ESTheme.spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AvatarImage(
            modifier = Modifier
                // Clipped first: the touch and its ripple follow the circle
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onAvatarClicked)
                .border(width = 2.dp, color = ESTheme.colors.primary, shape = CircleShape),
            avatarId = avatarId,
            size = 56.dp,
            contentDescription = stringResource(Res.string.scenario_character_avatar_change),
        )

        ESTextField(
            modifier = Modifier.weight(1f),
            value = name,
            onValueChange = onNameChanged,
            label = stringResource(Res.string.scenario_character_name_field),
            kind = ESTextFieldDefaults.Kind.TEXT,
            style = ESTextFieldDefaults.Style.STANDARD,
        )
    }
}
