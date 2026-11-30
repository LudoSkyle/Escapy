package fr.skyle.escapy.designsystem.core.bottomsheet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fr.skyle.escapy.designsystem.core.button.ESButton
import fr.skyle.escapy.designsystem.core.button.ESButtonDefaults
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.theme.ESTheme

/**
 * A short task with a text to type, from the bottom of the screen, over the keyboard: a [title], an
 * optional [message], what the user writes ([content]), the action and a way out. Swiping it down or
 * touching outside dismisses it, except while the action runs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ESBottomSheet(
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    dismissText: String,
    onDismiss: () -> Unit,
    style: ESBottomSheetDefaults.Style,
    modifier: Modifier = Modifier,
    message: String? = null,
    isConfirmLoading: Boolean = false,
    // False while what the content holds cannot be confirmed (an empty text)
    isConfirmEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    // Fully open at once: a half-open sheet would leave the field under the keyboard
    // Kept open while the action runs, as a dialog is. Read through a state: a new lambda each time
    // the action starts would make a new sheet state, which would open the sheet again
    val isLoading by rememberUpdatedState(isConfirmLoading)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = remember { { _: SheetValue -> !isLoading } },
    )
    ModalBottomSheet(
        modifier = modifier,
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = ESTheme.shapes.largeTop,
        containerColor = style.containerColor,
        contentColor = ESTheme.colors.textPrimary,
        scrimColor = ESTheme.colors.scrim,
        dragHandle = {
            // The handle alone, without the box Material draws around it
            Box(
                modifier = Modifier
                    .padding(vertical = ESTheme.spacing.s)
                    .size(width = DRAG_HANDLE_WIDTH, height = DRAG_HANDLE_HEIGHT)
                    .background(color = ESTheme.colors.outline, shape = ESTheme.shapes.full),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = ESTheme.spacing.l, end = ESTheme.spacing.l, bottom = ESTheme.spacing.m),
        ) {
            ESText(
                modifier = Modifier.fillMaxWidth(),
                text = title,
                style = ESTheme.typography.title,
            )

            if (message != null) {
                Spacer(modifier = Modifier.height(ESTheme.spacing.xs))

                ESText(
                    modifier = Modifier.fillMaxWidth(),
                    text = message,
                    style = ESTheme.typography.body,
                    color = ESTheme.colors.textSecondary,
                )
            }

            Spacer(modifier = Modifier.height(ESTheme.spacing.m))

            content()

            Spacer(modifier = Modifier.height(ESTheme.spacing.l))

            // At the end of the line, the action last; one under the other when a large text leaves
            // no room for both
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ESTheme.spacing.xs, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(ESTheme.spacing.xs),
            ) {
                ESButton(
                    text = dismissText,
                    onClick = onDismiss,
                    style = ESButtonDefaults.Style.TEXT,
                    size = ESButtonDefaults.Size.MEDIUM,
                    isEnabled = !isConfirmLoading,
                )

                ESButton(
                    text = confirmText,
                    onClick = onConfirm,
                    style = ESButtonDefaults.Style.PRIMARY,
                    size = ESButtonDefaults.Size.MEDIUM,
                    isEnabled = isConfirmEnabled || isConfirmLoading,
                    isLoading = isConfirmLoading,
                )
            }
        }
    }
}

private val DRAG_HANDLE_WIDTH = 32.dp
private val DRAG_HANDLE_HEIGHT = 4.dp

object ESBottomSheetDefaults {

    enum class Style {
        STANDARD;

        internal val containerColor: Color
            @Composable
            get() = when (this) {
                STANDARD -> ESTheme.colors.surface
            }
    }
}

@Preview
@Composable
private fun PreviewESBottomSheet() {
    ESTheme {
        ESBottomSheet(
            title = "Send a hint",
            message = "The players receive it at once.",
            confirmText = "Send",
            onConfirm = {},
            dismissText = "Cancel",
            onDismiss = {},
            style = ESBottomSheetDefaults.Style.STANDARD,
        ) {
            ESText(
                text = "A field goes here",
                style = ESTheme.typography.body,
            )
        }
    }
}
