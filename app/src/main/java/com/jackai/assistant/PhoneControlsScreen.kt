
package com.jackai.assistant

import android.content.Intent
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PhoneControlsScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    fun launchApp(packageName: String) {
        try {
            val intent = context.packageManager
                .getLaunchIntentForPackage(packageName)

            if (intent != null) {
                context.startActivity(intent)
            } else {
                Toast.makeText(
                    context,
                    "App installed nahi hai ya available nahi hai.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "App open nahi ho saka.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun openCamera() {
        try {
            context.startActivity(
                Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            )
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "Camera open nahi ho saka.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("← Back")
        }

        Text(
            "JACK PHONE CONTROLS",
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(Modifier.height(8.dp))

        Text("Choose an app to open.")

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = { launchApp("com.whatsapp") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Open WhatsApp")
        }

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = {
                launchApp("com.google.android.youtube")
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Open YouTube")
        }

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = { openCamera() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Open Camera")
        }

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = {
                try {
                    context.startActivity(
                        Intent(Settings.ACTION_SETTINGS)
                    )
                } catch (_: Exception) {
                    Toast.makeText(
                        context,
                        "Settings open nahi ho sakin.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Open Phone Settings")
        }

        Spacer(Modifier.height(24.dp))

        Text(
            "JACK opens apps using Android system intents. " +
                "It does not change private phone settings automatically.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp
        )
    }
}
