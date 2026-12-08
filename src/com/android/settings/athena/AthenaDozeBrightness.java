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
 * Custom always-on display / ambient pulse brightness (Settings.System.DOZE_BRIGHTNESS,
 * PULSE_BRIGHTNESS, DOZE_BRIGHTNESS_FORCE). 0 keeps the device default and the light sensor.
 * The seek bars are not persisted by the preference itself, so they are written here.
 */
@SearchIndexable
public class AthenaDozeBrightness extends SettingsPreferenceFragment implements
        Preference.OnPreferenceChangeListener {

    static final String KEY_DOZE_BRIGHTNESS = "doze_brightness";
    static final String KEY_PULSE_BRIGHTNESS = "pulse_brightness";

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addPreferencesFromResource(R.xml.athena_doze_brightness);
        initSeekBar(KEY_DOZE_BRIGHTNESS);
        initSeekBar(KEY_PULSE_BRIGHTNESS);
    }

    private void initSeekBar(String key) {
        final CustomSeekBarPreference pref = findPreference(key);
        if (pref == null) return;
        final int value = Settings.System.getIntForUser(getContentResolver(), key, 0,
                UserHandle.USER_CURRENT);
        pref.setDefaultValue(0);
        pref.setValue(Math.max(0, Math.min(255, value)));
        pref.setOnPreferenceChangeListener(this);
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        if (!(preference instanceof CustomSeekBarPreference)) return false;
        return Settings.System.putIntForUser(getContentResolver(), preference.getKey(),
                (Integer) newValue, UserHandle.USER_CURRENT);
    }

    @Override
    public int getMetricsCategory() {
        return MetricsEvent.DERPFEST;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.athena_doze_brightness);
}
