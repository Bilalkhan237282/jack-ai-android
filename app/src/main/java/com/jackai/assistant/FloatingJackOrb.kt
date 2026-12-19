
package com.jackai.assistant

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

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

    val mascot = if (femaleMode) {
        R.drawable.jack_female
    } else {
        R.drawable.jack_male
    }

    val red = Color(0xFFFF1744)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(94.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFF1744).copy(alpha = 0.35f),
                            Color(0xFF171717),
                            Color.Black
                        )
                    ),
                    shape = CircleShape
                )
                .border(
                    BorderStroke(
                        2.dp,
                        Brush.linearGradient(
                            listOf(
                                Color(0xFFFF1744),
                                Color(0xFF8B0000),
                                Color(0xFFFF5252)
                            )
                        )
                    ),
                    CircleShape
                )
                .clip(CircleShape)
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.foundation.Image(
                painter = painterResource(id = mascot),
                contentDescription = if (femaleMode) {
                    "JACK Female Assistant"
                } else {
                    "JACK Male Assistant"
                },
                modifier = Modifier
                    .size(82.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        }

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = "JACK AI",
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "● ONLINE",
            color = Color(0xFF00E676),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )

        TextButton(
            onClick = {
                scope.launch {
                    repository.setFemaleMode(!femaleMode)
                }
            },
            contentPadding = PaddingValues(
                horizontal = 10.dp,
                vertical = 0.dp
            )
        ) {
            Text(
                text = if (femaleMode) "FEMALE MODE" else "MALE MODE",
                color = red,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
