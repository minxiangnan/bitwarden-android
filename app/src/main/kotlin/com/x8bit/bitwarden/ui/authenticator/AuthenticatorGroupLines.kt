package com.x8bit.bitwarden.ui.authenticator

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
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
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp)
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
    val shape = RoundedCornerShape(20.dp)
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
    Text(
        text = label,
        color = foreground,
        style = BitwardenTheme.typography.labelLarge,
        modifier = Modifier
            .alpha(if (faded) EMPTY_CHIP_ALPHA else 1f)
            .clip(shape)
            .then(outline)
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(tag),
    )
}

/**
 * Picks 未分组 or a named group for one code.
 */
@Composable
internal fun AssignGroupDialog(
    name: String,
    groups: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    onAssign: (String?) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(BitwardenTheme.colorScheme.background.secondary)
                .padding(8.dp),
        ) {
            Text(
                text = name,
                style = BitwardenTheme.typography.titleSmall,
                color = BitwardenTheme.colorScheme.text.primary,
                modifier = Modifier.padding(12.dp),
            )
            GroupChoice(stringResource(BitwardenString.zh_authenticator_ungrouped)) {
                onAssign(null)
                onDismiss()
            }
            groups.forEach { (id, label) ->
                GroupChoice(label) {
                    onAssign(id)
                    onDismiss()
                }
            }
        }
    }
}

@Composable
private fun GroupChoice(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        color = BitwardenTheme.colorScheme.text.primary,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(12.dp),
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
