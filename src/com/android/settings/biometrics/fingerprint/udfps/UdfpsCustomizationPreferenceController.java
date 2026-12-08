/*
 * SPDX-FileCopyrightText: crDroid Android Project
 * SPDX-License-Identifier: GPL-3.0
 */

package com.android.settings.biometrics.fingerprint.udfps;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.hardware.fingerprint.FingerprintManager;
import android.hardware.fingerprint.FingerprintSensorPropertiesInternal;

import com.android.settings.Utils;
import com.android.settings.core.BasePreferenceController;

/**
 * Lock screen entry for a UDFPS customization picker. Shown only on devices with an under-display
 * fingerprint sensor that ship the resource package SystemUI reads the choices from.
 */
public abstract class UdfpsCustomizationPreferenceController extends BasePreferenceController {

    /** Icon pack read by SystemUI for Settings.System.UDFPS_ICON. */
    public static final String ICONS_PACKAGE = "org.derpfest.udfps.icons";
    /** Animation pack read by SystemUI for Settings.System.UDFPS_ANIM_STYLE. */
    public static final String ANIMATIONS_PACKAGE =
            "org.derpfest.overlay.customization.udfps.animations";

    protected UdfpsCustomizationPreferenceController(Context context, String key) {
        super(context, key);
    }

    /** Resource package holding the choices. */
    protected abstract String getResourcePackage();

    /** Name of the string array in that package listing the choices. */
    protected abstract String getArrayName();

    @Override
    public int getAvailabilityStatus() {
        if (!hasUdfps(mContext)) {
            return UNSUPPORTED_ON_DEVICE;
        }
        return hasChoices(mContext, getResourcePackage(), getArrayName())
                ? AVAILABLE : CONDITIONALLY_UNAVAILABLE;
    }

    static boolean hasUdfps(Context context) {
        final FingerprintManager fpm = Utils.getFingerprintManagerOrNull(context);
        if (fpm == null) {
            return false;
        }
        for (FingerprintSensorPropertiesInternal prop : fpm.getSensorPropertiesInternal()) {
            if (prop.isAnyUdfpsType()) {
                return true;
            }
        }
        return false;
    }

    static boolean hasChoices(Context context, String pkg, String arrayName) {
        try {
            final Resources res = context.getPackageManager().getResourcesForApplication(pkg);
            final int id = res.getIdentifier(arrayName, "array", pkg);
            return id != 0 && res.getStringArray(id).length > 1;
        } catch (PackageManager.NameNotFoundException | Resources.NotFoundException e) {
            return false;
        }
    }
}
