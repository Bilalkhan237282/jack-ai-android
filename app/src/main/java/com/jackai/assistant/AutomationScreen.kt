
package com.jackai.assistant

import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalClipboardManager

@Composable
fun AutomationScreen(
    settings: JackSettings,
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val mainHandler = remember {
        Handler(Looper.getMainLooper())
    }

    var task by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF080D20))
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("← Back", color = Color(0xFF36C9FF))
        }

        Text(
            "JACK AI AUTOMATION",
            color = Color(0xFF36C9FF),
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        Text(
            "Apna task likhein. JACK uska workflow banayega.",
            color = Color.White,
            fontSize = 15.sp
        )

        Spacer(Modifier.height(18.dp))

        OutlinedTextField(
            value = task,
            onValueChange = { task = it },
            modifier = Modifier.fillMaxWidth(),
            enabled = !loading,
            minLines = 4,
            maxLines = 7,
            placeholder = {
                Text(
                    "Example: Mere daily study tasks ko organize karne ka workflow banao."
                )
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Color(0xFF36C9FF),
                unfocusedBorderColor = Color(0xFF425276),
                cursorColor = Color(0xFF36C9FF)
            )
        )

        Spacer(Modifier.height(12.dp))

        Text(
            "Ideas:",
            color = Color(0xFF36C9FF),
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(6.dp))

        listOf(
            "Daily study planner workflow",
            "Personal expense tracking workflow",
            "New project task management workflow",
            "Daily work checklist workflow"
        ).forEach { example ->
            OutlinedButton(
                onClick = { task = example },
                enabled = !loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
            ) {
                Text(example)
            }
        }

        Spacer(Modifier.height(14.dp))

        Button(
            onClick = {
                val userTask = task.trim()

                if (userTask.isNotEmpty() && !loading) {
                    loading = true
                    result = ""
                    error = ""

                    val prompt = """
                        You are JACK AI Automation Planner.

                        Create a practical and safe automation workflow
                        for this user request:

                        $userTask

                        Follow this response structure:

                        WORKFLOW NAME:
                        GOAL:
                        REQUIRED TOOLS:
                        TRIGGER:
                        STEP-BY-STEP WORKFLOW:
                        1.
                        2.
                        3.

                        CONDITIONS:
                        EXPECTED RESULT:
                        SAFETY AND PERMISSION NOTES:

                        Explain the workflow in the user's language.
                        Prefer free or built-in tools.
                        Do not claim that actions have been executed.
                        Do not request passwords, API keys or private credentials.
                        Ask for user approval before any real-world action.
                        If the task is not safely automatable, explain why
                        and suggest a safe alternative.
                    """.trimIndent()

                    val buffer = StringBuilder()

                    JackChatApi.streamReply(
                        messages = listOf(
                            JackChatMessage("user", prompt)
                        ),
                        personality = settings.personality,
                        smartMemoryEnabled = false,
                        smartMemories = emptyList(),

                        onDelta = { delta ->
                            buffer.append(delta)
                            val current = buffer.toString()

                            mainHandler.post {
                                result = current
                            }
                        },

                        onError = { message ->
                            mainHandler.post {
                                error = message
                                loading = false
                            }
                        },

                        onComplete = {
                            mainHandler.post {
                                result = buffer.toString()
                                loading = false

                                if (result.isBlank()) {
                                    error = "JACK ne workflow return nahi kiya. Dobara try karein."
                                }
                            }
                        }
                    )
                }
            },
            enabled = task.isNotBlank() && !loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (loading) "JACK workflow bana raha hai..."
                else "Generate Workflow"
            )
        }

        if (loading) {
            Spacer(Modifier.height(12.dp))

            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF36C9FF)
            )
        }

        if (error.isNotBlank()) {
            Spacer(Modifier.height(12.dp))

            Text(
                error,
                color = Color(0xFFFF8A80)
            )
        }

        if (result.isNotBlank()) {
            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Generated Workflow",
                    color = Color(0xFF36C9FF),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                TextButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(result))
                    }
                ) {
                    Text("Copy")
                }
            }

            Spacer(Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF111A35)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                SelectionContainer {
                    Text(
                        text = result,
                        color = Color(0xFFE1F4FF),
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        Text(
            "Note: Is version mein JACK workflow plan banata hai. " +
                "External apps mein automatic actions abhi enabled nahi hain.",
            color = Color.LightGray,
            fontSize = 12.sp,
            lineHeight = 18.sp
        )
    }
}
