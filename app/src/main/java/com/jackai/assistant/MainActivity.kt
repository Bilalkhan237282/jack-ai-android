package com.jackai.assistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            JackAITheme {
                JackHomeScreen()
            }
        }
    }
}

@Composable
fun JackAITheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFF19BFFF),
            background = Color(0xFF080D20),
            surface = Color(0xFF111A35)
        ),
        content = content
    )
}

@Composable
fun JackHomeScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF101D46),
                        Color(0xFF080D20),
                        Color(0xFF030713)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                "JACK AI",
                color = Color(0xFF36C9FF),
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(18.dp))

            Box(
                modifier = Modifier
                    .size(150.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF087BFF),
                                Color(0xFF19D9FF)
                            )
                        ),
                        RoundedCornerShape(75.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "J",
                    fontSize = 76.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(24.dp))

            Text(
                "Your AI Assistant",
                color = Color.White,
                fontSize = 20.sp
            )

            Spacer(Modifier.height(8.dp))

            Text(
                "JACK AI V5 is starting...",
                color = Color.LightGray,
                fontSize = 14.sp
            )
        }
    }
}
