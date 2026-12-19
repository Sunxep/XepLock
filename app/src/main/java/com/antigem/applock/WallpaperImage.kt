package com.antigem.applock

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import coil.compose.rememberAsyncImagePainter

@Composable
fun WallpaperImage(
    uri: String?,
    scale: Float,
    offsetY: Float,
    modifier: Modifier = Modifier,
) {
    if (!uri.isNullOrEmpty()) {
        val offsetPx = LocalDensity.current.run { offsetY.dp.toPx() }
        Image(
            painter = rememberAsyncImagePainter(uri),
            contentDescription = null,
            modifier = modifier.graphicsLayer(
                scaleX = scale,
                scaleY = scale,
                translationY = offsetPx
            ),
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = modifier.background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
        )
    }
}
