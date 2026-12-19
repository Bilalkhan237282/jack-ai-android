
package com.jackai.assistant

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Black = Color(0xFF080808)
private val Red = Color(0xFFFF1744)
private val White = Color.White
private val CardBlack = Color(0xFF171717)

data class JackFeature(
    val name: String,
    val icon: ImageVector
)

@Composable
fun HomeScreen(
    onChat: () -> Unit,
    onMemory: () -> Unit,
    onPdf: () -> Unit,
    onWebsite: () -> Unit,
    onAutomation: () -> Unit,
    onPhone: () -> Unit,
    onVoice: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit
) {
    val features = listOf(
        JackFeature("AI Chat", Icons.Default.Chat),
        JackFeature("Smart Memory", Icons.Default.Psychology),
        JackFeature("PDF Reader", Icons.Default.PictureAsPdf),
        JackFeature("Website Forge", Icons.Default.Language),
        JackFeature("AI Automation", Icons.Default.AutoAwesome),
        JackFeature("Phone Controls", Icons.Default.PhoneAndroid)
    )

    val actions = listOf(
        onChat, onMemory, onPdf,
        onWebsite, onAutomation, onPhone
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Black)
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "JACK AI",
                    color = Red,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text("● ONLINE", color = Color(0xFF00E676), fontSize = 11.sp)
            }

            IconButton(onClick = onSettings) {
                Icon(Icons.Default.Settings, null, tint = White)
            }
        }

        Spacer(Modifier.height(28.dp))

        Text(
            "Hello Boss!",
            color = White,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "I'm JACK AI. How can I help you today?",
            color = Color.LightGray,
            fontSize = 14.sp
        )

        Spacer(Modifier.height(22.dp))

        // Mascot placeholder
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .background(
                    Color(0xFF20070D),
                    RoundedCornerShape(24.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.SmartToy,
                    contentDescription = null,
                    tint = Red,
                    modifier = Modifier.size(76.dp)
                )
                Text(
                    "YOUR AI COMPANION",
                    color = White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Button(
                onClick = onVoice,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Red
                ),
                shape = RoundedCornerShape(50.dp),
                modifier = Modifier.size(78.dp)
            ) {
                Icon(
                    Icons.Default.Mic,
                    contentDescription = "Voice Assistant",
                    tint = White,
                    modifier = Modifier.size(34.dp)
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        Text(
            "EXPLORE JACK AI",
            color = Red,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(features.size) { index ->
                val feature = features[index]

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(105.dp)
                        .clickable { actions[index]() },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = CardBlack
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp, Red.copy(alpha = 0.65f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            feature.icon,
                            contentDescription = null,
                            tint = Red,
                            modifier = Modifier.size(27.dp)
                        )
                        Spacer(Modifier.height(9.dp))
                        Text(
                            feature.name,
                            color = White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            NavigationItem("Home", Icons.Default.Home) {}
            NavigationItem("History", Icons.Default.History, onHistory)
            NavigationItem("Settings", Icons.Default.Settings, onSettings)
        }
    }
}

@Composable
private fun NavigationItem(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier.clickable { onClick() }.padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = title, tint = Red)
        Text(title, color = White, fontSize = 11.sp)
    }
}
