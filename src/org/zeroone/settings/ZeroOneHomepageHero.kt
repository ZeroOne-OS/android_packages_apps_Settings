/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.settings

import android.app.settings.SettingsEnums
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.content.res.ThemeEngine
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.drawable.Drawable
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.os.SystemProperties
import android.provider.Settings
import android.text.format.Formatter
import android.util.TypedValue
import android.view.Display
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.android.settings.R
import com.android.settings.core.SubSettingLauncher
import com.android.settings.deviceinfo.aboutphone.AboutDevice
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.ConnectedNavRow
import org.zeroone.support.expressive.CookieIconBadge
import org.zeroone.support.expressive.ExpressiveChip
import org.zeroone.support.expressive.ExpressiveSwitch
import org.zeroone.support.expressive.ExpressiveTone
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.IconBadgeShape
import org.zeroone.support.expressive.KEY_ICON_BADGE_SHAPE
import org.zeroone.support.expressive.LocalIconBadgeShape
import org.zeroone.support.expressive.ZeroOneExpressiveTheme
import org.zeroone.support.expressive.rememberExpressiveCardShape
import org.zeroone.support.expressive.rememberHaptic
import org.zeroone.support.expressive.TonePair
import org.zeroone.support.expressive.rememberTonePair

private const val PROP_ZEROONE_VERSION = "ro.zeroone.version"

private const val KEY_HOME_LAYOUT = "zeroone_settings_home_layout"
private const val KEY_SHOW_HERO = "zeroone_settings_show_hero"
private const val KEY_SHOW_HUB = "zeroone_settings_show_hub"
private const val KEY_BENTO_COLUMNS = "zeroone_settings_bento_columns"
private const val KEY_BENTO_HIDDEN = "zeroone_settings_bento_hidden"
private const val KEY_CARD_SIZE = "zeroone_settings_card_size"
private const val KEY_BENTO_WIDE = "zeroone_settings_bento_wide"
private const val KEY_BENTO_ORDER = "zeroone_settings_bento_order"
private const val KEY_CARD_COLOR_MODE = "zeroone_settings_card_color_mode"
private const val KEY_CARD_CUSTOM_COLORS = "zeroone_settings_card_custom_colors"
private const val KEY_THEME_ENGINE_DATA = "theme_engine_data"

private const val LAYOUT_BENTO_FULL = 0
private const val LAYOUT_BENTO_COMPACT = 1
private const val LAYOUT_LIST = 2
// ATHENA: header card + grouped top-level entries (AthenaHomepage.kt). Default style.
private const val LAYOUT_ATHENA = 3

private fun isBentoLayout(mode: Int) = mode == LAYOUT_BENTO_FULL || mode == LAYOUT_BENTO_COMPACT

private const val CARD_SIZE_COMPACT = 0
private const val CARD_SIZE_MEDIUM = 1
private const val CARD_SIZE_LARGE = 2

private const val COLOR_MODE_DYNAMIC = 0
private const val COLOR_MODE_MONET = 1
private const val COLOR_MODE_NEUTRAL = 2
private const val COLOR_MODE_CUSTOM = 3

private const val GLOBAL_COLOR_KEY = "__global__"

private val CARD_CUSTOM_SWATCHES = listOf(
    0xFF3959D6, // Cobalt
    0xFF0A84FF, // Ocean
    0xFF00A896, // Teal
    0xFF2E7D32, // Emerald
    0xFF7B4DFF, // Violet
    0xFFD81B60, // Berry
    0xFFE65100, // Coral
    0xFFF9A825, // Amber
    0xFFE53935, // Crimson
    0xFF546E7A, // Slate
).map { it.toInt() }

private data class HomeLayoutConfig(
    val layoutMode: Int = LAYOUT_ATHENA,
    val showHero: Boolean = true,
    val showHub: Boolean = true,
    val columnsOverride: Int = 0,
    val hiddenBentoKeys: Set<String> = emptySet(),
    val cardSize: Int = CARD_SIZE_MEDIUM,
    val wideBentoKeys: Set<String> = emptySet(),
    val bentoOrder: List<String> = emptyList(),
    val colorMode: Int = COLOR_MODE_DYNAMIC,
    val customColors: Map<String, Int> = emptyMap(),
)

private fun parseColorMap(raw: String): Map<String, Int> {
    if (raw.isBlank()) return emptyMap()
    val out = LinkedHashMap<String, Int>()
    raw.split(',').forEach { entry ->
        val eq = entry.indexOf('=')
        if (eq > 0 && eq < entry.length - 1) {
            val k = entry.substring(0, eq).trim()
            val v = entry.substring(eq + 1).trim().removePrefix("#").toLongOrNull(16)
            if (k.isNotEmpty() && v != null) {
                out[k] = (0xFF000000L or (v and 0xFFFFFFL)).toInt()
            }
        }
    }
    return out
}

private fun serializeColorMap(map: Map<String, Int>): String =
    map.entries.joinToString(",") { (k, argb) -> "$k=${String.format(Locale.US, "%06X", argb and 0xFFFFFF)}" }

private fun readHomeLayoutConfig(context: Context): HomeLayoutConfig {
    val cr = context.contentResolver
    val mode = runCatching { Settings.System.getInt(cr, KEY_HOME_LAYOUT, LAYOUT_ATHENA) }
        .getOrDefault(LAYOUT_ATHENA).coerceIn(LAYOUT_BENTO_FULL, LAYOUT_ATHENA)
    val showHero = runCatching { Settings.System.getInt(cr, KEY_SHOW_HERO, 1) != 0 }.getOrDefault(true)
    val showHub = runCatching { Settings.System.getInt(cr, KEY_SHOW_HUB, 1) != 0 }.getOrDefault(true)
    val cols = runCatching { Settings.System.getInt(cr, KEY_BENTO_COLUMNS, 0) }.getOrDefault(0)
    val hidden = runCatching { Settings.System.getString(cr, KEY_BENTO_HIDDEN).orEmpty() }
        .getOrDefault("")
        .split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toSet()
    val cardSize = runCatching { Settings.System.getInt(cr, KEY_CARD_SIZE, CARD_SIZE_MEDIUM) }
        .getOrDefault(CARD_SIZE_MEDIUM).coerceIn(CARD_SIZE_COMPACT, CARD_SIZE_LARGE)
    val wide = runCatching { Settings.System.getString(cr, KEY_BENTO_WIDE).orEmpty() }
        .getOrDefault("")
        .split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toSet()
    val order = runCatching { Settings.System.getString(cr, KEY_BENTO_ORDER).orEmpty() }
        .getOrDefault("")
        .split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    val colorMode = runCatching { Settings.System.getInt(cr, KEY_CARD_COLOR_MODE, COLOR_MODE_DYNAMIC) }
        .getOrDefault(COLOR_MODE_DYNAMIC).coerceIn(COLOR_MODE_DYNAMIC, COLOR_MODE_CUSTOM)
    val customColors = parseColorMap(
        runCatching { Settings.System.getString(cr, KEY_CARD_CUSTOM_COLORS).orEmpty() }.getOrDefault(""),
    )
    return HomeLayoutConfig(
        layoutMode = mode,
        showHero = showHero,
        showHub = showHub,
        columnsOverride = cols,
        hiddenBentoKeys = hidden,
        cardSize = cardSize,
        wideBentoKeys = wide,
        bentoOrder = order,
        colorMode = colorMode,
        customColors = customColors,
    )
}

