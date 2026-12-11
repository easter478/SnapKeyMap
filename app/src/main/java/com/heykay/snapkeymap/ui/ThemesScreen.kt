package com.heykay.snapkeymap.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.heykay.snapkeymap.SnapEngine
import com.heykay.snapkeymap.ThemeColors
import com.heykay.snapkeymap.ThemeMode

/** Colour tiles in each row of the Colours grid. */
private const val TILES_PER_ROW = 2

@Composable
fun ThemesScreen(onDone: () -> Unit) {
    val config by SnapEngine.store.config.collectAsStateWithLifecycle()
    val dark = resolveDark(config.theme)
    val selectedColors = shownThemeColors(config.themeColors, Build.VERSION.SDK_INT)
    SnapScaffold(title = "Themes", onBack = onDone) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding)
                .padding(horizontal = 16.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionHeader("Mode")
            ThemeModePicker(
                selected = config.theme,
                onSelect = { mode -> SnapEngine.store.update { it.copy(theme = mode) } },
            )
            SectionHeader("Colours")
            ThemeColorsGrid(
                options = availableThemeColors,
                selected = selectedColors,
                schemeFor = { themeColorScheme(it, dark, config.pureBlack) },
                onSelect = { colors -> SnapEngine.store.update { it.copy(themeColors = colors) } },
            )
            SectionHeader("Dark mode")
            SettingsCard {
                ListItem(
                    modifier = Modifier.toggleable(
                        value = config.pureBlack,
                        enabled = dark,
                        role = Role.Switch,
                        onValueChange = { on -> SnapEngine.store.update { it.copy(pureBlack = on) } },
                    ),
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text("Pure black (AMOLED)") },
                    supportingContent = {
                        Text(if (dark) "Black background in dark mode." else "Only applies in dark mode.")
                    },
                    trailingContent = { Switch(checked = config.pureBlack, onCheckedChange = null, enabled = dark) },
                )
            }
        }
    }
}

/** System default, Light and Dark as one segmented row. */
@Composable
fun ThemeModePicker(selected: ThemeMode, onSelect: (ThemeMode) -> Unit, modifier: Modifier = Modifier) {
    val modes = ThemeMode.entries
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        modes.forEachIndexed { index, mode ->
            SegmentedButton(
                selected = mode == selected,
                onClick = { onSelect(mode) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                icon = {
                    SegmentedButtonDefaults.Icon(active = mode == selected) {
                        Icon(mode.icon, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                },
                label = { Text(if (mode == ThemeMode.SYSTEM) "System" else mode.label, maxLines = 1) },
            )
        }
    }
}

/** Every colour choice as a tile with a small preview of the app in those colours. */
@Composable
fun ThemeColorsGrid(
    options: List<ThemeColors>,
    selected: ThemeColors,
    schemeFor: @Composable (ThemeColors) -> ColorScheme,
    onSelect: (ThemeColors) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        options.chunked(TILES_PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { colors ->
                    ThemeColorTile(
                        label = colors.label,
                        note = if (colors == ThemeColors.WALLPAPER) "Follows your phone's system colours" else null,
                        scheme = schemeFor(colors),
                        selected = colors == selected,
                        onClick = { onSelect(colors) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(TILES_PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ThemeColorTile(
    label: String,
    note: String?,
    scheme: ColorScheme,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    val current = MaterialTheme.colorScheme
    Column(
        modifier
            .clip(shape)
            .border(if (selected) 2.dp else 1.dp, if (selected) current.primary else current.outlineVariant, shape)
            .background(current.surfaceContainerLow)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(8.dp),
    ) {
        ThemePreview(scheme)
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = current.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        if (note != null) {
            Text(
                note,
                style = MaterialTheme.typography.bodySmall,
                color = current.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp),
            )
        }
    }
}

/** A small sketch of the Home screen, with a title, a status card and buttons, drawn in [scheme]. */
@Composable
private fun ThemePreview(scheme: ColorScheme) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier.fillMaxWidth().height(96.dp).clip(shape).border(1.dp, scheme.outlineVariant, shape)
            .background(scheme.surface).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).background(scheme.primary, CircleShape))
            Spacer(Modifier.width(6.dp))
            Box(Modifier.width(44.dp).height(6.dp).background(scheme.onSurface.copy(alpha = 0.7f), CircleShape))
        }
        Column(
            Modifier.fillMaxWidth().weight(1f).background(scheme.primaryContainer, RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(Modifier.fillMaxWidth(0.7f).height(5.dp).background(scheme.onPrimaryContainer, CircleShape))
            Box(
                Modifier.fillMaxWidth(0.45f).height(5.dp)
                    .background(scheme.onPrimaryContainer.copy(alpha = 0.6f), CircleShape),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(36.dp).height(14.dp).background(scheme.primary, CircleShape))
            Box(Modifier.width(28.dp).height(14.dp).background(scheme.secondaryContainer, CircleShape))
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(14.dp).background(scheme.tertiary, CircleShape))
        }
    }
}
