/*
 * Copyright (C) 2026 The Android Open Source Project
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

package com.android.settings.safetycenter.ui.applock

import android.app.Activity
import android.app.AppLockExtras
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.hardware.biometrics.BiometricEnrollmentStatus
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import java.lang.ref.WeakReference
import java.util.concurrent.Executor

/** Shared utility helper for App Lock authentication. */
object AppLockAuthHelper {
    private const val TAG = "AppLockAuthHelper"
    private const val SYSTEM_PACKAGE_NAME = "android"
    private const val CREDENTIAL_ACTIVITY =
        "com.android.internal.app.AppLockCredentialActivity"
    private const val CREDENTIAL_RESULT_KEY = "app_lock_separate_credential"
    private const val RECENT_SUCCESS_MS = 1000L

    /** The activity that waits for the result of the credential screen. */
    private var pendingActivity: WeakReference<Activity>? = null
    private var lastSuccess = 0L

    /**
     * Builds and triggers the [BiometricPrompt] with the system default title and Class 3
     * Biometrics.
     *
     * With a separate App Lock credential only that one opens these screens: they turn the lock off,
     * so the device credential must not be enough. The result comes through the same [callback].
     */
    fun showBiometricPrompt(
        context: Context,
        cancellationSignal: CancellationSignal,
        executor: Executor,
        callback: BiometricPrompt.AuthenticationCallback,
    ) {
        if (hasSeparateCredential(context)) {
            verifySeparateCredential(context, callback)
            return
        }

        val biometricPrompt =
            BiometricPrompt.Builder(context)
                .setUseDefaultTitle()
                .setUseDefaultSubtitle()
                .setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
                .build()

        biometricPrompt.authenticate(cancellationSignal, executor, callback)
    }

    /** Returns whether App Lock has a PIN or pattern of its own. */
    fun hasSeparateCredential(context: Context): Boolean =
        Settings.Secure.getInt(
            context.contentResolver,
            AppLockExtras.SETTING_SEPARATE_CREDENTIAL_TYPE,
            AppLockExtras.CREDENTIAL_TYPE_NONE,
        ) != AppLockExtras.CREDENTIAL_TYPE_NONE

    private fun verifySeparateCredential(
        context: Context,
        callback: BiometricPrompt.AuthenticationCallback,
    ) {
        val activity = findActivity(context)
        if (activity == null) {
            Log.e(TAG, "No activity to verify the separate credential from")
            callback.onAuthenticationError(BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED, "")
            return
        }
        // The credential screen covers and stops the caller, which asks again when it starts: that
        // is before the result reaches it, or right after for a Compose screen.
        val sinceSuccess = SystemClock.elapsedRealtime() - lastSuccess
        lastSuccess = 0L
        if (sinceSuccess < RECENT_SUCCESS_MS) {
            callback.onAuthenticationSucceeded(newResult())
            return
        }
        val launcher =
            activity.activityResultRegistry.register(
                CREDENTIAL_RESULT_KEY,
                ActivityResultContracts.StartActivityForResult(),
            ) { result ->
                pendingActivity = null
                if (result.resultCode == Activity.RESULT_OK) {
                    lastSuccess = SystemClock.elapsedRealtime()
                    callback.onAuthenticationSucceeded(newResult())
                } else {
                    callback.onAuthenticationError(
                        BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED,
                        "",
                    )
                }
            }
        if (pendingActivity?.get() === activity) return
        pendingActivity = WeakReference(activity)
        launcher.launch(
            Intent(AppLockExtras.ACTION_VERIFY_CREDENTIAL)
                .setClassName(SYSTEM_PACKAGE_NAME, CREDENTIAL_ACTIVITY)
        )
    }

    private fun newResult() =
        BiometricPrompt.AuthenticationResult(
            null,
            BiometricPrompt.AUTHENTICATION_RESULT_TYPE_DEVICE_CREDENTIAL,
        )

    private fun findActivity(context: Context): ComponentActivity? {
        var current: Context? = context
        while (current is ContextWrapper) {
            if (current is ComponentActivity) return current
            current = current.baseContext
        }
        return null
    }

    /** Returns whether the user has enrolled strong biometrics of the given type. */
    fun hasStrongBiometricsEnrolled(biometricManager: BiometricManager?, type: Int): Boolean {
        val enrollmentStatus = biometricManager?.enrollmentStatus ?: emptyMap()
        val status = enrollmentStatus[type]
        return status != null &&
            status.strength == BiometricManager.Authenticators.BIOMETRIC_STRONG &&
            status.enrollmentCount > 0
    }

    /**
     * Returns whether the device hardware supports strong (Class 3) biometrics of the given type.
     *
     * Note: [BiometricManager.getEnrollmentStatus] reports sensor hardware presence and strength
     * even when no biometrics are enrolled (count = 0). See
     * [com.android.server.biometrics.AuthService.getEnrollmentStatusListInternal].
     */
    fun isStrongBiometricSupportedForType(
        enrollmentStatus: Map<Int, BiometricEnrollmentStatus>?,
        type: Int,
    ): Boolean =
        enrollmentStatus?.get(type)?.strength == BiometricManager.Authenticators.BIOMETRIC_STRONG
}
