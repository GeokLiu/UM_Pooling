package com.fopgang.umpooling

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.fopgang.umpooling.ui.UMPoolingApp
import com.fopgang.umpooling.auth.AuthViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import com.fopgang.umpooling.profile.DisplayPreferences
import com.fopgang.umpooling.profile.TextSize
import com.fopgang.umpooling.profile.ThemeMode
import com.fopgang.umpooling.ui.theme.UMPoolingTheme

class MainActivity : ComponentActivity() {
    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Token registration is independent of permission to display notifications. */ }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        com.fopgang.umpooling.notifications.NotificationLinks.accept(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if(savedInstanceState==null) com.fopgang.umpooling.notifications.NotificationLinks.accept(intent)
        requestNotificationPermission()
        enableEdgeToEdge()
        val storage = getSharedPreferences("display_preferences", MODE_PRIVATE)
        val displayPreferences = mutableStateOf(
            DisplayPreferences(
                theme = ThemeMode.entries.firstOrNull { it.name == storage.getString("theme", null) }
                    ?: ThemeMode.SYSTEM,
                textSize = TextSize.entries.firstOrNull { it.name == storage.getString("text_size", null) }
                    ?: TextSize.DEFAULT
            )
        )
        val saveDisplayPreferences: (DisplayPreferences) -> Unit = { preferences ->
            storage.edit()
                .putString("theme", preferences.theme.name)
                .putString("text_size", preferences.textSize.name)
                .apply()
            displayPreferences.value = preferences
        }
        val authViewModel = ViewModelProvider(this)[AuthViewModel::class.java]
        setContent {
            val preferences = displayPreferences.value
            val darkTheme = preferences.theme.isDark(isSystemInDarkTheme())
            val systemDensity = LocalDensity.current
            val density = if (preferences.textSize == TextSize.DEFAULT) systemDensity else {
                Density(systemDensity.density, systemDensity.fontScale * preferences.textSize.multiplier)
            }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
            CompositionLocalProvider(LocalDensity provides density) {
                UMPoolingTheme(darkTheme = darkTheme) {
                    UMPoolingApp(authViewModel, displayPreferences, saveDisplayPreferences)
                }
            }
        }
    }
}
