package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

/**
 * Official VIBEATS v2 isotipo (exact trimmed proportions: 1024×637 from vibeats-logo-sin-fondo).
 */
@Composable
fun EssntLogo(
    size: Dp = 36.dp,
    color: Color? = null,
    pearlescent: Boolean = false,
    modifier: Modifier = Modifier
) {
    val width = size * (1024f / 637f)
    Image(
        painter = painterResource(R.drawable.ic_essnt_logo_v7),
        contentDescription = "VIBEATS",
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(width = width, height = size)
            .semantics { contentDescription = "VIBEATS" }
    )
}
