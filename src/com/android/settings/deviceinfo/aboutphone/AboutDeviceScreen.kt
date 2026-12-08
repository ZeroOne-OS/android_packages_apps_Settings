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
import android.text.format.Formatter
import android.view.View
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PermDeviceInformation
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Terminal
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
import androidx.compose.ui.draw.rotate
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.android.internal.logging.nano.MetricsProto.MetricsEvent
import com.android.settings.LegalSettings
import com.android.settings.R
import com.android.settings.core.SubSettingLauncher
import com.android.settings.deviceinfo.StorageDashboardFragment
import com.android.settings.deviceinfo.firmwareversion.AthenaVersion
import com.android.settings.deviceinfo.firmwareversion.FirmwareVersionSettings
import com.android.settings.deviceinfo.hardwareinfo.HardwareInfoFragment
import com.android.settings.wifi.tether.WifiDeviceNameTextValidator
import com.android.settingslib.DeviceInfoUtils
import com.android.settingslib.development.DevelopmentSettingsEnabler
import java.io.BufferedReader
import java.io.FileReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.zeroone.settings.ZeroOneHubLink
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.ConnectedNavRow
import org.zeroone.support.expressive.ExpressiveChip
import org.zeroone.support.expressive.ExpressiveSectionLabel
import org.zeroone.support.expressive.ExpressiveTone
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.IconBadgeShape
import org.zeroone.support.expressive.LocalIconBadgeShape
import org.zeroone.support.expressive.WavyLinearProgressBar
import org.zeroone.support.expressive.ZeroOneExpressiveTheme
import org.zeroone.support.expressive.expressiveSquish
import org.zeroone.support.expressive.rememberHaptic
import org.zeroone.support.expressive.rememberIconBadgeShape

