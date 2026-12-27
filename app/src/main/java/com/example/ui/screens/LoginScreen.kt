package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.EssntUiState
import com.example.data.GoogleAuthHelper
import com.example.data.GoogleSignInOutcome
import com.example.ui.components.EssntLogo
import com.example.ui.theme.LocalEssntVisuals
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    state: EssntUiState,
    onClose: () -> Unit,
    onGoogleSignIn: (FirebaseUser) -> Unit
) {
    BackHandler { onClose() }
    val visuals = LocalEssntVisuals.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var loading by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .background(visuals.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 14.dp)
    ) {
        Text(
            text = "Ahora no",
            style = MaterialTheme.typography.titleMedium,
            color = visuals.mutedForeground,
            modifier = Modifier
                .align(Alignment.End)
                .clickable(onClick = onClose)
                .padding(12.dp)
                .testTag("login_skip_button")
        )
        Spacer(modifier = Modifier.height(26.dp))
        EssntLogo(size = 60.dp)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "ESSNT MUSIC",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 5.sp),
            color = visuals.foreground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Continúa con tu cuenta de Google para recuperar tu perfil, listas y favoritas desde la nube o empezar desde cero.",
            style = MaterialTheme.typography.bodyMedium,
            color = visuals.mutedForeground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(30.dp))

        if (state.isSignedInWithGoogle) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(visuals.surfaceElevated)
                    .border(0.8.dp, visuals.border, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = visuals.accent, modifier = Modifier.size(26.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.displayUserName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = visuals.foreground
                    )
                    Text(
                        text = state.googleAuthEmail ?: "Sesión conectada",
                        style = MaterialTheme.typography.bodySmall,
                        color = visuals.mutedForeground
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }

        if (!feedback.isNullOrBlank()) {
            Text(
                text = feedback.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = visuals.destructive,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
            )
        }

        Button(
            onClick = {
                if (loading || state.cloudSyncing) return@Button
                feedback = null
                loading = true
                scope.launch {
                    when (val outcome = GoogleAuthHelper.signInInteractive(context)) {
                        is GoogleSignInOutcome.Success -> {
                            loading = false
                            onGoogleSignIn(outcome.user)
                            onClose()
                        }
                        GoogleSignInOutcome.Cancelled -> {
                            loading = false
                            feedback = "Selector de cuenta cancelado. Toca el botón para elegir tu cuenta de Google."
                        }
                        is GoogleSignInOutcome.Error -> {
                            loading = false
                            feedback = outcome.message
                        }
                    }
                }
            },
            enabled = !loading && !state.cloudSyncing,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("google_login_button")
        ) {
            if (loading || state.cloudSyncing) {
                CircularProgressIndicator(
                    color = visuals.background,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (state.cloudSyncing) "Sincronizando cuenta…" else "Abriendo selector de Google…",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF4285F4), Color(0xFFEA4335), Color(0xFFFBBC05), Color(0xFF34A853))
                            )
                        )
                ) {
                    Text(
                        text = "G",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (state.isSignedInWithGoogle) "Cambiar cuenta de Google" else "Continuar con Google",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Se abrirá el selector oficial de cuentas de Google de Android. No se guarda ningún correo ni perfil preconfigurado.",
            style = MaterialTheme.typography.bodySmall,
            color = visuals.mutedForeground,
            textAlign = TextAlign.Center
        )
    }
}
