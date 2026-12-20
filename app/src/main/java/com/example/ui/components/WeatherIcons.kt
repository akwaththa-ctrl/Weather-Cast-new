package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WeatherConditionGraphic(
    weatherCode: Int,
    isDay: Boolean = true,
    size: Dp = 64.dp,
    contentDesc: String? = null,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "weather_anim")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val rainOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rain_drop"
    )

    val sunGold = MaterialTheme.colorScheme.tertiary
    val skyBlue = MaterialTheme.colorScheme.primary
    val tealAccent = MaterialTheme.colorScheme.secondary
    val cloudLight = Color(0xFFE2E8F0)
    val cloudDark = Color(0xFF94A3B8)

    Canvas(
        modifier = modifier
            .size(size)
            .then(
                if (contentDesc != null) Modifier.semantics { contentDescription = contentDesc }
                else Modifier
            )
    ) {
        val w = this.size.width
        val h = this.size.height

        val isClear = weatherCode == 0 || weatherCode == 1
        val isPartlyCloudy = weatherCode == 2
        val isCloudy = weatherCode == 3 || weatherCode == 45 || weatherCode == 48
        val isRain = weatherCode in listOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82)
        val isStorm = weatherCode in listOf(95, 96, 99)

        if (isClear || isPartlyCloudy) {
            val sunCenter = if (isClear) Offset(w * 0.5f, h * 0.5f) else Offset(w * 0.36f, h * 0.38f)
            val sunRadius = if (isClear) w * 0.24f * pulse else w * 0.18f * pulse

            if (isDay) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(sunGold, sunGold.copy(alpha = 0.1f)),
                        center = sunCenter,
                        radius = sunRadius * 1.9f
                    ),
                    radius = sunRadius * 1.6f,
                    center = sunCenter
                )
                drawCircle(color = sunGold, radius = sunRadius, center = sunCenter)
                for (i in 0 until 8) {
                    val angle = Math.toRadians((i * 45).toDouble())
                    val start = Offset(
                        sunCenter.x + (sunRadius * 1.25f * cos(angle)).toFloat(),
                        sunCenter.y + (sunRadius * 1.25f * sin(angle)).toFloat()
                    )
                    val end = Offset(
                        sunCenter.x + (sunRadius * 1.55f * cos(angle)).toFloat(),
                        sunCenter.y + (sunRadius * 1.55f * sin(angle)).toFloat()
                    )
                    drawLine(
                        color = sunGold,
                        start = start,
                        end = end,
                        strokeWidth = w * 0.05f,
                        cap = StrokeCap.Round
                    )
                }
            } else {
                drawCircle(
                    color = skyBlue.copy(alpha = 0.22f),
                    radius = sunRadius * 1.45f,
                    center = sunCenter
                )
                drawCircle(color = Color(0xFFFDE68A), radius = sunRadius, center = sunCenter)
                drawCircle(
                    color = Color(0xFF0B1D3A),
                    radius = sunRadius * 0.78f,
                    center = Offset(sunCenter.x + sunRadius * 0.36f, sunCenter.y - sunRadius * 0.2f)
                )
            }
        }

        if (isPartlyCloudy || isCloudy || isRain || isStorm) {
            val cloudColorTop = if (isStorm) cloudDark else cloudLight
            val cloudColorBottom = if (isStorm || isRain) Color(0xFF64748B) else Color(0xFFCBD5E1)
            val cloudTop = if (isRain || isStorm) h * 0.22f else h * 0.34f

            drawRoundRect(
                brush = Brush.verticalGradient(listOf(cloudColorTop, cloudColorBottom)),
                topLeft = Offset(w * 0.18f, cloudTop + h * 0.14f),
                size = Size(w * 0.64f, h * 0.26f),
                cornerRadius = CornerRadius(h * 0.14f, h * 0.14f)
            )
            drawCircle(
                color = cloudColorTop,
                radius = w * 0.19f,
                center = Offset(w * 0.42f, cloudTop + h * 0.14f)
            )
            drawCircle(
                color = cloudColorTop,
                radius = w * 0.14f,
                center = Offset(w * 0.62f, cloudTop + h * 0.18f)
            )
        }

        if (isRain || isStorm) {
            val dropColor = if (isStorm) tealAccent else skyBlue
            for (i in 0..2) {
                val x = w * (0.30f + i * 0.20f)
                val progress = (rainOffset + i * 0.33f) % 1f
                val startY = h * (0.64f + progress * 0.16f)
                drawLine(
                    color = dropColor.copy(alpha = 1f - progress * 0.6f),
                    start = Offset(x, startY),
                    end = Offset(x - w * 0.04f, startY + h * 0.12f),
                    strokeWidth = w * 0.055f,
                    cap = StrokeCap.Round
                )
            }
        }

        if (isStorm) {
            val bolt = Path().apply {
                moveTo(w * 0.54f, h * 0.52f)
                lineTo(w * 0.43f, h * 0.72f)
                lineTo(w * 0.53f, h * 0.72f)
                lineTo(w * 0.46f, h * 0.92f)
                lineTo(w * 0.63f, h * 0.66f)
                lineTo(w * 0.52f, h * 0.66f)
                close()
            }
            drawPath(path = bolt, color = sunGold)
        }
    }
}

@Composable
fun WindDirectionArrow(
    degrees: Int,
    size: Dp = 28.dp,
    tint: Color = MaterialTheme.colorScheme.secondary,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawCircle(
            color = tint.copy(alpha = 0.16f),
            radius = w * 0.46f,
            style = Stroke(width = w * 0.07f)
        )
        rotate(degrees = degrees.toFloat()) {
            val path = Path().apply {
                moveTo(w * 0.5f, h * 0.16f)
                lineTo(w * 0.70f, h * 0.76f)
                lineTo(w * 0.5f, h * 0.63f)
                lineTo(w * 0.30f, h * 0.76f)
                close()
            }
            drawPath(path = path, color = tint)
        }
    }
}
