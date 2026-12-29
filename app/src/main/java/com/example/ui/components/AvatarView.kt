package com.example.ui.components

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AvatarConfig
import com.example.data.Catalog
import com.example.ui.theme.LocalEssntVisuals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AvatarPalette(val name: String, val colors: List<Color>)

object AvatarCatalog {
    val palettes: List<AvatarPalette> = listOf(
        AvatarPalette("Neón Magenta", listOf(Color(0xFFFF2D55), Color(0xFF7C3AED))),
        AvatarPalette("Cian Eléctrico", listOf(Color(0xFF06B6D4), Color(0xFF2563EB))),
        AvatarPalette("Coral Solar", listOf(Color(0xFFFF5E3A), Color(0xFFF59E0B))),
        AvatarPalette("Esmeralda Lima", listOf(Color(0xFF84CC16), Color(0xFF059669))),
        AvatarPalette("Rosa Rubí", listOf(Color(0xFFEC4899), Color(0xFFDC2626))),
        AvatarPalette("Índigo Nocturno", listOf(Color(0xFF312E81), Color(0xFF6366F1))),
        AvatarPalette("Aurora Menta", listOf(Color(0xFF0D9488), Color(0xFF34D399))),
        AvatarPalette("Ámbar Fuego", listOf(Color(0xFFFBBF24), Color(0xFFEA580C))),
        AvatarPalette("Fucsia Prisma", listOf(Color(0xFF6D28D9), Color(0xFFE879F9))),
        AvatarPalette("Grafito VIBEATS", listOf(Color(0xFF3F3F46), Color(0xFF09090B)))
    )

    val styles: List<Pair<String, String>> = listOf(
        "monogram" to "Iniciales",
        "wave" to "Ondas",
        "vinyl" to "Vinilo",
        "prism" to "Prisma",
        "pulse" to "Pulso"
    )

    val icons: List<Triple<String, String, ImageVector>> = listOf(
        Triple("music", "Música", Icons.Rounded.MusicNote),
        Triple("headphones", "Audífonos", Icons.Rounded.Headphones),
        Triple("bolt", "Rayo", Icons.Rounded.Bolt),
        Triple("flame", "Fuego", Icons.Rounded.LocalFireDepartment),
        Triple("disc", "Disco", Icons.Rounded.Album),
        Triple("mic", "Voz", Icons.Rounded.Mic)
    )

    fun paletteAt(index: Int): AvatarPalette {
        return palettes[index.coerceIn(0, palettes.lastIndex)]
    }

    fun iconFor(key: String): ImageVector {
        return icons.firstOrNull { it.first == key }?.third ?: Icons.Rounded.MusicNote
    }

    fun initialsFor(firstName: String, lastName: String, fallbackName: String = ""): String {
        val f = firstName.trim().firstOrNull()?.uppercaseChar()
        val l = lastName.trim().firstOrNull()?.uppercaseChar()
        if (f != null && l != null) return "$f$l"
        if (f != null) return f.toString()
        val parts = fallbackName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.size >= 2) return "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
        if (parts.size == 1) return parts[0].first().uppercaseChar().toString()
        return "E"
    }
}

fun AvatarConfig.isCustomizedFor(firstName: String, isSignedIn: Boolean): Boolean {
    return isSignedIn ||
        firstName.isNotBlank() ||
        style != "monogram" ||
        gradientIndex != 0 ||
        iconKey != "music" ||
        !photoUri.isNullOrBlank()
}

