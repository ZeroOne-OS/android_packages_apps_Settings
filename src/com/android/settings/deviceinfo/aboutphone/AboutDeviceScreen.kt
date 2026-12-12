/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.deviceinfo.aboutphone

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.os.SystemProperties
import android.provider.Settings
import android.text.BidiFormatter
import android.text.format.DateFormat
import android.text.format.Formatter
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PermDeviceInformation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.android.internal.logging.nano.MetricsProto.MetricsEvent
import com.android.settings.LegalSettings
import com.android.settings.R
import com.android.settings.core.SubSettingLauncher
import com.android.settings.deviceinfo.StorageDashboardFragment
import com.android.settings.deviceinfo.firmwareversion.FirmwareVersionSettings
import com.android.settings.deviceinfo.hardwareinfo.HardwareInfoFragment
import com.android.settings.wifi.tether.WifiDeviceNameTextValidator
import com.android.settingslib.DeviceInfoUtils
import com.android.settingslib.development.DevelopmentSettingsEnabler
import java.io.BufferedReader
import java.io.FileReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.zeroone.settings.ZeroOneHubLink
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.ConnectedNavRow
import org.zeroone.support.expressive.ExpressiveSectionLabel
import org.zeroone.support.expressive.ExpressiveTone
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.WavyLinearProgressBar
import org.zeroone.support.expressive.ZeroOneExpressiveTheme
import org.zeroone.support.expressive.expressiveSquish
import org.zeroone.support.expressive.rememberHaptic

private const val PROP_ZEROONE_VERSION = "ro.zeroone.version"
private const val PROP_ZEROONE_RELEASE_TYPE = "ro.zeroone.releasetype"
private const val PROP_ZEROONE_BUILD_VARIANT = "ro.zeroone.build.variant"
private const val PROP_VENDOR_SECURITY_PATCH = "ro.vendor.build.security_patch"
private const val PROP_BUILD_DATE_UTC = "ro.build.date.utc"

/** Reactive refresh handle so [AboutDevice] can trigger instant Compose updates. */
class AboutDeviceRefreshState {
    var tick by mutableIntStateOf(0)
        private set

    fun notifyChanged() {
        tick += 1
    }
}

/** Callback bridge from Compose UI to [AboutDevice] fragment host. */
interface AboutDeviceActions {
    fun onRequestRenameDevice(newName: String)
    fun onSecurityPatchClick()
    fun onBuildNumberClick()
}

/** Creates the ComposeView hosted by [AboutDevice]. */
fun createAboutDeviceComposeView(
    context: Context,
    refreshState: AboutDeviceRefreshState,
    actions: AboutDeviceActions,
): View = ComposeView(context).apply {
    setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
    setContent {
        ZeroOneExpressiveTheme {
            AboutDeviceScreen(
                refreshTick = refreshState.tick,
                actions = actions,
            )
        }
    }
}

private data class AboutDeviceSnapshot(
    val deviceName: String,
    val zeroOneVersion: String,
    val releaseType: String,
    val buildVariant: String,
    val buildDateShort: String,
    val maintainer: String,
    val androidVersion: String,
    val securityPatch: String,
    val vendorSecurityPatch: String,
    val buildNumber: String,
    val kernelShort: String,
    val kernelFull: String,
    val socLabel: String,
    val ramGb: Int,
    val romGb: String,
    val batteryMah: Int,
    val displaySummary: String,
    val usedStorageFormatted: String,
    val totalStorageFormatted: String,
    val storageUsedFraction: Float,
    val devOptionsEnabled: Boolean,
    val canEditDeviceName: Boolean,
)

