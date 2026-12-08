/*
 * SPDX-FileCopyrightText: 2026 ATHENA
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.deviceinfo.firmwareversion;

import android.content.Context;

/**
 * The version entry on the Android version (firmware) screen. On an ATHENA build it shows the
 * full ro.athena.version and the maintainer; otherwise it is the ZeroOne entry unchanged.
 */
public class AthenaVersionDetailPreferenceController extends ZeroOneVersionPreferenceController {

    public AthenaVersionDetailPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public CharSequence getSummary() {
        if (AthenaVersion.isAthenaBuild()) {
            return AthenaVersion.getDetail(mContext);
        }
        return super.getSummary();
    }
}