private fun saveHomeLayoutConfig(context: Context, cfg: HomeLayoutConfig) {
    val cr = context.contentResolver
    runCatching {
        Settings.System.putInt(cr, KEY_HOME_LAYOUT, cfg.layoutMode)
        Settings.System.putInt(cr, KEY_SHOW_HERO, if (cfg.showHero) 1 else 0)
        Settings.System.putInt(cr, KEY_SHOW_HUB, if (cfg.showHub) 1 else 0)
        Settings.System.putInt(cr, KEY_BENTO_COLUMNS, cfg.columnsOverride)
        Settings.System.putString(cr, KEY_BENTO_HIDDEN, cfg.hiddenBentoKeys.joinToString(","))
        Settings.System.putInt(cr, KEY_CARD_SIZE, cfg.cardSize)
        Settings.System.putString(cr, KEY_BENTO_WIDE, cfg.wideBentoKeys.joinToString(","))
        Settings.System.putString(cr, KEY_BENTO_ORDER, cfg.bentoOrder.joinToString(","))
        Settings.System.putInt(cr, KEY_CARD_COLOR_MODE, cfg.colorMode)
        Settings.System.putString(cr, KEY_CARD_CUSTOM_COLORS, serializeColorMap(cfg.customColors))
    }
}

private data class HomeTelemetry(
    val deviceName: String,
    val zeroOneVersion: String,
    val androidVersion: String,
    val patchLabel: String,
    val batteryPct: Int,
    val batteryCharging: Boolean,
    val storageUsedLabel: String,
    val refreshRateHz: Int,
    val isDarkMode: Boolean,
)

private data class BentoCategorySpec(
    val prefKeys: List<String>,
    val titleOverrideRes: Int? = null,
    val icon: ImageVector,
    val themedDrawables: List<String> = emptyList(),
    val tone: ExpressiveTone,
    val lobes: Int,
    val fallbackSummary: (Context, HomeTelemetry) -> String,
)

private val PRIMARY_CATEGORIES = listOf(
    BentoCategorySpec(
        prefKeys = listOf("top_level_network"),
        icon = Icons.Rounded.Wifi,
        themedDrawables = listOf("ic_settings_wireless", "ic_network_cell", "ic_wifi_signal_4"),
        tone = ExpressiveTone.PRIMARY,
        lobes = 8,
        fallbackSummary = { ctx, _ -> ctx.getString(R.string.network_dashboard_summary_no_mobile) },
    ),
    BentoCategorySpec(
        prefKeys = listOf("top_level_connected_devices"),
        icon = Icons.Rounded.DevicesOther,
        themedDrawables = listOf("ic_devices_other", "ic_devices_other_32dp", "ic_settings_bluetooth"),
        tone = ExpressiveTone.TEAL,
        lobes = 6,
        fallbackSummary = { ctx, _ -> ctx.getString(R.string.connected_devices_dashboard_default_summary) },
    ),
    BentoCategorySpec(
        prefKeys = listOf("top_level_display"),
        titleOverrideRes = R.string.zeroone_cat_display_style,
        icon = Icons.Rounded.Palette,
        themedDrawables = listOf("ic_settings_display", "ic_homepage_display"),
        tone = ExpressiveTone.TERTIARY,
        lobes = 10,
        fallbackSummary = { ctx, t ->
            ctx.getString(
                if (t.isDarkMode) R.string.zeroone_home_tile_display_dark
                else R.string.zeroone_home_tile_display_light,
                t.refreshRateHz,
            )
        },
    ),
    BentoCategorySpec(
        prefKeys = listOf("top_level_sound"),
        titleOverrideRes = R.string.zeroone_cat_sound_haptics,
        icon = Icons.AutoMirrored.Rounded.VolumeUp,
        themedDrawables = listOf("ic_volume_up_24dp", "ic_settings_sound", "ic_homepage_sound"),
        tone = ExpressiveTone.CORAL,
        lobes = 7,
        fallbackSummary = { ctx, _ -> ctx.getString(R.string.sound_dashboard_summary) },
    ),
    BentoCategorySpec(
        prefKeys = listOf("top_level_battery"),
        titleOverrideRes = R.string.zeroone_cat_battery_perf,
        icon = Icons.Rounded.BatteryFull,
        themedDrawables = listOf("ic_battery_status_good_24dp", "ic_settings_battery", "ic_battery_charging_full"),
        tone = ExpressiveTone.MINT,
        lobes = 9,
        fallbackSummary = { ctx, t ->
            if (t.batteryCharging) ctx.getString(R.string.zeroone_home_tile_battery_charging, t.batteryPct)
            else ctx.getString(R.string.zeroone_home_tile_battery_pct, t.batteryPct)
        },
    ),
    BentoCategorySpec(
        prefKeys = listOf("top_level_apps"),
        icon = Icons.Rounded.Apps,
        themedDrawables = listOf("ic_apps", "ic_homepage_apps"),
        tone = ExpressiveTone.AMBER,
        lobes = 12,
        fallbackSummary = { ctx, _ -> ctx.getString(R.string.app_and_notification_dashboard_summary) },
    ),
    BentoCategorySpec(
        prefKeys = listOf("top_level_notifications"),
        icon = Icons.Rounded.Notifications,
        themedDrawables = listOf("ic_notifications", "ic_homepage_notifications"),
        tone = ExpressiveTone.TEAL,
        lobes = 6,
        fallbackSummary = { ctx, _ -> ctx.getString(R.string.notification_dashboard_summary) },
    ),
    BentoCategorySpec(
        prefKeys = listOf("top_level_safety_center", "top_level_security", "top_level_privacy"),
        titleOverrideRes = R.string.zeroone_cat_privacy_security,
        icon = Icons.Rounded.Shield,
        themedDrawables = listOf("ic_settings_security", "ic_lock", "ic_homepage_security"),
        tone = ExpressiveTone.PRIMARY,
        lobes = 8,
        fallbackSummary = { ctx, _ -> ctx.getString(R.string.security_dashboard_summary) },
    ),
    BentoCategorySpec(
        prefKeys = listOf("top_level_storage"),
        icon = Icons.Rounded.Storage,
        themedDrawables = listOf("ic_storage", "ic_homepage_storage"),
        tone = ExpressiveTone.CORAL,
        lobes = 7,
        fallbackSummary = { _, t -> t.storageUsedLabel },
    ),
    BentoCategorySpec(
        prefKeys = listOf("top_level_system"),
        icon = Icons.Rounded.Settings,
        themedDrawables = listOf("ic_settings_system_dashboard_white", "ic_android", "ic_homepage_system_dashboard"),
        tone = ExpressiveTone.TERTIARY,
        lobes = 10,
        fallbackSummary = { ctx, _ -> ctx.getString(R.string.system_dashboard_summary) },
    ),
)

