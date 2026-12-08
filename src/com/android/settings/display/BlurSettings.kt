/*
 * SPDX-FileCopyrightText: DerpFest AOSP
 * SPDX-FileCopyrightText: AxionOS
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */
package com.android.settings.display

import android.app.WallpaperManager
import android.database.ContentObserver
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Adb
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.fragment.app.Fragment
import com.android.settings.R
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.zeroone.customizations.compose.components.SettingSlider
import org.zeroone.customizations.compose.components.SettingSwitch
import org.zeroone.customizations.compose.components.SettingsCard
import org.zeroone.customizations.compose.components.StatusChip
import org.zeroone.customizations.compose.theme.ZeroOneTheme

/**
 * Window blur page styled in ZeroEngine/ZeroLauncher's Bento Expressive language,
 * with independent blur intensity & opacity controls for the Shade, Heads-up notifications,
 * and Volume panel plus a live 3-surface glass preview.
 */
class BlurSettings : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View = ComposeView(requireContext()).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            ZeroOneTheme {
                BlurSettingsScreen()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        activity?.title = getString(R.string.window_blurs)
    }

    @Composable
    private fun BlurSettingsScreen() {
        val context = LocalContext.current
        val cr = context.contentResolver
        val nestedScrollInterop = rememberNestedScrollInteropConnection()

        fun readBlursEnabled() =
            Settings.Global.getInt(cr, Settings.Global.DISABLE_WINDOW_BLURS, 0) == 0

        fun readIntensity(key: String) =
            Settings.System.getInt(cr, key, DEFAULT_BLUR_INTENSITY)
                .coerceIn(MIN_BLUR_INTENSITY, MAX_BLUR_INTENSITY)

        fun readOpacity(key: String): Int {
            val raw = Settings.System.getInt(cr, key, DEFAULT_OPACITY)
            return if (raw < 0) DEFAULT_OPACITY else raw.coerceIn(0, 100)
        }

        fun readHeadsUpBlur() =
            Settings.System.getInt(cr, Settings.System.HEADS_UP_BLUR, 1) != 0

        fun readDialogBlur() =
            Settings.System.getInt(cr, Settings.System.DIALOG_BLUR_ENABLED, 1) != 0

        fun readHeadsUpCornerRadius(): Int {
            val raw = Settings.System.getInt(cr, Settings.System.HEADS_UP_CORNER_RADIUS, DEFAULT_CORNER_RADIUS_DP)
            return if (raw < 0) DEFAULT_CORNER_RADIUS_DP else raw.coerceIn(0, MAX_CORNER_RADIUS_DP)
        }

        var blursEnabled by remember { mutableStateOf(readBlursEnabled()) }
        var shadeIntensity by remember { mutableIntStateOf(readIntensity(Settings.System.BLUR_INTENSITY)) }
        var shadeOpacity by remember { mutableIntStateOf(readOpacity(Settings.System.SHADE_BLUR_OPACITY)) }

        var headsUpBlur by remember { mutableStateOf(readHeadsUpBlur()) }
        var headsUpIntensity by remember {
            mutableIntStateOf(readIntensity(Settings.System.HEADS_UP_BLUR_INTENSITY))
        }
        var headsUpOpacity by remember {
            mutableIntStateOf(readOpacity(Settings.System.HEADS_UP_BLUR_OPACITY))
        }
        var headsUpCornerRadius by remember {
            mutableIntStateOf(readHeadsUpCornerRadius())
        }

        var dialogBlur by remember { mutableStateOf(readDialogBlur()) }

        var volumeIntensity by remember {
            mutableIntStateOf(readIntensity(Settings.System.VOLUME_BLUR_INTENSITY))
        }
        var volumeOpacity by remember {
            mutableIntStateOf(readOpacity(Settings.System.VOLUME_BLUR_OPACITY))
        }

        DisposableEffect(cr) {
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    blursEnabled = readBlursEnabled()
                    shadeIntensity = readIntensity(Settings.System.BLUR_INTENSITY)
                    shadeOpacity = readOpacity(Settings.System.SHADE_BLUR_OPACITY)
                    headsUpBlur = readHeadsUpBlur()
                    headsUpIntensity = readIntensity(Settings.System.HEADS_UP_BLUR_INTENSITY)
                    headsUpOpacity = readOpacity(Settings.System.HEADS_UP_BLUR_OPACITY)
                    headsUpCornerRadius = readHeadsUpCornerRadius()
                    volumeIntensity = readIntensity(Settings.System.VOLUME_BLUR_INTENSITY)
                    volumeOpacity = readOpacity(Settings.System.VOLUME_BLUR_OPACITY)
                    dialogBlur = readDialogBlur()
                }
            }
            listOf(
                Settings.Global.getUriFor(Settings.Global.DISABLE_WINDOW_BLURS),
                Settings.System.getUriFor(Settings.System.BLUR_INTENSITY),
                Settings.System.getUriFor(Settings.System.SHADE_BLUR_OPACITY),
                Settings.System.getUriFor(Settings.System.HEADS_UP_BLUR),
                Settings.System.getUriFor(Settings.System.HEADS_UP_BLUR_INTENSITY),
                Settings.System.getUriFor(Settings.System.HEADS_UP_BLUR_OPACITY),
                Settings.System.getUriFor(Settings.System.HEADS_UP_CORNER_RADIUS),
                Settings.System.getUriFor(Settings.System.VOLUME_BLUR_INTENSITY),
                Settings.System.getUriFor(Settings.System.VOLUME_BLUR_OPACITY),
                Settings.System.getUriFor(Settings.System.DIALOG_BLUR_ENABLED),
            ).forEach { uri ->
                runCatching { cr.registerContentObserver(uri, false, observer) }
            }
            onDispose { cr.unregisterContentObserver(observer) }
        }

        val hasCustomValues =
            shadeIntensity != DEFAULT_BLUR_INTENSITY ||
                shadeOpacity != DEFAULT_OPACITY ||
                !headsUpBlur ||
                headsUpIntensity != DEFAULT_BLUR_INTENSITY ||
                headsUpOpacity != DEFAULT_OPACITY ||
                headsUpCornerRadius != DEFAULT_CORNER_RADIUS_DP ||
                volumeIntensity != DEFAULT_BLUR_INTENSITY ||
                volumeOpacity != DEFAULT_OPACITY

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(nestedScrollInterop)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
            ) {
                item {
                    BlurIllustration(
                        enabled = blursEnabled,
                        shadeIntensityPct = shadeIntensity.toFloat(),
                        shadeOpacityPct = shadeOpacity,
                        headsUpFrosted = blursEnabled && headsUpBlur && headsUpIntensity > 0,
                        headsUpOpacityPct = headsUpOpacity,
                        headsUpCornerRadiusDp = headsUpCornerRadius,
                        volumeFrosted = blursEnabled && volumeIntensity > 0,
                        volumeOpacityPct = volumeOpacity,
                    )
                }

                // 1. Master Glass & Blur Card
                item {
                    SettingsCard(
                        title = stringResource(R.string.zeroone_blur_controls_title),
                        icon = Icons.Rounded.BlurOn,
                        trailing = if (blursEnabled && hasCustomValues) {
                            {
                                StatusChip(
                                    label = stringResource(R.string.zeroone_blur_reset),
                                    icon = Icons.Rounded.Refresh,
                                    onHero = false,
                                    onClick = {
                                        shadeIntensity = DEFAULT_BLUR_INTENSITY
                                        shadeOpacity = DEFAULT_OPACITY
                                        headsUpBlur = true
                                        headsUpIntensity = DEFAULT_BLUR_INTENSITY
                                        headsUpOpacity = DEFAULT_OPACITY
                                        headsUpCornerRadius = DEFAULT_CORNER_RADIUS_DP
                                        volumeIntensity = DEFAULT_BLUR_INTENSITY
                                        volumeOpacity = DEFAULT_OPACITY
                                        Settings.System.putInt(cr, Settings.System.BLUR_INTENSITY, DEFAULT_BLUR_INTENSITY)
                                        Settings.System.putInt(cr, Settings.System.SHADE_BLUR_OPACITY, DEFAULT_OPACITY)
                                        Settings.System.putInt(cr, Settings.System.HEADS_UP_BLUR, 1)
                                        Settings.System.putInt(cr, Settings.System.HEADS_UP_BLUR_INTENSITY, DEFAULT_BLUR_INTENSITY)
                                        Settings.System.putInt(cr, Settings.System.HEADS_UP_BLUR_OPACITY, DEFAULT_OPACITY)
                                        Settings.System.putInt(cr, Settings.System.HEADS_UP_CORNER_RADIUS, DEFAULT_CORNER_RADIUS_DP)
                                        Settings.System.putInt(cr, Settings.System.VOLUME_BLUR_INTENSITY, DEFAULT_BLUR_INTENSITY)
                                        Settings.System.putInt(cr, Settings.System.VOLUME_BLUR_OPACITY, DEFAULT_OPACITY)
                                    },
                                )
                            }
                        } else null,
                    ) {
                        SettingSwitch(
                            title = stringResource(R.string.window_blurs),
                            subtitle = if (blursEnabled) {
                                stringResource(R.string.blur_settings_summary_on, shadeIntensity)
                            } else {
                                stringResource(R.string.blur_settings_summary_off)
                            },
                            checked = blursEnabled,
                            icon = Icons.Rounded.BlurOn,
                            onCheckedChange = { newValue ->
                                blursEnabled = newValue
                                Settings.Global.putInt(
                                    cr,
                                    Settings.Global.DISABLE_WINDOW_BLURS,
                                    if (newValue) 0 else 1,
                                )
                            },
                        )
                    }
                }

                // 2. Notification Shade Card
                item {
                    SettingsCard(
                        title = stringResource(R.string.zeroone_blur_section_shade),
                        icon = Icons.Rounded.DashboardCustomize,
                    ) {
                        SettingSlider(
                            title = stringResource(R.string.blur_intensity_title),
                            value = shadeIntensity,
                            min = MIN_BLUR_INTENSITY,
                            max = MAX_BLUR_INTENSITY,
                            step = 5,
                            continuous = true,
                            enabled = blursEnabled,
                            valueLabel = { pct -> stringResource(R.string.blur_intensity_value, pct) },
                            onValueChange = { shadeIntensity = it },
                            onValueChangeFinished = { finalPct ->
                                Settings.System.putInt(
                                    cr,
                                    Settings.System.BLUR_INTENSITY,
                                    finalPct.coerceIn(MIN_BLUR_INTENSITY, MAX_BLUR_INTENSITY),
                                )
                            },
                        )

                        SettingSlider(
                            title = stringResource(R.string.zeroone_blur_opacity_title),
                            value = if (shadeOpacity < 0) DEFAULT_SHADE_OPACITY_UI else shadeOpacity,
                            min = 0,
                            max = 100,
                            step = 5,
                            continuous = true,
                            enabled = blursEnabled,
                            valueLabel = { pct ->
                                if (shadeOpacity < 0) stringResource(R.string.zeroone_blur_opacity_default)
                                else stringResource(R.string.zeroone_blur_opacity_value, pct)
                            },
                            onValueChange = { shadeOpacity = it },
                            onValueChangeFinished = { finalPct ->
                                Settings.System.putInt(
                                    cr,
                                    Settings.System.SHADE_BLUR_OPACITY,
                                    finalPct.coerceIn(0, 100),
                                )
                            },
                        )
                    }
                }

                // 3. Heads-up Notifications Card
                item {
                    val headsUpControlsEnabled = blursEnabled && headsUpBlur
                    SettingsCard(
                        title = stringResource(R.string.zeroone_blur_section_headsup),
                        icon = Icons.Rounded.NotificationsActive,
                    ) {
                        SettingSwitch(
                            title = stringResource(R.string.heads_up_blur_title),
                            subtitle = stringResource(R.string.heads_up_blur_summary),
                            checked = headsUpBlur && blursEnabled,
                            enabled = blursEnabled,
                            icon = Icons.Rounded.NotificationsActive,
                            onCheckedChange = { newValue ->
                                headsUpBlur = newValue
                                Settings.System.putInt(
                                    cr,
                                    Settings.System.HEADS_UP_BLUR,
                                    if (newValue) 1 else 0,
                                )
                            },
                        )

                        SettingSlider(
                            title = stringResource(R.string.zeroone_blur_headsup_intensity_title),
                            value = headsUpIntensity,
                            min = MIN_BLUR_INTENSITY,
                            max = MAX_BLUR_INTENSITY,
                            step = 5,
                            continuous = true,
                            enabled = headsUpControlsEnabled,
                            valueLabel = { pct -> stringResource(R.string.blur_intensity_value, pct) },
                            onValueChange = { headsUpIntensity = it },
                            onValueChangeFinished = { finalPct ->
                                Settings.System.putInt(
                                    cr,
                                    Settings.System.HEADS_UP_BLUR_INTENSITY,
                                    finalPct.coerceIn(MIN_BLUR_INTENSITY, MAX_BLUR_INTENSITY),
                                )
                            },
                        )

                        SettingSlider(
                            title = stringResource(R.string.zeroone_blur_opacity_title),
                            value = if (headsUpOpacity < 0) DEFAULT_HEADSUP_OPACITY_UI else headsUpOpacity,
                            min = 0,
                            max = 100,
                            step = 5,
                            continuous = true,
                            enabled = headsUpControlsEnabled,
                            valueLabel = { pct ->
                                if (headsUpOpacity < 0) stringResource(R.string.zeroone_blur_opacity_default)
                                else stringResource(R.string.zeroone_blur_opacity_value, pct)
                            },
                            onValueChange = { headsUpOpacity = it },
                            onValueChangeFinished = { finalPct ->
                                Settings.System.putInt(
                                    cr,
                                    Settings.System.HEADS_UP_BLUR_OPACITY,
                                    finalPct.coerceIn(0, 100),
                                )
                            },
                        )

                        SettingSlider(
                            title = stringResource(R.string.zeroone_blur_headsup_corner_radius_title),
                            value = if (headsUpCornerRadius < 0) DEFAULT_CORNER_RADIUS_UI else headsUpCornerRadius,
                            min = 0,
                            max = MAX_CORNER_RADIUS_DP,
                            step = 1,
                            continuous = true,
                            enabled = true,
                            valueLabel = { dp ->
                                if (headsUpCornerRadius < 0) stringResource(R.string.zeroone_blur_opacity_default)
                                else stringResource(R.string.zeroone_blur_corner_radius_value, dp)
                            },
                            onValueChange = { headsUpCornerRadius = it },
                            onValueChangeFinished = { finalDp ->
                                Settings.System.putInt(
                                    cr,
                                    Settings.System.HEADS_UP_CORNER_RADIUS,
                                    finalDp.coerceIn(0, MAX_CORNER_RADIUS_DP),
                                )
                            },
                        )
                    }
                }

                // 4. Volume Panel Card
                item {
                    SettingsCard(
                        title = stringResource(R.string.zeroone_blur_section_volume),
                        icon = Icons.Rounded.VolumeUp,
                    ) {
                        SettingSlider(
                            title = stringResource(R.string.zeroone_blur_volume_intensity_title),
                            value = volumeIntensity,
                            min = MIN_BLUR_INTENSITY,
                            max = MAX_BLUR_INTENSITY,
                            step = 5,
                            continuous = true,
                            enabled = blursEnabled,
                            valueLabel = { pct -> stringResource(R.string.blur_intensity_value, pct) },
                            onValueChange = { volumeIntensity = it },
                            onValueChangeFinished = { finalPct ->
                                Settings.System.putInt(
                                    cr,
                                    Settings.System.VOLUME_BLUR_INTENSITY,
                                    finalPct.coerceIn(MIN_BLUR_INTENSITY, MAX_BLUR_INTENSITY),
                                )
                            },
                        )

                        SettingSlider(
                            title = stringResource(R.string.zeroone_blur_opacity_title),
                            value = if (volumeOpacity < 0) DEFAULT_VOLUME_OPACITY_UI else volumeOpacity,
                            min = 0,
                            max = 100,
                            step = 5,
                            continuous = true,
                            enabled = blursEnabled,
                            valueLabel = { pct ->
                                if (volumeOpacity < 0) stringResource(R.string.zeroone_blur_opacity_default)
                                else stringResource(R.string.zeroone_blur_opacity_value, pct)
                            },
                            onValueChange = { volumeOpacity = it },
                            onValueChangeFinished = { finalPct ->
                                Settings.System.putInt(
                                    cr,
                                    Settings.System.VOLUME_BLUR_OPACITY,
                                    finalPct.coerceIn(0, 100),
                                )
                            },
                        )

                        Text(
                            text = stringResource(R.string.zeroone_blur_volume_zero_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }

                // 5. Dialogs and Toasts Card
                item {
                    SettingsCard(
                        title = stringResource(R.string.dialog_blur_section_title),
                        icon = Icons.Rounded.BlurOn,
                    ) {
                        SettingSwitch(
                            title = stringResource(R.string.dialog_blur_title),
                            subtitle = stringResource(R.string.dialog_blur_summary),
                            checked = dialogBlur && blursEnabled,
                            enabled = blursEnabled,
                            icon = Icons.Rounded.BlurOn,
                            onCheckedChange = { newValue ->
                                dialogBlur = newValue
                                Settings.System.putInt(
                                    cr,
                                    Settings.System.DIALOG_BLUR_ENABLED,
                                    if (newValue) 1 else 0,
                                )
                            },
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun BlurIllustration(
        enabled: Boolean,
        shadeIntensityPct: Float,
        shadeOpacityPct: Int,
        headsUpFrosted: Boolean,
        headsUpOpacityPct: Int,
        headsUpCornerRadiusDp: Int,
        volumeFrosted: Boolean,
        volumeOpacityPct: Int,
    ) {
        val context = LocalContext.current
        val colors = MaterialTheme.colorScheme

        val baseShadeColor = remember(context, colors.surfaceContainer) {
            runCatching {
                val fg = Color(context.getColor(com.android.internal.R.color.shade_panel_fg))
                val bg = Color(context.getColor(com.android.internal.R.color.shade_panel_bg))
                Color(ColorUtils.compositeColors(fg.toArgb(), bg.toArgb()))
            }.getOrElse { colors.surfaceContainer.copy(alpha = 0.65f) }
        }
        val shadeOverlayColor = if (!enabled) {
            colors.surfaceContainer
        } else if (shadeOpacityPct >= 0) {
            baseShadeColor.copy(alpha = (shadeOpacityPct / 100f).coerceIn(0f, 1f))
        } else {
            baseShadeColor
        }

        val previewBlurDp =
            (MAX_PREVIEW_BLUR_RADIUS_DP * shadeIntensityPct / DEFAULT_BLUR_INTENSITY.toFloat())
                .coerceAtLeast(0f)

        var wallpaperDrawable by remember { mutableStateOf<Drawable?>(null) }
        LaunchedEffect(context) {
            wallpaperDrawable = withContext(Dispatchers.IO) {
                runCatching { WallpaperManager.getInstance(context).drawable }.getOrNull()
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(332.dp)
                .clip(MaterialTheme.shapes.extraLarge)
                .background(
                    Brush.linearGradient(
                        listOf(
                            colors.primaryContainer.copy(alpha = 0.45f),
                            colors.tertiaryContainer.copy(alpha = 0.35f),
                        ),
                    ),
                )
                .border(
                    1.dp,
                    colors.outlineVariant.copy(alpha = 0.3f),
                    MaterialTheme.shapes.extraLarge,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(164.dp)
                    .height(292.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .border(4.dp, Color.Black.copy(alpha = 0.9f), RoundedCornerShape(32.dp))
                    .background(Color.Black)
                    .padding(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(26.dp)),
                ) {
                    WallpaperBackground(
                        drawable = wallpaperDrawable,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (enabled && previewBlurDp > 0f) {
                                    Modifier.blur(previewBlurDp.dp)
                                } else {
                                    Modifier
                                },
                            ),
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(shadeOverlayColor),
                    )

                    QSContent(
                        headsUpFrosted = headsUpFrosted,
                        headsUpOpacityPct = headsUpOpacityPct,
                        headsUpCornerRadiusDp = headsUpCornerRadiusDp,
                        volumeFrosted = volumeFrosted,
                        volumeOpacityPct = volumeOpacityPct,
                    )

                    StatusBar()
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color.Black),
                )
            }
        }
    }

    @Composable
    private fun WallpaperBackground(
        drawable: Drawable?,
        modifier: Modifier = Modifier,
    ) {
        if (drawable != null) {
            val painter = rememberDrawablePainter(drawable)
            Image(
                painter = painter,
                contentDescription = null,
                modifier = modifier,
                contentScale = ContentScale.Crop,
            )
        } else {
            Box(
                modifier = modifier.background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.secondaryContainer,
                        ),
                    ),
                ),
            )
        }
    }

    @Composable
    private fun rememberDrawablePainter(drawable: Drawable): Painter {
        return remember(drawable) {
            object : Painter() {
                override val intrinsicSize: Size
                    get() = Size(
                        drawable.intrinsicWidth.toFloat().coerceAtLeast(1f),
                        drawable.intrinsicHeight.toFloat().coerceAtLeast(1f),
                    )

                override fun DrawScope.onDraw() {
                    drawable.setBounds(0, 0, size.width.roundToInt(), size.height.roundToInt())
                    drawable.draw(drawContext.canvas.nativeCanvas)
                }
            }
        }
    }

    @Composable
    private fun StatusBar() {
        val formatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
        var time by remember { mutableStateOf(LocalTime.now().format(formatter)) }

        LaunchedEffect(Unit) {
            while (true) {
                time = LocalTime.now().format(formatter)
                delay(30_000)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                time,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .size(10.dp, 6.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)),
                )
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)),
                )
            }
        }
    }

    @Composable
    private fun QSContent(
        headsUpFrosted: Boolean,
        headsUpOpacityPct: Int,
        headsUpCornerRadiusDp: Int,
        volumeFrosted: Boolean,
        volumeOpacityPct: Int,
    ) {
        val colors = MaterialTheme.colorScheme
        val icons = listOf(
            Icons.Rounded.Wifi,
            Icons.Rounded.Bluetooth,
            Icons.Rounded.FlashlightOn,
            Icons.Rounded.Settings,
            Icons.Rounded.AirplanemodeActive,
            Icons.Rounded.Nfc,
            Icons.Rounded.Adb,
            Icons.Rounded.NotificationsActive,
        )

        val headsUpAlpha = when {
            !headsUpFrosted -> 1f
            headsUpOpacityPct >= 0 -> (headsUpOpacityPct / 100f).coerceIn(0.08f, 1f)
            else -> 0.62f
        }
        val volumeAlpha = when {
            !volumeFrosted && volumeOpacityPct < 0 -> 1f
            volumeOpacityPct >= 0 -> (volumeOpacityPct / 100f).coerceIn(0.08f, 1f)
            else -> 0.65f
        }

        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 28.dp, start = 10.dp, end = 10.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                // Live heads-up preview banner
                val previewHeadsUpRadius = if (headsUpCornerRadiusDp < 0) {
                    14.dp
                } else {
                    (headsUpCornerRadiusDp * 0.55f).coerceIn(0f, 18f).dp
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(previewHeadsUpRadius))
                        .background(colors.surfaceBright.copy(alpha = headsUpAlpha))
                        .border(
                            0.5.dp,
                            colors.outlineVariant.copy(alpha = if (headsUpFrosted) 0.45f else 0.2f),
                            RoundedCornerShape(previewHeadsUpRadius),
                        )
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(colors.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = colors.onPrimary,
                            modifier = Modifier.size(10.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.zeroone_blur_preview_headsup_title),
                            fontSize = 8.sp,
                            lineHeight = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.zeroone_blur_preview_headsup_body),
                            fontSize = 7.sp,
                            lineHeight = 8.sp,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                repeat(3) { rowIndex ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        repeat(2) { colIndex ->
                            val iconIndex = (rowIndex * 2 + colIndex) % icons.size
                            val active = rowIndex == 0 && colIndex == 0
                            Box(
                                modifier = Modifier
                                    .height(22.dp)
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (active) colors.primary else colors.surfaceBright,
                                    )
                                    .border(
                                        0.5.dp,
                                        colors.outlineVariant.copy(alpha = 0.2f),
                                        RoundedCornerShape(12.dp),
                                    ),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(
                                        imageVector = icons[iconIndex],
                                        contentDescription = null,
                                        modifier = Modifier.size(9.dp),
                                        tint = if (active) colors.onPrimary else colors.primary,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .height(2.5.dp)
                                            .weight(1f)
                                            .clip(RoundedCornerShape(1.5.dp))
                                            .background(
                                                if (active) colors.onPrimary.copy(alpha = 0.7f)
                                                else colors.onSurface.copy(alpha = 0.4f),
                                            ),
                                    )
                                }
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceBright),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.62f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(colors.primary),
                    )
                    Icon(
                        imageVector = Icons.Rounded.Brightness6,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .size(8.dp),
                        tint = colors.onPrimary,
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceBright),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(11.dp),
                            tint = colors.onSurface,
                        )
                    }
                }
            }

            // Live mini volume pill preview docked on the right edge
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp, top = 74.dp)
                    .width(20.dp)
                    .height(74.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceBright.copy(alpha = volumeAlpha))
                    .border(
                        0.5.dp,
                        colors.outlineVariant.copy(alpha = if (volumeFrosted) 0.5f else 0.25f),
                        CircleShape,
                    )
                    .padding(3.dp),
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.62f)
                        .clip(CircleShape)
                        .background(colors.primary),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = colors.onPrimary,
                        modifier = Modifier
                            .padding(bottom = 4.dp)
                            .size(9.dp),
                    )
                }
            }
        }
    }

    companion object {
        private const val MIN_BLUR_INTENSITY = 0
        private const val MAX_BLUR_INTENSITY = 200
        private const val DEFAULT_BLUR_INTENSITY = 100
        private const val DEFAULT_OPACITY = -1
        private const val DEFAULT_SHADE_OPACITY_UI = 60
        private const val DEFAULT_HEADSUP_OPACITY_UI = 65
        private const val DEFAULT_VOLUME_OPACITY_UI = 65
        private const val DEFAULT_CORNER_RADIUS_DP = -1
        private const val DEFAULT_CORNER_RADIUS_UI = 24
        private const val MAX_CORNER_RADIUS_DP = 32
        private const val MAX_PREVIEW_BLUR_RADIUS_DP = 34f
    }
}
