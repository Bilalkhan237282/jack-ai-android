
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.PI

private val JackRed = Color(0xFFFF263D)
private val JackDark = Color(0xFF100509)
private val JackBlack = Color(0xFF050507)

@Composable
fun FloatingJackOrb(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember(context) {
        SettingsRepository(context)
    }

    val settings by repository.settings.collectAsState(
        initial = JackSettings()
    )

    val scope = rememberCoroutineScope()
    val femaleMode = settings.femaleMode

    val transition = rememberInfiniteTransition(label = "jackMascot")

    val pulse by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(7000)
        ),
        label = "rotation"
    )

    Column(
        modifier = modifier.width(104.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(
            modifier = Modifier
                .size(94.dp)
                .clickable { onClick() }
        ) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val unit = size.minDimension / 100f

            fun p(value: Float) = value * unit

            // Red neon background glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        JackRed.copy(alpha = 0.42f),
                        JackRed.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = p(49f)
                ),
                radius = p(49f),
                center = Offset(cx, cy)
            )

            // Dark orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF351018),
                        JackDark,
                        JackBlack
                    ),
                    center = Offset(cx - p(10f), cy - p(12f)),
                    radius = p(48f)
                ),
                radius = p(40f * pulse),
                center = Offset(cx, cy)
            )

            // Rotating red neon ring
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.Transparent,
                        JackRed,
                        Color.White,
                        JackRed,
                        Color.Transparent
                    ),
                    center = Offset(cx, cy)
                ),
                startAngle = rotation,
                sweepAngle = 285f,
                useCenter = false,
                topLeft = Offset(cx - p(43f), cy - p(43f)),
                size = Size(p(86f), p(86f)),
                style = Stroke(p(2.5f))
            )

            // Hoodie shoulders
            val hoodie = Path().apply {
                moveTo(cx - p(25f), cy + p(32f))
                quadraticTo(
                    cx - p(22f), cy + p(17f),
                    cx, cy + p(18f)
                )
                quadraticTo(
                    cx + p(22f), cy + p(17f),
                    cx + p(25f), cy + p(32f)
                )
                close()
            }

            drawPath(
                path = hoodie,
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF3B1118), JackBlack),
                    startY = cy + p(15f),
                    endY = cy + p(38f)
                )
            )

            // Hoodie red collar
            drawArc(
                color = JackRed,
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(cx - p(13f), cy + p(16f)),
                size = Size(p(26f), p(18f)),
                style = Stroke(p(2f))
            )

            // Girl's long hair behind face
            if (femaleMode) {
                val hair = Path().apply {
                    moveTo(cx - p(24f), cy - p(19f))
                    quadraticTo(
                        cx - p(34f), cy + p(4f),
                        cx - p(27f), cy + p(29f)
                    )
                    lineTo(cx - p(17f), cy + p(25f))
                    lineTo(cx - p(17f), cy - p(12f))
                    close()

                    moveTo(cx + p(24f), cy - p(19f))
                    quadraticTo(
                        cx + p(34f), cy + p(4f),
                        cx + p(27f), cy + p(29f)
                    )
                    lineTo(cx + p(17f), cy + p(25f))
                    lineTo(cx + p(17f), cy - p(12f))
                    close()
                }

                drawPath(
                    hair,
                    color = Color(0xFF160A0C)
                )
                drawPath(
                    hair,
                    color = JackRed,
                    style = Stroke(p(1.5f))
                )
            }

            // Headphones band
            drawArc(
                color = JackRed,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - p(29f), cy - p(35f)),
                size = Size(p(58f), p(53f)),
                style = Stroke(
                    width = p(5f),
                    cap = StrokeCap.Round
                )
            )

            // Head
            drawOval(
                color = Color(0xFFFFC69F),
                topLeft = Offset(cx - p(20f), cy - p(23f)),
                size = Size(p(40f), p(48f))
            )

            // Ears
            drawCircle(
                color = Color(0xFFFFB78F),
                radius = p(5f),
                center = Offset(cx - p(20f), cy - p(2f))
            )
            drawCircle(
                color = Color(0xFFFFB78F),
                radius = p(5f),
                center = Offset(cx + p(20f), cy - p(2f))
            )

            // Hair style
            val hairTop = Path().apply {
                moveTo(cx - p(21f), cy - p(13f))

                if (femaleMode) {
                    quadraticTo(
                        cx - p(25f), cy - p(37f),
                        cx, cy - p(34f)
                    )
                    quadraticTo(
                        cx + p(24f), cy - p(35f),
                        cx + p(21f), cy - p(12f)
                    )
                    quadraticTo(
                        cx + p(7f), cy - p(24f),
                        cx, cy - p(20f)
                    )
                    quadraticTo(
                        cx - p(10f), cy - p(28f),
                        cx - p(21f), cy - p(13f)
                    )
                } else {
                    lineTo(cx - p(23f), cy - p(27f))
                    lineTo(cx - p(10f), cy - p(24f))
                    lineTo(cx - p(3f), cy - p(35f))
                    lineTo(cx + p(4f), cy - p(25f))
                    lineTo(cx + p(18f), cy - p(29f))
                    lineTo(cx + p(22f), cy - p(12f))
                    quadraticTo(
                        cx, cy - p(23f),
                        cx - p(21f), cy - p(13f)
                    )
                }
                close()
            }

            drawPath(
                hairTop,
                color = Color(0xFF171014)
            )
            drawPath(
                hairTop,
                color = JackRed.copy(alpha = 0.8f),
                style = Stroke(p(1.2f))
            )

            // Headphone ear cups
            drawRoundRect(
                color = JackRed,
                topLeft = Offset(cx - p(31f), cy - p(9f)),
                size = Size(p(9f), p(20f)),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(p(4f))
            )
            drawRoundRect(
                color = JackRed,
                topLeft = Offset(cx + p(22f), cy - p(9f)),
                size = Size(p(9f), p(20f)),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(p(4f))
            )

            // Eyes
            drawCircle(
                color = Color(0xFF241417),
                radius = p(2.2f),
                center = Offset(cx - p(8f), cy - p(2f))
            )
            drawCircle(
                color = Color(0xFF241417),
                radius = p(2.2f),
                center = Offset(cx + p(8f), cy - p(2f))
            )

            // Eye highlights
            drawCircle(
                color = Color.White,
                radius = p(0.8f),
                center = Offset(cx - p(7.5f), cy - p(2.8f)
                )
            )
            drawCircle(
                color = Color.White,
                radius = p(0.8f),
                center = Offset(cx + p(8.5f), cy - p(2.8f)
                )
            )

            // Nose
            drawCircle(
                color = Color(0xFFEBA27F),
                radius = p(1.3f),
                center = Offset(cx, cy + p(5f))
            )

            // Friendly smile
            drawArc(
                color = Color(0xFF9B3540),
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(cx - p(6f), cy + p(5f)),
                size = Size(p(12f), p(8f)),
                style = Stroke(
                    width = p(1.8f),
                    cap = StrokeCap.Round
                )
            )

            // Small red orbit light
            val angle = rotation * PI / 180.0
            drawCircle(
                color = Color.White,
                radius = p(2f),
                center = Offset(
                    cx + cos(angle).toFloat() * p(43f),
                    cy + sin(angle).toFloat() * p(43f)
                )
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "JACK",
                color = JackRed,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )

            TextButton(
                onClick = {
                    scope.launch {
                        repository.setFemaleMode(!femaleMode)
                    }
                },
                contentPadding = PaddingValues(
                    horizontal = 5.dp,
                    vertical = 0.dp
                )
            ) {
                Text(
                    text = if (femaleMode) "FEMALE" else "MALE",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