private fun isCustomIconPackActive(context: Context): Boolean {
    val cr = context.contentResolver
    val rroRaw = runCatching {
        Settings.Secure.getString(cr, Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES)
    }.getOrNull().orEmpty()
    if (rroRaw.contains("icon_pack.settings") || rroRaw.contains("icon_pack.android") ||
        rroRaw.contains("icon_pack.systemui")
    ) {
        return true
    }
    val teRaw = runCatching {
        Settings.Secure.getString(cr, KEY_THEME_ENGINE_DATA)
    }.getOrNull().orEmpty()
    return teRaw.contains("systemThemeIcons") || teRaw.contains("\"android\"") || teRaw.contains("\"systemui\"")
}

private fun resolveThemedIconBitmap(context: Context, names: List<String>, sizePx: Int = 72): ImageBitmap? {
    if (names.isEmpty() || !isCustomIconPackActive(context)) return null
    val engine = runCatching { ThemeEngine.getInstance(context) }.getOrNull()
    for (name in names) {
        val fromEngine = runCatching { engine?.getSystemThemeIconDrawable(name) }.getOrNull()
        if (fromEngine != null) {
            renderIconDrawable(fromEngine, sizePx)?.let { return it }
        }
        val localId = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (localId != 0) {
            val d = runCatching { context.getDrawable(localId) }.getOrNull()
            if (d != null) {
                renderIconDrawable(d, sizePx)?.let { return it }
            }
        }
    }
    return null
}

private fun renderIconDrawable(drawable: Drawable, sizePx: Int): ImageBitmap? =
    runCatching {
        val m = drawable.mutate()
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bmp)
        m.setBounds(0, 0, sizePx, sizePx)
        m.draw(canvas)
        bmp.asImageBitmap()
    }.getOrNull()

// Keys promoted into top-level Hero / Hub cards so they are not duplicated in "More settings".
private val PROMOTED_KEYS = setOf(
    "top_level_zeroone_hub",
    "top_level_about_device",
)

private fun resolveExtraSettingIcon(key: String, title: String, summary: String?): ImageVector {
    val k = key.lowercase(Locale.US)
    val t = title.lowercase(Locale.US)
    val s = summary.orEmpty().lowercase(Locale.US)
    return when {
        "wallpaper" in k || "theme" in k || "wallpaper" in t || "style" in t -> Icons.Rounded.Palette
        "accessibility" in k || "accessibility" in t -> Icons.Rounded.AccessibilityNew
        "location" in k || "location" in t -> Icons.Rounded.LocationOn
        "password" in k || "credential" in k || "autofill" in k || "password" in t || "passkey" in t -> Icons.Rounded.Key
        "emergency" in k || "safety" in t || "emergency" in t || "sos" in s -> Icons.Rounded.HealthAndSafety
        "wellbeing" in k || "wellbeing" in t || "parental" in t || "screen time" in s -> Icons.Rounded.SelfImprovement
        "mode" in k || "zen" in k || "priority" in k || "do not disturb" in s || t == "modes" -> Icons.Rounded.DoNotDisturbOn
        "backup" in k || "accounts" in k || "backup" in t || "accounts" in t -> Icons.Rounded.ManageAccounts
        "google" in k || "gms" in k || "google" in s || "account" in k -> Icons.Rounded.AccountCircle
        "security" in k || "privacy" in k || "security" in t || "privacy" in t -> Icons.Rounded.Shield
        "system" in k || "update" in k || "ota" in k || "update" in t -> Icons.Rounded.SystemUpdate
        "display" in k || "brightness" in k -> Icons.Rounded.Brightness6
        "sound" in k || "audio" in k -> Icons.AutoMirrored.Rounded.VolumeUp
        "battery" in k -> Icons.Rounded.BatteryFull
        "storage" in k -> Icons.Rounded.Storage
        "help" in k || "support" in k || "tip" in k || "help" in t -> Icons.AutoMirrored.Rounded.HelpOutline
        "about" in k -> Icons.Rounded.Info
        else -> Icons.Rounded.Tune
    }
}

private fun formatSecurityPatchShort(): String {
    val raw = Build.VERSION.SECURITY_PATCH
    if (raw.isNullOrBlank()) return ""
    return runCatching {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(raw)
        if (parsed != null) SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(parsed) else raw
    }.getOrDefault(raw)
}

private fun readHomeTelemetry(context: Context): HomeTelemetry {
    val deviceName = Settings.Global.getString(
        context.contentResolver,
        Settings.Global.DEVICE_NAME,
    )?.takeIf { it.isNotBlank() } ?: Build.MODEL

    val zoVersion = SystemProperties.get(PROP_ZEROONE_VERSION, Build.VERSION.RELEASE)
        .ifBlank { Build.VERSION.RELEASE }

    val battIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = battIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = battIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val batteryPct = if (level >= 0 && scale > 0) {
        ((level * 100f) / scale).roundToInt().coerceIn(0, 100)
    } else {
        100
    }
    val status = battIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL

    val storageUsed = runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val used = (stat.totalBytes - stat.availableBytes).coerceAtLeast(0L)
        "${Formatter.formatShortFileSize(context, used)} used"
    }.getOrDefault("--")

    val dm = context.getSystemService(DisplayManager::class.java)
    val rate = dm?.getDisplay(Display.DEFAULT_DISPLAY)?.mode?.refreshRate?.roundToInt() ?: 60
    val isDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES

    return HomeTelemetry(
        deviceName = deviceName,
        zeroOneVersion = zoVersion,
        androidVersion = Build.VERSION.RELEASE,
        patchLabel = formatSecurityPatchShort(),
        batteryPct = batteryPct,
        batteryCharging = charging,
        storageUsedLabel = storageUsed,
        refreshRateHz = rate,
        isDarkMode = isDark,
    )
}

