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
 * The official ESSNT MUSIC v7.0.0 isotipo: vibrant liquid glass pill waves.
 */
@Composable
fun EssntLogo(
    size: Dp = 36.dp,
    color: Color? = null,
    pearlescent: Boolean = false,
    modifier: Modifier = Modifier
) {
    val width = size * 1.514f
    Image(
        painter = painterResource(R.drawable.ic_essnt_logo_v7),
        contentDescription = "ESSNT MUSIC",
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(width = width, height = size)
            .semantics { contentDescription = "ESSNT MUSIC" }
    )
}
