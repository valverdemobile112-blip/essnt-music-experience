package com.example.auriculars

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Pure white minimalist 3D visual tokens dedicated exclusively to My Auriculars.
 * Never mutates global VIBEATS theme tokens.
 */
object AuricularsPalette {
    val PureWhite = Color(0xFFFFFFFF)
    val SoftSurface = Color(0xFFFAFAFC)
    val HairlineBorder = Color(0xFFE4E4EA)
    val StrongBorder = Color(0xFFD5D5DE)
    val ShadowAmbient = Color(0x1E000000)
    val ShadowSpot = Color(0x28000000)
    val InkPrimary = Color(0xFF111114)
    val InkSecondary = Color(0xFF666670)
    val InkTertiary = Color(0xFF9898A3)
    val ConnectedDot = Color(0xFF16A34A)
    val DisconnectedDot = Color(0xFF9CA3AF)
    val BatteryLow = Color(0xFFDC2626)
    val BatteryMid = Color(0xFFD97706)
    val BatteryHigh = Color(0xFF111114)
}

/**
 * Top-zone 3D floating bubble: pure white, pronounced soft outer shadow,
 * defined border, subtle top specular reflection, and generous corners.
 */
@Composable
fun Auricular3DBubble(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    elevation: Dp = 14.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val sheenBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.95f),
            Color(0xFFF6F6F9).copy(alpha = 0.45f),
            Color.White.copy(alpha = 0.90f)
        )
    )
    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = AuricularsPalette.ShadowAmbient,
                spotColor = AuricularsPalette.ShadowSpot
            )
            .clip(shape)
            .background(AuricularsPalette.PureWhite)
            .drawWithContent {
                drawRect(brush = sheenBrush)
                drawContent()
            }
            .border(width = 1.dp, color = AuricularsPalette.StrongBorder, shape = shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        content = content
    )
}

/**
 * Generic minimalist 3D-shaded silhouette representing the real device category
 * (never claims a specific brand model when the OS doesn't supply official artwork).
 */
