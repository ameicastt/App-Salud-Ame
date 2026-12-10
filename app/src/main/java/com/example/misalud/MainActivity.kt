package com.example.misalud

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.misalud.ui.MiSaludApp
import com.example.misalud.ui.theme.MiSaludTheme
import com.example.misalud.viewmodel.StartupViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val startup: StartupViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Espera la preferencia real; no elige una pantalla con un valor provisional.
        splash.setKeepOnScreenCondition {
            startup.uiState.value.onboardingCompleted == null && startup.uiState.value.error == null
        }
        setContent { MiSaludTheme { MiSaludApp(startup) } }
    }
}
