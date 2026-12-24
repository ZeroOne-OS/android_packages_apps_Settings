/*
 * Copyright (C) 2026 VoltageOS
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.settings.security.applock;

import android.app.Activity;
import android.app.AppLockExtras;
import android.app.settings.SettingsEnums;
import android.content.Intent;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.provider.Settings;

import androidx.appcompat.app.AlertDialog;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.SwitchPreferenceCompat;

import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;
import com.android.settings.safetycenter.ui.applock.AppLockAuthHelper;
import com.android.settings.spa.applock.AppLockAuthTracker;

import java.util.ArrayList;
import java.util.List;

/** ZeroOne's App lock options, opened from the App lock page. */
public class AppLockSettings extends SettingsPreferenceFragment {

    private static final String KEY_AUTO_PROMPT = "app_lock_auto_biometric_prompt";
    private static final String KEY_RELOCK_BEHAVIOR = "app_lock_relock_behavior";
    private static final String KEY_GRACE_PERIOD = "app_lock_grace_period";
    private static final String KEY_CREDENTIAL = "app_lock_separate_credential";

    private static final String SYSTEM_PACKAGE_NAME = "android";
    private static final String CREDENTIAL_ACTIVITY =
            "com.android.internal.app.AppLockCredentialActivity";

    private SwitchPreferenceCompat mAutoPrompt;
    private ListPreference mRelockBehavior;
    private ListPreference mGracePeriod;
    private Preference mCredential;
    private CancellationSignal mCancellationSignal;
    private boolean mShowingCredential;

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.PAGE_UNKNOWN;
    }

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        addPreferencesFromResource(R.xml.app_lock_settings);

        mAutoPrompt = findPreference(KEY_AUTO_PROMPT);
        mRelockBehavior = findPreference(KEY_RELOCK_BEHAVIOR);
        mGracePeriod = findPreference(KEY_GRACE_PERIOD);
        mCredential = findPreference(KEY_CREDENTIAL);

        mAutoPrompt.setOnPreferenceChangeListener((pref, value) -> {
            Settings.Secure.putInt(getContentResolver(),
                    AppLockExtras.SETTING_AUTO_BIOMETRIC_PROMPT,
                    Boolean.TRUE.equals(value) ? 1 : 0);
            return true;
        });
        mRelockBehavior.setOnPreferenceChangeListener((pref, value) -> {
            Settings.Secure.putInt(getContentResolver(),
                    AppLockExtras.SETTING_RELOCK_BEHAVIOR,
                    Integer.parseInt((String) value));
            updateListSummary(mRelockBehavior, (String) value);
            return true;
        });
        mGracePeriod.setOnPreferenceChangeListener((pref, value) -> {
            Settings.Secure.putLong(getContentResolver(),
                    AppLockExtras.SETTING_GRACE_PERIOD_MS,
                    Long.parseLong((String) value));
            updateListSummary(mGracePeriod, (String) value);
            return true;
        });
        mCredential.setOnPreferenceClickListener(pref -> {
            showCredentialDialog();
            return true;
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        mShowingCredential = false;
        if (AppLockAuthTracker.INSTANCE.isAuthed()) {
            showContent();
            return;
        }
        getPreferenceScreen().setVisible(false);
        mCancellationSignal = new CancellationSignal();
        AppLockAuthHelper.INSTANCE.showBiometricPrompt(requireContext(), mCancellationSignal,
                requireContext().getMainExecutor(),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            BiometricPrompt.AuthenticationResult result) {
                        AppLockAuthTracker.INSTANCE.setAuthed(true);
                        showContent();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, CharSequence errString) {
                        if (getActivity() != null) {
                            getActivity().finish();
                        }
                    }
                });
    }

    @Override
    public void onStop() {
        super.onStop();
        if (mCancellationSignal != null) {
            mCancellationSignal.cancel();
            mCancellationSignal = null;
        }
        // Back goes to the App lock page, which stays unlocked; leaving Settings locks both.
        final Activity activity = getActivity();
        if (activity != null && !activity.isFinishing() && !activity.isChangingConfigurations()
                && !mShowingCredential) {
            AppLockAuthTracker.INSTANCE.setAuthed(false);
        }
    }

    private void showContent() {
        getPreferenceScreen().setVisible(true);
        refreshState();
    }

    private void refreshState() {
        mAutoPrompt.setChecked(Settings.Secure.getInt(getContentResolver(),
                AppLockExtras.SETTING_AUTO_BIOMETRIC_PROMPT,
                AppLockExtras.DEFAULT_AUTO_BIOMETRIC_PROMPT) != 0);

        final String relock = String.valueOf(Settings.Secure.getInt(getContentResolver(),
                AppLockExtras.SETTING_RELOCK_BEHAVIOR,
                AppLockExtras.DEFAULT_RELOCK_BEHAVIOR));
        mRelockBehavior.setValue(relock);
        updateListSummary(mRelockBehavior, relock);

        final String grace = String.valueOf(Settings.Secure.getLong(getContentResolver(),
                AppLockExtras.SETTING_GRACE_PERIOD_MS,
                AppLockExtras.DEFAULT_GRACE_PERIOD_MS));
        mGracePeriod.setValue(grace);
        updateListSummary(mGracePeriod, grace);

        updateCredentialSummary();
    }

    private void updateListSummary(ListPreference preference, String value) {
        final int index = preference.findIndexOfValue(value);
        preference.setSummary(index >= 0 ? preference.getEntries()[index] : null);
    }

    private int getCredentialType() {
        return Settings.Secure.getInt(getContentResolver(),
                AppLockExtras.SETTING_SEPARATE_CREDENTIAL_TYPE,
                AppLockExtras.CREDENTIAL_TYPE_NONE);
    }

    private void updateCredentialSummary() {
        final int type = getCredentialType();
        final int resId;
        if (type == AppLockExtras.CREDENTIAL_TYPE_PIN) {
            resId = R.string.app_lock_separate_credential_pin;
        } else if (type == AppLockExtras.CREDENTIAL_TYPE_PATTERN) {
            resId = R.string.app_lock_separate_credential_pattern;
        } else {
            resId = R.string.app_lock_separate_credential_none;
        }
        mCredential.setSummary(resId);
    }

    private void showCredentialDialog() {
        final List<CharSequence> items = new ArrayList<>();
        final List<Runnable> actions = new ArrayList<>();
        items.add(getString(R.string.app_lock_credential_set_pin));
        actions.add(() -> launchCredentialActivity(AppLockExtras.ACTION_SET_CREDENTIAL,
                AppLockExtras.CREDENTIAL_TYPE_PIN));
        items.add(getString(R.string.app_lock_credential_set_pattern));
        actions.add(() -> launchCredentialActivity(AppLockExtras.ACTION_SET_CREDENTIAL,
                AppLockExtras.CREDENTIAL_TYPE_PATTERN));
        if (getCredentialType() != AppLockExtras.CREDENTIAL_TYPE_NONE) {
            items.add(getString(R.string.app_lock_credential_remove));
            actions.add(() -> launchCredentialActivity(AppLockExtras.ACTION_CLEAR_CREDENTIAL,
                    AppLockExtras.CREDENTIAL_TYPE_NONE));
        }
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.app_lock_separate_credential_title)
                .setItems(items.toArray(new CharSequence[0]),
                        (dialog, which) -> actions.get(which).run())
                .show();
    }

    private void launchCredentialActivity(String action, int type) {
        final Intent intent = new Intent(action)
                .setClassName(SYSTEM_PACKAGE_NAME, CREDENTIAL_ACTIVITY)
                .putExtra(AppLockExtras.EXTRA_CREDENTIAL_TYPE, type);
        mShowingCredential = true;
        startActivity(intent);
    }
}
