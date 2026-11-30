package com.x8bit.bitwarden.ui.vault.feature.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bitwarden.ui.platform.theme.BitwardenTheme

private val ChipHeight = 32.dp
private val ChipCorner = 12.dp
private val ChipSpacing = 6.dp
private val ChipRowHorizontalPadding = 12.dp
private val ChipRowVerticalPadding = 4.dp
private val ChipHorizontalPadding = 10.dp
private val ChipBorderWidth = 1.dp

/**
 * One horizontal row of vault type chips, pinned under the vault search action.
 * Selected chips use the terracotta fill. Empty types are omitted by the caller.
 */
@Composable
fun VaultTypeFilterRow(
    counts: List<Pair<VaultTypeFilter, Int>>,
    selected: VaultTypeFilter,
    onSelect: (VaultTypeFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val allCount = counts.sumOf { it.second }
    Row(
        horizontalArrangement = Arrangement.spacedBy(ChipSpacing),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .horizontalScroll(state = rememberScrollState())
            .padding(horizontal = ChipRowHorizontalPadding, vertical = ChipRowVerticalPadding)
            .testTag(tag = "VaultTypeChips"),
    ) {
        VaultTypeChip(
            label = "${stringResource(id = VaultTypeFilter.ALL.labelRes)} $allCount",
            selected = selected == VaultTypeFilter.ALL,
            onClick = { onSelect(VaultTypeFilter.ALL) },
            tag = "VaultTypeChip-all",
        )
        counts.forEach { (filter, count) ->
            VaultTypeChip(
                label = "${stringResource(id = filter.labelRes)} $count",
                selected = selected == filter,
                onClick = { onSelect(filter) },
                tag = "VaultTypeChip-${filter.storageValue}",
            )
        }
    }
}

@Composable
private fun VaultTypeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
) {
    val shape = RoundedCornerShape(size = ChipCorner)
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
    val border = if (selected) {
        BitwardenTheme.colorScheme.filledButton.background
    } else {
        BitwardenTheme.colorScheme.stroke.border
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(height = ChipHeight)
            .clip(shape = shape)
            .background(color = background)
            .border(width = ChipBorderWidth, color = border, shape = shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = ChipHorizontalPadding)
            .testTag(tag = tag),
    ) {
        Text(
            text = label,
            color = foreground,
            style = BitwardenTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
