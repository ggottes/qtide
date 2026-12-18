package com.qtide.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.qtide.app.R
import com.qtide.app.data.InstalledTarget
import com.qtide.app.data.TargetApp

/**
 * Bottom sheet for choosing which target apps Qtide prepares links for. Installed apps are
 * listed first with their real icon; missing ones stay selectable under "Not installed". Shared
 * by the Home/Settings shortcut and the onboarding target step.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TargetPickerSheet(
    installed: Map<TargetApp, InstalledTarget?>,
    initialSelected: Set<TargetApp>,
    onRescan: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (Set<TargetApp>) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selected by remember(initialSelected) { mutableStateOf(initialSelected) }
    val installedTargets = TargetApp.entries.filter { installed[it] != null }
    val missingTargets = TargetApp.entries.filter { installed[it] == null }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.targets_sheet_title),
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = stringResource(R.string.targets_sheet_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (installedTargets.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.targets_installed_section),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp),
                )
                for (target in installedTargets) {
                    TargetSelectRow(
                        target = target,
                        installed = installed[target],
                        checked = target in selected,
                        onCheckedChange = { checked ->
                            selected = if (checked) selected + target else selected - target
                        },
                    )
                }
            }
            if (missingTargets.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.targets_missing_section),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
                for (target in missingTargets) {
                    TargetSelectRow(
                        target = target,
                        installed = null,
                        checked = target in selected,
                        onCheckedChange = { checked ->
                            selected = if (checked) selected + target else selected - target
                        },
                    )
                }
            }
            TextButton(onClick = onRescan) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.targets_rescan))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.cancel)) }
                Button(
                    onClick = { onSave(selected) },
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.targets_save)) }
            }
        }
    }
}

@Composable
fun TargetSelectRow(
    target: TargetApp,
    installed: InstalledTarget?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    highlightSelected: Boolean = false,
    showSupporting: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val glyph = BrandGlyph.of(target)
    val bitmap = remember(installed?.packageName) {
        runCatching { installed?.icon?.toBitmap(96, 96)?.asImageBitmap() }.getOrNull()
    }
    val selected = highlightSelected && checked
    val container by animateColorAsState(
        targetValue = if (selected) scheme.primaryContainer else Color.Transparent,
        animationSpec = tween(220),
        label = "targetRowContainer",
    )
    val titleColor by animateColorAsState(
        targetValue = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
        animationSpec = tween(220),
        label = "targetRowTitle",
    )
    val supportColor by animateColorAsState(
        targetValue = if (selected) scheme.onPrimaryContainer.copy(alpha = 0.8f) else scheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "targetRowSupport",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(container)
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = onCheckedChange,
            )
            .padding(horizontal = if (highlightSelected) 12.dp else 0.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier
                    .size(44.dp)
                    .clip(MaterialTheme.shapes.medium),
            )
        } else {
            BrandTile(glyph = glyph, size = 44.dp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = installed?.label ?: target.label,
                style = MaterialTheme.typography.titleMedium,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (showSupporting) {
                Text(
                    text = if (installed != null) {
                        installed.packageName
                    } else {
                        stringResource(R.string.target_not_installed_note)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = supportColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            colors = if (selected) {
                CheckboxDefaults.colors(
                    checkedColor = scheme.onPrimaryContainer,
                    checkmarkColor = scheme.primaryContainer,
                )
            } else {
                CheckboxDefaults.colors()
            },
        )
    }
}
