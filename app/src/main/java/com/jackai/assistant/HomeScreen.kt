
package com.jackai.assistant

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val HomeBlack = Color(0xFF080808)
private val HomeRed = Color(0xFFFF1744)
private val HomeCard = Color(0xFF191115)

private data class HomeFeature(
    val name: String,
    val icon: ImageVector,
    val action: () -> Unit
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

    val features = listOf(
        HomeFeature("AI Chat", Icons.Default.Chat, onChat),
        HomeFeature("Smart Memory", Icons.Default.Psychology, onMemory),
        HomeFeature("PDF Reader", Icons.Default.PictureAsPdf, onPdf),
        HomeFeature("Website Forge", Icons.Default.Language, onWebsite),
        HomeFeature("AI Automation", Icons.Default.AutoAwesome, onAutomation),
        HomeFeature("Phone Controls", Icons.Default.PhoneAndroid, onPhone)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBlack)
            .statusBarsPadding()
            .padding(horizontal = 18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    "JACK AI",
                    color = HomeRed,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .background(Color(0xFF00E676), CircleShape)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "ONLINE",
                        color = Color(0xFF00E676),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            IconButton(onClick = onSettings) {
                Icon(
                    Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = Color.White,
                    modifier = Modifier.size(27.dp)
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        Text(
            "Hello Boss!",
            color = Color.White,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "I'm JACK AI. How can I help you today?",
            color = Color.LightGray,
            fontSize = 13.sp
        )

        Spacer(Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF351018),
                            Color(0xFF16090D),
                            Color(0xFF090909)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = mascot),
                contentDescription = if (femaleMode) {
                    "JACK female mascot"
                } else {
                    "JACK male mascot"
                },
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth()
                    .padding(5.dp),
                alignment = Alignment.Center
            )

            Text(
                "YOUR AI COMPANION",
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp),
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "MASCOT:",
                color = Color.LightGray,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.width(8.dp))

            FilterChip(
                selected = !femaleMode,
                onClick = {
                    scope.launch {
                        repository.setFemaleMode(false)
                    }
                },
                label = { Text("BOY") },
                leadingIcon = {
                    Icon(Icons.Default.Male, null)
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = HomeRed,
                    selectedLabelColor = Color.White,
                    selectedLeadingIconColor = Color.White
                )
            )

            Spacer(Modifier.width(8.dp))

            FilterChip(
                selected = femaleMode,
                onClick = {
                    scope.launch {
                        repository.setFemaleMode(true)
                    }
                },
                label = { Text("GIRL") },
                leadingIcon = {
                    Icon(Icons.Default.Female, null)
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = HomeRed,
                    selectedLabelColor = Color.White,
                    selectedLeadingIconColor = Color.White
                )
            )
        }

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = onVoice,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = HomeRed
            )
        ) {
            Icon(Icons.Default.Mic, contentDescription = null)
            Spacer(Modifier.width(9.dp))
            Text(
                "TALK TO JACK",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(18.dp))

        Text(
            "EXPLORE JACK AI",
            color = HomeRed,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(Modifier.height(10.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            items(features) { feature ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(91.dp)
                        .clickable { feature.action() },
                    shape = RoundedCornerShape(17.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = HomeCard
                    ),
                    border = BorderStroke(
                        1.dp,
                        HomeRed.copy(alpha = 0.55f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            feature.icon,
                            contentDescription = null,
                            tint = HomeRed,
                            modifier = Modifier.size(25.dp)
                        )

                        Spacer(Modifier.height(7.dp))

                        Text(
                            feature.name,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 5.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HomeNavItem("Home", Icons.Default.Home) {}
            HomeNavItem("History", Icons.Default.History, onHistory)
            HomeNavItem("Settings", Icons.Default.Settings, onSettings)
        }
    }
}

@Composable
private fun HomeNavItem(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 15.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            icon,
            contentDescription = title,
            tint = HomeRed
        )

        Text(
            title,
            color = Color.White,
            fontSize = 10.sp
        )
    }
}
