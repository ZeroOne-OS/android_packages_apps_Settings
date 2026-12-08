/*
 * SPDX-FileCopyrightText: 2026 ATHENA
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.settings

import android.app.settings.SettingsEnums
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemProperties
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.settings.R
import com.android.settings.core.SubSettingLauncher
import com.android.settings.deviceinfo.aboutphone.AboutDevice
import com.android.settings.display.SmartPixels
import com.android.settings.security.LockscreenDashboardFragment
import java.util.Locale
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.rememberHaptic

/*
 * ATHENA homepage style (LAYOUT_ATHENA in ZeroOneHomepageHero.kt).
 *
 * Built on the ZeroOne homepage: it reads the same live snapshot of TopLevelSettings
 * (LiveHomepageItem), so injected tiles, summaries and visibility controllers keep working, and
 * every tap still goes through TopLevelSettings.triggerHomepagePreferenceClick(). It only changes
 * the presentation: an ATHENA header card that opens AthenaCenter, then the top-level entries in
 * rounded group cards with round, colour-coded icons. Group cards and most icon colours come from
 * the Material You scheme; gold, night and indigo from the ATHENA palette are the accents.
 */

/** ATHENA palette. */
internal object AthenaPalette {
    val Gold = Color(0xFFE2B85C)
    val GoldDeep = Color(0xFF7A5A12) // gold text on light surfaces (WCAG AA)
    val Night = Color(0xFF070916)
    val Indigo = Color(0xFF181F4A)
    val IndigoLight = Color(0xFF2A3370)
    val Ivory = Color(0xFFF6F1E6)
    val Ink = Color(0xFF1C2452)
}

private const val ATHENA_CENTER_PACKAGE = "org.athena.center"
private const val ATHENA_CENTER_ACTIVITY = "org.athena.center.MainActivity"

// ATHENA screens from the athena-17-ui-controls change. Referenced by name and shown only when
// the class is present, so this homepage does not depend on that change being merged.
private const val ATHENA_STATUSBAR_FRAGMENT = "com.android.settings.athena.AthenaStatusBarSettings"
private const val ATHENA_DOZE_FRAGMENT = "com.android.settings.athena.AthenaDozeBrightness"

private fun settingsClassExists(className: String): Boolean =
    runCatching { Class.forName(className, false, AthenaPalette::class.java.classLoader) }.isSuccess

private val ATHENA_VERSION_PROPS = listOf(
    "ro.athena.display.version",
    "ro.athena.version",
    "ro.lineage.version",
    "ro.zeroone.version",
)

/** Intent that opens AthenaCenter, or null when the app is not installed. */
internal fun athenaCenterIntent(context: Context): Intent? {
    val pm = context.packageManager
    val explicit = Intent(Intent.ACTION_MAIN)
        .setClassName(ATHENA_CENTER_PACKAGE, ATHENA_CENTER_ACTIVITY)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (explicit.resolveActivity(pm) != null) return explicit
    return pm.getLaunchIntentForPackage(ATHENA_CENTER_PACKAGE)
        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}

/** ro.athena.(display.)version, falling back to the Lineage/ZeroOne version, then Android's. */
internal fun readAthenaVersionLabel(): String =
    ATHENA_VERSION_PROPS.firstNotNullOfOrNull { prop ->
        runCatching { SystemProperties.get(prop, "") }.getOrDefault("").trim().ifEmpty { null }
    } ?: Build.VERSION.RELEASE

private fun openAboutDevice(context: Context) {
    SubSettingLauncher(context)
        .setDestination(AboutDevice::class.java.name)
        .setSourceMetricsCategory(SettingsEnums.SETTINGS_HOMEPAGE)
        .setIsSecondLayerPage(true)
        .launch()
}

private fun openAthenaCenter(context: Context) {
    val intent = athenaCenterIntent(context)
    if (intent == null || runCatching { context.startActivity(intent) }.isFailure) {
        openAboutDevice(context)
    }
}

private enum class AthenaAccent { PRIMARY, SECONDARY, TERTIARY, GOLD, INDIGO }

private data class AthenaGroupSpec(
    @StringRes val titleRes: Int,
    val accent: AthenaAccent,
    val keys: List<String>,
)

