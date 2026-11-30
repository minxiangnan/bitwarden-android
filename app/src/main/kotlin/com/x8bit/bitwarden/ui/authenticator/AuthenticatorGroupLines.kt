package com.x8bit.bitwarden.ui.authenticator

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bitwarden.ui.platform.resource.BitwardenString
import com.bitwarden.ui.platform.theme.BitwardenTheme
import com.x8bit.bitwarden.data.authenticator.group.AuthenticatorFilterChip

private const val EMPTY_CHIP_ALPHA = 0.45f

/**
 * Horizontal group chips. Selected is a terracotta fill. The others are outlined.
 * An empty group stays in the row and is drawn lighter.
 */
@Composable
internal fun AuthenticatorFilterChips(
    chips: List<AuthenticatorFilterChip>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (chips.isEmpty()) return
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp)
            .testTag("AuthenticatorFilterChips"),
    ) {
        chips.forEach { chip ->
            FilterChip(
                label = "${chipTitle(chip)} ${chip.count}",
                selected = chip.id == selectedId,
                faded = chip.count == 0 && chip.id != null && chip.id != selectedId,
                onClick = { onSelect(chip.id) },
                tag = "AuthenticatorFilterChip-${chip.id ?: "all"}",
            )
        }
        FilterChip(
            label = stringResource(BitwardenString.zh_authenticator_chip_edit),
            selected = false,
            faded = false,
            onClick = onEdit,
            tag = "AuthenticatorGroupEdit",
        )
    }
}

@Composable
private fun chipTitle(chip: AuthenticatorFilterChip): String = when (chip.id) {
    null -> stringResource(BitwardenString.zh_authenticator_filter_all)
    "" -> stringResource(BitwardenString.zh_authenticator_ungrouped)
    else -> chip.name
}

@Composable
private fun FilterChip(
    label: String,
    selected: Boolean,
    faded: Boolean,
    onClick: () -> Unit,
    tag: String,
) {
    val shape = RoundedCornerShape(12.dp)
    val background = if (selected) {
        BitwardenTheme.colorScheme.filledButton.background
    } else {
        BitwardenTheme.colorScheme.background.secondary
    }
    val foreground = if (selected) {
        BitwardenTheme.colorScheme.filledButton.foreground
    } else {
        BitwardenTheme.colorScheme.text.primary
    }
    val outline = if (selected) {
        Modifier
    } else {
        Modifier.border(1.dp, BitwardenTheme.colorScheme.stroke.border, shape)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .alpha(if (faded) EMPTY_CHIP_ALPHA else 1f)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
            .testTag(tag),
    ) {
        Text(
            text = label,
            color = foreground,
            style = BitwardenTheme.typography.labelMedium,
            modifier = Modifier
                .height(24.dp)
                .clip(shape)
                .then(outline)
                .background(background)
                .padding(horizontal = 8.dp)
                .wrapContentHeight(align = Alignment.CenterVertically),
        )
    }
}

/**
 * Bottom sheet for one code. Lists every named group except [currentGroupId].
 * A code that is already in a group also offers 移出分组. The list scrolls.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AssignGroupDialog(
    name: String,
    groups: List<Pair<String, String>>,
    currentGroupId: String?,
    onDismiss: () -> Unit,
    onAssign: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val current = currentGroupId?.takeIf { id -> groups.any { it.first == id } }
    val others = groups.filter { it.first != current }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        containerColor = BitwardenTheme.colorScheme.background.secondary,
        contentColor = BitwardenTheme.colorScheme.text.primary,
        scrimColor = BitwardenTheme.colorScheme.background.scrim,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = BitwardenTheme.colorScheme.stroke.border,
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .testTag("AuthenticatorMoveSheet"),
        ) {
            Text(
                text = stringResource(BitwardenString.zh_authenticator_move_to_group),
                style = BitwardenTheme.typography.titleMedium,
                color = BitwardenTheme.colorScheme.text.primary,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
            )
            Text(
                text = name,
                style = BitwardenTheme.typography.bodySmall,
                color = BitwardenTheme.colorScheme.text.secondary,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
            )
            MoveTargets(
                current = current,
                others = others,
                onAssign = onAssign,
                onDismiss = onDismiss,
            )
        }
    }
}

@Composable
private fun MoveTargets(
    current: String?,
    others: List<Pair<String, String>>,
    onAssign: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 12.dp),
    ) {
        if (current != null) {
            GroupChoice(
                label = stringResource(BitwardenString.zh_authenticator_leave_group),
                tag = "AuthenticatorLeaveGroup",
            ) {
                onAssign(null)
                onDismiss()
            }
            HorizontalDivider(color = BitwardenTheme.colorScheme.stroke.divider)
        }
        others.forEach { (id, label) ->
            GroupChoice(label = label, tag = "AuthenticatorMoveTarget-$id") {
                onAssign(id)
                onDismiss()
            }
        }
    }
}

@Composable
private fun GroupChoice(label: String, tag: String, onClick: () -> Unit) {
    Text(
        text = label,
        color = BitwardenTheme.colorScheme.text.primary,
        style = BitwardenTheme.typography.bodyLarge,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp)
            .testTag(tag),
    )
}

/**
 * Moves [movedId] to [targetIndex] in the flat visible list.
 */
internal fun shiftAuthenticatorRows(
    rows: List<AuthenticatorRow>,
    movedId: String,
    targetIndex: Int,
): List<AuthenticatorRow> {
    val from = rows.indexOfFirst { it.id == movedId }
    if (from < 0 || targetIndex !in rows.indices || targetIndex == from) return rows
    val moving = rows[from]
    val rest = rows.toMutableList()
    rest.removeAt(from)
    val insert = if (targetIndex > from) targetIndex - 1 else targetIndex
    rest.add(insert.coerceAtMost(rest.size), moving)
    return rest
}
