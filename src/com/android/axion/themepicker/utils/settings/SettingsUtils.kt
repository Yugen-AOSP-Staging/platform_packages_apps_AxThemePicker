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

package com.android.axion.themepicker.utils.settings

import android.app.ThemeManager
import android.app.WallpaperManager
import android.content.Context
import android.content.theming.ThemeSettings
import android.content.theming.ThemeSettingsBuilder
import android.content.theming.ThemeStyle as SystemThemeStyle
import android.graphics.Color as GraphicsColor
import android.provider.Settings
import androidx.compose.ui.graphics.Color
import com.android.axion.themepicker.data.model.ColorsSettingsData
import com.android.axion.themepicker.data.model.ThemeStyle
import com.android.axion.themepicker.utils.colors.toArgb
import com.android.systemui.monet.ColorScheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONObject

private val settingsIoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

fun getColorSettings(context: Context): JSONObject {
    return runCatching {
            val currentJson =
                Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES,
                ) ?: "{}"
            JSONObject(currentJson)
        }
        .getOrElse { JSONObject("{}") }
}

fun applyColorSettings(context: Context, json: JSONObject) {
    Settings.Secure.putString(
        context.contentResolver,
        Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES,
        json.toString(),
    )
}

/**
 * Applies color settings through the Android 17 QPR2 ThemeManager service.
 * The legacy JSON keys are kept as a fallback for devices without the theme service.
 */
fun applyColorSettings(context: Context, settings: ColorsSettingsData) {
    val themeManager = context.getSystemService(ThemeManager::class.java)
    if (themeManager != null) {
        settingsIoScope.launch {
            runCatching {
                Settings.Secure.putFloat(
                    context.contentResolver,
                    Settings.Secure.CONTRAST_LEVEL,
                    settings.contrastLevel,
                )
                themeManager.updateThemeSettings(buildThemeSettings(settings))
            }.onFailure {
                applyLegacyColorSettings(context, settings)
            }
        }
    } else {
        applyLegacyColorSettings(context, settings)
    }
}

private fun applyLegacyColorSettings(context: Context, settings: ColorsSettingsData) {
    val json = getColorSettings(context)
    if (settings.useWallpaperColors) {
        json.remove("android.theme.customization.system_palette")
        json.remove("android.theme.customization.accent_color")
        json.remove("_base_seed_color")
        json.put("android.theme.customization.color_source", "home")
    } else {
        val color = String.format("%06X", 0xFFFFFF and settings.seedColor.toArgb())
        json.put("_base_seed_color", color)
        json.put("android.theme.customization.system_palette", color)
        json.put("android.theme.customization.accent_color", color)
        json.put("android.theme.customization.color_source", "preset")
    }
    json.put("_chroma_boost", settings.chromaBoost.toDouble())
    json.put("_contrast_level", settings.contrastLevel.toDouble())
    json.put("_fidelity_enabled", settings.fidelity)
    json.put("android.theme.customization.theme_style", settings.style.systemValue)
    json.put("_applied_timestamp", System.currentTimeMillis())
    applyColorSettings(context, json)
}

private fun buildThemeSettings(settings: ColorsSettingsData): ThemeSettings {
    val selector = ThemeSettings.builder()
    val step =
        when (settings.style) {
            ThemeStyle.TONAL_SPOT -> selector.tonalSpot()
            ThemeStyle.VIBRANT -> selector.vibrant()
            ThemeStyle.EXPRESSIVE -> selector.expressive()
            ThemeStyle.SPRITZ -> selector.spritz()
            ThemeStyle.RAINBOW -> selector.rainbow()
            ThemeStyle.FRUIT_SALAD -> selector.fruitSalad()
            ThemeStyle.MONOCHROMATIC -> selector.monochromatic()
        }
    return if (settings.useWallpaperColors) {
        step.buildFromWallpaper()
    } else {
        step.buildPreset(GraphicsColor.valueOf(settings.seedColor.toArgb()))
    }
}

fun loadCurrentSettings(context: Context, defaultSeed: Color): ColorsSettingsData {
    val contrast =
        runCatching {
                Settings.Secure.getFloat(
                    context.contentResolver,
                    Settings.Secure.CONTRAST_LEVEL,
                    0f,
                )
            }
            .getOrDefault(0f)
    val themeManager = context.getSystemService(ThemeManager::class.java)
    val themeSettings =
        runCatching { themeManager?.themeSettingsOrDefault }.getOrNull()
    if (themeSettings != null) {
        val style =
            ThemeStyle.values().find { it.systemValue == systemStyleName(themeSettings.themeStyle()) }
                ?: ThemeStyle.TONAL_SPOT
        val seedColor =
            if (!themeSettings.isWallpaperSeed && themeSettings.seedColors().isNotEmpty()) {
                Color(themeSettings.seedColors()[0].toArgb())
            } else {
                defaultSeed
            }
        return ColorsSettingsData(
            seedColor = seedColor,
            style = style,
            useWallpaperColors = themeSettings.isWallpaperSeed,
            contrastLevel = contrast,
            fidelity = false,
            chromaBoost = 0f,
        )
    }

    runCatching {
            val json = getColorSettings(context)

            val colorSource = json.optString("android.theme.customization.color_source", "home")
            val useWallpaper = colorSource == "home" || colorSource == "home_wallpaper" || colorSource == "lock" || colorSource == "lock_wallpaper"

            val styleStr = json.optString("android.theme.customization.theme_style", "TONAL_SPOT")
            val style =
                ThemeStyle.values().find { it.systemValue == styleStr } ?: ThemeStyle.TONAL_SPOT

            val seedColor: Color =
                runCatching {
                        val seedColorHex = json.optString("_base_seed_color", null)
                        if (seedColorHex.isNullOrBlank()) {
                            defaultSeed
                        } else {
                            Color(GraphicsColor.parseColor("#${seedColorHex.removePrefix("#")}"))
                        }
                    }
                    .getOrElse { defaultSeed }

            val fidelity = json.optBoolean("_fidelity_enabled", false)

            val chroma = json.optDouble("_chroma_boost", 0.0).toFloat()

            return ColorsSettingsData(
                seedColor = seedColor,
                style = style,
                useWallpaperColors = useWallpaper,
                contrastLevel = contrast,
                fidelity = fidelity,
                chromaBoost = chroma,
            )
        }
        .getOrElse {
            return ColorsSettingsData(seedColor = defaultSeed, fidelity = false, contrastLevel = contrast)
        }
}

private fun systemStyleName(style: Int): String {
    return when (style) {
        SystemThemeStyle.TONAL_SPOT -> "TONAL_SPOT"
        SystemThemeStyle.VIBRANT -> "VIBRANT"
        SystemThemeStyle.EXPRESSIVE -> "EXPRESSIVE"
        SystemThemeStyle.SPRITZ -> "SPRITZ"
        SystemThemeStyle.RAINBOW -> "RAINBOW"
        SystemThemeStyle.FRUIT_SALAD -> "FRUIT_SALAD"
        SystemThemeStyle.MONOCHROMATIC -> "MONOCHROMATIC"
        else -> "TONAL_SPOT"
    }
}

fun loadWallpaperSeedColors(context: Context): List<Color> {
    return runCatching {
            val wallpaperManager = WallpaperManager.getInstance(context)
            val wallpaperColors = wallpaperManager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                ?: return emptyList()
            ColorScheme.getSeedColors(wallpaperColors).take(4).map { Color(it) }
        }
        .getOrElse { emptyList() }
}