/** Top-level preference keys (zeroone_top_level_settings.xml) per group, in display order. */
private val ATHENA_GROUPS = listOf(
    AthenaGroupSpec(
        titleRes = R.string.athena_home_group_personalization,
        accent = AthenaAccent.GOLD,
        keys = listOf("top_level_wallpaper", "top_level_zeroone_hub"),
    ),
    AthenaGroupSpec(
        titleRes = R.string.athena_home_group_connectivity,
        accent = AthenaAccent.PRIMARY,
        keys = listOf("top_level_network", "top_level_connected_devices"),
    ),
    AthenaGroupSpec(
        titleRes = R.string.athena_home_group_device,
        accent = AthenaAccent.TERTIARY,
        keys = listOf(
            "top_level_display",
            "top_level_sound",
            "top_level_battery",
            "top_level_storage",
            "top_level_notifications",
            "top_level_priority_modes",
        ),
    ),
    AthenaGroupSpec(
        titleRes = R.string.athena_home_group_privacy,
        accent = AthenaAccent.SECONDARY,
        keys = listOf(
            "top_level_safety_center",
            "top_level_security",
            "top_level_privacy",
            "top_level_location",
            "top_level_accounts",
            "top_level_accounts_and_backup",
            "top_level_wb",
            "top_level_supervision",
            "top_level_emergency",
        ),
    ),
    AthenaGroupSpec(
        titleRes = R.string.athena_home_group_system,
        accent = AthenaAccent.INDIGO,
        keys = listOf(
            "top_level_apps",
            "top_level_accessibility",
            "top_level_communal",
            "top_level_system",
            "top_level_support",
            "top_level_about_device",
        ),
    ),
)

private val ATHENA_ICONS: Map<String, ImageVector> = mapOf(
    "top_level_network" to Icons.Rounded.Wifi,
    "top_level_connected_devices" to Icons.Rounded.Bluetooth,
    "top_level_display" to Icons.Rounded.Palette,
    "top_level_sound" to Icons.AutoMirrored.Rounded.VolumeUp,
    "top_level_battery" to Icons.Rounded.BatteryFull,
    "top_level_storage" to Icons.Rounded.Storage,
    "top_level_notifications" to Icons.Rounded.Notifications,
    "top_level_priority_modes" to Icons.Rounded.DoNotDisturbOn,
    "top_level_wallpaper" to Icons.Rounded.Wallpaper,
    "top_level_zeroone_hub" to Icons.Rounded.AutoAwesome,
    "top_level_safety_center" to Icons.Rounded.Shield,
    "top_level_security" to Icons.Rounded.Shield,
    "top_level_privacy" to Icons.Rounded.PrivacyTip,
    "top_level_location" to Icons.Rounded.LocationOn,
    "top_level_accounts" to Icons.Rounded.Key,
    "top_level_accounts_and_backup" to Icons.Rounded.ManageAccounts,
    "top_level_wb" to Icons.Rounded.SelfImprovement,
    "top_level_supervision" to Icons.Rounded.FamilyRestroom,
    "top_level_emergency" to Icons.Rounded.HealthAndSafety,
    "top_level_apps" to Icons.Rounded.Apps,
    "top_level_accessibility" to Icons.Rounded.AccessibilityNew,
    "top_level_communal" to Icons.Rounded.Widgets,
    "top_level_system" to Icons.Rounded.Settings,
    "top_level_support" to Icons.AutoMirrored.Rounded.HelpOutline,
    "top_level_about_device" to Icons.Rounded.Info,
)

/** Icon for an injected tile (GMS/OEM EXTRA_SETTINGS) that is not in [ATHENA_ICONS]. */
private fun iconForExtraTile(item: LiveHomepageItem): ImageVector {
    val k = item.key.lowercase(Locale.US)
    val t = item.title.lowercase(Locale.US)
    return when {
        "google" in k || "account" in k -> Icons.Rounded.AccountCircle
        "wellbeing" in k || "parental" in k -> Icons.Rounded.SelfImprovement
        "emergency" in k || "safety" in k -> Icons.Rounded.HealthAndSafety
        "password" in k || "autofill" in k || "passkey" in t -> Icons.Rounded.Key
        "privacy" in k -> Icons.Rounded.PrivacyTip
        "security" in k -> Icons.Rounded.Shield
        "help" in k || "support" in k || "tip" in k -> Icons.AutoMirrored.Rounded.HelpOutline
        else -> Icons.Rounded.Tune
    }
}

