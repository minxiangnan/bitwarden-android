package com.x8bit.bitwarden.ui.vault.generic

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.os.Build
import android.os.PersistableBundle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.bitwarden.ui.platform.resource.BitwardenString
import com.x8bit.bitwarden.ui.authenticator.AuthenticatorCopyBubble
import kotlinx.coroutines.delay

private const val BUBBLE_MILLIS: Long = 1_500

/**
 * Shows the terracotta copy bubble at the top of the unlocked vault.
 */
val LocalCopyNotice = staticCompositionLocalOf<(String) -> Unit> { {} }

/**
 * Hosts [content] and a top bubble. [LocalCopyNotice] is the way a row asks for it.
 */
@Composable
fun CopiedBubbleHost(
    content: @Composable () -> Unit,
) {
    var message by remember { mutableStateOf<String?>(null) }
    var nonce by remember { mutableIntStateOf(0) }
    LaunchedEffect(nonce) {
        if (message != null) {
            delay(BUBBLE_MILLIS)
            message = null
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(
            LocalCopyNotice provides { text ->
                message = text
                nonce += 1
            },
        ) {
            content()
        }
        AuthenticatorCopyBubble(
            visible = message != null,
            message = message.orEmpty(),
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

/**
 * Copies [secret] and asks the host to show the top bubble.
 */
@Composable
fun rememberCopyGenericPassword(): (String) -> Unit {
    val context = LocalContext.current
    val announce = LocalCopyNotice.current
    val message = stringResource(id = BitwardenString.zh_generic_password_copied)
    return { secret ->
        val manager = context.getSystemService(ClipboardManager::class.java)
        if (manager != null) {
            val clip = ClipData.newPlainText("generic-password", secret)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                clip.description.extras = PersistableBundle().apply {
                    putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                }
            }
            manager.setPrimaryClip(clip)
            announce(message)
        }
    }
}
