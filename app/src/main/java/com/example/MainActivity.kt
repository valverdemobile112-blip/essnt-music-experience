package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.EssntStore
import com.example.ui.components.VibeatsIntroOverlay
import com.example.ui.navigation.EssntApp
import com.example.ui.theme.EssntTheme
import com.example.vibeai.configureAppCheck

class MainActivity : ComponentActivity() {
    private val pendingOAuthUri = mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableHighRefreshRate()
        handleIncomingIntent(intent)
        enableEdgeToEdge()
        setContent {
            val store: EssntStore = viewModel()
            val state by store.state.collectAsStateWithLifecycle()
            val incomingUri by pendingOAuthUri

            LaunchedEffect(incomingUri) {
                incomingUri?.let { uri ->
                    store.handleOAuthRedirect(uri)
                    pendingOAuthUri.value = null
                }
            }

            val themeMode = state.getSettingString("apariencia", "tema")
            val isDark = when (themeMode) {
                "light" -> false
                "dark" -> true
                else -> isSystemInDarkTheme()
            }

            val reduceMotion = state.getSettingBool("accesibilidad", "reducirAnimaciones")
            val introEnabledOnLaunch = state.getSettingBool("apariencia", "introAnimada")
            var showIntro by rememberSaveable { mutableStateOf(introEnabledOnLaunch) }
            val useDarkBars = isDark || showIntro

            LaunchedEffect(useDarkBars) {
                enableEdgeToEdge(
                    statusBarStyle = if (useDarkBars) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (useDarkBars) {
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
                reduceMotion = reduceMotion,
                highContrastPlayer = state.getSettingBool("accesibilidad", "contraste"),
                largeText = state.getSettingBool("accesibilidad", "letraGrande")
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    EssntApp(state = state, store = store)
                    if (showIntro) {
                        VibeatsIntroOverlay(
                            reduceMotion = reduceMotion,
                            onFinished = { showIntro = false }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        enableHighRefreshRate()
    }

    private fun enableHighRefreshRate() {
        runCatching {
            val dm = getSystemService(android.hardware.display.DisplayManager::class.java)
            val disp = dm?.getDisplay(android.view.Display.DEFAULT_DISPLAY) ?: return
            val currentMode = disp.mode ?: return
            val bestMode = disp.supportedModes
                .filter { it.physicalWidth == currentMode.physicalWidth && it.physicalHeight == currentMode.physicalHeight }
                .maxByOrNull { it.refreshRate }
                ?: disp.supportedModes.maxByOrNull { it.refreshRate }
            if (bestMode != null) {
                val params = window.attributes
                val needsModeUpdate = params.preferredDisplayModeId != bestMode.modeId
                val needsRateUpdate = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M &&
                    params.preferredRefreshRate != bestMode.refreshRate
                if (needsModeUpdate || needsRateUpdate) {
                    params.preferredDisplayModeId = bestMode.modeId
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                        params.preferredRefreshRate = bestMode.refreshRate
                    }
                    window.attributes = params
                }
            }
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "com.aistudio.essntmusic.xqkwmr") {
            pendingOAuthUri.value = data
        }
    }
}