private const val PROP_ZEROONE_VERSION = "ro.zeroone.version"
private const val PROP_LINEAGE_VERSION = "ro.lineage.display.version"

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
    /** ATHENA: full ro.athena.version; empty when this is not an ATHENA build. */
    val athenaVersion: String,
    /** ATHENA: "<display version> (<build type>)". */
    val athenaSummary: String,
    /** ATHENA: "Maintainer: <name>", empty when none is set. */
    val athenaMaintainer: String,
    val lineageVersion: String,
    val androidVersion: String,
    val securityPatch: String,
    val buildNumber: String,
    val kernelShort: String,
    val kernelFull: String,
    val socLabel: String,
    val ramGb: Int,
    val romGb: String,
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
    var showAthenaDialog by remember { mutableStateOf(false) }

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
            // 1. Expressive Device Hero (shaped backdrop + 01 handset + chips + Copy/Hub pills)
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
                        if (data.athenaVersion.isNotEmpty()) {
                            appendLine("ATHENA: ${data.athenaVersion}")
                            if (data.athenaMaintainer.isNotEmpty()) {
                                appendLine(data.athenaMaintainer)
                            }
                        } else {
                            appendLine("ZeroOne OS: ${data.zeroOneVersion}")
                        }
                        appendLine("Android: ${data.androidVersion}")
                        if (data.securityPatch.isNotBlank()) {
                            appendLine("Security Patch: ${data.securityPatch}")
                        }
                        appendLine("Kernel: ${data.kernelShort}")
                        appendLine("Build: ${data.buildNumber}")
                        appendLine("Hardware: ${data.socLabel} · ${data.ramGb} GB RAM · ${data.romGb} GB")
                    }.trim()
                    copyToClipboard(context, context.getString(R.string.about_settings), summaryText)
                },
                onOpenHub = {
                    haptic(Haptic.CLICK)
                    runCatching { context.startActivity(ZeroOneHubLink.intent(null)) }
                },
            )

            // 2. Storage Card with Wavy Progress Bar
            AboutStorageCard(
                usedLabel = data.usedStorageFormatted,
                totalLabel = data.totalStorageFormatted,
                fraction = data.storageUsedFraction,
                onClick = {
                    haptic(Haptic.CLICK)
                    launchStorageSettings(context)
                },
            )

            // 3. Software Connected Group
            val softwareCount = if (data.securityPatch.isNotBlank()) 5 else 4
            var swIdx = 0
            ConnectedGroup(label = stringResource(R.string.about_bento_section_software)) {
                if (data.athenaVersion.isNotEmpty()) {
                    // ATHENA build: the version row shows ATHENA; tap for the full version.
                    ConnectedNavRow(
                        title = stringResource(R.string.athena_version_title),
                        summary = data.athenaSummary,
                        icon = Icons.Rounded.AutoAwesome,
                        tone = ExpressiveTone.PRIMARY,
                        index = swIdx++,
                        count = softwareCount,
                        onClick = { showAthenaDialog = true },
                        onLongClick = {
                            copyToClipboard(
                                context,
                                context.getString(R.string.athena_version_title),
                                data.athenaVersion,
                            )
                        },
                    )
                } else ConnectedNavRow(
                    title = stringResource(R.string.zeroone_about_zeroone_version),
                    summary = "${data.zeroOneVersion} · zero-17",
                    icon = Icons.Rounded.AutoAwesome,
                    tone = ExpressiveTone.PRIMARY,
                    index = swIdx++,
                    count = softwareCount,
                    onClick = { runCatching { context.startActivity(ZeroOneHubLink.intent("about")) } },
                    onLongClick = {
                        copyToClipboard(
                            context,
                            context.getString(R.string.zeroone_about_zeroone_version),
                            data.zeroOneVersion,
                        )
                    },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.firmware_version),
                    summary = buildString {
                        append(data.androidVersion)
                        if (data.lineageVersion.isNotBlank()) {
                            append(" · ")
                            append(data.lineageVersion)
                        }
                    },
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
                if (data.securityPatch.isNotBlank()) {
                    ConnectedNavRow(
                        title = stringResource(R.string.security_patch),
                        summary = data.securityPatch,
                        icon = Icons.Rounded.Security,
                        tone = ExpressiveTone.TERTIARY,
                        index = swIdx++,
                        count = softwareCount,
                        onClick = { actions.onSecurityPatchClick() },
                        onLongClick = {
                            copyToClipboard(
                                context,
                                context.getString(R.string.security_patch),
                                data.securityPatch,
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

            // 4. Hardware Connected Group
            ConnectedGroup(label = stringResource(R.string.about_bento_section_hardware)) {
                ConnectedNavRow(
                    title = stringResource(R.string.model_info),
                    summary = "${Build.MODEL} (${Build.DEVICE})",
                    icon = Icons.Rounded.PhoneAndroid,
                    tone = ExpressiveTone.PRIMARY,
                    index = 0,
                    count = 4,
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
                    title = stringResource(R.string.about_bento_spec_processor),
                    summary = data.socLabel,
                    icon = Icons.Rounded.Memory,
                    tone = ExpressiveTone.TEAL,
                    index = 1,
                    count = 4,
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
                            context.getString(R.string.about_bento_spec_processor),
                            data.socLabel,
                        )
                    },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.about_bento_spec_memory),
                    summary = "${data.ramGb} GB RAM · ${data.romGb} GB",
                    icon = Icons.Rounded.Dns,
                    tone = ExpressiveTone.TERTIARY,
                    index = 2,
                    count = 4,
                    onClick = {
                        launchStorageSettings(context)
                    },
                )
                ConnectedNavRow(
                    title = stringResource(R.string.status_imei),
                    summary = stringResource(R.string.zeroone_about_imei_hold),
                    icon = Icons.Rounded.SimCard,
                    tone = ExpressiveTone.CORAL,
                    index = 3,
                    count = 4,
                    onClick = {
                        launchSubSetting(
                            context,
                            MyDeviceInfoFragment::class.java.name,
                            R.string.more_device_info,
                        )
                    },
                )
            }

            // 5. Legal, Regulatory & Full Device Details (keeps every AOSP row 1 tap away)
            ConnectedGroup(label = stringResource(R.string.about_bento_section_details)) {
                ConnectedNavRow(
                    title = stringResource(R.string.legal_information),
                    summary = stringResource(R.string.regulatory_labels),
                    icon = Icons.Rounded.Gavel,
                    tone = ExpressiveTone.AMBER,
                    index = 0,
                    count = 2,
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
                    index = 1,
                    count = 2,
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

    if (showAthenaDialog) {
        AlertDialog(
            onDismissRequest = { showAthenaDialog = false },
            title = { Text(stringResource(R.string.athena_version_title)) },
            text = {
                Text(
                    buildString {
                        append(data.athenaVersion)
                        if (data.athenaMaintainer.isNotEmpty()) {
                            append("\n")
                            append(data.athenaMaintainer)
                        }
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { showAthenaDialog = false }) {
                    Text(stringResource(android.R.string.ok))
                }
            },
        )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutExpressiveHero(
    data: AboutDeviceSnapshot,
    onRenameClick: () -> Unit,
    onCopyInfo: () -> Unit,
    onOpenHub: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val badgeStyle = LocalIconBadgeShape.current
    val backdropShape = rememberIconBadgeShape(
        badgeStyle = if (badgeStyle == IconBadgeShape.NONE) IconBadgeShape.SQUIRCLE else badgeStyle,
        lobes = 10,
        depth = 0.065f,
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Shaped cookie backdrop + stylized handset emblem ("01")
        Box(
            modifier = Modifier
                .size(124.dp)
                .clip(backdropShape)
                .background(colors.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .width(54.dp)
                    .height(92.dp)
                    .rotate(-8f),
                shape = RoundedCornerShape(14.dp),
                color = colors.primary,
                border = BorderStroke(2.dp, colors.onPrimary.copy(alpha = 0.28f)),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "01",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = colors.onPrimary,
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = data.deviceName,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = data.canEditDeviceName, onClick = onRenameClick)
                .padding(horizontal = 8.dp, vertical = 2.dp),
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = "${Build.DEVICE} · ${data.ramGb} GB · ${data.romGb} GB",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(14.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ExpressiveChip(
                label = "Android ${data.androidVersion}",
                icon = Icons.Rounded.Android,
                containerColor = colors.surfaceContainerLowest,
                contentColor = colors.onSurface,
            )
            ExpressiveChip(
                label = if (data.athenaVersion.isNotEmpty()) "ATHENA ${data.athenaSummary}"
                else "ZeroOne OS ${data.zeroOneVersion}",
                icon = Icons.Rounded.AutoAwesome,
                containerColor = colors.surfaceContainerLowest,
                contentColor = colors.onSurface,
            )
            ExpressiveChip(
                label = data.socLabel,
                icon = Icons.Rounded.Memory,
                containerColor = colors.surfaceContainerLowest,
                contentColor = colors.onSurface,
            )
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HeroActionPill(
                label = stringResource(R.string.zeroone_about_copy_info),
                icon = Icons.Rounded.ContentCopy,
                onClick = onCopyInfo,
                modifier = Modifier.weight(1f),
            )
            HeroActionPill(
                label = stringResource(R.string.zeroone_about_open_hub),
                icon = Icons.Rounded.AutoAwesome,
                onClick = onOpenHub,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun HeroActionPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = colors.secondaryContainer,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .expressiveSquish(scaleDown = 0.96f)
            .semantics { contentDescription = label },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.onSecondaryContainer,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSecondaryContainer,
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

private fun readFastPlaceholder(context: Context): AboutDeviceSnapshot {
    val deviceName = Settings.Global.getString(
        context.contentResolver,
        Settings.Global.DEVICE_NAME,
    )?.takeIf { it.isNotBlank() } ?: Build.MODEL
    val romGb = SpecUtils.getTotalInternalMemorySize()
    return AboutDeviceSnapshot(
        deviceName = deviceName,
        zeroOneVersion = SystemProperties.get(PROP_ZEROONE_VERSION, Build.VERSION.RELEASE)
            .ifBlank { Build.VERSION.RELEASE },
        athenaVersion = AthenaVersion.getVersion(),
        athenaSummary = if (AthenaVersion.isAthenaBuild()) {
            AthenaVersion.getSummary(context).toString()
        } else "",
        athenaMaintainer = AthenaVersion.getMaintainerLine(context)?.toString().orEmpty(),
        lineageVersion = SystemProperties.get(PROP_LINEAGE_VERSION, ""),
        androidVersion = Build.VERSION.RELEASE,
        securityPatch = DeviceInfoUtils.getSecurityPatch().orEmpty(),
        buildNumber = BidiFormatter.getInstance().unicodeWrap(Build.DISPLAY),
        kernelShort = DeviceInfoUtils.getFormattedKernelVersion(context),
        kernelFull = DeviceInfoUtils.getFormattedKernelVersion(context),
        socLabel = readSocLabel(),
        ramGb = SpecUtils.getTotalRAM(),
        romGb = romGb,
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
