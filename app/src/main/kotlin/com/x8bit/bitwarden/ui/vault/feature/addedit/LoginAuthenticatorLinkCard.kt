package com.x8bit.bitwarden.ui.vault.feature.addedit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.bitwarden.ui.platform.components.field.BitwardenTextField
import com.bitwarden.ui.platform.components.model.CardStyle
import com.bitwarden.ui.platform.theme.BitwardenTheme
import com.x8bit.bitwarden.data.authenticator.link.loginTotpParts
import com.x8bit.bitwarden.data.authenticator.link.LinkedLogin
import com.x8bit.bitwarden.data.authenticator.model.AuthenticatorKind
import com.x8bit.bitwarden.data.authenticator.otp.formatAuthenticatorCode
import com.x8bit.bitwarden.data.authenticator.otp.steamCode
import com.x8bit.bitwarden.data.authenticator.otp.totpCode
import kotlinx.coroutines.delay

private const val CODE_TICK_MS: Long = 1_000
private const val FALLBACK_PERIOD_SECONDS: Int = 30

/**
 * Login editor card that links a verification code instead of editing a raw key.
 */
@Composable
fun LoginAuthenticatorLink(
    cipherId: String?,
    itemName: String,
    username: String,
    totp: String?,
    canEdit: Boolean,
    onTotpChanged: (String?) -> Unit,
    onScan: () -> Unit,
    onOpenAuthenticator: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LoginAuthenticatorLinkViewModel = hiltViewModel(),
) {
    var persisted by remember { mutableStateOf(totp) }
    var linkError by remember { mutableStateOf<String?>(null) }
    PersistEditedTotp(
        viewModel = viewModel,
        cipherId = cipherId,
        totp = totp,
        username = username,
        itemName = itemName,
        persisted = persisted,
        onPersisted = { persisted = it },
        onTotpChanged = onTotpChanged,
        onError = { linkError = it },
    )
    EditorLinkCard(
        viewModel = viewModel,
        cipherId = cipherId,
        itemName = itemName,
        username = username,
        totp = totp,
        canEdit = canEdit,
        onTotpChanged = onTotpChanged,
        onScan = onScan,
        onOpenAuthenticator = onOpenAuthenticator,
        onPersisted = { persisted = it },
        onError = { linkError = it },
        modifier = modifier,
    )
    val message = linkError
    if (message != null) {
        LinkErrorDialog(message = message, onDismiss = { linkError = null })
    }
}

@Composable
private fun EditorLinkCard(
    viewModel: LoginAuthenticatorLinkViewModel,
    cipherId: String?,
    itemName: String,
    username: String,
    totp: String?,
    canEdit: Boolean,
    onTotpChanged: (String?) -> Unit,
    onScan: () -> Unit,
    onOpenAuthenticator: () -> Unit,
    onPersisted: (String?) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LoginAuthenticatorLinkCard(
        totp = totp,
        username = username,
        itemName = itemName,
        canEdit = canEdit,
        choices = { viewModel.choices(cipherId) },
        onScan = onScan,
        onPaste = { raw ->
            viewModel.write(cipherId, raw, username, itemName) { uri, error ->
                applyLinkResult(uri, error, onPersisted, onTotpChanged, onError)
            }
        },
        onPick = { entryId ->
            viewModel.bind(cipherId, entryId) { uri, error ->
                applyLinkResult(uri, error, onPersisted, onTotpChanged, onError)
            }
        },
        onUnlink = {
            viewModel.unlink(cipherId, totp.orEmpty(), username, itemName) { ok, notice ->
                if (ok) {
                    onPersisted(null)
                    onTotpChanged(null)
                }
                if (!notice.isNullOrBlank()) onError(notice)
            }
        },
        onOpen = {
            if (cipherId != null) {
                viewModel.openInAuthenticator(cipherId)
                onOpenAuthenticator()
            }
        },
        modifier = modifier,
    )
}

private fun applyLinkResult(
    uri: String?,
    error: String?,
    onPersisted: (String?) -> Unit,
    onTotpChanged: (String?) -> Unit,
    onError: (String) -> Unit,
) {
    if (uri != null) {
        onPersisted(uri)
        onTotpChanged(uri)
    } else if (error != null) {
        onError(error)
    }
}

@Composable
private fun PersistEditedTotp(
    viewModel: LoginAuthenticatorLinkViewModel,
    cipherId: String?,
    totp: String?,
    username: String,
    itemName: String,
    persisted: String?,
    onPersisted: (String?) -> Unit,
    onTotpChanged: (String?) -> Unit,
    onError: (String) -> Unit,
) {
    LaunchedEffect(totp) {
        if (totp == persisted) return@LaunchedEffect
        onPersisted(totp)
        if (cipherId == null || totp.isNullOrBlank()) return@LaunchedEffect
        viewModel.write(
            cipherId = cipherId,
            raw = totp,
            account = username,
            issuer = itemName,
        ) { uri, error ->
            if (uri != null && uri != totp) {
                onPersisted(uri)
                onTotpChanged(uri)
            } else if (error != null) {
                onError(error)
            }
        }
    }
}

@Composable
private fun LinkErrorDialog(
    message: String,
    onDismiss: () -> Unit,
) {
    val colors = BitwardenTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.background.secondary,
        titleContentColor = colors.text.primary,
        textContentColor = colors.text.primary,
        title = { Text("验证码") },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("确定", color = colors.text.interaction)
            }
        },
    )
}

/**
 * The link card without a repository. Screenshots and the editor share this layout.
 */
