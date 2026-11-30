package com.x8bit.bitwarden.ui.authenticator

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitwarden.ui.platform.resource.BitwardenString
import com.bitwarden.ui.platform.theme.BitwardenTheme
import com.x8bit.bitwarden.data.authenticator.match.matchRanges
import com.x8bit.bitwarden.data.authenticator.model.AuthenticatorKind
import com.x8bit.bitwarden.data.authenticator.otp.formatAuthenticatorCode
import com.x8bit.bitwarden.data.authenticator.otp.secondsRemaining
import com.x8bit.bitwarden.data.authenticator.otp.steamCode
import com.x8bit.bitwarden.data.authenticator.otp.totpCode
import kotlinx.coroutines.delay

internal const val AUTHENTICATOR_URGENT_SECONDS = 5
private const val COUNTDOWN_MILLIS = 1_000
private const val NAME_FONT_SP = 12f
private const val NAME_LINE_SP = 16f
private const val NOTES_FONT_SP = 11f
private const val NOTES_LINE_SP = 15f
private const val NEXT_CODE_GAP_DP = 6
private const val CODE_FONT_SP = 22f
private const val CODE_LINE_SP = 26f
private const val SECONDS_FONT_SP = 11f
private const val SECONDS_LINE_SP = 14f
private const val CODE_BLOCK_GAP_DP = 4
private const val CODE_COLUMN_SAMPLE = "000 000"
private const val BUBBLE_ENTER_MILLIS = 220
private const val BUBBLE_EXIT_MILLIS = 180
private const val BUBBLE_CORNER_PERCENT = 50
private const val BUBBLE_SHADOW_ALPHA = 0.45f
private const val OVERFLOW_DOT_RADIUS_DP = 1.6f
private const val OVERFLOW_DOT_TOP = 0.22f
private const val OVERFLOW_DOT_MIDDLE = 0.5f
private const val OVERFLOW_DOT_BOTTOM = 0.78f

/**
 * Name and optional notes. Both wrap in full. Blank notes take no space.
 * A stored favorite flag is not shown.
 */
