/*
 * SPDX-FileCopyrightText: 2026 ATHENA
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.deviceinfo.firmwareversion;

import android.content.Context;
import android.os.SystemProperties;
import android.text.TextUtils;

import com.android.settings.R;

/**
 * The ATHENA version shown in About phone. The properties are set by vendor/athena
 * (config/version.mk). When ro.athena.version is empty this is not an ATHENA build and the
 * ZeroOne entries keep their own behaviour.
 */
public final class AthenaVersion {

    public static final String PROP_VERSION = "ro.athena.version";
    public static final String PROP_DISPLAY_VERSION = "ro.athena.display.version";
    public static final String PROP_CODENAME = "ro.athena.codename";
    public static final String PROP_BUILD_TYPE = "ro.athena.build.type";
    public static final String PROP_MAINTAINER = "ro.athena.maintainer";

    private AthenaVersion() {}

    /** True on an ATHENA build (ro.athena.version is set). */
    public static boolean isAthenaBuild() {
        return !TextUtils.isEmpty(getVersion());
    }

    /** The full version, e.g. ATHENA-1.0-Aegis-20261208-onyx-UNOFFICIAL. */
    public static String getVersion() {
        return SystemProperties.get(PROP_VERSION, "").trim();
    }

    /** The entry title: "ATHENA". */
    public static CharSequence getTitle(Context context) {
        return context.getString(R.string.athena_version_title);
    }

    /** The short summary, e.g. "1.0 Aegis (UNOFFICIAL)". */
    public static CharSequence getSummary(Context context) {
        String display = SystemProperties.get(PROP_DISPLAY_VERSION, "").trim();
        if (display.isEmpty()) {
            display = getVersion();
        }
        final String type = SystemProperties.get(PROP_BUILD_TYPE, "").trim();
        if (type.isEmpty()) {
            return display;
        }
        return context.getString(R.string.athena_version_summary, display, type);
    }

    /** The maintainer, or an empty string when the build does not name one. */
    public static String getMaintainer() {
        return SystemProperties.get(PROP_MAINTAINER, "").trim();
    }

    /** "Maintainer: <name>", or null when no maintainer is set. */
    public static CharSequence getMaintainerLine(Context context) {
        final String maintainer = getMaintainer();
        return maintainer.isEmpty() ? null
                : context.getString(R.string.athena_maintainer, maintainer);
    }

    /** The full version, followed by "Maintainer: <name>" on a second line when set. */
    public static CharSequence getDetail(Context context) {
        final CharSequence maintainer = getMaintainerLine(context);
        return maintainer == null ? getVersion() : getVersion() + "\n" + maintainer;
    }
}
