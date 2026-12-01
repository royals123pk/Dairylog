package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.OrbAquaDark
import com.example.ui.theme.OrbAquaLight
import com.example.ui.theme.OrbCoralDark
import com.example.ui.theme.OrbLavenderLight
import com.example.ui.theme.OrbPeachLight
import com.example.ui.theme.OrbSapphireDark
import com.example.ui.theme.OrbSapphireLight
import com.example.ui.theme.OrbVioletDark

/**
 * Full-bleed luminous ambient mesh canvas that gives Liquid Glass surfaces
 * organic depth and refractive color glow behind frosted panels.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    animated: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val baseColor = MaterialTheme.colorScheme.background

    val orb1 = if (isDark) OrbSapphireDark else OrbSapphireLight
    val orb2 = if (isDark) OrbAquaDark else OrbAquaLight
    val orb3 = if (isDark) OrbCoralDark else OrbPeachLight
    val orb4 = if (isDark) OrbVioletDark else OrbLavenderLight

    val drift = if (animated) {
        val transition = rememberInfiniteTransition(label = "liquid_mesh_drift")
        val value by transition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "mesh_offset"
        )
        value
    } else {
        0f
    }

    val orbAlphaPrimary = if (isDark) 0.42f else 0.46f
    val orbAlphaSecondary = if (isDark) 0.34f else 0.40f
    val orbAlphaAccent = if (isDark) 0.28f else 0.34f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
            .drawBehind {
                val w = size.width
                val h = size.height
                val dx = w * 0.045f * drift
                val dy = h * 0.03f * drift

                // Top-right sapphire refraction pool
                val c1 = Offset(w * 0.86f + dx, h * 0.11f - dy)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orb1.copy(alpha = orbAlphaPrimary), Color.Transparent),
                        center = c1,
                        radius = w * 0.78f
                    ),
                    center = c1,
                    radius = w * 0.78f
                )

                // Mid-left sea-glass aqua pool
                val c2 = Offset(w * 0.12f - dx, h * 0.36f + dy)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orb2.copy(alpha = orbAlphaSecondary), Color.Transparent),
                        center = c2,
                        radius = w * 0.72f
                    ),
                    center = c2,
                    radius = w * 0.72f
                )

                // Lower-right warm coral/peach pool
                val c3 = Offset(w * 0.82f - dx, h * 0.74f + dy)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orb3.copy(alpha = orbAlphaAccent), Color.Transparent),
                        center = c3,
                        radius = w * 0.74f
                    ),
                    center = c3,
                    radius = w * 0.74f
                )

                // Bottom-left lavender/violet pool
                val c4 = Offset(w * 0.22f + dx, h * 0.90f - dy)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orb4.copy(alpha = orbAlphaAccent), Color.Transparent),
                        center = c4,
                        radius = w * 0.68f
                    ),
                    center = c4,
                    radius = w * 0.68f
                )
            },
        content = content
    )
}

/**
 * Translucent frosted Liquid Glass container with directional specular rim,
 * top-edge liquid meniscus highlight, and crisp readability in both light and dark modes.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    tintColor: Color = Color.Unspecified,
    prominence: Float = 1f,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val shape: Shape = RoundedCornerShape(cornerRadius)

    val topFill = if (isDark) {
        Color.White.copy(alpha = (0.14f * prominence).coerceIn(0.06f, 0.24f))
    } else {
        Color.White.copy(alpha = (0.76f * prominence).coerceIn(0.45f, 0.88f))
    }
    val bottomFill = if (isDark) {
        Color(0xFF151E31).copy(alpha = (0.62f * prominence).coerceIn(0.35f, 0.82f))
    } else {
        Color.White.copy(alpha = (0.48f * prominence).coerceIn(0.28f, 0.66f))
    }

    val specularBorder = Brush.linearGradient(
        colors = if (isDark) {
            listOf(
                Color.White.copy(alpha = 0.34f),
                Color.White.copy(alpha = 0.10f),
                Color.White.copy(alpha = 0.05f),
                Color.White.copy(alpha = 0.18f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.95f),
                Color.White.copy(alpha = 0.48f),
                Color.White.copy(alpha = 0.25f),
                Color.White.copy(alpha = 0.72f)
            )
        }
    )

    val meniscusHighlight = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.55f)
    val tintedOverlay = if (tintColor != Color.Unspecified) {
        tintColor.copy(alpha = if (isDark) 0.13f else 0.08f)
    } else {
        Color.Transparent
    }

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(topFill, bottomFill)
                )
            )
            .background(tintedOverlay)
            .drawWithContent {
                drawContent()
                val radiusPx = cornerRadius.toPx()
                // Subtle top liquid sheen band
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(meniscusHighlight, Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.28f
                    ),
                    topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                    size = Size(
                        (size.width - 2.dp.toPx()).coerceAtLeast(0f),
                        (size.height * 0.32f).coerceAtLeast(0f)
                    ),
                    cornerRadius = CornerRadius(radiusPx, radiusPx)
                )
                // Inner delicate refraction line
                drawRoundRect(
                    brush = specularBorder,
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                    style = Stroke(width = 1.25.dp.toPx())
                )
            }
            .border(width = 0.5.dp, brush = specularBorder, shape = shape)
            .then(clickableModifier),
        content = content
    )
}
