package com.qtide.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.qtide.app.data.TargetApp

/**
 * Single-select target app selector built from M3 [ButtonGroup] items: a two-column grid
 * (2 targets = one row, 3 targets = 2 + 1) that fits a 360 dp screen without horizontal
 * scrolling. The checked item uses the tonal toggle style.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TargetSelector(
    targets: List<TargetApp>,
    selected: TargetApp,
    onSelect: (TargetApp) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        targets.chunked(2).forEach { rowTargets ->
            if (rowTargets.size == 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TargetGroup(
                        targets = rowTargets,
                        selected = selected,
                        onSelect = onSelect,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.weight(1f))
                }
            } else {
                TargetGroup(
                    targets = rowTargets,
                    selected = selected,
                    onSelect = onSelect,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TargetGroup(
    targets: List<TargetApp>,
    selected: TargetApp,
    onSelect: (TargetApp) -> Unit,
    modifier: Modifier = Modifier,
) {
    ButtonGroup(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (target in targets) {
            val glyph = BrandGlyph.of(target)
            toggleableItem(
                checked = selected == target,
                label = target.label,
                onCheckedChange = { checked -> if (checked) onSelect(target) },
                icon = {
                    Icon(
                        painter = painterResource(glyph.iconRes),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                },
                weight = 1f,
            )
        }
    }
}