@Composable
private fun AboutDeviceScreen(
    refreshTick: Int,
    actions: AboutDeviceActions,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scrollState = rememberScrollState()
    val nestedScrollInterop = rememberNestedScrollInteropConnection()
    val haptic = rememberHaptic()

    var resumeTick by remember { mutableIntStateOf(0) }
    var snapshot by remember { mutableStateOf<AboutDeviceSnapshot?>(null) }
    var showFullKernel by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeTick += 1
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose { lifecycleOwner.lifecycle.removeObserver(lifecycleObserver) }
    }

    LaunchedEffect(context, refreshTick, resumeTick) {
        snapshot = withContext(Dispatchers.IO) { readAboutSnapshot(context) }
    }

    val data = snapshot ?: remember(context) { readFastPlaceholder(context) }
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(nestedScrollInterop)
                .verticalScroll(scrollState)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Flagship ZeroOne OS Hero Poster Card
            AboutExpressiveHero(
                data = data,
                onRenameClick = {
                    if (data.canEditDeviceName) {
                        haptic(Haptic.CLICK)
                        showRenameDialog = true
                    }
                },
                onCopyInfo = {
                    haptic(Haptic.CONFIRM)
                    val summaryText = buildString {
                        appendLine("Device: ${data.deviceName} (${Build.MODEL} / ${Build.DEVICE})")
                        appendLine("ZeroOne OS: ${formatZeroOneSummary(data)}")
                        appendLine("Android: ${data.androidVersion}")
                        if (data.securityPatch.isNotBlank()) {
                            appendLine("Security Patch: ${data.securityPatch}")
                        }
                        if (data.vendorSecurityPatch.isNotBlank()) {
                            appendLine("Vendor Patch: ${data.vendorSecurityPatch}")
                        }
                        if (data.maintainer.isNotBlank()) {
                            appendLine("Maintainer: ${data.maintainer}")
                        }
                        appendLine("Kernel: ${data.kernelShort}")
                        appendLine("Build: ${data.buildNumber}")
                        appendLine("Hardware: ${data.socLabel} · ${data.ramGb} GB RAM · ${data.romGb} GB")
                        if (data.batteryMah > 0) {
                            appendLine("Battery: ${data.batteryMah} mAh")
                        }
                        if (data.displaySummary.isNotBlank()) {
                            appendLine("Display: ${data.displaySummary}")
                        }
                    }.trim()
                    copyToClipboard(context, context.getString(R.string.about_settings), summaryText)
                },
                onOpenHub = {
                    haptic(Haptic.CLICK)
                    runCatching { context.startActivity(ZeroOneHubLink.intent(null)) }
                },
            )

            // 2. 2x2 Hardware Bento Spec Grid
            AboutHardwareBentoGrid(
                data = data,
                onOpenHardware = {
                    haptic(Haptic.CLICK)
                    launchSubSetting(
                        context,
                        HardwareInfoFragment::class.java.name,
                        R.string.model_info,
                    )
                },
                onOpenStorage = {
                    haptic(Haptic.CLICK)
                    launchStorageSettings(context)
                },
                onCopySpec = { label, value ->
                    haptic(Haptic.CONFIRM)
                    copyToClipboard(context, label, value)
                },
            )

            // 3. Storage Card with Wavy Progress Bar
            AboutStorageCard(
                usedLabel = data.usedStorageFormatted,
                totalLabel = data.totalStorageFormatted,
                fraction = data.storageUsedFraction,
                onClick = {
                    haptic(Haptic.CLICK)
                    launchStorageSettings(context)
                },
            )

            // 4. Software & Security Connected Group
            val hasPatch = data.securityPatch.isNotBlank()
            val hasMaintainer = data.maintainer.isNotBlank()
            val softwareCount = 4 + (if (hasPatch) 1 else 0) + (if (hasMaintainer) 1 else 0)
            var swIdx = 0
            val zeroOneSummary = formatZeroOneSummary(data)
            val patchSummary = buildString {
                append(data.securityPatch)
                if (data.vendorSecurityPatch.isNotBlank()) {
                    append(" · ")
                    append(
                        stringResource(
                            R.string.about_bento_vendor_patch_suffix,
                            data.vendorSecurityPatch,
                        ),
                    )
                }
            }

            ConnectedGroup(label = stringResource(R.string.about_bento_section_software)) {
                ConnectedNavRow(
                    title = stringResource(R.string.zeroone_about_zeroone_version),
                    summary = zeroOneSummary,
                    icon = Icons.Rounded.AutoAwesome,
                    tone = ExpressiveTone.PRIMARY,
                    badge = if (data.releaseType.equals("OFFICIAL", ignoreCase = true)) {
                        stringResource(R.string.about_bento_official_badge)
                    } else null,
                    index = swIdx++,
                    count = softwareCount,
                    onClick = { runCatching { context.startActivity(ZeroOneHubLink.intent("about")) } },
                    onLongClick = {
                        copyToClipboard(
                            context,
                            context.getString(R.string.zeroone_about_zeroone_version),
                            zeroOneSummary,
                        )
                    },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.firmware_version),
                    summary = data.androidVersion,
                    icon = Icons.Rounded.Android,
                    tone = ExpressiveTone.TEAL,
                    index = swIdx++,
                    count = softwareCount,
                    onClick = {
                        launchSubSetting(
                            context,
                            FirmwareVersionSettings::class.java.name,
                            R.string.firmware_version,
                        )
                    },
                )
                if (hasPatch) {
                    ConnectedNavRow(
                        title = stringResource(R.string.security_patch),
                        summary = patchSummary,
                        icon = Icons.Rounded.Security,
                        tone = ExpressiveTone.TERTIARY,
                        index = swIdx++,
                        count = softwareCount,
                        onClick = { actions.onSecurityPatchClick() },
                        onLongClick = {
                            copyToClipboard(
                                context,
                                context.getString(R.string.security_patch),
                                patchSummary,
                            )
                        },
                    )
                }
                if (hasMaintainer) {
                    ConnectedNavRow(
                        title = stringResource(R.string.about_bento_maintainer_title),
                        summary = data.maintainer,
                        icon = Icons.Rounded.Person,
                        tone = ExpressiveTone.AMBER,
                        index = swIdx++,
                        count = softwareCount,
                        onClick = {
                            haptic(Haptic.CONFIRM)
                            copyToClipboard(
                                context,
                                context.getString(R.string.about_bento_maintainer_title),
                                data.maintainer,
                            )
                        },
                    )
                }
                ConnectedNavRow(
                    title = stringResource(R.string.kernel_version),
                    summary = if (showFullKernel) data.kernelFull else data.kernelShort,
                    icon = Icons.Rounded.Terminal,
                    tone = ExpressiveTone.CORAL,
                    index = swIdx++,
                    count = softwareCount,
                    onClick = { showFullKernel = !showFullKernel },
                    onLongClick = {
                        copyToClipboard(
                            context,
                            context.getString(R.string.kernel_version),
                            data.kernelFull,
                        )
                    },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.build_number),
                    summary = data.buildNumber,
                    icon = Icons.Rounded.Code,
                    tone = ExpressiveTone.MINT,
                    badge = if (data.devOptionsEnabled) {
                        stringResource(R.string.about_bento_dev_enabled_badge)
                    } else null,
                    trailingIcon = Icons.Rounded.ContentCopy,
                    monoSummary = true,
                    index = swIdx,
                    count = softwareCount,
                    onClick = {
                        actions.onBuildNumberClick()
                        resumeTick += 1
                    },
                    onLongClick = {
                        copyToClipboard(
                            context,
                            context.getString(R.string.build_number),
                            data.buildNumber,
                        )
                    },
                )
            }

            // 5. Device Details & Legal Connected Group
            ConnectedGroup(label = stringResource(R.string.about_bento_section_details)) {
                ConnectedNavRow(
                    title = stringResource(R.string.model_info),
                    summary = "${Build.MODEL} (${Build.DEVICE})",
                    icon = Icons.Rounded.PhoneAndroid,
                    tone = ExpressiveTone.PRIMARY,
                    index = 0,
                    count = 3,
                    onClick = {
                        launchSubSetting(
                            context,
                            HardwareInfoFragment::class.java.name,
                            R.string.model_info,
                        )
                    },
                    onLongClick = {
                        copyToClipboard(
                            context,
                            context.getString(R.string.model_info),
                            "${Build.MODEL} (${Build.DEVICE})",
                        )
                    },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.legal_information),
                    summary = stringResource(R.string.regulatory_labels),
                    icon = Icons.Rounded.Gavel,
                    tone = ExpressiveTone.AMBER,
                    index = 1,
                    count = 3,
                    onClick = {
                        launchSubSetting(
                            context,
                            LegalSettings::class.java.name,
                            R.string.legal_information,
                        )
                    },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.more_device_info),
                    summary = stringResource(R.string.about_bento_more_info_summary),
                    icon = Icons.Rounded.PermDeviceInformation,
                    tone = ExpressiveTone.MINT,
                    index = 2,
                    count = 3,
                    onClick = {
                        launchSubSetting(
                            context,
                            MyDeviceInfoFragment::class.java.name,
                            R.string.more_device_info,
                        )
                    },
                )
            }
        }
    }

    if (showRenameDialog) {
        RenameDeviceDialog(
            currentName = data.deviceName,
            onDismiss = { showRenameDialog = false },
            onConfirm = { newName ->
                showRenameDialog = false
                if (newName != data.deviceName) {
                    actions.onRequestRenameDevice(newName)
                }
            },
        )
    }
}

