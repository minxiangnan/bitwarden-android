package com.bitwarden.ui.platform.components.card

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.bitwarden.ui.platform.components.button.BitwardenTextButton
import com.bitwarden.ui.platform.theme.BitwardenTheme

/**
 * Amber notice for a password that has shown up in a breach check.
 * Text stays deep brown. The fill is warm amber in both themes.
 */
@Composable
fun BitwardenWarningCallout(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    val dark = BitwardenTheme.colorScheme.isDarkTheme
    val fill = if (dark) Color(color = 0xFF4A3424) else Color(color = 0xFFF4E2C4)
    val ink = if (dark) Color(color = 0xFFF6EDE4) else Color(color = 0xFF6B4A1B)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .background(color = fill, shape = BitwardenTheme.shapes.content)
            .padding(start = 16.dp, top = 4.dp, end = 8.dp, bottom = 4.dp),
    ) {
        Text(
            text = message,
            style = BitwardenTheme.typography.bodyMedium,
            color = ink,
            modifier = Modifier.weight(weight = 1f),
        )
        if (actionLabel != null && onActionClick != null) {
            BitwardenTextButton(
                label = actionLabel,
                onClick = onActionClick,
            )
        }
    }
}
