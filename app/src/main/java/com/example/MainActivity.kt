package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.data.preferences.UserPreferences
import com.example.domain.model.ThemeMode
import com.example.firebase.configureAppCheck
import com.example.navigation.AppNavigation
import com.example.navigation.Routes
import com.example.security.BiometricLockHelper
import com.example.ui.security.AppLockOverlay
import com.example.ui.theme.AdaptifyTheme
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check before any UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        val container = (application as AdaptifyApplication).container

        setContent {
            val prefsState by container.preferencesRepository.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = null as UserPreferences?)
            val authState by container.authRepository.sessionState
                .collectAsStateWithLifecycle()

            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (prefsState?.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> systemDark
                null -> false
            }

            var isAppLocked by rememberSaveable { mutableStateOf(false) }
            var appLockError by remember { mutableStateOf<String?>(null) }
            var backgroundedAtMs by rememberSaveable { mutableLongStateOf(0L) }
            var coldStartEvaluated by rememberSaveable { mutableStateOf(false) }
            val lifecycleOwner = LocalLifecycleOwner.current

            val triggerBiometricUnlock: () -> Unit = {
                appLockError = null
                BiometricLockHelper.authenticate(
                    activity = this@MainActivity,
                    title = "Unlock Adaptify",
                    subtitle = "Verify your identity to access your routines and account data",
                    preferBiometrics = prefsState?.biometricPreferred ?: true,
                    onSuccess = {
                        appLockError = null
                        isAppLocked = false
                    },
                    onError = { err ->
                        appLockError = err
                    }
                )
            }

            LaunchedEffect(prefsState?.appLockEnabled, authState.isInitialized) {
                val loaded = prefsState
                if (!coldStartEvaluated && loaded != null && authState.isInitialized) {
                    coldStartEvaluated = true
                    if (loaded.appLockEnabled && BiometricLockHelper.checkAvailability(this@MainActivity).canUnlock) {
                        isAppLocked = true
                    }
                }
            }

            LaunchedEffect(isAppLocked) {
                if (isAppLocked) {
                    triggerBiometricUnlock()
                }
            }

            DisposableEffect(lifecycleOwner, prefsState?.appLockEnabled, prefsState?.appLockTimeoutSeconds) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> {
                            backgroundedAtMs = System.currentTimeMillis()
                        }
                        Lifecycle.Event.ON_START -> {
                            lifecycleScope.launch {
                                container.authRepository.touchAndCheckSessionTimeout()
                            }
                            val loaded = prefsState
                            if (loaded != null && loaded.appLockEnabled && backgroundedAtMs > 0L) {
                                val elapsed = System.currentTimeMillis() - backgroundedAtMs
                                val timeoutMs = loaded.appLockTimeoutSeconds.coerceAtLeast(0L) * 1000L
                                if (elapsed >= timeoutMs && BiometricLockHelper.checkAvailability(this@MainActivity).canUnlock) {
                                    appLockError = null
                                    isAppLocked = true
                                }
                            }
                            backgroundedAtMs = 0L
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            AdaptifyTheme(darkTheme = darkTheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val loadedPrefs = prefsState
                    if (loadedPrefs == null || !authState.isInitialized) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        val initialRoute = remember {
                            when {
                                authState.isGuest -> Routes.HOME
                                authState.isAuthenticated && loadedPrefs.onboardingCompleted -> Routes.HOME
                                authState.isAuthenticated -> Routes.ONBOARDING
                                else -> Routes.WELCOME
                            }
                        }
                        Box(modifier = Modifier.fillMaxSize()) {
                            AppNavigation(
                                container = container,
                                initialRoute = initialRoute,
                                onVerifyBiometricNow = { callback ->
                                    BiometricLockHelper.authenticate(
                                        activity = this@MainActivity,
                                        title = "Verify Security Lock",
                                        subtitle = "Confirm biometrics or device screen lock",
                                        preferBiometrics = loadedPrefs.biometricPreferred,
                                        onSuccess = { callback(true, "Verified") },
                                        onError = { msg -> callback(false, msg) }
                                    )
                                }
                            )

                            if (isAppLocked) {
                                AppLockOverlay(
                                    userDisplayName = authState.currentUser?.fullName.orEmpty(),
                                    errorMessage = appLockError,
                                    canSignOutFallback = authState.isAuthenticated,
                                    onUnlockClick = triggerBiometricUnlock,
                                    onSignOutFallback = {
                                        isAppLocked = false
                                        appLockError = null
                                        lifecycleScope.launch {
                                            container.authRepository.logout()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