@Composable
fun HeadphoneSilhouetteGraphic(
    deviceType: HeadphoneDeviceType,
    isConnected: Boolean,
    modifier: Modifier = Modifier
) {
    val bodyStroke = if (isConnected) AuricularsPalette.InkPrimary else AuricularsPalette.InkTertiary
    val softFill = if (isConnected) Color(0xFFF2F2F6) else Color(0xFFF7F7FA)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) {
        when (deviceType) {
            HeadphoneDeviceType.TWS_EARBUDS, HeadphoneDeviceType.UNKNOWN -> {
                Canvas(modifier = Modifier.size(width = 176.dp, height = 104.dp)) {
                    // Subtle soft pedestal shadow
                    drawOval(
                        color = Color(0x16000000),
                        topLeft = Offset(size.width * 0.14f, size.height * 0.80f),
                        size = Size(size.width * 0.72f, 16f)
                    )
                    // Left earbud (minimalist rounded capsule + stem)
                    val lHead = Offset(size.width * 0.30f, size.height * 0.38f)
                    drawCircle(color = softFill, radius = 26f, center = lHead)
                    drawCircle(color = bodyStroke, radius = 26f, center = lHead, style = Stroke(width = 3.5f))
                    drawRoundRect(
                        color = softFill,
                        topLeft = Offset(lHead.x - 10f, lHead.y + 18f),
                        size = Size(18f, 44f),
                        cornerRadius = CornerRadius(9f, 9f)
                    )
                    drawRoundRect(
                        color = bodyStroke,
                        topLeft = Offset(lHead.x - 10f, lHead.y + 18f),
                        size = Size(18f, 44f),
                        cornerRadius = CornerRadius(9f, 9f),
                        style = Stroke(width = 3.5f)
                    )
                    // Right earbud
                    val rHead = Offset(size.width * 0.70f, size.height * 0.38f)
                    drawCircle(color = softFill, radius = 26f, center = rHead)
                    drawCircle(color = bodyStroke, radius = 26f, center = rHead, style = Stroke(width = 3.5f))
                    drawRoundRect(
                        color = softFill,
                        topLeft = Offset(rHead.x - 8f, rHead.y + 18f),
                        size = Size(18f, 44f),
                        cornerRadius = CornerRadius(9f, 9f)
                    )
                    drawRoundRect(
                        color = bodyStroke,
                        topLeft = Offset(rHead.x - 8f, rHead.y + 18f),
                        size = Size(18f, 44f),
                        cornerRadius = CornerRadius(9f, 9f),
                        style = Stroke(width = 3.5f)
                    )
                    // Center subtle charging case outline
                    drawRoundRect(
                        color = AuricularsPalette.PureWhite,
                        topLeft = Offset(size.width * 0.41f, size.height * 0.32f),
                        size = Size(size.width * 0.18f, 52f),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                    drawRoundRect(
                        color = bodyStroke.copy(alpha = 0.65f),
                        topLeft = Offset(size.width * 0.41f, size.height * 0.32f),
                        size = Size(size.width * 0.18f, 52f),
                        cornerRadius = CornerRadius(14f, 14f),
                        style = Stroke(width = 2.8f)
                    )
                    drawLine(
                        color = bodyStroke.copy(alpha = 0.45f),
                        start = Offset(size.width * 0.41f, size.height * 0.50f),
                        end = Offset(size.width * 0.59f, size.height * 0.50f),
                        strokeWidth = 2.2f
                    )
                    if (isConnected) {
                        drawCircle(
                            color = AuricularsPalette.ConnectedDot,
                            radius = 4f,
                            center = Offset(size.width * 0.50f, size.height * 0.63f)
                        )
                    }
                }
            }
            HeadphoneDeviceType.OVER_EAR -> {
                Canvas(modifier = Modifier.size(120.dp)) {
                    drawArc(
                        color = bodyStroke,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(size.width * 0.18f, size.height * 0.14f),
                        size = Size(size.width * 0.64f, size.height * 0.68f),
                        style = Stroke(width = 9f, cap = StrokeCap.Round)
                    )
                    drawRoundRect(
                        color = softFill,
                        topLeft = Offset(size.width * 0.10f, size.height * 0.46f),
                        size = Size(28f, 56f),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                    drawRoundRect(
                        color = bodyStroke,
                        topLeft = Offset(size.width * 0.10f, size.height * 0.46f),
                        size = Size(28f, 56f),
                        cornerRadius = CornerRadius(14f, 14f),
                        style = Stroke(width = 4f)
                    )
                    drawRoundRect(
                        color = softFill,
                        topLeft = Offset(size.width * 0.72f, size.height * 0.46f),
                        size = Size(28f, 56f),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                    drawRoundRect(
                        color = bodyStroke,
                        topLeft = Offset(size.width * 0.72f, size.height * 0.46f),
                        size = Size(28f, 56f),
                        cornerRadius = CornerRadius(14f, 14f),
                        style = Stroke(width = 4f)
                    )
                }
            }
            HeadphoneDeviceType.BLUETOOTH_SPEAKER -> {
                Icon(
                    imageVector = Icons.Rounded.Speaker,
                    contentDescription = deviceType.displayLabel,
                    tint = bodyStroke,
                    modifier = Modifier.size(68.dp)
                )
            }
            HeadphoneDeviceType.USB -> {
                Icon(
                    imageVector = Icons.Rounded.Usb,
                    contentDescription = deviceType.displayLabel,
                    tint = bodyStroke,
                    modifier = Modifier.size(64.dp)
                )
            }
            HeadphoneDeviceType.WIRED, HeadphoneDeviceType.NECKBAND -> {
                Icon(
                    imageVector = Icons.Rounded.Headphones,
                    contentDescription = deviceType.displayLabel,
                    tint = bodyStroke,
                    modifier = Modifier.size(68.dp)
                )
            }
        }
    }
}

/**
 * Exact 3-bubble Smart Battery System:
 * [ AURICULAR IZQUIERDO (L) ] | [ ESTUCHE ] | [ AURICULAR DERECHO (R) ]
 * Never displays invented values — shows "--" when the device does not report a percentage.
 */
@Composable
fun SmartBatteryRow(
    device: HeadphoneDeviceInfo,
    modifier: Modifier = Modifier
) {
    val bat = device.battery
    val hasAnySplit = bat?.leftPercent != null || bat?.rightPercent != null || bat?.casePercent != null
    val overallOnly = bat?.overallPercent != null && !hasAnySplit

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            BatteryBubbleCard(
                label = "L",
                subtitle = "Izquierdo",
                percent = bat?.leftPercent,
                isCharging = device.batteryCharging == true && bat?.leftPercent != null,
                modifier = Modifier
                    .weight(1f)
                    .testTag("auriculars_battery_left")
            )
            BatteryBubbleCard(
                label = "Estuche",
                subtitle = "Caja carga",
                percent = bat?.casePercent,
                isCharging = false,
                isCase = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("auriculars_battery_case")
            )
            BatteryBubbleCard(
                label = "R",
                subtitle = "Derecho",
                percent = bat?.rightPercent,
                isCharging = device.batteryCharging == true && bat?.rightPercent != null,
                modifier = Modifier
                    .weight(1f)
                    .testTag("auriculars_battery_right")
            )
        }

        if (overallOnly) {
            Auricular3DBubble(
                cornerRadius = 18.dp,
                elevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Column {
                        Text(
                            text = "Batería combinada reportada",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = AuricularsPalette.InkPrimary
                        )
                        Text(
                            text = "Este modelo informa un solo porcentaje global.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AuricularsPalette.InkSecondary
                        )
                    }
                    Text(
                        text = "${bat?.overallPercent}%",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = batteryColor(bat?.overallPercent)
                    )
                }
            }
        }
    }
}