@Composable
private fun AboutExpressiveHero(
    data: AboutDeviceSnapshot,
    onRenameClick: () -> Unit,
    onCopyInfo: () -> Unit,
    onOpenHub: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isOfficial = data.releaseType.equals("OFFICIAL", ignoreCase = true)
    val heroBrush = Brush.linearGradient(
        colors = listOf(
            colors.primaryContainer,
            colors.secondaryContainer.copy(alpha = 0.85f),
        ),
    )

    Surface(
        shape = RoundedCornerShape(32.dp),
        color = colors.primaryContainer,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(heroBrush)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top bar: ZeroOne OS brand pill + Release / Date badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.primary.copy(alpha = 0.18f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "ZeroOne OS ${data.zeroOneVersion}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.onPrimaryContainer,
                        )
                    }
                }

                if (data.releaseType.isNotBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = if (isOfficial) colors.primary else colors.surfaceContainerLowest,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (isOfficial) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = null,
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            Text(
                                text = buildString {
                                    append(data.releaseType.uppercase(Locale.US))
                                    if (data.buildVariant.isNotBlank()) {
                                        append(" · ")
                                        append(data.buildVariant)
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isOfficial) colors.onPrimary else colors.onSurface,
                            )
                        }
                    }
                }
            }

            // Center: Refined 01 Monogram + Editable Device Identity
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.primary,
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(64.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "01",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-1).sp,
                            color = colors.onPrimary,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = data.canEditDeviceName, onClick = onRenameClick)
                            .padding(vertical = 2.dp),
                    ) {
                        Text(
                            text = data.deviceName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (data.canEditDeviceName) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.about_bento_tap_to_rename),
                                tint = colors.onPrimaryContainer.copy(alpha = 0.72f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    Text(
                        text = buildString {
                            append(Build.MODEL)
                            append(" · ")
                            append(Build.DEVICE)
                            if (data.buildDateShort.isNotBlank()) {
                                append(" · ")
                                append(data.buildDateShort)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = colors.onPrimaryContainer.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Bottom Action Pills: Copy Info & Open ZeroOne Hub
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HeroActionPill(
                    label = stringResource(R.string.zeroone_about_copy_info),
                    icon = Icons.Rounded.ContentCopy,
                    containerColor = colors.surfaceContainerLowest.copy(alpha = 0.88f),
                    contentColor = colors.onSurface,
                    onClick = onCopyInfo,
                    modifier = Modifier.weight(1f),
                )
                HeroActionPill(
                    label = stringResource(R.string.zeroone_about_open_hub),
                    icon = Icons.Rounded.AutoAwesome,
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                    onClick = onOpenHub,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun AboutHardwareBentoGrid(
    data: AboutDeviceSnapshot,
    onOpenHardware: () -> Unit,
    onOpenStorage: () -> Unit,
    onCopySpec: (String, String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val procTitle = stringResource(R.string.about_bento_spec_processor)
    val memTitle = stringResource(R.string.about_bento_spec_memory)
    val dispTitle = stringResource(R.string.about_bento_spec_display)
    val batTitle = stringResource(R.string.about_bento_spec_battery)

    val memValue = "${data.ramGb} GB RAM"
    val memSub = "${data.romGb} GB ROM"
    val batValue = if (data.batteryMah > 0) {
        stringResource(R.string.about_bento_battery_value, data.batteryMah)
    } else {
        stringResource(R.string.device_info_default)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        ExpressiveSectionLabel(text = stringResource(R.string.about_bento_section_hardware))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HardwareBentoTile(
                    title = procTitle,
                    value = data.socLabel,
                    subtitle = Build.HARDWARE,
                    icon = Icons.Rounded.Memory,
                    iconBg = colors.primaryContainer,
                    iconTint = colors.onPrimaryContainer,
                    onClick = onOpenHardware,
                    onLongClick = { onCopySpec(procTitle, data.socLabel) },
                    modifier = Modifier.weight(1f),
                )
                HardwareBentoTile(
                    title = memTitle,
                    value = memValue,
                    subtitle = memSub,
                    icon = Icons.Rounded.Dns,
                    iconBg = colors.secondaryContainer,
                    iconTint = colors.onSecondaryContainer,
                    onClick = onOpenStorage,
                    onLongClick = { onCopySpec(memTitle, "$memValue · $memSub") },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HardwareBentoTile(
                    title = dispTitle,
                    value = data.displaySummary.ifBlank { stringResource(R.string.device_info_default) },
                    subtitle = Build.DEVICE,
                    icon = Icons.Rounded.Smartphone,
                    iconBg = colors.tertiaryContainer,
                    iconTint = colors.onTertiaryContainer,
                    onClick = onOpenHardware,
                    onLongClick = { onCopySpec(dispTitle, data.displaySummary) },
                    modifier = Modifier.weight(1f),
                )
                HardwareBentoTile(
                    title = batTitle,
                    value = batValue,
                    subtitle = stringResource(R.string.model_info),
                    icon = Icons.Rounded.BatteryFull,
                    iconBg = colors.primaryContainer.copy(alpha = 0.72f),
                    iconTint = colors.onPrimaryContainer,
                    onClick = onOpenHardware,
                    onLongClick = { onCopySpec(batTitle, batValue) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HardwareBentoTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainerLowest,
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .expressiveSquish(scaleDown = 0.96f)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun HeroActionPill(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        modifier = modifier
            .defaultMinSize(minHeight = 46.dp)
            .expressiveSquish(scaleDown = 0.96f)
            .semantics { contentDescription = label },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AboutStorageCard(
    usedLabel: String,
    totalLabel: String,
    fraction: Float,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        ExpressiveSectionLabel(text = stringResource(R.string.storage_settings))
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerLowest,
            modifier = Modifier
                .fillMaxWidth()
                .expressiveSquish(scaleDown = 0.97f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = usedLabel,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.zeroone_about_storage_used_of, totalLabel),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
                WavyLinearProgressBar(
                    progress = fraction.coerceIn(0.03f, 1f),
                    color = colors.primary,
                    trackColor = colors.surfaceContainerHighest,
                )
            }
        }
    }
}

@Composable
private fun RenameDeviceDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val validator = remember { WifiDeviceNameTextValidator() }
    var text by remember(currentName) { mutableStateOf(currentName) }
    val trimmed = text.trim()
    val valid = trimmed.isNotEmpty() && validator.isTextValid(trimmed)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.my_device_info_device_name_preference_title),
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    isError = !valid,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!valid) {
                    Text(
                        text = stringResource(R.string.about_bento_rename_error),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = { onConfirm(trimmed) }) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}

private fun formatZeroOneSummary(data: AboutDeviceSnapshot): String = buildString {
    append(data.zeroOneVersion)
    if (data.buildVariant.isNotBlank()) {
        append(" · ")
        append(data.buildVariant)
    }
    if (data.buildDateShort.isNotBlank()) {
        append(" · ")
        append(data.buildDateShort)
    }
}

private fun readFastPlaceholder(context: Context): AboutDeviceSnapshot {
    val deviceName = Settings.Global.getString(
        context.contentResolver,
        Settings.Global.DEVICE_NAME,
    )?.takeIf { it.isNotBlank() } ?: Build.MODEL
    val romGb = SpecUtils.getTotalInternalMemorySize()
    val maintainer = runCatching {
        context.getString(R.string.zeroone_maintainer).trim()
    }.getOrDefault("")
    return AboutDeviceSnapshot(
        deviceName = deviceName,
        zeroOneVersion = SystemProperties.get(PROP_ZEROONE_VERSION, Build.VERSION.RELEASE)
            .ifBlank { Build.VERSION.RELEASE },
        releaseType = SystemProperties.get(PROP_ZEROONE_RELEASE_TYPE, "").trim(),
        buildVariant = SystemProperties.get(PROP_ZEROONE_BUILD_VARIANT, "").trim(),
        buildDateShort = formatBuildDateShort(),
        maintainer = maintainer,
        androidVersion = Build.VERSION.RELEASE,
        securityPatch = DeviceInfoUtils.getSecurityPatch().orEmpty(),
        vendorSecurityPatch = formatSecurityPatchProp(
            SystemProperties.get(PROP_VENDOR_SECURITY_PATCH, "").trim(),
        ),
        buildNumber = BidiFormatter.getInstance().unicodeWrap(Build.DISPLAY),
        kernelShort = DeviceInfoUtils.getFormattedKernelVersion(context),
        kernelFull = DeviceInfoUtils.getFormattedKernelVersion(context),
        socLabel = readSocLabel(),
        ramGb = SpecUtils.getTotalRAM(),
        romGb = romGb,
        batteryMah = runCatching { SpecUtils.getBatteryCapacity(context) }.getOrDefault(0),
        displaySummary = readDisplaySummary(context),
        usedStorageFormatted = "--",
        totalStorageFormatted = "$romGb GB",
        storageUsedFraction = 0.35f,
        devOptionsEnabled = DevelopmentSettingsEnabler.isDevelopmentSettingsEnabled(context),
        canEditDeviceName = runCatching {
            context.resources.getBoolean(R.bool.config_show_device_name)
        }.getOrDefault(true),
    )
}

private fun readAboutSnapshot(context: Context): AboutDeviceSnapshot {
    val base = readFastPlaceholder(context)
    val (usedText, totalText, usedFraction) = readStorageUsage(context)
    val fullKernel = readFullKernelVersion(base.kernelShort)
    return base.copy(
        kernelFull = fullKernel,
        usedStorageFormatted = usedText,
        totalStorageFormatted = totalText,
        storageUsedFraction = usedFraction,
    )
}

private fun formatBuildDateShort(): String {
    val utcSeconds = SystemProperties.getLong(PROP_BUILD_DATE_UTC, 0L)
    if (utcSeconds <= 0L) return ""
    return runCatching {
        val pattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "dMMMyyyy")
        SimpleDateFormat(pattern, Locale.getDefault()).format(Date(utcSeconds * 1000L))
    }.getOrDefault("")
}

private fun formatSecurityPatchProp(raw: String): String {
    if (raw.isBlank()) return ""
    return runCatching {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(raw) ?: return raw
        val pattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "dMMMyyyy")
        SimpleDateFormat(pattern, Locale.getDefault()).format(parsed)
    }.getOrDefault(raw)
}

private fun readDisplaySummary(context: Context): String = runCatching {
    val wm = context.getSystemService(WindowManager::class.java)
    val bounds = wm?.maximumWindowMetrics?.bounds
    val res = if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
        "${bounds.width()}×${bounds.height()}"
    } else {
        SpecUtils.getScreenRes(context).replace(" x ", "×")
    }
    @Suppress("DEPRECATION")
    val display = context.display ?: wm?.defaultDisplay
    val maxHz = display?.supportedModes?.maxOfOrNull { it.refreshRate }?.toInt() ?: 0
    if (maxHz > 0) "$res · $maxHz Hz" else res
}.getOrDefault("")

private fun readSocLabel(): String {
    val model = Build.SOC_MODEL
    if (model != Build.UNKNOWN && model.isNotBlank()) {
        val mfg = Build.SOC_MANUFACTURER
        return if (mfg != Build.UNKNOWN && mfg.isNotBlank() && !model.contains(mfg, ignoreCase = true)) {
            "$mfg $model"
        } else {
            model
        }
    }
    return Build.HARDWARE
}

private fun readStorageUsage(context: Context): Triple<String, String, Float> =
    runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes.coerceAtLeast(1L)
        val avail = stat.availableBytes.coerceIn(0L, total)
        val used = total - avail
        Triple(
            Formatter.formatShortFileSize(context, used),
            Formatter.formatShortFileSize(context, total),
            (used.toFloat() / total.toFloat()).coerceIn(0f, 1f),
        )
    }.getOrElse { Triple("--", "--", 0f) }

private fun readFullKernelVersion(fallback: String): String =
    runCatching {
        BufferedReader(FileReader("/proc/version"), 256).use { it.readLine() }
            ?.takeIf { it.isNotBlank() } ?: fallback
    }.getOrDefault(fallback)

private fun launchStorageSettings(context: Context) {
    val launched = runCatching {
        context.startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS))
        true
    }.getOrDefault(false)
    if (!launched) {
        launchSubSetting(
            context,
            StorageDashboardFragment::class.java.name,
            R.string.storage_settings,
        )
    }
}

private fun launchSubSetting(context: Context, destination: String, titleRes: Int) {
    SubSettingLauncher(context)
        .setDestination(destination)
        .setTitleRes(titleRes)
        .setArguments(Bundle())
        .setSourceMetricsCategory(MetricsEvent.DEVICEINFO)
        .launch()
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show()
}