@Composable
@Suppress("LongMethod")
internal fun AuthenticatorIdentity(
    row: AuthenticatorRow,
    query: String,
    onOpenLogin: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val nameStyle = BitwardenTheme.typography.titleSmall.copy(
        fontWeight = FontWeight.Medium,
        fontSize = NAME_FONT_SP.sp,
        lineHeight = NAME_LINE_SP.sp,
    )
    val notesStyle = BitwardenTheme.typography.bodySmall.copy(
        fontWeight = FontWeight.Normal,
        fontSize = NOTES_FONT_SP.sp,
        lineHeight = NOTES_LINE_SP.sp,
    )
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            HighlightedLine(
                text = row.title,
                query = query,
                style = nameStyle,
                color = BitwardenTheme.colorScheme.text.primary,
                singleLine = false,
                modifier = Modifier.weight(1f),
            )
            if (row.kindLabel.isNotBlank()) {
                Text(
                    text = row.kindLabel,
                    style = notesStyle,
                    color = BitwardenTheme.colorScheme.text.secondary,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
            row.alias?.takeIf { it.isNotBlank() }?.let { alias ->
                Text(
                    text = alias,
                    style = notesStyle,
                    color = BitwardenTheme.colorScheme.text.interaction,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
        if (row.linkedLoginId != null) {
            Text(
                text = "已关联登录",
                style = notesStyle,
                color = BitwardenTheme.colorScheme.text.interaction,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .clickable { onOpenLogin?.invoke() },
            )
        }
        if (row.notes.isNotBlank()) {
            HighlightedLine(
                text = row.notes,
                query = query,
                style = notesStyle,
                color = BitwardenTheme.colorScheme.text.secondary,
                singleLine = false,
            )
        }
    }
}

/**
 * Code, the bar, and the seconds share one fixed-width column.
 * The next code sits on the seconds line and extends left, so the row does not grow.
 */
@Composable
@Suppress("LongMethod", "CyclomaticComplexMethod")
internal fun AuthenticatorCode(
    row: AuthenticatorRow,
    trash: Boolean,
    urgent: Boolean,
) {
    val live = !trash && row.secret.isNotBlank() && row.otpKind != AuthenticatorKind.HOTP
    var tick by remember(row.id, row.secret, row.period, row.otpKind) { mutableIntStateOf(0) }
    LaunchedEffect(live, row.id, row.secret, row.period) {
        if (!live) return@LaunchedEffect
        while (true) {
            delay(COUNTDOWN_MILLIS.toLong())
            tick += 1
        }
    }
    val now = remember(tick, live) { if (live) System.currentTimeMillis() else 0L }
    val period = row.period.coerceAtLeast(1)
    val seconds = if (live) secondsRemaining(now, period) else row.seconds
    val shownUrgent = if (live) seconds in 1..AUTHENTICATOR_URGENT_SECONDS else urgent
    val shownCode = if (!live) {
        row.code
    } else if (row.otpKind == AuthenticatorKind.STEAM) {
        steamCode(row.secret, now)?.let(::formatAuthenticatorCode).orEmpty()
    } else {
        totpCode(row.secret, now, period, row.digits, row.algorithm)
            ?.let(::formatAuthenticatorCode)
            .orEmpty()
    }
    val shownNext = if (!live) {
        row.nextCode
    } else if (row.otpKind == AuthenticatorKind.TOTP && shownUrgent) {
        totpCode(
            secret = row.secret,
            nowMs = now + period * COUNTDOWN_MILLIS,
            period = period,
            digits = row.digits,
            algorithm = row.algorithm,
        )?.let(::formatAuthenticatorCode)
    } else {
        null
    }
    val codeStyle = authenticatorCodeStyle()
    val columnWidth = MeasuredWidth(CODE_COLUMN_SAMPLE, codeStyle)
    val showClock = !trash && seconds > 0
    val secondsText = seconds.toString()
    val secondsWidth = MeasuredWidth(secondsText, secondsStyle())
    val codeColor = BitwardenTheme.colorScheme.run {
        if (shownUrgent) status.error else icon.secondary
    }
    val secondsColor = BitwardenTheme.colorScheme.run {
        if (shownUrgent) status.error else text.secondary
    }
    Column(modifier = Modifier.width(columnWidth)) {
        Text(
            text = shownCode.ifBlank { "—" },
            style = codeStyle,
            color = codeColor,
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.fillMaxWidth().testTag("AuthenticatorCodeText"),
        )
        if (showClock) {
            CountdownBar(
                seconds = seconds,
                period = period,
                modifier = Modifier.padding(top = CODE_BLOCK_GAP_DP.dp).fillMaxWidth(),
            )
            Box(modifier = Modifier.padding(top = CODE_BLOCK_GAP_DP.dp).fillMaxWidth()) {
                if (shownUrgent && shownNext != null) {
                    Text(
                        text = stringResource(BitwardenString.zh_authenticator_next) +
                            " " + shownNext,
                        style = secondsStyle(),
                        color = BitwardenTheme.colorScheme.text.secondary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = secondsWidth + NEXT_CODE_GAP_DP.dp)
                            .wrapContentWidth(unbounded = true, align = Alignment.End)
                            .testTag("AuthenticatorNextCode"),
                    )
                }
                Text(
                    text = secondsText,
                    style = secondsStyle(),
                    color = secondsColor,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.align(Alignment.BottomEnd)
                        .semantics { invisibleToUser() }
                        .testTag("AuthenticatorSeconds"),
                )
            }
        }
    }
}

/**
 * Pill shown under the status bar after a code is copied. Enter and exit follow the
 * system animator scale, so reduced motion snaps instead of sliding.
 */
@Composable
internal fun AuthenticatorCopyBubble(
    visible: Boolean,
    modifier: Modifier = Modifier,
    message: String = stringResource(BitwardenString.zh_authenticator_copied),
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(bubbleTween(BUBBLE_ENTER_MILLIS)) +
            slideInVertically(bubbleTween(BUBBLE_ENTER_MILLIS)) { fullHeight -> -fullHeight },
        exit = fadeOut(bubbleTween(BUBBLE_EXIT_MILLIS)) +
            slideOutVertically(bubbleTween(BUBBLE_EXIT_MILLIS)) { fullHeight -> -fullHeight },
        modifier = modifier,
    ) {
        val shadow = BitwardenTheme.colorScheme.icon.secondary
        Text(
            text = message,
            style = BitwardenTheme.typography.labelLarge,
            color = BitwardenTheme.colorScheme.filledButton.foreground,
            modifier = Modifier
                .statusBarsPadding()
                .padding(top = 8.dp)
                .shadow(
                    elevation = 8.dp,
                    shape = RoundedCornerShape(percent = BUBBLE_CORNER_PERCENT),
                    ambientColor = shadow.copy(alpha = BUBBLE_SHADOW_ALPHA),
                    spotColor = shadow,
                )
                .clip(RoundedCornerShape(percent = BUBBLE_CORNER_PERCENT))
                .background(BitwardenTheme.colorScheme.filledButton.background)
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .testTag("AuthenticatorCopyBubble"),
        )
    }
}

private fun <T> bubbleTween(durationMillis: Int) = tween<T>(
    durationMillis = durationMillis,
    easing = FastOutSlowInEasing,
)

@Composable
private fun HighlightedLine(
    text: String,
    query: String,
    style: TextStyle,
    color: Color,
    singleLine: Boolean,
    modifier: Modifier = Modifier,
) {
    val highlight = SpanStyle(
        color = BitwardenTheme.colorScheme.text.interaction,
        background = BitwardenTheme.colorScheme.background.alert,
    )
    val annotated = buildAnnotatedString {
        append(text)
        matchRanges(text, query).forEach { range ->
            addStyle(highlight, range.first, range.last + 1)
        }
    }
    Text(
        text = annotated,
        style = style,
        color = color,
        maxLines = if (singleLine) 1 else Int.MAX_VALUE,
        overflow = if (singleLine) TextOverflow.Ellipsis else TextOverflow.Clip,
        modifier = modifier,
    )
}

@Composable
internal fun AuthenticatorOverflowButton(onClick: () -> Unit) {
    val description = stringResource(BitwardenString.zh_authenticator_more)
    val color = BitwardenTheme.colorScheme.icon.secondary
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description }
            .testTag("AuthenticatorOverflow"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            val radius = OVERFLOW_DOT_RADIUS_DP.dp.toPx()
            val centerX = size.width / 2f
            listOf(OVERFLOW_DOT_TOP, OVERFLOW_DOT_MIDDLE, OVERFLOW_DOT_BOTTOM).forEach { fraction ->
                drawCircle(
                    color = color,
                    radius = radius,
                    center = Offset(centerX, size.height * fraction),
                )
            }
        }
    }
}

