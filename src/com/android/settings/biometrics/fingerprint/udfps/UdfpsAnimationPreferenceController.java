/*
 * SPDX-FileCopyrightText: crDroid Android Project
 * SPDX-License-Identifier: GPL-3.0
 */

package com.android.settings.biometrics.fingerprint.udfps;

import android.content.Context;

/** Lock screen entry for the fingerprint recognizing animation picker. */
public class UdfpsAnimationPreferenceController extends UdfpsCustomizationPreferenceController {

    public UdfpsAnimationPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    protected String getResourcePackage() {
        return ANIMATIONS_PACKAGE;
    }

    @Override
    protected String getArrayName() {
        return "udfps_animation_styles";
    }
}
