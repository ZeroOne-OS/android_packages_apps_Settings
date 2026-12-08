/*
 * SPDX-FileCopyrightText: DerpFest AOSP
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.deviceinfo.firmwareversion;

import android.content.Context;
import android.os.SystemProperties;
import android.text.TextUtils;

import androidx.annotation.VisibleForTesting;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

public class ZeroOneVersionPreferenceController extends BasePreferenceController {

    @VisibleForTesting
    static final String ZEROONE_VERSION_PROPERTY = "ro.zeroone.version";

    public ZeroOneVersionPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        if (AthenaVersion.isAthenaBuild()) {
            return AVAILABLE;
        }
        return !TextUtils.isEmpty(SystemProperties.get(ZEROONE_VERSION_PROPERTY)) ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        applyAthenaTitle(screen.findPreference(getPreferenceKey()));
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        applyAthenaTitle(preference);
    }

    /** On an ATHENA build the entry is titled "ATHENA"; otherwise the XML title stays. */
    private void applyAthenaTitle(Preference preference) {
        if (preference != null && AthenaVersion.isAthenaBuild()) {
            preference.setTitle(AthenaVersion.getTitle(mContext));
        }
    }

    @Override
    public CharSequence getSummary() {
        if (AthenaVersion.isAthenaBuild()) {
            return AthenaVersion.getSummary(mContext);
        }
        return SystemProperties.get(ZEROONE_VERSION_PROPERTY,
                mContext.getString(R.string.device_info_default));
    }
}
