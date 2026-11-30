package com.bitwarden.ui.platform.components.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeightIn
import androidx.compose.foundation.layout.requiredWidthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bitwarden.ui.platform.base.util.toAnnotatedString
import com.bitwarden.ui.platform.components.button.BitwardenFilledButton
import com.bitwarden.ui.platform.components.button.BitwardenFilledErrorButton
import com.bitwarden.ui.platform.components.button.BitwardenOutlinedButton
import com.bitwarden.ui.platform.components.button.color.bitwardenOutlinedButtonColors
import com.bitwarden.ui.platform.components.dialog.model.BitwardenTwoButtonDialogData
import com.bitwarden.ui.platform.components.dialog.util.maxDialogHeight
import com.bitwarden.ui.platform.components.dialog.util.maxDialogWidth
import com.bitwarden.ui.platform.components.divider.BitwardenHorizontalDivider
import com.bitwarden.ui.platform.theme.BitwardenTheme

/**
 * Represents a Bitwarden-styled dialog with two buttons.
 *
 * @param twoButtonDialogData The data to be displayed.
 * @param onConfirmClick Called when the confirm button is clicked.
 * @param onDismissClick Called when the dismiss button is clicked.
 * @param onDismissRequest Called when the user attempts to dismiss the dialog (for example by
 * tapping outside of it).
 * @param confirmTextColor The color of the confirm text.
 * @param dismissTextColor The color of the dismiss text.
 * @param dismissOnBackPress Indicates that the back button should dismiss the dialog.
 * @param dismissOnClickOutside Indicates that tapping outside the dialog should dismiss the dialog.
 */
@Composable
fun BitwardenTwoButtonDialog(
    twoButtonDialogData: BitwardenTwoButtonDialogData,
    onConfirmClick: () -> Unit,
    onDismissClick: () -> Unit,
    onDismissRequest: () -> Unit,
    confirmTextColor: Color = BitwardenTheme.colorScheme.outlineButton.foreground,
    dismissTextColor: Color = BitwardenTheme.colorScheme.outlineButton.foreground,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
) {
    BitwardenTwoButtonDialog(
        title = twoButtonDialogData.title?.invoke(),
        message = twoButtonDialogData.message(),
        confirmButtonText = twoButtonDialogData.confirmButtonText(),
        dismissButtonText = twoButtonDialogData.dismissButtonText(),
        onConfirmClick = onConfirmClick,
        onDismissClick = onDismissClick,
        onDismissRequest = onDismissRequest,
        confirmTextColor = confirmTextColor,
        dismissTextColor = dismissTextColor,
        dismissOnBackPress = dismissOnBackPress,
        dismissOnClickOutside = dismissOnClickOutside,
    )
}

/**
 * Represents a Bitwarden-styled dialog with two buttons.
 *
 * @param title the optional title to show.
 * @param message message to show.
 * @param confirmButtonText text to show on confirm button.
 * @param dismissButtonText text to show on dismiss button.
 * @param onConfirmClick called when the confirm button is clicked.
 * @param onDismissClick called when the dismiss button is clicked.
 * @param onDismissRequest called when the user attempts to dismiss the dialog (for example by
 * tapping outside of it).
 * @param confirmTextColor The color of the confirm text.
 * @param dismissTextColor The color of the dismiss text.
 * @param dismissOnBackPress Indicates that the back button should dismiss the dialog.
 * @param dismissOnClickOutside Indicates that tapping outside the dialog should dismiss the dialog.
 */
@Composable
fun BitwardenTwoButtonDialog(
    title: String?,
    message: String,
    confirmButtonText: String,
    dismissButtonText: String,
    onConfirmClick: () -> Unit,
    onDismissClick: () -> Unit,
    onDismissRequest: () -> Unit,
    confirmTextColor: Color = BitwardenTheme.colorScheme.outlineButton.foreground,
    dismissTextColor: Color = BitwardenTheme.colorScheme.outlineButton.foreground,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
) {
    BitwardenTwoButtonDialog(
        title = title,
        message = message.toAnnotatedString(),
        confirmButtonText = confirmButtonText,
        dismissButtonText = dismissButtonText,
        onConfirmClick = onConfirmClick,
        onDismissClick = onDismissClick,
        onDismissRequest = onDismissRequest,
        confirmTextColor = confirmTextColor,
        dismissTextColor = dismissTextColor,
        dismissOnBackPress = dismissOnBackPress,
        dismissOnClickOutside = dismissOnClickOutside,
    )
}

