/*
 * SPDX-FileCopyrightText: crDroid Android Project
 * SPDX-License-Identifier: GPL-3.0
 */

package com.android.settings.biometrics.fingerprint.udfps;

import android.content.Context;

/** Lock screen entry for the fingerprint icon picker. */
public class UdfpsIconPreferenceController extends UdfpsCustomizationPreferenceController {

    public UdfpsIconPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    protected String getResourcePackage() {
        return ICONS_PACKAGE;
    }

    @Override
    protected String getArrayName() {
        return "udfps_icons";
    }
}
