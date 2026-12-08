/*
 * Copyright (C) 2026 Lunaris
 * SPDX-License-Identifier: Apache-2.0
 */
package com.android.settings.sound;

import android.content.Context;
import android.provider.Settings;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.TogglePreferenceController;

/**
 * Sound settings entry for Adaptive playback: toggles Settings.System.ADAPTIVE_PLAYBACK_ENABLED
 * and shows the current timeout in its summary.
 */
public class AdaptivePlaybackPreferenceController extends TogglePreferenceController {

    private static final int DEFAULT_TIMEOUT_MS = 30000;

    public AdaptivePlaybackPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public boolean isChecked() {
        return Settings.System.getInt(mContext.getContentResolver(),
                Settings.System.ADAPTIVE_PLAYBACK_ENABLED, 0) != 0;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        return Settings.System.putInt(mContext.getContentResolver(),
                Settings.System.ADAPTIVE_PLAYBACK_ENABLED, isChecked ? 1 : 0);
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        refreshSummary(preference);
    }

    @Override
    public CharSequence getSummary() {
        if (!isChecked()) {
            return mContext.getText(R.string.adaptive_playback_disabled_summary);
        }
        final int timeout = Settings.System.getInt(mContext.getContentResolver(),
                Settings.System.ADAPTIVE_PLAYBACK_TIMEOUT, DEFAULT_TIMEOUT_MS);
        final int summary;
        switch (timeout) {
            case 0:
                summary = R.string.adaptive_playback_timeout_none_summary;
                break;
            case 60000:
                summary = R.string.adaptive_playback_timeout_1_min_summary;
                break;
            case 120000:
                summary = R.string.adaptive_playback_timeout_2_min_summary;
                break;
            case 300000:
                summary = R.string.adaptive_playback_timeout_5_min_summary;
                break;
            case 600000:
                summary = R.string.adaptive_playback_timeout_10_min_summary;
                break;
            case 30000:
            default:
                summary = R.string.adaptive_playback_timeout_30_secs_summary;
                break;
        }
        return mContext.getText(summary);
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return R.string.menu_key_sound;
    }
}
