package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ForestPrimary
import com.example.ui.theme.GlassBloomAmber
import com.example.ui.theme.GlassBloomEmerald
import com.example.ui.theme.GlassBloomMist
import com.example.ui.theme.GlassCanvasBase
import com.example.ui.theme.NightBackground
import com.example.ui.theme.NightBloomAmber
import com.example.ui.theme.NightBloomEmerald
import com.example.ui.theme.NightBloomTeal

/**
 * Full-screen atmospheric mesh backdrop that gives translucent liquid glass layers
 * subtle botanical and sunlit savannah depth to refract over.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable BoxScope.() -> Unit
) {
    val baseColor = if (darkTheme) NightBackground else GlassCanvasBase
    val emeraldGlow = if (darkTheme) NightBloomEmerald.copy(alpha = 0.65f) else GlassBloomEmerald.copy(alpha = 0.55f)
    val amberGlow = if (darkTheme) NightBloomAmber.copy(alpha = 0.50f) else GlassBloomAmber.copy(alpha = 0.42f)
    val mistGlow = if (darkTheme) NightBloomTeal.copy(alpha = 0.48f) else GlassBloomMist.copy(alpha = 0.45f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(emeraldGlow, Color.Transparent),
                        center = Offset(size.width * 0.14f, size.height * 0.10f),
                        radius = size.maxDimension * 0.55f
                    ),
                    center = Offset(size.width * 0.14f, size.height * 0.10f),
                    radius = size.maxDimension * 0.55f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(amberGlow, Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.36f),
                        radius = size.maxDimension * 0.48f
                    ),
                    center = Offset(size.width * 0.92f, size.height * 0.36f),
                    radius = size.maxDimension * 0.48f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(mistGlow, Color.Transparent),
                        center = Offset(size.width * 0.25f, size.height * 0.88f),
                        radius = size.maxDimension * 0.52f
                    ),
                    center = Offset(size.width * 0.25f, size.height * 0.88f),
                    radius = size.maxDimension * 0.52f
                )
            },
        content = content
    )
}

@Composable
fun liquidGlassFillBrush(
    tintColor: Color? = null,
    strong: Boolean = false,
    darkTheme: Boolean = isSystemInDarkTheme()
): Brush {
    if (darkTheme) {
        val topAlpha = if (strong) 0.78f else 0.64f
        val bottomAlpha = if (strong) 0.62f else 0.46f
        val baseTop = tintColor?.copy(alpha = 0.26f) ?: Color(0xFF1F2D27).copy(alpha = topAlpha)
        val baseBottom = Color(0xFF111B17).copy(alpha = bottomAlpha)
        return Brush.linearGradient(
            colors = listOf(baseTop, baseBottom),
            start = Offset(0f, 0f),
            end = Offset(900f, 900f)
        )
    }

    val topAlpha = if (strong) 0.90f else 0.78f
    val bottomAlpha = if (strong) 0.72f else 0.56f
    val startColor = if (tintColor != null) {
        tintColor.copy(alpha = 0.16f)
    } else {
        Color.White.copy(alpha = topAlpha)
    }
    val endColor = if (tintColor != null) {
        Color.White.copy(alpha = 0.74f)
    } else {
        Color(0xFFF6FAF7).copy(alpha = bottomAlpha)
    }
    return Brush.linearGradient(
        colors = listOf(startColor, endColor),
        start = Offset(0f, 0f),
        end = Offset(900f, 900f)
    )
}

@Composable
fun liquidGlassRimBrush(
    accentTint: Color? = null,
    darkTheme: Boolean = isSystemInDarkTheme()
): Brush {
    val highlight = if (darkTheme) {
        Color.White.copy(alpha = 0.24f)
    } else {
        Color.White.copy(alpha = 0.95f)
    }
    val mid = accentTint?.copy(alpha = if (darkTheme) 0.22f else 0.18f)
        ?: Color.White.copy(alpha = if (darkTheme) 0.08f else 0.35f)
    val low = if (darkTheme) {
        Color.White.copy(alpha = 0.12f)
    } else {
        Color.White.copy(alpha = 0.65f)
    }
    return Brush.linearGradient(
        colors = listOf(highlight, mid, low),
        start = Offset(0f, 0f),
        end = Offset(800f, 800f)
    )
}

/**
 * Frosted translucent card with specular edge rim and soft ambient shadow.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    tintColor: Color? = null,
    rimAccentColor: Color? = null,
    strong: Boolean = false,
    elevation: Dp = 8.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val darkTheme = isSystemInDarkTheme()
    val shadowSpot = (rimAccentColor ?: ForestPrimary).copy(alpha = if (darkTheme) 0.32f else 0.14f)
    val shadowAmbient = (rimAccentColor ?: ForestPrimary).copy(alpha = if (darkTheme) 0.22f else 0.08f)

    Surface(
        modifier = modifier.shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = shadowAmbient,
            spotColor = shadowSpot
        ),
        shape = shape,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            width = 1.dp,
            brush = liquidGlassRimBrush(accentTint = rimAccentColor, darkTheme = darkTheme)
        )
    ) {
        Box(
            modifier = Modifier.background(
                brush = liquidGlassFillBrush(tintColor = tintColor, strong = strong, darkTheme = darkTheme),
                shape = shape
            ),
            content = content
        )
    }
}