@Composable
fun ZeroOneHomepageDashboard(
    state: HomepageBentoState,
    modifier: Modifier = Modifier,
) {
    ZeroOneExpressiveTheme {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        val haptic = rememberHaptic()
        var telemetry by remember { mutableStateOf(readHomeTelemetry(context)) }
        var layoutConfig by remember { mutableStateOf(readHomeLayoutConfig(context)) }
        var themeTick by remember { mutableStateOf(0) }
        var showLayoutEditor by remember { mutableStateOf(false) }
        val liveItems by state.items

        DisposableEffect(lifecycleOwner, context) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    telemetry = readHomeTelemetry(context)
                    layoutConfig = readHomeLayoutConfig(context)
                    themeTick++
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            val settingsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    layoutConfig = readHomeLayoutConfig(context)
                }
            }
            val themeObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    themeTick++
                }
            }
            listOf(
                KEY_HOME_LAYOUT,
                KEY_SHOW_HERO,
                KEY_SHOW_HUB,
                KEY_BENTO_COLUMNS,
                KEY_BENTO_HIDDEN,
                KEY_CARD_SIZE,
                KEY_BENTO_WIDE,
                KEY_BENTO_ORDER,
                KEY_CARD_COLOR_MODE,
                KEY_CARD_CUSTOM_COLORS,
            ).forEach { key ->
                runCatching {
                    context.contentResolver.registerContentObserver(
                        Settings.System.getUriFor(key),
                        false,
                        settingsObserver,
                    )
                }
            }
            listOf(Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES, KEY_THEME_ENGINE_DATA).forEach { key ->
                runCatching {
                    context.contentResolver.registerContentObserver(
                        Settings.Secure.getUriFor(key),
                        false,
                        themeObserver,
                    )
                }
            }
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                runCatching { context.contentResolver.unregisterContentObserver(settingsObserver) }
                runCatching { context.contentResolver.unregisterContentObserver(themeObserver) }
            }
        }

        // Map live preferences & injected tiles into the primary Bento candidates + remaining rows.
        val byKey = remember(liveItems) { liveItems.associateBy { it.key } }
        val unorderedCandidates = remember(liveItems, telemetry, themeTick) {
            PRIMARY_CATEGORIES.mapNotNull { spec ->
                val live = spec.prefKeys.firstNotNullOfOrNull { k -> byKey[k] }
                if (live != null) {
                    val title = spec.titleOverrideRes?.let { context.getString(it) } ?: live.title
                    val summary = live.summary ?: spec.fallbackSummary(context, telemetry)
                    val icon = if (live.key == "top_level_battery" && telemetry.batteryCharging) {
                        Icons.Rounded.BatteryChargingFull
                    } else {
                        spec.icon
                    }
                    val themedBitmap = resolveThemedIconBitmap(context, spec.themedDrawables)
                    BentoCardModel(
                        key = live.key,
                        title = title,
                        summary = summary,
                        icon = icon,
                        themedIcon = themedBitmap,
                        tone = spec.tone,
                        lobes = spec.lobes,
                    )
                } else {
                    null
                }
            }
        }

        val allBentoCandidates = remember(unorderedCandidates, layoutConfig.bentoOrder) {
            if (layoutConfig.bentoOrder.isEmpty()) {
                unorderedCandidates
            } else {
                val orderIndex = layoutConfig.bentoOrder.withIndex().associate { it.value to it.index }
                unorderedCandidates.sortedWith(
                    compareBy<BentoCardModel> { orderIndex[it.key] ?: Int.MAX_VALUE },
                )
            }
        }

        val bentoCards = remember(allBentoCandidates, layoutConfig) {
            when (layoutConfig.layoutMode) {
                LAYOUT_LIST, LAYOUT_ATHENA -> emptyList()
                LAYOUT_BENTO_COMPACT -> allBentoCandidates
                    .filter { it.key !in layoutConfig.hiddenBentoKeys }
                    .take(4)
                else -> allBentoCandidates
                    .filter { it.key !in layoutConfig.hiddenBentoKeys }
            }
        }

        val hubTitle = stringResource(R.string.zeroone_home_hub_title)
        val extraItems = remember(liveItems, bentoCards, hubTitle, layoutConfig) {
            val used = bentoCards.mapTo(HashSet()) { it.key }
            val promoted = buildSet {
                if (layoutConfig.showHero) add("top_level_about_device")
                if (layoutConfig.showHub) add("top_level_zeroone_hub")
            }
            liveItems.filter { item ->
                item.key !in used &&
                    item.key !in promoted &&
                    (!layoutConfig.showHub || !item.key.contains("zeroone.hub", ignoreCase = true)) &&
                    (!layoutConfig.showHub || !item.title.equals(hubTitle, ignoreCase = true))
            }
        }

        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 10.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val athenaLayout = layoutConfig.layoutMode == LAYOUT_ATHENA

            // 0. ATHENA style: header card (opens AthenaCenter) + grouped entries.
            if (athenaLayout) {
                AthenaHomepageSections(
                    items = liveItems,
                    deviceName = telemetry.deviceName,
                    onItemClick = { key -> state.onItemClick(key) },
                )
            }

            // 1. Device Hero Card (taps open About phone)
            if (!athenaLayout && layoutConfig.showHero) {
                DeviceHeroCard(
                    telemetry = telemetry,
                    onClick = {
                        haptic(Haptic.CLICK)
                        SubSettingLauncher(context)
                            .setDestination(AboutDevice::class.java.name)
                            .setSourceMetricsCategory(SettingsEnums.SETTINGS_HOMEPAGE)
                            .setIsSecondLayerPage(true)
                            .launch()
                    },
                )
            }

            // 2. ZeroOne Hub Wide Card
            if (!athenaLayout && layoutConfig.showHub) {
                ZeroOneHubBannerCard(
                    config = layoutConfig,
                    onClick = {
                        haptic(Haptic.CLICK)
                        runCatching { context.startActivity(ZeroOneHubLink.intent(null)) }
                    },
                )
            }

            // 3. Responsive Bento Grid (supports mixed Wide 2x1 banners + 1x1 tiles & custom card sizes/colors)
            if (bentoCards.isNotEmpty()) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val autoColumns = when {
                        maxWidth >= 820.dp -> 4
                        maxWidth >= 560.dp -> 3
                        else -> 2
                    }
                    val columns = when (layoutConfig.columnsOverride) {
                        2 -> 2
                        3 -> 3
                        else -> autoColumns
                    }
                    val compactTile = columns >= 3 || layoutConfig.cardSize == CARD_SIZE_COMPACT
                    val rows = remember(bentoCards, columns, layoutConfig.wideBentoKeys) {
                        packBentoRows(bentoCards, columns, layoutConfig.wideBentoKeys)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        rows.forEach { row ->
                            if (row.isWide) {
                                val card = row.cards.first()
                                CategoryBentoWideCard(
                                    model = card,
                                    config = layoutConfig,
                                    onClick = {
                                        haptic(Haptic.CLICK)
                                        state.onItemClick(card.key)
                                    },
                                )
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    row.cards.forEach { card ->
                                        CategoryBentoCard(
                                            model = card,
                                            config = layoutConfig,
                                            compact = compactTile,
                                            onClick = {
                                                haptic(Haptic.CLICK)
                                                state.onItemClick(card.key)
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    repeat(columns - row.cards.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. All remaining top-level preferences & dynamically injected GMS/OEM tiles
            if (!athenaLayout && extraItems.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                val groupLabel = if (bentoCards.isEmpty()) null
                else stringResource(R.string.zeroone_home_more_settings)
                ConnectedGroup(label = groupLabel) {
                    extraItems.forEachIndexed { index, item ->
                        ConnectedNavRow(
                            title = item.title,
                            summary = item.summary,
                            icon = resolveExtraSettingIcon(item.key, item.title, item.summary),
                            tone = ExpressiveTone.forIndex(index),
                            index = index,
                            count = extraItems.size,
                            onClick = { state.onItemClick(item.key) },
                        )
                    }
                }
            }

            // 5. Sleek pill button to edit Settings homepage composition & icon shape
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    onClick = {
                        haptic(Haptic.CLICK)
                        showLayoutEditor = true
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.zeroone_home_customize),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        if (showLayoutEditor) {
            SettingsLayoutEditorDialog(
                config = layoutConfig,
                candidates = allBentoCandidates,
                onConfigChange = { updated ->
                    layoutConfig = updated
                    saveHomeLayoutConfig(context, updated)
                },
                onIconShapeChange = { shape ->
                    runCatching {
                        Settings.System.putInt(context.contentResolver, KEY_ICON_BADGE_SHAPE, shape.id)
                    }
                },
                onOpenIconPacks = {
                    showLayoutEditor = false
                    runCatching { context.startActivity(ZeroOneHubLink.intent("icon_packs")) }
                },
                onReset = {
                    val defaults = HomeLayoutConfig()
                    layoutConfig = defaults
                    saveHomeLayoutConfig(context, defaults)
                    runCatching {
                        Settings.System.putInt(
                            context.contentResolver,
                            KEY_ICON_BADGE_SHAPE,
                            IconBadgeShape.SCALLOP.id,
                        )
                    }
                },
                onDismiss = { showLayoutEditor = false },
            )
        }
    }
}

private data class BentoCardModel(
    val key: String,
    val title: String,
    val summary: String,
    val icon: ImageVector,
    val themedIcon: ImageBitmap? = null,
    val tone: ExpressiveTone,
    val lobes: Int,
)

private data class PackedBentoRow(
    val isWide: Boolean,
    val cards: List<BentoCardModel>,
)

private fun packBentoRows(
    cards: List<BentoCardModel>,
    columns: Int,
    wideKeys: Set<String>,
): List<PackedBentoRow> {
    val rows = mutableListOf<PackedBentoRow>()
    val pending = mutableListOf<BentoCardModel>()
    for (card in cards) {
        if (card.key in wideKeys) {
            if (pending.isNotEmpty()) {
                rows += PackedBentoRow(isWide = false, cards = pending.toList())
                pending.clear()
            }
            rows += PackedBentoRow(isWide = true, cards = listOf(card))
        } else {
            pending += card
            if (pending.size >= columns) {
                rows += PackedBentoRow(isWide = false, cards = pending.toList())
                pending.clear()
            }
        }
    }
    if (pending.isNotEmpty()) {
        rows += PackedBentoRow(isWide = false, cards = pending.toList())
    }
    return rows
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeviceHeroCard(
    telemetry: HomeTelemetry,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    val container = if (isDark) colors.primaryContainer else colors.primary
    val ink = if (isDark) colors.onPrimaryContainer else colors.onPrimary
    val chipBg = ink.copy(alpha = 0.16f)
    val interactionSource = remember { MutableInteractionSource() }
    val (shape, scale) = rememberExpressiveCardShape(interactionSource, baseRadius = 32.dp)
    val subtitle = stringResource(
        R.string.zeroone_home_os_subtitle,
        telemetry.zeroOneVersion,
        telemetry.androidVersion,
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = shape,
        color = container,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                contentDescription = "${telemetry.deviceName}, $subtitle"
            },
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle static orbital accent in top-right (zero frame loop overhead)
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = ink.copy(alpha = 0.12f),
                    radius = size.height * 0.56f,
                    center = Offset(size.width * 0.90f, size.height * 0.12f),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp),
            ) {
                Text(
                    text = stringResource(R.string.zeroone_home_this_device),
                    style = MaterialTheme.typography.labelMedium,
                    color = ink.copy(alpha = 0.80f),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = telemetry.deviceName,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ink.copy(alpha = 0.86f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(14.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ExpressiveChip(
                        label = stringResource(R.string.zeroone_home_up_to_date),
                        icon = Icons.Rounded.CheckCircle,
                        containerColor = chipBg,
                        contentColor = ink,
                    )
                    if (telemetry.patchLabel.isNotBlank()) {
                        ExpressiveChip(
                            label = stringResource(R.string.zeroone_home_patch, telemetry.patchLabel),
                            containerColor = chipBg,
                            contentColor = ink,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Card colors are picked against the page background, not copied from Monet roles. Monet's
 * container roles share the hue of the tinted page background and sit a few lightness points
 * from it, so cards blended into the page. Each card keeps its own tone's hue, but:
 * - on a tinted background, a hue within [MIN_HUE_GAP] of the background turns to the
 *   opposite side of the color wheel;
 * - lightness steps away from the background until the card reaches [CARD_CONTRAST_DARK] /
 *   [CARD_CONTRAST_LIGHT] against it (pure black included);
 * - text and badge colors are then chosen for the resulting card.
 */
@Composable
private fun settingsTone(tone: ExpressiveTone): TonePair {
    val background = rememberPageBackground()
    val base = rememberTonePair(tone)
    return remember(base, background) { separateFromBackground(base, background) }
}

@Composable
private fun resolveCardTone(
    cardKey: String,
    defaultTone: ExpressiveTone,
    config: HomeLayoutConfig,
): TonePair {
    val background = rememberPageBackground()
    val colors = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    val perCardArgb = config.customColors[cardKey]
    if (perCardArgb != null) {
        return remember(perCardArgb, background, isDark) {
            customToneForColor(Color(perCardArgb), background, isDark)
        }
    }
    return when (config.colorMode) {
        COLOR_MODE_MONET -> settingsTone(ExpressiveTone.PRIMARY)
        COLOR_MODE_NEUTRAL -> remember(colors, isDark) {
            TonePair(
                container = colors.surfaceContainerHigh,
                onContainer = colors.onSurface,
                supporting = colors.onSurfaceVariant,
                badge = colors.primaryContainer,
                onBadge = colors.onPrimaryContainer,
                accent = colors.primary,
            )
        }
        COLOR_MODE_CUSTOM -> {
            val globalArgb = config.customColors[GLOBAL_COLOR_KEY] ?: CARD_CUSTOM_SWATCHES.first()
            remember(globalArgb, background, isDark) {
                customToneForColor(Color(globalArgb), background, isDark)
            }
        }
        else -> settingsTone(defaultTone)
    }
}

private fun customToneForColor(seed: Color, background: Color, isDark: Boolean): TonePair {
    val h = seed.toHsl()
    val sat = h.saturation.coerceIn(if (isDark) 0.34f else 0.38f, 0.68f)
    val darkPage = background.luminance() < 0.18f || isDark
    val (minLight, maxLight) = if (darkPage) 0.16f to 0.38f else 0.68f to 0.90f
    val targetContrast = if (darkPage) CARD_CONTRAST_DARK else CARD_CONTRAST_LIGHT
    val direction = if (darkPage) 1f else -1f
    var lightness = if (darkPage) 0.22f else 0.86f
    var container = hsl(h.hue, sat, lightness)
    while (contrast(container, background) < targetContrast) {
        val next = (lightness + direction * 0.015f).coerceIn(minLight, maxLight)
        if (next == lightness) break
        lightness = next
        container = hsl(h.hue, sat, lightness)
    }
    val lightCard = container.luminance() > 0.35f
    val badge = if (lightCard) {
        lerp(container, Color.White, 0.68f)
    } else {
        hsl(h.hue, (sat + 0.06f).coerceAtMost(0.75f), (lightness + 0.13f).coerceAtMost(0.55f))
    }
    val onContainer = readableOn(
        if (lightCard) hsl(h.hue, 0.50f, 0.16f) else hsl(h.hue, 0.30f, 0.95f),
        container,
        minRatio = 7.0f,
    )
    val onBadge = readableOn(
        if (badge.luminance() > 0.35f) hsl(h.hue, 0.62f, 0.30f) else hsl(h.hue, 0.36f, 0.96f),
        badge,
        minRatio = 4.5f,
    )
    return TonePair(
        container = container,
        onContainer = onContainer,
        supporting = readableOn(onContainer.copy(alpha = 0.78f), container, minRatio = 4.5f),
        badge = badge,
        onBadge = onBadge,
        accent = hsl(h.hue, (sat + 0.16f).coerceAtMost(0.85f), if (lightCard) 0.36f else 0.78f),
    )
}

@Composable
private fun rememberPageBackground(): Color {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val fallback = MaterialTheme.colorScheme.surfaceContainerLow
    return remember(context, configuration, fallback) {
        val value = TypedValue()
        val resolved = context.theme.resolveAttribute(android.R.attr.colorBackground, value, true)
        if (resolved && value.type in TypedValue.TYPE_FIRST_COLOR_INT..TypedValue.TYPE_LAST_COLOR_INT) {
            Color(value.data).copy(alpha = 1f)
        } else {
            fallback
        }
    }
}

private const val MIN_HUE_GAP = 45f
private const val CARD_CONTRAST_DARK = 1.6f
private const val CARD_CONTRAST_LIGHT = 1.3f

private class Hsl(val hue: Float, val saturation: Float, val lightness: Float)

private fun Color.toHsl(): Hsl {
    val max = maxOf(red, green, blue)
    val min = minOf(red, green, blue)
    val lightness = (max + min) / 2f
    val delta = max - min
    if (delta < 1e-4f) return Hsl(0f, 0f, lightness)
    val saturation = delta / (1f - abs(2f * lightness - 1f))
    val hue = when (max) {
        red -> 60f * (((green - blue) / delta) % 6f)
        green -> 60f * ((blue - red) / delta + 2f)
        else -> 60f * ((red - green) / delta + 4f)
    }
    return Hsl((hue + 360f) % 360f, saturation.coerceIn(0f, 1f), lightness)
}

private fun hsl(hue: Float, saturation: Float, lightness: Float): Color = Color.hsl(
    hue = ((hue % 360f) + 360f) % 360f,
    saturation = saturation.coerceIn(0f, 1f),
    lightness = lightness.coerceIn(0f, 1f),
)

private fun hueGap(a: Float, b: Float): Float {
    val d = abs(a - b) % 360f
    return if (d > 180f) 360f - d else d
}

private fun contrast(a: Color, b: Color): Float {
    val la = a.compositeOver(b).luminance() + 0.05f
    val lb = b.luminance() + 0.05f
    return maxOf(la, lb) / minOf(la, lb)
}

private fun readableOn(ink: Color, surface: Color, minRatio: Float): Color {
    if (contrast(ink, surface) >= minRatio) return ink
    val target = if (surface.luminance() > 0.35f) Color(0xFF0E1118) else Color(0xFFF6F7FB)
    for (step in 1..20) {
        val candidate = lerp(ink, target, step / 20f)
        if (contrast(candidate, surface) >= minRatio) return candidate
    }
    return target
}

private fun separateFromBackground(base: TonePair, background: Color): TonePair {
    val bg = background.toHsl()
    val card = base.container.toHsl()
    val bgLuminance = background.luminance()
    val darkPage = bgLuminance < 0.18f

    // A tinted page (Monet surfaces are) must not share the card's hue.
    val tintedPage = bg.saturation > 0.12f && bg.lightness in 0.05f..0.97f
    val hue = if (tintedPage && hueGap(card.hue, bg.hue) < MIN_HUE_GAP) card.hue + 180f else card.hue
    // Grey or washed-out cards need chroma to read as their own surface.
    val saturation = card.saturation.coerceIn(if (darkPage) 0.28f else 0.34f, 0.62f)

    // Step lightness away from the page until the card separates from it.
    val (minLight, maxLight) = if (darkPage) 0.14f to 0.42f else 0.58f to 0.92f
    val direction = when {
        darkPage -> 1f
        bgLuminance > 0.5f -> -1f
        base.container.luminance() >= bgLuminance -> 1f
        else -> -1f
    }
    val target = if (darkPage) CARD_CONTRAST_DARK else CARD_CONTRAST_LIGHT
    var lightness = card.lightness.coerceIn(minLight, maxLight)
    var container = hsl(hue, saturation, lightness)
    while (contrast(container, background) < target) {
        val next = (lightness + direction * 0.01f).coerceIn(minLight, maxLight)
        if (next == lightness) break
        lightness = next
        container = hsl(hue, saturation, lightness)
    }

    val lightCard = container.luminance() > 0.35f
    val badge = if (lightCard) {
        lerp(container, Color.White, 0.70f)
    } else {
        hsl(hue, saturation + 0.06f, (lightness + 0.13f).coerceAtMost(0.55f))
    }
    val onContainer = readableOn(
        if (lightCard) hsl(hue, 0.50f, 0.17f) else hsl(hue, 0.32f, 0.94f),
        container,
        minRatio = 7.0f,
    )
    val onBadge = readableOn(
        if (badge.luminance() > 0.35f) hsl(hue, 0.60f, 0.32f) else hsl(hue, 0.38f, 0.96f),
        badge,
        minRatio = 4.5f,
    )
    return TonePair(
        container = container,
        onContainer = onContainer,
        supporting = readableOn(onContainer.copy(alpha = 0.78f), container, minRatio = 4.5f),
        badge = badge,
        onBadge = onBadge,
        accent = hsl(hue, saturation + 0.18f, if (lightCard) 0.36f else 0.78f),
    )
}

@Composable
private fun ZeroOneHubBannerCard(
    config: HomeLayoutConfig,
    onClick: () -> Unit,
) {
    val tone = resolveCardTone("top_level_zeroone_hub", ExpressiveTone.PRIMARY, config)
    val interactionSource = remember { MutableInteractionSource() }
    val (shape, scale) = rememberExpressiveCardShape(interactionSource, baseRadius = 32.dp)
    val title = stringResource(R.string.zeroone_home_hub_title)
    val summary = stringResource(R.string.zeroone_home_hub_summary)

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = shape,
        color = tone.container,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics { contentDescription = "$title, $summary" },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 84.dp)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CookieIconBadge(
                icon = Icons.Rounded.AutoAwesome,
                containerColor = tone.badge,
                iconTint = tone.onBadge,
                lobes = 8,
                size = 48.dp,
                iconSize = 24.dp,
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tone.onContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tone.supporting,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = tone.supporting,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun CategoryIconBadge(
    model: BentoCardModel,
    tone: TonePair,
    sizeDp: Int,
    iconSizeDp: Int,
) {
    val bmp = model.themedIcon
    if (bmp != null) {
        CookieIconBadge(
            painter = BitmapPainter(bmp),
            containerColor = tone.badge,
            iconTint = tone.onBadge,
            lobes = model.lobes,
            size = sizeDp.dp,
            iconSize = iconSizeDp.dp,
        )
    } else {
        CookieIconBadge(
            icon = model.icon,
            containerColor = tone.badge,
            iconTint = tone.onBadge,
            lobes = model.lobes,
            size = sizeDp.dp,
            iconSize = iconSizeDp.dp,
        )
    }
}

@Composable
private fun CategoryBentoWideCard(
    model: BentoCardModel,
    config: HomeLayoutConfig,
    onClick: () -> Unit,
) {
    val tone = resolveCardTone(model.key, model.tone, config)
    val interactionSource = remember { MutableInteractionSource() }
    val (shape, scale) = rememberExpressiveCardShape(interactionSource, baseRadius = 30.dp)
    val minHeight = when (config.cardSize) {
        CARD_SIZE_COMPACT -> 72.dp
        CARD_SIZE_LARGE -> 98.dp
        else -> 84.dp
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = shape,
        color = tone.container,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics { contentDescription = "${model.title}, ${model.summary}" },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = minHeight)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryIconBadge(
                model = model,
                tone = tone,
                sizeDp = if (config.cardSize == CARD_SIZE_LARGE) 52 else 46,
                iconSizeDp = if (config.cardSize == CARD_SIZE_LARGE) 25 else 22,
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = model.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tone.onContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = model.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = tone.supporting,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = tone.supporting,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun CategoryBentoCard(
    model: BentoCardModel,
    config: HomeLayoutConfig,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val tone = resolveCardTone(model.key, model.tone, config)
    val interactionSource = remember { MutableInteractionSource() }
    val (shape, scale) = rememberExpressiveCardShape(
        interactionSource,
        baseRadius = if (compact) 26.dp else 32.dp,
    )
    val minHeight = when {
        compact -> 114.dp
        config.cardSize == CARD_SIZE_LARGE -> 174.dp
        else -> 148.dp
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = shape,
        color = tone.container,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                contentDescription = "${model.title}, ${model.summary}"
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = minHeight)
                .padding(horizontal = if (compact) 12.dp else 18.dp, vertical = if (compact) 12.dp else 18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            CategoryIconBadge(
                model = model,
                tone = tone,
                sizeDp = if (compact) 38 else if (config.cardSize == CARD_SIZE_LARGE) 52 else 46,
                iconSizeDp = if (compact) 19 else if (config.cardSize == CARD_SIZE_LARGE) 25 else 22,
            )
            Spacer(Modifier.height(if (compact) 8.dp else 16.dp))
            Column {
                Text(
                    text = model.title,
                    style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tone.onContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!compact) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = model.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = tone.supporting,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsLayoutEditorDialog(
    config: HomeLayoutConfig,
    candidates: List<BentoCardModel>,
    onConfigChange: (HomeLayoutConfig) -> Unit,
    onIconShapeChange: (IconBadgeShape) -> Unit,
    onOpenIconPacks: () -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptic = rememberHaptic()
    val currentIconShape = LocalIconBadgeShape.current
    var colorPickerCard by remember { mutableStateOf<BentoCardModel?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(30.dp),
        containerColor = colors.surfaceContainerHigh,
        title = {
            Text(
                text = stringResource(R.string.zeroone_home_customize_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 1. Homepage composition style
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.zeroone_home_layout_section),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            LAYOUT_ATHENA to R.string.athena_home_layout_athena,
                            LAYOUT_BENTO_FULL to R.string.zeroone_home_layout_bento_full,
                            LAYOUT_BENTO_COMPACT to R.string.zeroone_home_layout_bento_compact,
                            LAYOUT_LIST to R.string.zeroone_home_layout_list,
                        ).forEach { (mode, labelRes) ->
                            val selected = config.layoutMode == mode
                            Surface(
                                onClick = {
                                    haptic(Haptic.TICK)
                                    onConfigChange(config.copy(layoutMode = mode))
                                },
                                shape = CircleShape,
                                color = if (selected) colors.primary else colors.surfaceContainerHighest,
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Grid columns & Card size (when Bento is active)
                if (isBentoLayout(config.layoutMode)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.zeroone_home_columns_section),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                0 to R.string.zeroone_home_columns_auto,
                                2 to R.string.zeroone_home_columns_two,
                                3 to R.string.zeroone_home_columns_three,
                            ).forEach { (cols, labelRes) ->
                                val selected = config.columnsOverride == cols
                                Surface(
                                    onClick = {
                                        haptic(Haptic.TICK)
                                        onConfigChange(config.copy(columnsOverride = cols))
                                    },
                                    shape = CircleShape,
                                    color = if (selected) colors.secondaryContainer else colors.surfaceContainerHighest,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 9.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = stringResource(labelRes),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.zeroone_home_card_size_section),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                CARD_SIZE_COMPACT to R.string.zeroone_home_size_compact,
                                CARD_SIZE_MEDIUM to R.string.zeroone_home_size_balanced,
                                CARD_SIZE_LARGE to R.string.zeroone_home_size_large,
                            ).forEach { (sizeMode, labelRes) ->
                                val selected = config.cardSize == sizeMode
                                Surface(
                                    onClick = {
                                        haptic(Haptic.TICK)
                                        onConfigChange(config.copy(cardSize = sizeMode))
                                    },
                                    shape = CircleShape,
                                    color = if (selected) colors.secondaryContainer else colors.surfaceContainerHighest,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 9.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = stringResource(labelRes),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Card Color Style (Dynamic Monet vs Uniform Monet vs Neutral vs Custom)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.zeroone_home_color_mode_section),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            COLOR_MODE_DYNAMIC to R.string.zeroone_home_color_dynamic,
                            COLOR_MODE_MONET to R.string.zeroone_home_color_monet,
                            COLOR_MODE_NEUTRAL to R.string.zeroone_home_color_neutral,
                            COLOR_MODE_CUSTOM to R.string.zeroone_home_color_custom,
                        ).forEach { (mode, labelRes) ->
                            val selected = config.colorMode == mode
                            Surface(
                                onClick = {
                                    haptic(Haptic.TICK)
                                    onConfigChange(config.copy(colorMode = mode))
                                },
                                shape = CircleShape,
                                color = if (selected) colors.primary else colors.surfaceContainerHighest,
                            ) {
                                Text(
                                    text = stringResource(labelRes),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                    if (config.colorMode == COLOR_MODE_CUSTOM) {
                        val activeGlobal = config.customColors[GLOBAL_COLOR_KEY] ?: CARD_CUSTOM_SWATCHES.first()
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CARD_CUSTOM_SWATCHES.forEach { argb ->
                                val selected = activeGlobal == argb
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(argb))
                                        .clickable {
                                            haptic(Haptic.TICK)
                                            val nextMap = config.customColors.toMutableMap()
                                            nextMap[GLOBAL_COLOR_KEY] = argb
                                            onConfigChange(config.copy(customColors = nextMap))
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Global Icon Badge Shape picker + Icon Packs Theme Store shortcut
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.zeroone_home_icon_shape_section),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                    )
                    val shapeItems = listOf(
                        IconBadgeShape.SCALLOP to R.string.zeroone_icon_shape_scallop,
                        IconBadgeShape.CIRCLE to R.string.zeroone_icon_shape_circle,
                        IconBadgeShape.SQUIRCLE to R.string.zeroone_icon_shape_squircle,
                        IconBadgeShape.ROUNDED_SQUARE to R.string.zeroone_icon_shape_rounded,
                        IconBadgeShape.NONE to R.string.zeroone_icon_shape_none,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        shapeItems.forEach { (shapeOpt, labelRes) ->
                            val selected = currentIconShape == shapeOpt
                            Surface(
                                onClick = {
                                    haptic(Haptic.TICK)
                                    onIconShapeChange(shapeOpt)
                                },
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) colors.primaryContainer else colors.surfaceContainerHighest,
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    CookieIconBadge(
                                        icon = Icons.Rounded.Palette,
                                        containerColor = if (selected) colors.primary else colors.surfaceContainerLow,
                                        iconTint = if (selected) colors.onPrimary else colors.onSurface,
                                        badgeStyle = shapeOpt,
                                        size = 34.dp,
                                        iconSize = 18.dp,
                                    )
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    // Direct jump to ZeroOne Theme Store & Icon Packs
                    Surface(
                        onClick = {
                            haptic(Haptic.CLICK)
                            onOpenIconPacks()
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = colors.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GridView,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.zeroone_home_open_icon_packs),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onPrimaryContainer,
                                )
                                Text(
                                    text = stringResource(R.string.zeroone_home_open_icon_packs_summary),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onPrimaryContainer.copy(alpha = 0.78f),
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                // 5. Header card visibility toggles
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.zeroone_home_cards_section),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                    )
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surfaceContainerHighest,
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(R.string.zeroone_home_show_hero),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurface,
                                )
                                ExpressiveSwitch(
                                    checked = config.showHero,
                                    onCheckedChange = { checked ->
                                        onConfigChange(config.copy(showHero = checked))
                                    },
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(R.string.zeroone_home_show_hub),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurface,
                                )
                                ExpressiveSwitch(
                                    checked = config.showHub,
                                    onCheckedChange = { checked ->
                                        onConfigChange(config.copy(showHub = checked))
                                    },
                                )
                            }
                        }
                    }
                }

                // 6. Per-card Arrange, Resize (Tile/Wide), Show/Hide & Custom Color
                if (isBentoLayout(config.layoutMode) && candidates.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.zeroone_home_bento_tiles_section),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primary,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            candidates.forEachIndexed { idx, card ->
                                val shownInBento = card.key !in config.hiddenBentoKeys
                                val isWide = card.key in config.wideBentoKeys
                                val cardCustomArgb = config.customColors[card.key]

                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = colors.surfaceContainerHighest,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        // Show/Hide in Bento toggle
                                        IconButton(
                                            onClick = {
                                                haptic(Haptic.TICK)
                                                val next = config.hiddenBentoKeys.toMutableSet()
                                                if (shownInBento) next.add(card.key) else next.remove(card.key)
                                                onConfigChange(config.copy(hiddenBentoKeys = next))
                                            },
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (shownInBento) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                                contentDescription = null,
                                                tint = if (shownInBento) colors.primary else colors.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }

                                        Text(
                                            text = card.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = if (shownInBento) colors.onSurface else colors.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )

                                        if (shownInBento) {
                                            // Resize pill: Tile (1x1) <-> Wide (Full)
                                            Surface(
                                                onClick = {
                                                    haptic(Haptic.TICK)
                                                    val nextWide = config.wideBentoKeys.toMutableSet()
                                                    if (isWide) nextWide.remove(card.key) else nextWide.add(card.key)
                                                    onConfigChange(config.copy(wideBentoKeys = nextWide))
                                                },
                                                shape = CircleShape,
                                                color = if (isWide) colors.primary else colors.surfaceContainerLow,
                                            ) {
                                                Text(
                                                    text = stringResource(
                                                        if (isWide) R.string.zeroone_home_card_width_wide
                                                        else R.string.zeroone_home_card_width_tile,
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isWide) colors.onPrimary else colors.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                )
                                            }

                                            // Per-card color dot (Dynamic vs Custom)
                                            Surface(
                                                onClick = {
                                                    haptic(Haptic.TICK)
                                                    colorPickerCard = card
                                                },
                                                shape = CircleShape,
                                                color = if (cardCustomArgb != null) Color(cardCustomArgb) else colors.primaryContainer,
                                                border = BorderStroke(1.dp, colors.outlineVariant),
                                                modifier = Modifier.size(24.dp),
                                            ) {
                                                if (cardCustomArgb == null) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.AutoAwesome,
                                                            contentDescription = null,
                                                            tint = colors.onPrimaryContainer,
                                                            modifier = Modifier.size(13.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Move Up / Move Down
                                        IconButton(
                                            enabled = idx > 0,
                                            onClick = {
                                                haptic(Haptic.TICK)
                                                val list = candidates.map { it.key }.toMutableList()
                                                val prev = list[idx - 1]
                                                list[idx - 1] = list[idx]
                                                list[idx] = prev
                                                onConfigChange(config.copy(bentoOrder = list))
                                            },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowUpward,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        IconButton(
                                            enabled = idx < candidates.lastIndex,
                                            onClick = {
                                                haptic(Haptic.TICK)
                                                val list = candidates.map { it.key }.toMutableList()
                                                val next = list[idx + 1]
                                                list[idx + 1] = list[idx]
                                                list[idx] = next
                                                onConfigChange(config.copy(bentoOrder = list))
                                            },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowDownward,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    haptic(Haptic.CLICK)
                    onReset()
                },
            ) {
                Text(stringResource(R.string.zeroone_home_reset_layout))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.zeroone_home_done))
            }
        },
    )

    // Per-card color picker sub-dialog (Dynamic Auto or Custom swatch)
    val cardForColor = colorPickerCard
    if (cardForColor != null) {
        val currentArgb = config.customColors[cardForColor.key]
        AlertDialog(
            onDismissRequest = { colorPickerCard = null },
            shape = RoundedCornerShape(26.dp),
            title = { Text(cardForColor.title, fontWeight = FontWeight.Bold) },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Auto / Dynamic option
                    Surface(
                        onClick = {
                            haptic(Haptic.TICK)
                            val nextMap = config.customColors.toMutableMap()
                            nextMap.remove(cardForColor.key)
                            onConfigChange(config.copy(customColors = nextMap))
                            colorPickerCard = null
                        },
                        shape = CircleShape,
                        color = if (currentArgb == null) colors.primary else colors.surfaceContainerHighest,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (currentArgb == null) colors.onPrimary else colors.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.zeroone_home_card_color_auto),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (currentArgb == null) colors.onPrimary else colors.onSurfaceVariant,
                            )
                        }
                    }
                    CARD_CUSTOM_SWATCHES.forEach { argb ->
                        val selected = currentArgb == argb
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .clickable {
                                    haptic(Haptic.TICK)
                                    val nextMap = config.customColors.toMutableMap()
                                    nextMap[cardForColor.key] = argb
                                    onConfigChange(config.copy(customColors = nextMap))
                                    colorPickerCard = null
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { colorPickerCard = null }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}