@Composable
private fun BatteryBubbleCard(
    label: String,
    subtitle: String,
    percent: Int?,
    isCharging: Boolean,
    isCase: Boolean = false,
    modifier: Modifier = Modifier
) {
    val pctText = percent?.let { "$it%" } ?: "--"
    val statusText = when {
        isCharging -> "Cargando"
        percent != null -> subtitle
        else -> "No reportado"
    }
    val fillFrac = ((percent ?: 0) / 100f).coerceIn(0f, 1f)
    val accentColor = batteryColor(percent)

    Auricular3DBubble(
        cornerRadius = 22.dp,
        elevation = 10.dp,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(AuricularsPalette.SoftSurface)
                    .border(1.dp, AuricularsPalette.HairlineBorder, CircleShape)
            ) {
                if (isCharging) {
                    Icon(
                        imageVector = Icons.Rounded.BatteryChargingFull,
                        contentDescription = "Cargando",
                        tint = AuricularsPalette.ConnectedDot,
                        modifier = Modifier.size(18.dp)
                    )
                } else if (isCase) {
                    Canvas(modifier = Modifier.size(16.dp)) {
                        drawRoundRect(
                            color = AuricularsPalette.InkPrimary,
                            topLeft = Offset(1f, 3f),
                            size = Size(size.width - 2f, size.height - 6f),
                            cornerRadius = CornerRadius(4f, 4f),
                            style = Stroke(width = 2.2f)
                        )
                        drawLine(
                            color = AuricularsPalette.InkPrimary,
                            start = Offset(2f, size.height * 0.42f),
                            end = Offset(size.width - 2f, size.height * 0.42f),
                            strokeWidth = 1.6f
                        )
                    }
                } else {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                        color = AuricularsPalette.InkPrimary
                    )
                }
            }

            Text(
                text = pctText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                ),
                color = if (percent != null) accentColor else AuricularsPalette.InkTertiary
            )

            // Crisp slim battery gauge
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(AuricularsPalette.HairlineBorder)
            ) {
                if (percent != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fillFrac)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                }
            }

            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = AuricularsPalette.InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun batteryColor(percent: Int?): Color = when {
    percent == null -> AuricularsPalette.InkTertiary
    percent <= 15 -> AuricularsPalette.BatteryLow
    percent <= 35 -> AuricularsPalette.BatteryMid
    else -> AuricularsPalette.BatteryHigh
}

/**
 * Bottom-zone completely FLAT configuration row:
 * NO shadow, NO relief, clean pure-white row with icon, title, description, and arrow.
 */
@Composable
fun FlatSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(AuricularsPalette.PureWhite)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AuricularsPalette.InkPrimary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                ),
                color = AuricularsPalette.InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                color = AuricularsPalette.InkSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = AuricularsPalette.InkTertiary,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun FlatHairlineDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 58.dp, end = 20.dp)
            .height(0.75.dp)
            .background(AuricularsPalette.HairlineBorder)
    )
}

@Composable
fun AuricularsStatusChip(
    text: String,
    active: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(CircleShape)
            .background(AuricularsPalette.SoftSurface)
            .border(1.dp, AuricularsPalette.HairlineBorder, CircleShape)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (active) AuricularsPalette.ConnectedDot else AuricularsPalette.DisconnectedDot)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (active) AuricularsPalette.InkPrimary else AuricularsPalette.InkSecondary
        )
    }
}

@Composable
fun deviceIconFor(type: HeadphoneDeviceType): ImageVector = when (type) {
    HeadphoneDeviceType.BLUETOOTH_SPEAKER -> Icons.Rounded.Speaker
    HeadphoneDeviceType.USB -> Icons.Rounded.Usb
    HeadphoneDeviceType.TWS_EARBUDS, HeadphoneDeviceType.OVER_EAR,
    HeadphoneDeviceType.NECKBAND, HeadphoneDeviceType.WIRED -> Icons.Rounded.Headphones
    HeadphoneDeviceType.UNKNOWN -> Icons.Rounded.Bluetooth
}