@Suppress("LongMethod")
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoginAuthenticatorLinkCard(
    totp: String?,
    username: String,
    itemName: String,
    canEdit: Boolean,
    choices: () -> List<Pair<String, String>>,
    onScan: () -> Unit,
    onPaste: (String) -> Unit,
    onPick: (String) -> Unit,
    onUnlink: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var picking by remember { mutableStateOf(false) }
    var creating by remember { mutableStateOf(false) }
    var replacing by remember { mutableStateOf(false) }
    var confirmUnlink by remember { mutableStateOf(false) }
    var paste by remember { mutableStateOf("") }
    var options by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    val colors = BitwardenTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.background.secondary)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "验证器",
            style = BitwardenTheme.typography.labelMedium,
            color = colors.text.secondary,
        )
        if (totp.isNullOrBlank()) {
            Text(
                text = "还没有关联验证码",
                style = BitwardenTheme.typography.bodyMedium,
                color = colors.text.primary,
            )
            if (canEdit) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        options = choices()
                        picking = true
                    }) {
                        Text("从验证器选择", color = colors.text.interaction)
                    }
                    TextButton(onClick = { creating = true }) {
                        Text("新建", color = colors.text.interaction)
                    }
                }
            }
        } else {
            LinkedCode(totp = totp, username = username, itemName = itemName)
            if (canEdit) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onOpen) {
                        Text("在验证器中打开", color = colors.text.interaction)
                    }
                    TextButton(onClick = { replacing = true }) {
                        Text("更换", color = colors.text.interaction)
                    }
                    TextButton(onClick = { confirmUnlink = true }) {
                        Text("解除关联", color = colors.status.error)
                    }
                }
            }
        }
    }
    if (picking || replacing) {
        ChoiceDialog(
            title = if (replacing) "更换验证码" else "从验证器选择",
            options = options.ifEmpty { choices() },
            onPick = {
                picking = false
                replacing = false
                onPick(it)
            },
            onCreate = {
                picking = false
                replacing = false
                creating = true
            },
            onDismiss = {
                picking = false
                replacing = false
            },
        )
    }
    if (creating) {
        AlertDialog(
            onDismissRequest = { creating = false },
            containerColor = colors.background.secondary,
            titleContentColor = colors.text.primary,
            textContentColor = colors.text.primary,
            title = { Text("新建验证码") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "名称默认用账号。可以扫码，也可以粘贴密钥。",
                        color = colors.text.secondary,
                    )
                    BitwardenTextField(
                        label = "密钥",
                        value = paste,
                        onValueChange = { paste = it },
                        cardStyle = CardStyle.Full,
                        textFieldTestTag = "LoginLinkPaste",
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val raw = paste.trim()
                    creating = false
                    paste = ""
                    if (raw.isNotEmpty()) onPaste(raw)
                }) { Text("粘贴", color = colors.text.interaction) }
            },
            dismissButton = {
                TextButton(onClick = {
                    creating = false
                    onScan()
                }) { Text("扫码", color = colors.text.interaction) }
            },
        )
    }
    if (confirmUnlink) {
        AlertDialog(
            onDismissRequest = { confirmUnlink = false },
            containerColor = colors.background.secondary,
            titleContentColor = colors.text.primary,
            textContentColor = colors.text.primary,
            title = { Text("解除关联") },
            text = {
                Text("登录不再使用这条验证码。验证器里的条目会保留。")
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmUnlink = false
                    onUnlink()
                }) { Text("解除关联", color = colors.status.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmUnlink = false }) {
                    Text("取消", color = colors.text.secondary)
                }
            },
        )
    }
}

@Composable
private fun ChoiceDialog(
    title: String,
    options: List<Pair<String, String>>,
    onPick: (String) -> Unit,
    onCreate: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = BitwardenTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.background.secondary,
        titleContentColor = colors.text.primary,
        textContentColor = colors.text.primary,
        title = { Text(title) },
        text = {
            Column {
                if (options.isEmpty()) {
                    Text("验证器里还没有可以选的条目。", color = colors.text.secondary)
                }
                options.forEach { (id, name) ->
                    TextButton(onClick = { onPick(id) }) {
                        Text(name, color = colors.text.primary)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCreate) {
                Text("新建", color = colors.text.interaction)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = colors.text.secondary)
            }
        },
    )
}

@Composable
private fun LinkedCode(
    totp: String,
    username: String,
    itemName: String,
) {
    val parts = loginTotpParts(LinkedLogin("", itemName, username, totp))
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(totp) {
        while (true) {
            delay(CODE_TICK_MS)
            tick += 1
        }
    }
    val now = remember(tick, totp) { System.currentTimeMillis() }
    val code = parts?.let { current(it, now) }.orEmpty()
    val period = parts?.period ?: FALLBACK_PERIOD_SECONDS
    val elapsed = (now / CODE_TICK_MS) % period.toLong()
    val seconds = period - elapsed.toInt()
    val clipboard = LocalClipboardManager.current
    val colors = BitwardenTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(
                text = if (code.isBlank()) "------" else formatAuthenticatorCode(code),
                color = colors.text.primary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = "已关联 · ${seconds}秒",
                color = colors.text.secondary,
                style = BitwardenTheme.typography.bodySmall,
            )
        }
        TextButton(onClick = {
            if (code.isNotBlank()) clipboard.setText(AnnotatedString(code))
        }) {
            Text("复制", color = colors.text.interaction)
        }
    }
}

private fun current(
    parts: com.x8bit.bitwarden.data.authenticator.link.LoginTotpParts,
    now: Long,
): String? = if (parts.kind == AuthenticatorKind.STEAM) {
    steamCode(parts.secret, now)
} else {
    totpCode(parts.secret, now, parts.period, parts.digits, parts.algorithm)
}
