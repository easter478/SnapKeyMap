package com.heykay.snapkeymap.ui

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.heykay.snapkeymap.CardStyle
import com.heykay.snapkeymap.ShapeStyle
import com.heykay.snapkeymap.SnapEngine
import com.heykay.snapkeymap.ThemeColors
import com.heykay.snapkeymap.ThemeFont
import com.heykay.snapkeymap.ThemeMode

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
            SectionHeader("Preview")
            ThemePreview()

            SectionHeader("Mode")
            SettingsCard(Modifier.selectableGroup()) {
                ThemeMode.entries.forEachIndexed { index, mode ->
                    if (index > 0) HorizontalDivider()
                    ChoiceRow(
                        title = mode.label,
                        selected = mode == config.theme,
                        leading = { Icon(mode.icon, contentDescription = null) },
                    ) { SnapEngine.store.update { it.copy(theme = mode) } }
                }
            }

            SectionHeader("Colours")
            SettingsCard(Modifier.selectableGroup()) {
                availableThemeColors.forEachIndexed { index, colors ->
                    if (index > 0) HorizontalDivider()
                    val scheme = themeColorScheme(colors, dark, config.pureBlack)
                    ChoiceRow(
                        title = colors.label,
                        subtitle = if (colors == ThemeColors.WALLPAPER) "Follows your phone's system colours" else null,
                        selected = colors == selectedColors,
                        leading = {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(scheme.primary, scheme.secondaryContainer, scheme.tertiary).forEach {
                                    Box(
                                        Modifier.size(24.dp).border(1.dp, scheme.outlineVariant, CircleShape)
                                            .padding(1.dp).background(it, CircleShape),
                                    )
                                }
                            }
                        },
                    ) { SnapEngine.store.update { it.copy(themeColors = colors) } }
                }
            }

            SectionHeader("Button and corner shape")
            SettingsCard(Modifier.selectableGroup()) {
                ShapeStyle.entries.forEachIndexed { index, style ->
                    if (index > 0) HorizontalDivider()
                    ChoiceRow(
                        title = style.label,
                        subtitle = style.description,
                        selected = style == config.shapeStyle,
                        leading = { ShapeSwatch(style) },
                    ) { SnapEngine.store.update { it.copy(shapeStyle = style) } }
                }
            }

            SectionHeader("Cards")
            SettingsCard(Modifier.selectableGroup()) {
                CardStyle.entries.forEachIndexed { index, style ->
                    if (index > 0) HorizontalDivider()
                    ChoiceRow(
                        title = style.label,
                        subtitle = when (style) {
                            CardStyle.FILLED -> "Tinted cards"
                            CardStyle.OUTLINED -> "A thin line, the page shows through"
                            CardStyle.ELEVATED -> "Tinted cards with a soft shadow"
                        },
                        selected = style == config.cardStyle,
                        leading = { CardSwatch(style) },
                    ) { SnapEngine.store.update { it.copy(cardStyle = style) } }
                }
            }

            SectionHeader("Font")
            SettingsCard(Modifier.selectableGroup()) {
                ThemeFont.entries.forEachIndexed { index, font ->
                    if (index > 0) HorizontalDivider()
                    ChoiceRow(
                        title = font.label,
                        selected = font == config.themeFont,
                        leading = {
                            Text(
                                "Aa",
                                style = MaterialTheme.typography.titleLarge,
                                fontFamily = when (font) {
                                    ThemeFont.SYSTEM -> FontFamily.Default
                                    ThemeFont.SERIF -> FontFamily.Serif
                                    ThemeFont.MONO -> FontFamily.Monospace
                                },
                                modifier = Modifier.width(40.dp).clearAndSetSemantics { },
                            )
                        },
                    ) { SnapEngine.store.update { it.copy(themeFont = font) } }
                }
            }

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

@Composable
private fun ChoiceRow(
    title: String,
    selected: Boolean,
    subtitle: String? = null,
    leading: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    ListItem(
        modifier = Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        headlineContent = { Text(title) },
        supportingContent = subtitle?.let { { Text(it) } },
        leadingContent = leading,
        trailingContent = { RadioButton(selected = selected, onClick = null) },
    )
}

/** A small button in [style]'s shape, drawn with the current colours. */
@Composable
private fun ShapeSwatch(style: ShapeStyle) {
    Surface(
        shape = buttonShape(style),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(width = 48.dp, height = 24.dp),
    ) {}
}

@Composable
private fun CardSwatch(style: CardStyle) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.small,
        color = when (style) {
            CardStyle.OUTLINED -> colors.surface
            else -> colors.surfaceContainerHigh
        },
        border = if (style == CardStyle.OUTLINED) BorderStroke(1.dp, colors.outline) else null,
        shadowElevation = if (style == CardStyle.ELEVATED) 3.dp else 0.dp,
        modifier = Modifier.size(width = 40.dp, height = 28.dp),
    ) {}
}

/** Shows the chosen colours, shapes, cards and font together, so a change is visible at once. */
@Composable
private fun ThemePreview() {
    NoteCard(
        icon = Icons.Rounded.FlashlightOn,
        title = "Press",
        body = "Flashlight on / off",
        container = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.clearAndSetSemantics { },
    )
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp).clearAndSetSemantics { },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(onClick = {}, modifier = Modifier.weight(1f)) { Text("Save") }
        FilledTonalButton(onClick = {}, modifier = Modifier.weight(1f)) { Text("Try") }
        OutlinedButton(onClick = {}, modifier = Modifier.weight(1f)) { Text("Cancel") }
    }
    Box(Modifier.height(4.dp))
}
