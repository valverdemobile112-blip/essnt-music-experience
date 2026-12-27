package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.EssntLogo
import com.example.ui.theme.LocalEssntVisuals

@Composable
fun LoginScreen(
    onClose: () -> Unit,
    onSignIn: (String, String) -> Unit
) {
    BackHandler { onClose() }
    val visuals = LocalEssntVisuals.current
    var isRegister by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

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
        )
        Spacer(modifier = Modifier.height(22.dp))
        EssntLogo(size = 56.dp)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "ESSNT MUSIC",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 5.sp),
            color = visuals.foreground
        )
        Text(
            text = if (isRegister) "Crea tu cuenta para guardar tu música." else "Entra para continuar donde lo dejaste.",
            style = MaterialTheme.typography.bodyMedium,
            color = visuals.mutedForeground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(28.dp))

        // Segmented toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(visuals.surfaceElevated)
                .padding(4.dp)
        ) {
            listOf(false to "Iniciar sesión", true to "Crear cuenta").forEach { (reg, label) ->
                val active = isRegister == reg
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(CircleShape)
                        .background(if (active) visuals.background else androidx.compose.ui.graphics.Color.Transparent)
                        .clickable {
                            isRegister = reg
                            error = ""
                        }
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) visuals.foreground else visuals.mutedForeground
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(18.dp))

        if (isRegister) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; error = "" },
                label = { Text("Nombre") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
        OutlinedTextField(
            value = email,
            onValueChange = { email = it; error = "" },
            label = { Text("Correo electrónico") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; error = "" },
            label = { Text("Contraseña") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        if (error.isNotEmpty()) {
            Text(error, color = visuals.destructive, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 10.dp).fillMaxWidth())
        }
        Spacer(modifier = Modifier.height(22.dp))
        Button(
            onClick = {
                val clean = email.trim().lowercase()
                if (!Regex("^\\S+@\\S+\\.\\S+$").matches(clean)) {
                    error = "Escribe un correo válido, por ejemplo nombre@correo.com."
                } else if (password.length < 6) {
                    error = "La contraseña necesita al menos 6 caracteres."
                } else if (isRegister && name.trim().isEmpty()) {
                    error = "Dinos cómo quieres que te llamemos."
                } else {
                    val displayName = if (isRegister) name.trim() else clean.substringBefore('@')
                    onSignIn(displayName, clean)
                    onClose()
                }
            },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            Text(if (isRegister) "Crear cuenta" else "Entrar", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Las cuentas se almacenan de forma segura en este dispositivo hasta conectar el servidor remoto de autenticación.",
            style = MaterialTheme.typography.bodySmall,
            color = visuals.mutedForeground,
            textAlign = TextAlign.Center
        )
    }
}
