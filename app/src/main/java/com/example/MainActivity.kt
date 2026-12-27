package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.EssntStore
import com.example.ui.navigation.EssntApp
import com.example.ui.theme.EssntTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val store: EssntStore = viewModel()
            val state by store.state.collectAsStateWithLifecycle()

            val themeMode = state.getSettingString("apariencia", "tema")
            val isDark = when (themeMode) {
                "light" -> false
                "dark" -> true
                else -> isSystemInDarkTheme()
            }

            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    }
                )
            }

            EssntTheme(
                themeMode = themeMode,
                accentKey = state.getSettingString("apariencia", "acento"),
                glassLevel = state.getSettingString("apariencia", "glass"),
                blurLevel = state.getSettingString("apariencia", "blur"),
                cardStyle = state.getSettingString("apariencia", "tarjetas"),
                reduceMotion = state.getSettingBool("accesibilidad", "reducirAnimaciones"),
                highContrastPlayer = state.getSettingBool("accesibilidad", "contraste"),
                largeText = state.getSettingBool("accesibilidad", "letraGrande")
            ) {
                EssntApp(state = state, store = store)
            }
        }
    }
}
