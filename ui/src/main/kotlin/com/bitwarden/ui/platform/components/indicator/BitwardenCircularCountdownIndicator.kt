package com.bitwarden.ui.platform.components.indicator

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.bitwarden.ui.platform.theme.BitwardenTheme
import kotlinx.coroutines.delay

private const val COUNTDOWN_TICK_MS: Long = 1_000L

/**
 * A countdown timer displayed to the user.
 *
 * @param timeLeftSeconds The seconds left on the timer.
 * @param periodSeconds The period for the timer countdown.
 * @param modifier A [Modifier] for the composable.
 * @param alertThresholdSeconds The threshold at which the progress indicator should change to an
 * alert color.
 */
@Composable
fun BitwardenCircularCountdownIndicator(
    timeLeftSeconds: Int,
    periodSeconds: Int,
    modifier: Modifier = Modifier,
    alertThresholdSeconds: Int = -1,
    issuedAtMillis: Long = 0L,
) {
    val shownSeconds = rememberRemainingSeconds(
        timeLeftSeconds = timeLeftSeconds,
        periodSeconds = periodSeconds,
        issuedAtMillis = issuedAtMillis,
    )
    val progressAnimate by animateFloatAsState(
        targetValue = shownSeconds.toFloat() / periodSeconds,
        animationSpec = tween(
            durationMillis = COUNTDOWN_TICK_MS.toInt(),
            easing = LinearEasing,
        ),
        label = "CircularCountDownAnimation",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier,
    ) {
        CircularProgressIndicator(
            progress = { progressAnimate },
            modifier = Modifier.size(size = 30.dp),
            color = if (shownSeconds > alertThresholdSeconds) {
                BitwardenTheme.colorScheme.icon.secondary
            } else {
                BitwardenTheme.colorScheme.status.error
            },
            trackColor = Color.Transparent,
            strokeWidth = 3.dp,
            strokeCap = StrokeCap.Round,
        )

        Text(
            text = shownSeconds.toString(),
            style = BitwardenTheme.typography.bodySmall,
            color = if (shownSeconds > alertThresholdSeconds) {
                BitwardenTheme.colorScheme.text.primary
            } else {
                BitwardenTheme.colorScheme.status.error
            },
        )
    }
}

@Composable
private fun rememberRemainingSeconds(
    timeLeftSeconds: Int,
    periodSeconds: Int,
    issuedAtMillis: Long,
): Int {
    var tick by remember(issuedAtMillis) { mutableIntStateOf(0) }
    LaunchedEffect(issuedAtMillis, timeLeftSeconds) {
        if (issuedAtMillis <= 0L) return@LaunchedEffect
        while (true) {
            delay(COUNTDOWN_TICK_MS)
            tick += 1
        }
    }
    val now = remember(tick, issuedAtMillis) { System.currentTimeMillis() }
    if (issuedAtMillis <= 0L || periodSeconds <= 0) return timeLeftSeconds
    val end = issuedAtMillis + timeLeftSeconds * COUNTDOWN_TICK_MS
    val left = ((end - now + COUNTDOWN_TICK_MS - 1) / COUNTDOWN_TICK_MS).toInt()
    return left.coerceIn(0, periodSeconds)
}
