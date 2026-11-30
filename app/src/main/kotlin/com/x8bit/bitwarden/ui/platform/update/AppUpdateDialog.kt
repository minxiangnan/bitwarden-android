package com.x8bit.bitwarden.ui.platform.update

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeightIn
import androidx.compose.foundation.layout.requiredWidthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bitwarden.ui.platform.base.util.EventsEffect
import com.bitwarden.ui.platform.components.button.BitwardenFilledButton
import com.bitwarden.ui.platform.components.button.BitwardenOutlinedButton
import com.bitwarden.ui.platform.components.button.BitwardenTextButton
import com.bitwarden.ui.platform.components.dialog.BitwardenBasicDialog
import com.bitwarden.ui.platform.components.dialog.BitwardenTwoButtonDialog
import com.bitwarden.ui.platform.components.dialog.util.maxDialogHeight
import com.bitwarden.ui.platform.components.dialog.util.maxDialogWidth
import com.bitwarden.ui.platform.components.divider.BitwardenHorizontalDivider
import com.bitwarden.ui.platform.resource.BitwardenString
import com.bitwarden.ui.platform.theme.BitwardenTheme

/**
 * Update dialogs hosted by the root activity so they show on any screen.
 */
@Composable
fun AppUpdateHost(
    viewModel: AppUpdateViewModel = hiltViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    val context = LocalContext.current
    EventsEffect(viewModel = viewModel) { event ->
        when (event) {
            is AppUpdateEvent.Launch -> context.startUpdateIntent(event)
        }
    }
    AppUpdateDialogs(
        state = state,
        onAction = viewModel::trySendAction,
    )
}

@Composable
private fun AppUpdateDialogs(
    state: AppUpdateState,
    onAction: (AppUpdateAction) -> Unit,
) {
    val offer = state.offer
    val inlineFailure = state.message != null &&
        state.message != AppUpdateMessage.UP_TO_DATE &&
        offer != null
    if ((state.showPrompt || state.downloading) && offer != null) {
        UpdatePromptDialog(
            currentVersion = state.currentVersion,
            version = offer.version,
            notes = offer.notes.ifBlank {
                stringResource(BitwardenString.zh_update_no_notes)
            },
            downloading = state.downloading,
            progress = state.progress,
            failure = if (inlineFailure) state.message else null,
            onUpdate = { onAction(AppUpdateAction.UpdateNow) },
            onLater = { onAction(AppUpdateAction.Later) },
            onIgnore = { onAction(AppUpdateAction.Ignore) },
            onCancelDownload = { onAction(AppUpdateAction.CancelDownload) },
        )
    }
    if (state.askInstallPermission) {
        BitwardenTwoButtonDialog(
            title = stringResource(BitwardenString.zh_update_permission_title),
            message = stringResource(BitwardenString.zh_update_permission_body),
            confirmButtonText = stringResource(BitwardenString.zh_update_open_settings),
            dismissButtonText = stringResource(BitwardenString.cancel),
            onConfirmClick = { onAction(AppUpdateAction.OpenInstallSettings) },
            onDismissClick = { onAction(AppUpdateAction.DismissPermission) },
            onDismissRequest = { onAction(AppUpdateAction.DismissPermission) },
        )
    }
    val message = state.message
    if (message == AppUpdateMessage.FAILED && offer == null) {
        BitwardenTwoButtonDialog(
            title = null,
            message = stringResource(message.stringRes()),
            confirmButtonText = stringResource(BitwardenString.try_again),
            dismissButtonText = stringResource(BitwardenString.close),
            onConfirmClick = { onAction(AppUpdateAction.RetryCheck) },
            onDismissClick = { onAction(AppUpdateAction.DismissMessage) },
            onDismissRequest = { onAction(AppUpdateAction.DismissMessage) },
        )
    } else if (message != null && !inlineFailure) {
        BitwardenBasicDialog(
            title = null,
            message = stringResource(message.stringRes()),
            onDismissRequest = { onAction(AppUpdateAction.DismissMessage) },
        )
    }
}

@Composable
internal fun UpdatePromptDialog(
    currentVersion: String,
    version: String,
    notes: String,
    onUpdate: () -> Unit,
    onLater: () -> Unit,
    onIgnore: () -> Unit,
    downloading: Boolean = false,
    progress: Float? = null,
    failure: AppUpdateMessage? = null,
    onCancelDownload: () -> Unit = onLater,
) {
    Dialog(
        onDismissRequest = if (downloading) onCancelDownload else onLater,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !downloading,
            dismissOnClickOutside = !downloading,
        ),
    ) {
        val configuration = LocalConfiguration.current
        val shape = BitwardenTheme.shapes.dialog
        Column(
            modifier = Modifier
                .requiredHeightIn(max = configuration.updateDialogMaxHeight())
                .requiredWidthIn(max = configuration.maxDialogWidth)
                .padding(horizontal = 16.dp)
                .clip(shape)
                .background(
                    color = BitwardenTheme.colorScheme.background.secondary,
                    shape = shape,
                )
                .testTag(tag = "UpdatePrompt"),
        ) {
            UpdatePromptBody(
                currentVersion = currentVersion,
                version = version,
                notes = notes,
                downloading = downloading,
                progress = progress,
                failure = failure,
            )
            UpdatePromptActions(
                downloading = downloading,
                progress = progress,
                failure = failure,
                onUpdate = onUpdate,
                onLater = onLater,
                onIgnore = onIgnore,
                onCancelDownload = onCancelDownload,
            )
        }
    }
}

