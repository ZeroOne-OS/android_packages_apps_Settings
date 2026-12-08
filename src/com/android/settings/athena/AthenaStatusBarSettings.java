/*
 * SPDX-FileCopyrightText: 2026 ATHENA
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.athena;

import android.os.Bundle;
import android.os.UserHandle;
import android.provider.Settings;

import androidx.preference.Preference;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;

import org.zeroone.support.preferences.CustomSeekBarPreference;

/**
 * Status bar & Quick Settings: battery bar (Settings.System.STATUSBAR_BATTERY_BAR*), mobile
 * network icons (SHOW_FIVEG_FOR_FOURG_ICON, STATUS_BAR_SMALL_NETWORK_TYPE), status
 * bar logo color (STATUS_BAR_LOGO_COLOR / _PICKER) and the panel opening haptic
 * (QS_FLING_HAPTIC). Switches and lists persist themselves to Settings.System; the thickness
 * seek bar is written here, and the custom logo color is only enabled in "custom" mode.
 */
@SearchIndexable
public class AthenaStatusBarSettings extends SettingsPreferenceFragment implements
        Preference.OnPreferenceChangeListener {

    private static final String KEY_THICKNESS = "statusbar_battery_bar_thickness";
    private static final String KEY_LOGO_COLOR = "status_bar_logo_color";
    private static final String KEY_LOGO_COLOR_PICKER = "status_bar_logo_color_picker";
    private static final int DEFAULT_THICKNESS = 2;
    private static final int LOGO_COLOR_CUSTOM = 2;

    private Preference mLogoColorPicker;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addPreferencesFromResource(R.xml.athena_statusbar_settings);

        final CustomSeekBarPreference thickness = findPreference(KEY_THICKNESS);
        if (thickness != null) {
            final int value = Settings.System.getIntForUser(getContentResolver(),
                    KEY_THICKNESS, DEFAULT_THICKNESS, UserHandle.USER_CURRENT);
            thickness.setDefaultValue(DEFAULT_THICKNESS);
            thickness.setValue(Math.max(1, Math.min(10, value)));
            thickness.setOnPreferenceChangeListener(this);
        }

        mLogoColorPicker = findPreference(KEY_LOGO_COLOR_PICKER);
        final Preference logoColor = findPreference(KEY_LOGO_COLOR);
        if (logoColor != null) {
            logoColor.setOnPreferenceChangeListener(this);
        }
        updateLogoColorPicker(Settings.System.getIntForUser(getContentResolver(),
                KEY_LOGO_COLOR, 0, UserHandle.USER_CURRENT));
    }

    private void updateLogoColorPicker(int mode) {
        if (mLogoColorPicker != null) {
            mLogoColorPicker.setEnabled(mode == LOGO_COLOR_CUSTOM);
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        final String key = preference.getKey();
        if (KEY_THICKNESS.equals(key)) {
            return Settings.System.putIntForUser(getContentResolver(), KEY_THICKNESS,
                    (Integer) newValue, UserHandle.USER_CURRENT);
        }
        if (KEY_LOGO_COLOR.equals(key)) {
            int mode = 0;
            try {
                mode = Integer.parseInt(String.valueOf(newValue));
            } catch (NumberFormatException ignored) {
            }
            updateLogoColorPicker(mode);
            // Let SystemSettingListPreference persist the value.
            return true;
        }
        return false;
    }

    @Override
    public int getMetricsCategory() {
        return MetricsEvent.DERPFEST;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.athena_statusbar_settings);
}
