
package com.jackai.assistant

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun FloatingJackOrb(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var femaleTheme by remember {
        mutableStateOf(false)
    }

    val primary = if (femaleTheme) {
        Color(0xFFFF62C8)
    } else {
        Color(0xFF16C8FF)
    }

    val secondary = if (femaleTheme) {
        Color(0xFF9B70FF)
    } else {
        Color(0xFF176BFF)
    }

    val transition = rememberInfiniteTransition(label = "jackOrb")

    val pulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbPulse"
    )

    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000)
        ),
        label = "orbRotation"
    )

    val reverseRotation by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(8500)
        ),
        label = "orbReverseRotation"
    )

    Column(
        modifier = modifier.width(100.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(88.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { onClick() }
            ) {
                val center = Offset(
                    x = size.width / 2f,
                    y = size.height / 2f
                )

                val radius = size.minDimension * 0.43f * pulse

                // Outer blue/pink glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.42f),
                            secondary.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.minDimension * 0.52f
                    ),
                    radius = size.minDimension * 0.50f,
                    center = center
                )

                // Main orb body
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.95f),
                            primary,
                            secondary,
                            Color(0xFF07152F)
                        ),
                        center = Offset(
                            center.x - radius * 0.25f,
                            center.y - radius * 0.30f
                        ),
                        radius = radius * 1.65f
                    ),
                    radius = radius,
                    center = center
                )

                // Outer orbit ring
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            primary,
                            Color.White,
                            secondary,
                            Color.Transparent
                        ),
                        center = center
                    ),
                    startAngle = rotation,
                    sweepAngle = 245f,
                    useCenter = false,
                    topLeft = Offset(
                        center.x - radius * 1.12f,
                        center.y - radius * 1.12f
                    ),
                    size = Size(radius * 2.24f, radius * 2.24f),
                    style = Stroke(
                        width = 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                )

                // Inner orbit ring
                drawArc(
                    color = Color.White.copy(alpha = 0.75f),
                    startAngle = reverseRotation,
                    sweepAngle = 115f,
                    useCenter = false,
                    topLeft = Offset(
                        center.x - radius * 0.78f,
                        center.y - radius * 0.78f
                    ),
                    size = Size(radius * 1.56f, radius * 1.56f),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                )

                // Orbit light points
                val orbitRadius = radius * 1.10f
                val angle1 = Math.toRadians(rotation.toDouble())
                val angle2 = Math.toRadians(
                    (rotation + 180f).toDouble()
                )

                drawCircle(
                    color = Color.White,
                    radius = 3.dp.toPx(),
                    center = Offset(
                        center.x + kotlin.math.cos(angle1).toFloat() * orbitRadius,
                        center.y + kotlin.math.sin(angle1).toFloat() * orbitRadius
                    )
                )

                drawCircle(
                    color = primary,
                    radius = 2.5.dp.toPx(),
                    center = Offset(
                        center.x + kotlin.math.cos(angle2).toFloat() * orbitRadius,
                        center.y + kotlin.math.sin(angle2).toFloat() * orbitRadius
                    )
                )

                // Small highlight
                drawCircle(
                    color = Color.White.copy(alpha = 0.65f),
                    radius = radius * 0.13f,
                    center = Offset(
                        center.x - radius * 0.30f,
                        center.y - radius * 0.38f
                    )
                )
            }

            Text(
                text = "J",
                color = Color.White,
                fontSize = 27.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "JACK",
                color = primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            TextButton(
                onClick = { femaleTheme = !femaleTheme },
                contentPadding = PaddingValues(
                    horizontal = 4.dp,
                    vertical = 0.dp
                )
            ) {
                Text(
                    if (femaleTheme) "F" else "M",
                    color = Color.White,
                    fontSize = 11.sp
                )
            }
        }
    }
}
