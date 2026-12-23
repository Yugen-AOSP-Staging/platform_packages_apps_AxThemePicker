/*
 * Copyright (C) 2025-2026 AxionOS
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.axion.themepicker.ui.icons

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.android.axion.compose.color.AxColorSwatch
import com.android.axion.compose.color.AxCustomColorSwatch
import com.android.axion.compose.color.AxSplitColorSwatch
import com.android.axion.compose.color.ColorPickerDialog
import com.android.axion.compose.scaffold.AxionScaffold
import com.android.axion.iconloader.ThemedIconSettings
import com.android.axion.themepicker.R
import com.android.axion.themepicker.viewmodel.MainScreenViewModel

private val ICON_COLOR_PALETTE = listOf(
    0xFFFFFFFF.toInt(),
    0xFF000000.toInt(),
    0xFFFF453A.toInt(),
    0xFFFF9F0A.toInt(),
    0xFFFFD60A.toInt(),
    0xFF34C759.toInt(),
    0xFF0A84FF.toInt(),
    0xFF5856D6.toInt(),
    0xFFBF5AF2.toInt(),
)

private enum class ColorTarget { BACKGROUND, FOREGROUND }

@Composable
fun ThemedIconsScreen(mainScreenViewModel: MainScreenViewModel) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme

    var enabled by remember {
        mutableStateOf(ThemedIconSettings.isThemedIconsEnabled(context))
    }
    var backgroundSource by remember {
        mutableStateOf(ThemedIconSettings.getBackgroundColorSource(context))
    }
    var foregroundSource by remember {
        mutableStateOf(ThemedIconSettings.getForegroundColorSource(context))
    }
    var backgroundColor by remember {
        mutableIntStateOf(ThemedIconSettings.getBackgroundColor(context))
    }
    var foregroundColor by remember {
        mutableIntStateOf(ThemedIconSettings.getForegroundColor(context))
    }
    var iconScale by remember {
        mutableIntStateOf(ThemedIconSettings.getIconScale(context))
    }
    var scaleSlider by remember { mutableFloatStateOf(iconScale.toFloat()) }
    var colorTarget by remember { mutableStateOf<ColorTarget?>(null) }

    val backgroundPresets = rememberThemedIconBackgroundPresets(context)
    val foregroundPresets = rememberThemedIconForegroundPresets(context)

    fun writeInt(key: String, value: Int) {
        Settings.Secure.putInt(context.contentResolver, key, value)
    }

    fun writeString(key: String, value: String) {
        Settings.Secure.putString(context.contentResolver, key, value)
    }

    fun updateBackgroundSource(source: String) {
        backgroundSource = source
        writeString(ThemedIconSettings.KEY_BACKGROUND_COLOR_SOURCE, source)
    }

    fun updateForegroundSource(source: String) {
        foregroundSource = source
        writeString(ThemedIconSettings.KEY_FOREGROUND_COLOR_SOURCE, source)
    }

    fun updateBackgroundColor(argb: Int) {
        backgroundColor = argb
        writeInt(ThemedIconSettings.KEY_BACKGROUND_COLOR, argb)
        updateBackgroundSource(ThemedIconSettings.COLOR_PRESET_CUSTOM)
    }

    fun updateForegroundColor(argb: Int) {
        foregroundColor = argb
        writeInt(ThemedIconSettings.KEY_FOREGROUND_COLOR, argb)
        updateForegroundSource(ThemedIconSettings.COLOR_PRESET_CUSTOM)
    }

    colorTarget?.let { target ->
        ColorPickerDialog(
            initialColor = Color(if (target == ColorTarget.BACKGROUND) backgroundColor else foregroundColor),
            title = stringResource(
                if (target == ColorTarget.BACKGROUND) R.string.themed_icon_background_title
                else R.string.themed_icon_foreground_title
            ),
            onDismiss = { colorTarget = null },
            onColorSelected = { color ->
                if (target == ColorTarget.BACKGROUND) {
                    updateBackgroundColor(color.toArgb())
                } else {
                    updateForegroundColor(color.toArgb())
                }
                colorTarget = null
            },
        )
    }

    AxionScaffold(
        title = stringResource(R.string.themed_icons_title),
        onBackClick = { mainScreenViewModel.goBack() },
        modifier = Modifier.background(colors.background),
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(paddingValues)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ThemedIconPreview(
                enabled = enabled,
                backgroundColor = backgroundColor,
                foregroundColor = foregroundColor,
                scalePercent = scaleSlider.toInt(),
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = colors.surfaceBright),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.themed_icons_enabled_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(R.string.themed_icons_enabled_summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { checked ->
                            enabled = checked
                            writeInt(ThemedIconSettings.KEY_THEMED_ICONS, if (checked) 1 else 0)
                        },
                    )
                }
            }

            ThemedIconColorCard(
                title = stringResource(R.string.themed_icon_background_title),
                source = backgroundSource,
                selectedColor = backgroundColor,
                presets = backgroundPresets,
                onPresetSelected = ::updateBackgroundSource,
                onColorSelected = ::updateBackgroundColor,
                onCustomClick = { colorTarget = ColorTarget.BACKGROUND },
            )

            ThemedIconColorCard(
                title = stringResource(R.string.themed_icon_foreground_title),
                source = foregroundSource,
                selectedColor = foregroundColor,
                presets = foregroundPresets,
                onPresetSelected = ::updateForegroundSource,
                onColorSelected = ::updateForegroundColor,
                onCustomClick = { colorTarget = ColorTarget.FOREGROUND },
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = colors.surfaceBright),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.themed_icon_size_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(R.string.themed_icon_size_percent, iconScale),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primary,
                        )
                    }
                    Slider(
                        value = scaleSlider,
                        onValueChange = { value -> scaleSlider = value },
                        onValueChangeFinished = {
                            iconScale = scaleSlider.toInt()
                            writeInt(ThemedIconSettings.KEY_ICON_SCALE, iconScale)
                        },
                        valueRange = ThemedIconSettings.MIN_ICON_SCALE.toFloat()..
                            ThemedIconSettings.MAX_ICON_SCALE.toFloat(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemedIconPreview(
    enabled: Boolean,
    backgroundColor: Int,
    foregroundColor: Int,
    scalePercent: Int,
) {
    val colors = MaterialTheme.colorScheme
    val previewIcons = listOf(
        Icons.Filled.Phone,
        Icons.Filled.Email,
        Icons.Filled.CameraAlt,
        Icons.Filled.Settings,
    )
    val effectiveBackground = if (enabled) Color(backgroundColor) else colors.primaryContainer
    val effectiveForeground = if (enabled) Color(foregroundColor) else colors.onPrimaryContainer
    val iconSize = (40f * scalePercent / 100f).dp

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceBright),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.themed_icons_preview_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                previewIcons.forEach { icon ->
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(effectiveBackground),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = effectiveForeground,
                            modifier = Modifier.size(iconSize),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemedIconColorCard(
    title: String,
    source: String,
    selectedColor: Int,
    presets: List<ThemedIconColorOption>,
    onPresetSelected: (String) -> Unit,
    onColorSelected: (Int) -> Unit,
    onCustomClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val hasPaletteSelection = source == ThemedIconSettings.COLOR_PRESET_CUSTOM &&
        ICON_COLOR_PALETTE.any { it == selectedColor }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceBright),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(presets, key = { it.source }) { preset ->
                    AxSplitColorSwatch(
                        label = preset.label,
                        lightColor = Color(preset.lightColor),
                        darkColor = Color(preset.darkColor),
                        selected = source == preset.source,
                        onClick = { onPresetSelected(preset.source) },
                    )
                }
                items(ICON_COLOR_PALETTE) { color ->
                    AxColorSwatch(
                        color = Color(color),
                        selected = source == ThemedIconSettings.COLOR_PRESET_CUSTOM &&
                            color == selectedColor,
                        onClick = { onColorSelected(color) },
                    )
                }
                item {
                    AxCustomColorSwatch(
                        color = if (source == ThemedIconSettings.COLOR_PRESET_CUSTOM &&
                            !hasPaletteSelection
                        ) {
                            Color(selectedColor)
                        } else {
                            null
                        },
                        selected = source == ThemedIconSettings.COLOR_PRESET_CUSTOM &&
                            !hasPaletteSelection,
                        onClick = onCustomClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberThemedIconBackgroundPresets(context: Context): List<ThemedIconColorOption> =
    remember(context) {
        listOf(
            ThemedIconColorOption(
                ThemedIconSettings.COLOR_PRESET_AXICONS,
                context.getString(R.string.themed_icon_color_preset_axicons),
                ThemedIconSettings.getAxBackgroundColor(context, false),
                ThemedIconSettings.getAxBackgroundColor(context, true),
            ),
            ThemedIconColorOption(
                ThemedIconSettings.COLOR_PRESET_AOSP,
                context.getString(R.string.themed_icon_color_preset_aosp),
                ThemedIconSettings.getAospBackgroundColor(context, false),
                ThemedIconSettings.getAospBackgroundColor(context, true),
            ),
        )
    }

@Composable
private fun rememberThemedIconForegroundPresets(context: Context): List<ThemedIconColorOption> =
    remember(context) {
        listOf(
            ThemedIconColorOption(
                ThemedIconSettings.COLOR_PRESET_AXICONS,
                context.getString(R.string.themed_icon_color_preset_axicons),
                ThemedIconSettings.getAxForegroundColor(context, false),
                ThemedIconSettings.getAxForegroundColor(context, true),
            ),
            ThemedIconColorOption(
                ThemedIconSettings.COLOR_PRESET_AOSP,
                context.getString(R.string.themed_icon_color_preset_aosp),
                ThemedIconSettings.getAospForegroundColor(context, false),
                ThemedIconSettings.getAospForegroundColor(context, true),
            ),
        )
    }

private data class ThemedIconColorOption(
    val source: String,
    val label: String,
    val lightColor: Int,
    val darkColor: Int,
)
