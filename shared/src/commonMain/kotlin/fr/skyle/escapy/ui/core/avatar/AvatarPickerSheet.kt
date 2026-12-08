package fr.skyle.escapy.ui.core.avatar

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import fr.skyle.escapy.designsystem.core.bottomsheet.ESBottomSheet
import fr.skyle.escapy.designsystem.core.bottomsheet.ESBottomSheetDefaults
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.action_cancel
import fr.skyle.escapy.resources.action_choose
import fr.skyle.escapy.resources.avatar_label
import org.jetbrains.compose.resources.stringResource

/**
 * The avatars of the app in a sheet, [avatarId] ticked first: the one ticked is given back once
 * confirmed.
 */
@Composable
fun AvatarPickerSheet(
    title: String,
    avatarId: Int,
    onAvatarChosen: (avatarId: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedAvatarId by rememberSaveable { mutableIntStateOf(avatarId) }
    ESBottomSheet(
        title = title,
        confirmText = stringResource(Res.string.action_choose),
        onConfirm = { onAvatarChosen(selectedAvatarId) },
        dismissText = stringResource(Res.string.action_cancel),
        onDismiss = onDismiss,
        style = ESBottomSheetDefaults.Style.STANDARD,
    ) {
        // Not lazy: the sheet scrolls already, and the avatars are few
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(ESTheme.spacing.xs, alignment = Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(ESTheme.spacing.xs),
        ) {
            AVATARS.indices.forEach { index ->
                val id = index + 1
                val isSelected = id == selectedAvatarId
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .selectable(selected = isSelected, role = Role.RadioButton, onClick = { selectedAvatarId = id })
                        .border(width = 3.dp, color = if (isSelected) ESTheme.colors.primary else Color.Transparent, shape = CircleShape),
                ) {
                    AvatarImage(
                        modifier = Modifier.padding(ESTheme.spacing.xxs),
                        avatarId = id,
                        size = 56.dp,
                        contentDescription = stringResource(Res.string.avatar_label, id),
                    )
                }
            }
        }
    }
}