/**
 * Represents a Bitwarden-styled dialog with two buttons.
 *
 * @param title the optional title to show.
 * @param message message to show.
 * @param confirmButtonText text to show on confirm button.
 * @param dismissButtonText text to show on dismiss button.
 * @param onConfirmClick called when the confirm button is clicked.
 * @param onDismissClick called when the dismiss button is clicked.
 * @param onDismissRequest called when the user attempts to dismiss the dialog (for example by
 * tapping outside of it).
 * @param confirmTextColor The color of the confirm text.
 * @param dismissTextColor The color of the dismiss text.
 * @param dismissOnBackPress Indicates that the back button should dismiss the dialog.
 * @param dismissOnClickOutside Indicates that tapping outside the dialog should dismiss the dialog.
 */
@Composable
@Suppress("LongMethod")
fun BitwardenTwoButtonDialog(
    title: String?,
    message: AnnotatedString,
    confirmButtonText: String,
    dismissButtonText: String,
    onConfirmClick: () -> Unit,
    onDismissClick: () -> Unit,
    onDismissRequest: () -> Unit,
    confirmTextColor: Color = BitwardenTheme.colorScheme.outlineButton.foreground,
    dismissTextColor: Color = BitwardenTheme.colorScheme.outlineButton.foreground,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = dismissOnBackPress,
            dismissOnClickOutside = dismissOnClickOutside,
            usePlatformDefaultWidth = false,
        ),
    ) {
        val configuration = LocalConfiguration.current
        val scrollState = rememberScrollState()
        val shape = BitwardenTheme.shapes.dialog
        Column(
            modifier = Modifier
                .semantics {
                    testTagsAsResourceId = true
                    testTag = "AlertPopup"
                }
                .requiredHeightIn(
                    max = configuration.maxDialogHeight,
                )
                .requiredWidthIn(
                    max = configuration.maxDialogWidth,
                )
                .clip(shape)
                .background(
                    color = BitwardenTheme.colorScheme.background.secondary,
                    shape = shape,
                ),
            horizontalAlignment = Alignment.End,
        ) {
            Spacer(modifier = Modifier.height(24.dp))
            title?.let {
                Text(
                    modifier = Modifier
                        .testTag("AlertTitleText")
                        .padding(horizontal = 24.dp)
                        .fillMaxWidth(),
                    text = title,
                    color = BitwardenTheme.colorScheme.text.primary,
                    style = BitwardenTheme.typography.headlineSmall,
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
            if (scrollState.canScrollBackward) {
                BitwardenHorizontalDivider()
            }
            Text(
                modifier = Modifier
                    .testTag("AlertContentText")
                    .weight(1f, fill = false)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth(),
                text = message,
                color = BitwardenTheme.colorScheme.text.primary,
                style = BitwardenTheme.typography.bodyMedium,
            )
            if (scrollState.canScrollForward) {
                BitwardenHorizontalDivider()
            }
            Spacer(modifier = Modifier.height(16.dp))
            DialogActions(
                confirmButtonText = confirmButtonText,
                dismissButtonText = dismissButtonText,
                confirmIsError = confirmTextColor == BitwardenTheme.colorScheme.status.error,
                dismissTextColor = dismissTextColor,
                onConfirmClick = onConfirmClick,
                onDismissClick = onDismissClick,
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DialogActions(
    confirmButtonText: String,
    dismissButtonText: String,
    confirmIsError: Boolean,
    dismissTextColor: Color,
    onConfirmClick: () -> Unit,
    onDismissClick: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        if (confirmIsError) {
            BitwardenFilledErrorButton(
                label = confirmButtonText,
                onClick = onConfirmClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(tag = "AcceptAlertButton"),
            )
        } else {
            BitwardenFilledButton(
                label = confirmButtonText,
                onClick = onConfirmClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(tag = "AcceptAlertButton"),
            )
        }
        BitwardenOutlinedButton(
            label = dismissButtonText,
            onClick = onDismissClick,
            colors = bitwardenOutlinedButtonColors(contentColor = dismissTextColor),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(tag = "DismissAlertButton"),
        )
    }
}