@Composable
fun UserAvatarView(
    avatar: AvatarConfig,
    firstName: String,
    lastName: String,
    fallbackName: String = "",
    isSignedIn: Boolean = false,
    size: Dp = 44.dp,
    borderWidth: Dp = 0.dp,
    borderColor: Color = Color.White.copy(alpha = 0.35f),
    contentDescription: String? = "Avatar de perfil",
    modifier: Modifier = Modifier
) {
    val customized = avatar.isCustomizedFor(firstName, isSignedIn)
    if (!customized) {
        CoverImage(
            resId = Catalog.avatarRes,
            size = size,
            radius = size / 2,
            contentDescription = contentDescription,
            modifier = modifier
        )
        return
    }

    val context = LocalContext.current
    val palette = AvatarCatalog.paletteAt(avatar.gradientIndex)
    val initials = AvatarCatalog.initialsFor(firstName, lastName, fallbackName)
    val emblemIcon = AvatarCatalog.iconFor(avatar.iconKey)

    val photoBitmap by produceState<Bitmap?>(initialValue = null, key1 = avatar.photoUri, key2 = avatar.style) {
        value = if (avatar.style == "photo" && !avatar.photoUri.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val uri = Uri.parse(avatar.photoUri)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val src = ImageDecoder.createSource(context.contentResolver, uri)
                        ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                            val maxDim = 512
                            val w = info.size.width
                            val h = info.size.height
                            if (w > maxDim || h > maxDim) {
                                val scale = maxDim.toFloat() / maxOf(w, h).toFloat()
                                decoder.setTargetSize((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1))
                            }
                        }
                    } else {
                        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    }
                }.getOrNull()
            }
        } else null
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(palette.colors))
            .then(
                if (borderWidth > 0.dp) Modifier.border(borderWidth, borderColor, CircleShape) else Modifier
            )
    ) {
        if (avatar.style == "photo" && photoBitmap != null) {
            Image(
                bitmap = photoBitmap!!.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            when (avatar.style) {
                "wave" -> {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val barHeights = listOf(0.30f, 0.54f, 0.76f, 0.44f, 0.64f)
                        val barW = this.size.width * 0.08f
                        val gap = this.size.width * 0.06f
                        val totalW = barHeights.size * barW + (barHeights.size - 1) * gap
                        val startX = (this.size.width - totalW) / 2f
                        barHeights.forEachIndexed { idx, hRatio ->
                            val h = this.size.height * hRatio
                            val x = startX + idx * (barW + gap)
                            val y = (this.size.height - h) / 2f
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.88f),
                                topLeft = Offset(x, y),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                            )
                        }
                    }
                }
                "vinyl" -> {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(this.size.width / 2f, this.size.height / 2f)
                        drawCircle(color = Color(0xCC0A0A0D), radius = this.size.minDimension * 0.46f, center = center)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.16f),
                            radius = this.size.minDimension * 0.36f,
                            center = center,
                            style = Stroke(width = this.size.minDimension * 0.025f)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.12f),
                            radius = this.size.minDimension * 0.28f,
                            center = center,
                            style = Stroke(width = this.size.minDimension * 0.02f)
                        )
                        drawCircle(
                            brush = Brush.linearGradient(palette.colors),
                            radius = this.size.minDimension * 0.20f,
                            center = center
                        )
                    }
                    Icon(
                        imageVector = emblemIcon,
                        contentDescription = contentDescription,
                        tint = Color.White,
                        modifier = Modifier.size(size * 0.28f)
                    )
                }
                "prism" -> {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = this.size.width
                        val h = this.size.height
                        val diamond = Path().apply {
                            moveTo(w * 0.5f, h * 0.12f)
                            lineTo(w * 0.88f, h * 0.5f)
                            lineTo(w * 0.5f, h * 0.88f)
                            lineTo(w * 0.12f, h * 0.5f)
                            close()
                        }
                        drawPath(diamond, color = Color.White.copy(alpha = 0.18f))
                        drawPath(diamond, color = Color.White.copy(alpha = 0.45f), style = Stroke(width = w * 0.03f))
                    }
                    Icon(
                        imageVector = emblemIcon,
                        contentDescription = contentDescription,
                        tint = Color.White,
                        modifier = Modifier.size(size * 0.42f)
                    )
                }
                "pulse" -> {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(this.size.width / 2f, this.size.height / 2f)
                        listOf(0.42f, 0.30f).forEachIndexed { idx, r ->
                            drawCircle(
                                color = Color.White.copy(alpha = if (idx == 0) 0.25f else 0.40f),
                                radius = this.size.minDimension * r,
                                center = center,
                                style = Stroke(width = this.size.minDimension * 0.03f)
                            )
                        }
                    }
                    Icon(
                        imageVector = emblemIcon,
                        contentDescription = contentDescription,
                        tint = Color.White,
                        modifier = Modifier.size(size * 0.40f)
                    )
                }
                else -> {
                    // Monogram with subtle top sheen
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.14f),
                            radius = this.size.minDimension * 0.42f,
                            center = Offset(this.size.width * 0.35f, this.size.height * 0.25f)
                        )
                    }
                    if (firstName.isNotBlank() || fallbackName.isNotBlank()) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = (size.value * 0.38f).sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp
                            ),
                            color = Color.White
                        )
                    } else {
                        Icon(
                            imageVector = emblemIcon,
                            contentDescription = contentDescription,
                            tint = Color.White,
                            modifier = Modifier.size(size * 0.46f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AvatarStudioEditor(
    avatar: AvatarConfig,
    firstName: String,
    lastName: String,
    fallbackName: String = "",
    onAvatarChange: (AvatarConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val visuals = LocalEssntVisuals.current
    val context = LocalContext.current

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onAvatarChange(avatar.copy(style = "photo", photoUri = uri.toString()))
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(136.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.5.dp, Color.White.copy(alpha = 0.28f), CircleShape)
        ) {
            UserAvatarView(
                avatar = avatar,
                firstName = firstName,
                lastName = lastName,
                fallbackName = fallbackName,
                isSignedIn = true,
                size = 118.dp,
                borderWidth = 2.dp,
                borderColor = Color.White.copy(alpha = 0.65f)
            )
        }

        // Photo Picker action row
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = visuals.surfaceElevated,
                    contentColor = visuals.foreground
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("avatar_pick_photo_button")
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Elegir foto", style = MaterialTheme.typography.labelLarge)
            }

            if (avatar.style == "photo" && !avatar.photoUri.isNullOrBlank()) {
                Button(
                    onClick = { onAvatarChange(avatar.copy(style = "monogram", photoUri = null)) },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = visuals.surface,
                        contentColor = visuals.mutedForeground
                    ),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Quitar foto", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Usar avatar", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Style selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "ESTILO",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                color = visuals.mutedForeground
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                AvatarCatalog.styles.forEach { (key, label) ->
                    val selected = avatar.style == key
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(if (selected) visuals.foreground else visuals.surfaceElevated)
                            .border(
                                width = 1.dp,
                                color = if (selected) visuals.foreground else visuals.border,
                                shape = CircleShape
                            )
                            .clickable { onAvatarChange(avatar.copy(style = key)) }
                            .padding(horizontal = 16.dp)
                            .testTag("avatar_style_$key")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selected) visuals.background else visuals.foreground
                        )
                    }
                }
            }
        }

        // Vibrant palette selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "COLORES VIBRANTES",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                color = visuals.mutedForeground
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                AvatarCatalog.palettes.forEachIndexed { idx, pal ->
                    val selected = avatar.gradientIndex == idx
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(pal.colors))
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                                shape = CircleShape
                            )
                            .clickable {
                                val nextStyle = if (avatar.style == "photo") "monogram" else avatar.style
                                onAvatarChange(avatar.copy(gradientIndex = idx, style = nextStyle))
                            }
                            .testTag("avatar_palette_$idx")
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = pal.name,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Emblem icon selector (shown for styles with emblems)
        if (avatar.style != "photo" && avatar.style != "wave") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "EMBLEMA",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                    color = visuals.mutedForeground
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    AvatarCatalog.icons.forEach { (key, label, iconVec) ->
                        val selected = avatar.iconKey == key
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) visuals.foreground else visuals.surfaceElevated)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) visuals.foreground else visuals.border,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onAvatarChange(avatar.copy(iconKey = key)) }
                                .testTag("avatar_icon_$key")
                        ) {
                            Icon(
                                imageVector = iconVec,
                                contentDescription = label,
                                tint = if (selected) visuals.background else visuals.foreground,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
