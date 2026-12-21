package com.antigem.applock.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.antigem.applock.ui.theme.GlassAccent
import com.antigem.applock.ui.theme.GlassAccent2
import com.antigem.applock.ui.theme.GlassBgBottom
import com.antigem.applock.ui.theme.GlassBgMid
import com.antigem.applock.ui.theme.GlassBgTop
import com.antigem.applock.ui.theme.GlassBorder
import com.antigem.applock.ui.theme.GlassBorderStrong
import com.antigem.applock.ui.theme.GlassSurface
import com.antigem.applock.ui.theme.GlassSurfaceStrong
import com.antigem.applock.ui.theme.GlassText

@Composable
fun LiquidBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(GlassBgTop, GlassBgMid, GlassBgBottom))
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(GlassAccent.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(size.width * 0.18f, size.height * 0.16f),
                        radius = size.minDimension * 0.55f
                    ),
                    radius = size.minDimension * 0.55f,
                    center = Offset(size.width * 0.18f, size.height * 0.16f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(GlassAccent2.copy(alpha = 0.24f), Color.Transparent),
                        center = Offset(size.width * 0.86f, size.height * 0.24f),
                        radius = size.minDimension * 0.45f
                    ),
                    radius = size.minDimension * 0.45f,
                    center = Offset(size.width * 0.86f, size.height * 0.24f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF7FFFD4).copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(size.width * 0.72f, size.height * 0.84f),
                        radius = size.minDimension * 0.50f
                    ),
                    radius = size.minDimension * 0.50f,
                    center = Offset(size.width * 0.72f, size.height * 0.84f)
                )
            },
        content = content
    )
}

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    strong: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val fill = Brush.linearGradient(
        colors = if (strong) {
            listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.08f))
        } else {
            listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.05f))
        }
    )
    val border = Brush.linearGradient(
        listOf(GlassBorderStrong, GlassBorder, Color.White.copy(alpha = 0.06f))
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(fill)
            .border(1.dp, border, shape)
            .padding(contentPadding)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.06f), Color.Transparent)
                    )
                )
        )
        content()
    }
}

@Composable
fun GlassPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = GlassAccent.copy(alpha = 0.22f),
            contentColor = GlassText,
            disabledContainerColor = GlassSurface,
            disabledContentColor = GlassText.copy(alpha = 0.45f)
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, GlassAccent.copy(alpha = 0.45f)),
        content = content
    )
}

@Composable
fun GlassSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = GlassText),
        border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderStrong),
        content = content
    )
}

@Composable
fun GlassTextAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String,
) {
    TextButton(onClick = onClick, modifier = modifier, enabled = enabled) {
        Text(label, color = if (enabled) GlassAccent else GlassText.copy(alpha = 0.4f))
    }
}