/**
 * Thin remaining-time bar under the code. The track is the divider line and the fill is
 * terracotta, or the urgent color in the last few seconds. A new time window snaps; otherwise
 * the fill eases across the second, and reduced motion shortens that to nothing.
 */
@Composable
private fun CountdownBar(
    seconds: Int,
    period: Int,
    modifier: Modifier = Modifier,
) {
    val safePeriod = period.coerceAtLeast(1)
    val target = (seconds.coerceAtLeast(0).toFloat() / safePeriod).coerceIn(0f, 1f)
    var previous by remember { mutableFloatStateOf(target) }
    val fraction by animateFloatAsState(
        targetValue = target,
        animationSpec = if (target > previous) {
            snap()
        } else {
            tween(durationMillis = COUNTDOWN_MILLIS, easing = LinearEasing)
        },
        label = "authenticatorCountdown",
    )
    SideEffect { previous = target }
    val urgent = seconds <= AUTHENTICATOR_URGENT_SECONDS
    val fill = if (urgent) {
        BitwardenTheme.colorScheme.status.error
    } else {
        BitwardenTheme.colorScheme.icon.secondary
    }
    val label = stringResource(BitwardenString.zh_authenticator_remaining, seconds)
    Box(
        modifier = modifier
            .height(3.dp)
            .clip(RoundedCornerShape(percent = BUBBLE_CORNER_PERCENT))
            .background(BitwardenTheme.colorScheme.stroke.divider)
            .semantics { contentDescription = label }
            .testTag("AuthenticatorCountdown"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction)
                .background(fill),
        )
    }
}

private fun authenticatorCodeStyle(): TextStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = CODE_FONT_SP.sp,
    lineHeight = CODE_LINE_SP.sp,
    fontFeatureSettings = "tnum",
    textAlign = TextAlign.End,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both,
    ),
)

private fun secondsStyle(): TextStyle = TextStyle(
    fontSize = SECONDS_FONT_SP.sp,
    lineHeight = SECONDS_LINE_SP.sp,
    fontFeatureSettings = "tnum",
    textAlign = TextAlign.End,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Proportional,
        trim = LineHeightStyle.Trim.None,
    ),
)

@Composable
private fun MeasuredWidth(text: String, style: TextStyle): Dp {
    val widthPx = rememberTextMeasurer().measure(
        text = text,
        style = style,
        maxLines = 1,
        softWrap = false,
    ).size.width
    return with(LocalDensity.current) { widthPx.toDp() }
}
