package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.data.model.CoreState
import com.example.ui.theme.jarvisColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ArcReactorCore(
    coreState: CoreState,
    rmsLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val emeraldColor = MaterialTheme.jarvisColors.onlineGreen
    val borderColor = MaterialTheme.jarvisColors.hudBorder

    val accentColor by animateColorAsState(
        targetValue = when (coreState) {
            CoreState.IDLE -> primaryColor
            CoreState.LISTENING -> emeraldColor
            CoreState.THINKING -> secondaryColor
            CoreState.SPEAKING -> primaryColor
        },
        animationSpec = tween(durationMillis = 320),
        label = "core_accent"
    )

    val transition = rememberInfiniteTransition(label = "arc_core_motion")

    val slowRotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "slow_ring"
    )

    val reverseRotation by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mid_ring"
    )

    val fastRotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4_200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fast_ring"
    )

    val breathe by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    val reactiveBoost by animateFloatAsState(
        targetValue = when (coreState) {
            CoreState.LISTENING -> 0.08f + rmsLevel * 0.16f
            CoreState.THINKING -> 0.10f
            CoreState.SPEAKING -> 0.07f
            CoreState.IDLE -> 0f
        },
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 260f),
        label = "reactive_boost"
    )

    val actionDescription = when (coreState) {
        CoreState.LISTENING -> "Stop listening"
        CoreState.SPEAKING -> "Stop speaking"
        CoreState.THINKING -> "Synthesizing response"
        CoreState.IDLE -> "Tap to speak to Jarvis"
    }

    Box(
        modifier = modifier
            .size(216.dp)
            .aspectRatio(1f)
            .clip(CircleShape)
            .semantics { contentDescription = actionDescription }
            .testTag("arc_reactor_core")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = accentColor),
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = minDim / 2f

            // Ambient radial glow halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.24f + reactiveBoost),
                        accentColor.copy(alpha = 0.07f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * (0.98f * breathe).coerceAtMost(1.0f)
                ),
                radius = baseRadius,
                center = center
            )

            // Outer calibrated tick ring
            val outerTickRadius = baseRadius * 0.90f
            rotate(degrees = if (coreState == CoreState.THINKING) fastRotation * 0.3f else slowRotation * 0.2f, pivot = center) {
                for (i in 0 until 48) {
                    val angleRad = (i * 7.5) * PI / 180.0
                    val isMajor = i % 6 == 0
                    val innerR = outerTickRadius - (if (isMajor) 10.dp.toPx() else 5.dp.toPx())
                    val start = Offset(
                        x = center.x + (innerR * cos(angleRad)).toFloat(),
                        y = center.y + (innerR * sin(angleRad)).toFloat()
                    )
                    val end = Offset(
                        x = center.x + (outerTickRadius * cos(angleRad)).toFloat(),
                        y = center.y + (outerTickRadius * sin(angleRad)).toFloat()
                    )
                    drawLine(
                        color = if (isMajor) accentColor.copy(alpha = 0.72f) else borderColor.copy(alpha = 0.9f),
                        start = start,
                        end = end,
                        strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // Segmented orbital arc ring
            val midArcRadius = baseRadius * 0.74f
            val midTopLeft = Offset(center.x - midArcRadius, center.y - midArcRadius)
            val midArcSize = Size(midArcRadius * 2f, midArcRadius * 2f)
            rotate(degrees = if (coreState == CoreState.THINKING) fastRotation else slowRotation, pivot = center) {
                val segmentSweeps = listOf(58f, 34f, 68f, 44f, 52f)
                val starts = listOf(0f, 76f, 130f, 218f, 282f)
                segmentSweeps.forEachIndexed { idx, sweep ->
                    drawArc(
                        color = if (idx % 2 == 0) accentColor.copy(alpha = 0.85f) else accentColor.copy(alpha = 0.35f),
                        startAngle = starts[idx],
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = midTopLeft,
                        size = midArcSize,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Counter-rotating amber/accent telemetry arc
            val innerArcRadius = baseRadius * 0.60f * (1f + reactiveBoost * 0.12f)
            val innerTopLeft = Offset(center.x - innerArcRadius, center.y - innerArcRadius)
            val innerArcSize = Size(innerArcRadius * 2f, innerArcRadius * 2f)
            rotate(degrees = reverseRotation, pivot = center) {
                drawArc(
                    color = secondaryColor.copy(alpha = if (coreState == CoreState.THINKING) 0.95f else 0.68f),
                    startAngle = 20f,
                    sweepAngle = 82f,
                    useCenter = false,
                    topLeft = innerTopLeft,
                    size = innerArcSize,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = secondaryColor.copy(alpha = 0.38f),
                    startAngle = 150f,
                    sweepAngle = 55f,
                    useCenter = false,
                    topLeft = innerTopLeft,
                    size = innerArcSize,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = accentColor.copy(alpha = 0.52f),
                    startAngle = 240f,
                    sweepAngle = 72f,
                    useCenter = false,
                    topLeft = innerTopLeft,
                    size = innerArcSize,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Central glass core sphere
            val coreRadius = baseRadius * (0.40f + reactiveBoost * 0.14f) * (0.98f + (breathe - 1f) * 0.25f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.26f),
                        Color(0xFF0A1626).copy(alpha = 0.94f),
                        Color(0xFF060B14)
                    ),
                    center = center,
                    radius = coreRadius
                ),
                radius = coreRadius,
                center = center
            )
            drawCircle(
                color = accentColor.copy(alpha = 0.85f),
                radius = coreRadius,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val icon = when (coreState) {
                CoreState.LISTENING -> Icons.Rounded.Stop
                CoreState.SPEAKING -> Icons.Rounded.GraphicEq
                CoreState.THINKING -> Icons.Rounded.GraphicEq
                CoreState.IDLE -> Icons.Rounded.Mic
            }
            Icon(
                imageVector = icon,
                contentDescription = actionDescription,
                tint = accentColor,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = when (coreState) {
                    CoreState.IDLE -> "TAP TO TALK"
                    CoreState.LISTENING -> "LISTENING"
                    CoreState.THINKING -> "PROCESSING"
                    CoreState.SPEAKING -> "SPEAKING"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
            )
        }
    }
}
