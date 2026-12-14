package com.example.security

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

object BiometricLockHelper {

    fun checkAvailability(context: Context): BiometricAvailability {
        val manager = BiometricManager.from(context)
        val biometricAuthenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK
        val biometricResult = manager.canAuthenticate(biometricAuthenticators)

        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val hasDeviceCredential = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            manager.canAuthenticate(BiometricManager.Authenticators.DEVICE_CREDENTIAL) == BiometricManager.BIOMETRIC_SUCCESS
        } else {
            keyguard?.isDeviceSecure == true
        }

        return when (biometricResult) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability(
                status = BiometricCapabilityStatus.AVAILABLE_BIOMETRIC_AND_CREDENTIAL,
                summary = if (hasDeviceCredential) {
                    "Fingerprint/Face biometrics and device screen lock are ready."
                } else {
                    "Biometric authentication is ready on this device."
                },
                canUseBiometric = true,
                canUseDeviceCredential = hasDeviceCredential
            )
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> {
                if (hasDeviceCredential) {
                    BiometricAvailability(
                        status = BiometricCapabilityStatus.DEVICE_CREDENTIAL_ONLY,
                        summary = "No biometrics enrolled yet. Device PIN, pattern, or password lock is available.",
                        canUseBiometric = false,
                        canUseDeviceCredential = true
                    )
                } else {
                    BiometricAvailability(
                        status = BiometricCapabilityStatus.NOT_ENROLLED,
                        summary = "No fingerprint, face unlock, or screen lock PIN is set up in Android Settings.",
                        canUseBiometric = false,
                        canUseDeviceCredential = false
                    )
                }
            }
            else -> {
                if (hasDeviceCredential) {
                    BiometricAvailability(
                        status = BiometricCapabilityStatus.DEVICE_CREDENTIAL_ONLY,
                        summary = "Biometric sensor unavailable; device screen lock fallback is available.",
                        canUseBiometric = false,
                        canUseDeviceCredential = true
                    )
                } else {
                    BiometricAvailability(
                        status = BiometricCapabilityStatus.HARDWARE_UNAVAILABLE,
                        summary = "Biometric hardware and device lock are not configured on this device.",
                        canUseBiometric = false,
                        canUseDeviceCredential = false
                    )
                }
            }
        }
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String = "Unlock Adaptify",
        subtitle: String = "Verify your identity to access your routines and account data",
        preferBiometrics: Boolean = true,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val availability = checkAvailability(activity)
        if (!availability.canUnlock) {
            onError(availability.summary)
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    val message = if (errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_CANCELED
                    ) {
                        "Verification cancelled. Tap Unlock to try again."
                    } else {
                        errString.toString()
                    }
                    onError(message)
                }

                override fun onAuthenticationFailed() {
                    // System prompt keeps listening until max attempts or cancel
                }
            }
        )

        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setConfirmationRequired(false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val authenticators = when {
                preferBiometrics && availability.canUseBiometric && availability.canUseDeviceCredential ->
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                preferBiometrics && availability.canUseBiometric ->
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK
                else -> BiometricManager.Authenticators.DEVICE_CREDENTIAL
            }
            builder.setAllowedAuthenticators(authenticators)
            if ((authenticators and BiometricManager.Authenticators.DEVICE_CREDENTIAL) == 0) {
                builder.setNegativeButtonText("Cancel")
            }
        } else {
            if (availability.canUseDeviceCredential) {
                @Suppress("DEPRECATION")
                builder.setDeviceCredentialAllowed(true)
            } else {
                builder.setNegativeButtonText("Cancel")
            }
        }

        prompt.authenticate(builder.build())
    }
}
