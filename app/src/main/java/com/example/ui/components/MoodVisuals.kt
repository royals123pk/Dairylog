package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.SentimentDissatisfied
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.MoodType
import com.example.data.WeatherType
import kotlin.math.cos
import kotlin.math.sin

fun MoodType.icon(): ImageVector = when (this) {
    MoodType.RADIANT -> Icons.Rounded.WbSunny
    MoodType.CALM -> Icons.Outlined.Spa
    MoodType.REFLECTIVE -> Icons.Outlined.NightsStay
    MoodType.TIRED -> Icons.Outlined.Bedtime
    MoodType.STRESSED -> Icons.Outlined.SentimentDissatisfied
}

fun WeatherType.icon(): ImageVector = when (this) {
    WeatherType.SUNNY -> Icons.Outlined.WbSunny
    WeatherType.CLOUDY -> Icons.Outlined.Cloud
    WeatherType.RAINY -> Icons.Outlined.WaterDrop
    WeatherType.BREEZY -> Icons.Outlined.Air
    WeatherType.STARRY -> Icons.Rounded.AutoAwesome
}

@Composable
fun MoodPillBadge(
    mood: MoodType,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = mood.accentColor.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 11.dp,
                vertical = if (compact) 4.dp else 6.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = mood.icon(),
                contentDescription = mood.label,
                tint = mood.accentColor,
                modifier = Modifier.size(if (compact) 14.dp else 16.dp)
            )
            Text(
                text = mood.label,
                style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                color = mood.accentColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun StationeryHeroEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 136.dp
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val cardColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val outlineColor = MaterialTheme.colorScheme.outlineVariant

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val center = Offset(w / 2f, h / 2f)

            // Soft sunlit watercolor glow behind the journal
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tertiary.copy(alpha = 0.28f),
                        primary.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = w * 0.52f
                ),
                radius = w * 0.52f,
                center = center
            )

            // Subtle decorative sun rays around the top
            val rayCount = 10
            for (i in 0 until rayCount) {
                val angle = Math.toRadians(-160.0 + i * (140.0 / (rayCount - 1)))
                val start = Offset(
                    center.x + (w * 0.36f * cos(angle)).toFloat(),
                    center.y + (h * 0.36f * sin(angle)).toFloat()
                )
                val end = Offset(
                    center.x + (w * 0.44f * cos(angle)).toFloat(),
                    center.y + (h * 0.44f * sin(angle)).toFloat()
                )
                drawLine(
                    color = tertiary.copy(alpha = 0.55f),
                    start = start,
                    end = end,
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }

            // Linen-bound journal cover
            val bookLeft = w * 0.24f
            val bookTop = h * 0.20f
            val bookWidth = w * 0.52f
            val bookHeight = h * 0.62f

            drawRoundRect(
                color = primary,
                topLeft = Offset(bookLeft - 4f, bookTop + 6f),
                size = Size(bookWidth, bookHeight),
                cornerRadius = CornerRadius(18f, 18f)
            )
            drawRoundRect(
                color = cardColor,
                topLeft = Offset(bookLeft, bookTop),
                size = Size(bookWidth, bookHeight),
                cornerRadius = CornerRadius(18f, 18f)
            )
            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(bookLeft, bookTop),
                size = Size(bookWidth, bookHeight),
                cornerRadius = CornerRadius(18f, 18f),
                style = Stroke(width = 2.5f)
            )

            // Spine strip
            drawRect(
                color = primary.copy(alpha = 0.16f),
                topLeft = Offset(bookLeft + bookWidth * 0.14f, bookTop),
                size = Size(bookWidth * 0.08f, bookHeight)
            )

            // Bookmark ribbon
            val ribbonLeft = bookLeft + bookWidth * 0.62f
            val ribbonWidth = bookWidth * 0.16f
            drawRect(
                color = tertiary,
                topLeft = Offset(ribbonLeft, bookTop),
                size = Size(ribbonWidth, bookHeight * 0.34f)
            )

            // Ruled ink lines inside the cover emblem
            val lineStart = bookLeft + bookWidth * 0.30f
            val lineEnd = bookLeft + bookWidth * 0.84f
            listOf(0.54f, 0.65f, 0.76f).forEachIndexed { idx, frac ->
                val endX = if (idx == 2) lineStart + (lineEnd - lineStart) * 0.65f else lineEnd
                drawLine(
                    color = secondary.copy(alpha = 0.45f),
                    start = Offset(lineStart, bookTop + bookHeight * frac),
                    end = Offset(endX, bookTop + bookHeight * frac),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun MoodTapestryRing(
    moodCounts: Map<MoodType, Int>,
    totalEntries: Int,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Box(
            modifier = Modifier.size(124.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(124.dp)) {
                val strokeWidth = 18.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(inset, inset)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth)
                )

                if (totalEntries > 0) {
                    var startAngle = -90f
                    MoodType.entries.forEach { mood ->
                        val count = moodCounts[mood] ?: 0
                        if (count > 0) {
                            val sweep = (count.toFloat() / totalEntries.toFloat()) * 360f
                            drawArc(
                                color = mood.accentColor,
                                startAngle = startAngle,
                                sweepAngle = (sweep - 2f).coerceAtLeast(2f),
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                            )
                            startAngle += sweep
                        }
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = totalEntries.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (totalEntries == 1) "entry" else "entries",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MoodType.entries.forEach { mood ->
                val count = moodCounts[mood] ?: 0
                val pct = if (totalEntries > 0) ((count * 100f) / totalEntries).toInt() else 0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(mood.accentColor)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = mood.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "$count ($pct%)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun MoodDotIndicator(
    mood: MoodType,
    size: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(mood.accentColor)
            .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
    )
}