private data class AthenaRow(
    val key: String,
    val title: String,
    val summary: String?,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

private data class AthenaGroup(
    val title: String,
    val accent: AthenaAccent,
    val rows: List<AthenaRow>,
)

/**
 * The ATHENA homepage body: header card, then the top-level entries grouped in cards.
 * Every visible top-level preference ends up in exactly one group; injected tiles and keys no
 * group lists go to "More settings", so nothing that TopLevelSettings shows is lost.
 */
@Composable
internal fun AthenaHomepageSections(
    items: List<LiveHomepageItem>,
    deviceName: String,
    onItemClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val versionLabel = remember { readAthenaVersionLabel() }
    val hasAthenaCenter = remember(items) { athenaCenterIntent(context) != null }

    val centerTitle = stringResource(R.string.athena_home_center_title)
    val centerSummary = stringResource(R.string.athena_home_center_summary)
    val lockTitle = stringResource(R.string.lockscreen_settings_title)
    val lockSummary = stringResource(R.string.athena_home_lockscreen_summary)
    val pixelsTitle = stringResource(R.string.smart_pixels_title)
    val pixelsSummary = stringResource(R.string.athena_home_smart_pixels_summary)
    val moreTitle = stringResource(R.string.athena_home_group_more)
    val statusBarTitle = stringResource(R.string.athena_home_statusbar_title)
    val statusBarSummary = stringResource(R.string.athena_home_statusbar_summary)
    val dozeTitle = stringResource(R.string.athena_home_doze_brightness_title)
    val dozeSummary = stringResource(R.string.athena_home_doze_brightness_summary)
    val hasStatusBarScreen = remember { settingsClassExists(ATHENA_STATUSBAR_FRAGMENT) }
    val hasDozeScreen = remember { settingsClassExists(ATHENA_DOZE_FRAGMENT) }

    val groups = remember(items, hasAthenaCenter, hasStatusBarScreen, hasDozeScreen) {
        val byKey = items.associateBy { it.key }
        val used = HashSet<String>()
        fun live(key: String): AthenaRow? {
            val item = byKey[key] ?: return null
            used += key
            return AthenaRow(
                key = key,
                title = item.title,
                summary = item.summary,
                icon = ATHENA_ICONS[key] ?: iconForExtraTile(item),
                onClick = {
                    haptic(Haptic.CLICK)
                    onItemClick(key)
                },
            )
        }

        val out = ATHENA_GROUPS.map { spec ->
            val rows = mutableListOf<AthenaRow>()
            if (spec.accent == AthenaAccent.GOLD) {
                // Personalization: AthenaCenter and the ATHENA customization screens first.
                if (hasAthenaCenter) {
                    rows += AthenaRow("athena_center", centerTitle, centerSummary, Icons.Rounded.AutoAwesome) {
                        haptic(Haptic.CLICK)
                        openAthenaCenter(context)
                    }
                }
                rows += AthenaRow("athena_lockscreen", lockTitle, lockSummary, Icons.Rounded.Lock) {
                    haptic(Haptic.CLICK)
                    SubSettingLauncher(context)
                        .setDestination(LockscreenDashboardFragment::class.java.name)
                        .setTitleRes(R.string.lockscreen_settings_title)
                        .setSourceMetricsCategory(SettingsEnums.SETTINGS_HOMEPAGE)
                        .launch()
                }
                rows += AthenaRow("athena_smart_pixels", pixelsTitle, pixelsSummary, Icons.Rounded.GridView) {
                    haptic(Haptic.CLICK)
                    SubSettingLauncher(context)
                        .setDestination(SmartPixels::class.java.name)
                        .setTitleRes(R.string.smart_pixels_title)
                        .setSourceMetricsCategory(SettingsEnums.SETTINGS_HOMEPAGE)
                        .launch()
                }
                if (hasStatusBarScreen) {
                    rows += AthenaRow("athena_statusbar", statusBarTitle, statusBarSummary, Icons.Rounded.Tune) {
                        haptic(Haptic.CLICK)
                        SubSettingLauncher(context)
                            .setDestination(ATHENA_STATUSBAR_FRAGMENT)
                            .setTitleRes(R.string.athena_home_statusbar_title)
                            .setSourceMetricsCategory(SettingsEnums.SETTINGS_HOMEPAGE)
                            .launch()
                    }
                }
                if (hasDozeScreen) {
                    rows += AthenaRow("athena_doze_brightness", dozeTitle, dozeSummary, Icons.Rounded.Brightness6) {
                        haptic(Haptic.CLICK)
                        SubSettingLauncher(context)
                            .setDestination(ATHENA_DOZE_FRAGMENT)
                            .setTitleRes(R.string.athena_home_doze_brightness_title)
                            .setSourceMetricsCategory(SettingsEnums.SETTINGS_HOMEPAGE)
                            .launch()
                    }
                }
            }
            spec.keys.forEach { key -> live(key)?.let { rows += it } }
            AthenaGroup(context.getString(spec.titleRes), spec.accent, rows)
        }.filter { it.rows.isNotEmpty() }

        val extra = items.filter { it.key !in used }.mapNotNull { live(it.key) }
        if (extra.isEmpty()) out else out + AthenaGroup(moreTitle, AthenaAccent.PRIMARY, extra)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AthenaHeaderCard(
            deviceName = deviceName,
            versionLabel = versionLabel,
            onClick = {
                haptic(Haptic.CLICK)
                openAthenaCenter(context)
            },
        )
        groups.forEach { group -> AthenaGroupCard(group) }
    }
}

@Composable
private fun AthenaHeaderCard(
    deviceName: String,
    versionLabel: String,
    onClick: () -> Unit,
) {
    val versionLine = stringResource(R.string.athena_home_version, versionLabel, Build.VERSION.RELEASE)
    val headerCd = stringResource(R.string.athena_home_header_cd)
    val shape = RoundedCornerShape(32.dp)

    // The header keeps the ATHENA night/indigo/gold identity in both light and dark themes.
    Surface(
        onClick = onClick,
        shape = shape,
        color = AthenaPalette.Night,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "$deviceName, $versionLine. $headerCd" },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(AthenaPalette.Night, AthenaPalette.Indigo, AthenaPalette.Ink),
                    ),
                ),
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = AthenaPalette.Gold.copy(alpha = 0.10f),
                    radius = size.height * 0.95f,
                    center = Offset(size.width * 0.98f, size.height * 0.02f),
                )
                drawCircle(
                    color = AthenaPalette.Gold.copy(alpha = 0.06f),
                    radius = size.height * 0.55f,
                    center = Offset(size.width * 0.98f, size.height * 0.02f),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(R.drawable.athena_shield_owl),
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                )
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.athena_home_brand),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 4.sp,
                        color = AthenaPalette.Gold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = deviceName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = AthenaPalette.Ivory,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = versionLine,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AthenaPalette.Ivory.copy(alpha = 0.78f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = AthenaPalette.Gold,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

/** Icon circle colours: Material You roles, with ATHENA gold and indigo as accents. */
@Composable
private fun accentColors(accent: AthenaAccent, dark: Boolean): Pair<Color, Color> {
    val cs = MaterialTheme.colorScheme
    return when (accent) {
        AthenaAccent.PRIMARY -> cs.primaryContainer to cs.onPrimaryContainer
        AthenaAccent.SECONDARY -> cs.secondaryContainer to cs.onSecondaryContainer
        AthenaAccent.TERTIARY -> cs.tertiaryContainer to cs.onTertiaryContainer
        AthenaAccent.GOLD -> AthenaPalette.Gold to AthenaPalette.Ink
        AthenaAccent.INDIGO ->
            (if (dark) AthenaPalette.IndigoLight else AthenaPalette.Indigo) to AthenaPalette.Gold
    }
}

@Composable
private fun AthenaGroupCard(group: AthenaGroup) {
    val cs = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    val (circle, onCircle) = accentColors(group.accent, dark)
    val cardColor = if (dark) cs.surfaceContainerHigh else cs.surfaceContainerLowest

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = group.title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (dark) AthenaPalette.Gold else AthenaPalette.GoldDeep,
            modifier = Modifier.padding(start = 20.dp),
        )
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = cardColor,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                group.rows.forEachIndexed { index, row ->
                    if (index > 0) {
                        Box(
                            modifier = Modifier
                                .padding(start = 76.dp, end = 20.dp)
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(cs.outlineVariant.copy(alpha = 0.5f)),
                        )
                    }
                    AthenaRowItem(row = row, circle = circle, onCircle = onCircle)
                }
            }
        }
    }
}

@Composable
private fun AthenaRowItem(row: AthenaRow, circle: Color, onCircle: Color) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = row.onClick)
            .defaultMinSize(minHeight = 72.dp)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(circle),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = row.icon,
                contentDescription = null,
                tint = onCircle,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = row.title,
                style = MaterialTheme.typography.titleMedium,
                color = cs.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!row.summary.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = row.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
