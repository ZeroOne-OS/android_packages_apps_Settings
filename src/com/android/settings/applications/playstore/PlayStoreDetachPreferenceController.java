/*
 * Copyright (C) 2026 Lunaris AOSP
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.applications.playstore;

import android.content.Context;
import android.content.pm.PackageManager;
import android.provider.Settings;

import com.android.settings.R;
import com.android.settings.core.TogglePreferenceController;

/**
 * Apps page entry for Play Store detach (Settings.Global.PLAY_STORE_DETACH_ENABLED).
 * Hidden when the Play Store is not installed.
 */
public class PlayStoreDetachPreferenceController extends TogglePreferenceController {

    private static final String VENDING_PACKAGE = "com.android.vending";

    public PlayStoreDetachPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        try {
            mContext.getPackageManager().getPackageInfo(VENDING_PACKAGE,
                    PackageManager.PackageInfoFlags.of(0));
            return AVAILABLE;
        } catch (PackageManager.NameNotFoundException e) {
            return CONDITIONALLY_UNAVAILABLE;
        }
    }

    @Override
    public boolean isChecked() {
        return Settings.Global.getInt(mContext.getContentResolver(),
                Settings.Global.PLAY_STORE_DETACH_ENABLED, 0) != 0;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        return Settings.Global.putInt(mContext.getContentResolver(),
                Settings.Global.PLAY_STORE_DETACH_ENABLED, isChecked ? 1 : 0);
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return R.string.menu_key_apps;
    }
}