@Composable
private fun ColumnScope.UpdatePromptBody(
    currentVersion: String,
    version: String,
    notes: String,
    downloading: Boolean,
    progress: Float?,
    failure: AppUpdateMessage?,
) {
    var expanded by rememberSaveable { mutableStateOf(value = false) }
    var overflows by rememberSaveable(notes) { mutableStateOf(value = false) }
    UpdateVersionHeader(
        currentVersion = currentVersion,
        version = version,
        downloading = downloading,
        progress = progress,
        failure = failure,
    )
    Column(
        modifier = Modifier
            .weight(weight = 1f, fill = false)
            .verticalScroll(state = rememberScrollState())
            .padding(horizontal = 24.dp)
            .testTag(tag = "UpdateNotes"),
    ) {
        Text(
            text = releaseNotesAnnotated(notes),
            style = BitwardenTheme.typography.bodyMedium,
            color = BitwardenTheme.colorScheme.text.primary,
            maxLines = if (expanded) Int.MAX_VALUE else PREVIEW_LINES,
            overflow = if (expanded) TextOverflow.Clip else TextOverflow.Ellipsis,
            onTextLayout = { result ->
                if (!expanded && result.hasVisualOverflow) overflows = true
            },
        )
    }
    if (expanded || overflows) {
        BitwardenTextButton(
            label = stringResource(
                if (expanded) {
                    BitwardenString.zh_update_collapse
                } else {
                    BitwardenString.zh_update_expand
                },
            ),
            onClick = { expanded = !expanded },
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .testTag(tag = "UpdateExpand"),
        )
    } else {
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun UpdatePromptActions(
    downloading: Boolean,
    progress: Float?,
    failure: AppUpdateMessage?,
    onUpdate: () -> Unit,
    onLater: () -> Unit,
    onIgnore: () -> Unit,
    onCancelDownload: () -> Unit,
) {
    val primaryLabel = when {
        downloading && progress != null -> stringResource(
            BitwardenString.zh_update_downloading_percent,
            (progress * PERCENT).toInt(),
        )
        downloading -> stringResource(BitwardenString.zh_update_downloading)
        failure != null -> stringResource(BitwardenString.try_again)
        else -> stringResource(BitwardenString.zh_update_now)
    }
    BitwardenHorizontalDivider()
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .testTag(tag = "UpdateActions"),
    ) {
        BitwardenFilledButton(
            label = primaryLabel,
            onClick = onUpdate,
            isEnabled = !downloading,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(tag = "UpdateNow"),
        )
        BitwardenOutlinedButton(
            label = stringResource(
                if (downloading) BitwardenString.cancel else BitwardenString.zh_update_later,
            ),
            onClick = if (downloading) onCancelDownload else onLater,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(tag = "UpdateLater"),
        )
        if (!downloading) {
            BitwardenTextButton(
                label = stringResource(BitwardenString.zh_update_ignore),
                onClick = onIgnore,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun UpdateVersionHeader(
    currentVersion: String,
    version: String,
    downloading: Boolean,
    progress: Float?,
    failure: AppUpdateMessage?,
) {
    Spacer(modifier = Modifier.height(24.dp))
    Text(
        text = stringResource(BitwardenString.zh_update_title),
        style = BitwardenTheme.typography.bodyMedium,
        color = BitwardenTheme.colorScheme.text.secondary,
        modifier = Modifier.padding(horizontal = 24.dp),
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = if (currentVersion.isBlank()) version else "$currentVersion → $version",
        style = BitwardenTheme.typography.headlineSmall,
        color = BitwardenTheme.colorScheme.text.primary,
        modifier = Modifier.padding(horizontal = 24.dp),
    )
    Spacer(modifier = Modifier.height(12.dp))
    if (downloading) {
        DownloadProgress(progress = progress)
        Spacer(modifier = Modifier.height(8.dp))
    }
    failure?.let { message ->
        Text(
            text = stringResource(message.stringRes()),
            style = BitwardenTheme.typography.bodyMedium,
            color = BitwardenTheme.colorScheme.status.error,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
        )
    }
}

private fun Configuration.updateDialogMaxHeight(): Dp {
    val screenCap = (screenHeightDp.dp - DIALOG_SCREEN_MARGIN).coerceAtLeast(MIN_DIALOG_HEIGHT)
    val styled = maxDialogHeight
    return if (styled == Dp.Unspecified || styled > screenCap) screenCap else styled
}

@Composable
private fun DownloadProgress(progress: Float?) {
    val color = BitwardenTheme.colorScheme.filledButton.background
    val track = BitwardenTheme.colorScheme.background.tertiary
    Column(modifier = Modifier.padding(horizontal = 24.dp)) {
        Text(
            text = if (progress == null) {
                stringResource(BitwardenString.zh_update_downloading)
            } else {
                stringResource(
                    BitwardenString.zh_update_downloading_percent,
                    (progress * PERCENT).toInt(),
                )
            },
            style = BitwardenTheme.typography.bodyMedium,
            color = BitwardenTheme.colorScheme.text.primary,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(8.dp))
        if (progress == null) {
            LinearProgressIndicator(
                color = color,
                trackColor = track,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
            )
        } else {
            LinearProgressIndicator(
                progress = { progress },
                color = color,
                trackColor = track,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
            )
        }
    }
}

private fun AppUpdateMessage.stringRes(): Int = when (this) {
    AppUpdateMessage.UP_TO_DATE -> BitwardenString.zh_update_latest
    AppUpdateMessage.FAILED -> BitwardenString.zh_update_failed
    AppUpdateMessage.BAD_HASH -> BitwardenString.zh_update_bad_hash
}

private fun Context.startUpdateIntent(event: AppUpdateEvent.Launch) {
    startActivity(event.intent)
}

private const val PERCENT: Float = 100f
private const val PREVIEW_LINES: Int = 4
private val DIALOG_SCREEN_MARGIN: Dp = 32.dp
private val MIN_DIALOG_HEIGHT: Dp = 200.dp
