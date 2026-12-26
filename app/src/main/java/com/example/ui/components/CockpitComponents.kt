package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.TealBorder
import com.example.ui.theme.TealBorderSubtle
import com.example.ui.theme.TealSurface
import com.example.ui.theme.TealSurfaceElevated
import com.example.util.Formatters
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CockpitCard(
    modifier: Modifier = Modifier,
    containerColor: Color = TealSurface,
    borderColor: Color = TealBorderSubtle,
    cornerRadius: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
        ) {
            Column(modifier = Modifier.padding(16.dp), content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
        ) {
            Column(modifier = Modifier.padding(16.dp), content = content)
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = dotColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = dotColor,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun TelemetryMetricTile(
    label: String,
    value: String,
    unit: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accentColor: Color = ElectricCyan,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = TealSurfaceElevated,
        border = BorderStroke(1.dp, TealBorderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = value,
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                if (unit.isNotEmpty()) {
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor.copy(alpha = 0.85f),
                        modifier = Modifier.padding(bottom = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun SpeedometerGauge(
    speedKmh: Float,
    maxGaugeSpeed: Float = 160f,
    speedAlertKmh: Double = 0.0,
    isTracking: Boolean,
    accuracyMeters: Float?,
    altitudeMeters: Double,
    modifier: Modifier = Modifier,
) {
    val isOverAlert = speedAlertKmh > 0.0 && speedKmh >= speedAlertKmh
    val animatedSpeed by animateFloatAsState(
        targetValue = speedKmh.coerceIn(0f, maxGaugeSpeed),
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "speed_gauge_anim",
    )
    val sweepFraction = (animatedSpeed / maxGaugeSpeed).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.22f),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            val strokePx = size.minDimension * 0.072f
            val inset = strokePx * 0.9f
            val arcDiameter = (size.minDimension - inset * 2f).coerceAtLeast(10f)
            val topLeft = Offset(
                (size.width - arcDiameter) / 2f,
                (size.height - arcDiameter) / 2f + size.minDimension * 0.04f,
            )
            val arcSize = Size(arcDiameter, arcDiameter)
            val center = Offset(topLeft.x + arcDiameter / 2f, topLeft.y + arcDiameter / 2f)
            val radius = arcDiameter / 2f

            val startAngle = 135f
            val totalSweep = 270f

            // Subtle ambient radial halo behind center
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isOverAlert) SignalCoral else ElectricCyan).copy(
                            alpha = if (isTracking) 0.16f else 0.08f
                        ),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = radius * 0.95f,
                ),
                radius = radius * 0.95f,
                center = center,
            )

            // Outer hairline decorative arc
            val outerR = radius + strokePx * 0.72f
            drawArc(
                color = TealBorder.copy(alpha = 0.45f),
                startAngle = startAngle,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = Offset(center.x - outerR, center.y - outerR),
                size = Size(outerR * 2f, outerR * 2f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            )

            // Background gauge track
            drawArc(
                color = TealSurfaceElevated,
                startAngle = startAngle,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            // Active luminous cyan / amber / coral arc
            if (sweepFraction > 0.005f) {
                val activeBrush = if (isOverAlert) {
                    Brush.sweepGradient(
                        0.0f to SignalAmber,
                        0.6f to SignalCoral,
                        1.0f to SignalCoral,
                        center = center,
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(DeepTeal, ElectricCyan, Color(0xFF7CF3FF)),
                        start = Offset(topLeft.x, topLeft.y + arcDiameter),
                        end = Offset(topLeft.x + arcDiameter, topLeft.y),
                    )
                }
                // Soft glow under active arc
                drawArc(
                    color = (if (isOverAlert) SignalCoral else ElectricCyan).copy(alpha = 0.24f),
                    startAngle = startAngle,
                    sweepAngle = totalSweep * sweepFraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx * 1.45f, cap = StrokeCap.Round),
                )
                drawArc(
                    brush = activeBrush,
                    startAngle = startAngle,
                    sweepAngle = totalSweep * sweepFraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }

            // Crisp tick marks around inner rim
            val tickCount = 32
            for (i in 0..tickCount) {
                val fraction = i / tickCount.toFloat()
                val angleDeg = startAngle + fraction * totalSweep
                val rad = angleDeg * (PI / 180.0)
                val isMajor = i % 4 == 0
                val innerR = radius - strokePx * (if (isMajor) 1.02f else 0.85f)
                val outerTickR = radius - strokePx * 0.68f
                val active = fraction <= sweepFraction
                drawLine(
                    color = when {
                        active && isOverAlert -> SignalCoral
                        active -> ElectricCyan
                        isMajor -> TealBorder
                        else -> TealBorderSubtle
                    },
                    start = Offset(
                        center.x + (cos(rad) * innerR).toFloat(),
                        center.y + (sin(rad) * innerR).toFloat(),
                    ),
                    end = Offset(
                        center.x + (cos(rad) * outerTickR).toFloat(),
                        center.y + (sin(rad) * outerTickR).toFloat(),
                    ),
                    strokeWidth = (if (isMajor) 2.5.dp else 1.3.dp).toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Needle tip indicator dot on active progress arc
            val tipAngleRad = (startAngle + totalSweep * sweepFraction) * (PI / 180.0)
            val tipCenter = Offset(
                center.x + (cos(tipAngleRad) * radius).toFloat(),
                center.y + (sin(tipAngleRad) * radius).toFloat(),
            )
            drawCircle(
                color = if (isOverAlert) SignalCoral else Color.White,
                radius = strokePx * 0.28f,
                center = tipCenter,
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 18.dp),
        ) {
            Text(
                text = if (isOverAlert) "SPEED ALERT" else if (isTracking) "LIVE SPEED" else "SPEEDOMETER",
                style = MaterialTheme.typography.labelSmall,
                color = if (isOverAlert) SignalCoral else ElectricCyan.copy(alpha = 0.8f),
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp,
            )
            Text(
                text = Formatters.speedInt(animatedSpeed),
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Bold,
                fontSize = 68.sp,
                lineHeight = 68.sp,
                color = if (isOverAlert) SignalCoral else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "km/h",
                fontFamily = JetBrainsMono,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val accLabel = accuracyMeters?.takeIf { it > 0f }?.let { "±${it.toInt()}m" } ?: "±—"
                Text(
                    text = "ACC $accLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "•",
                    style = MaterialTheme.typography.labelSmall,
                    color = TealBorder,
                )
                Text(
                    text = "ALT ${altitudeMeters.toInt()}m",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun EmptyCockpitState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    CockpitCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = TealBorderSubtle,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(ElectricCyan.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (action != null) {
                Spacer(modifier = Modifier.height(16.dp))
                action()
            }
        }
    }
}
