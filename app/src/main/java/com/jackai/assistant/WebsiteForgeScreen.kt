
package com.jackai.assistant

import android.os.Handler
import android.os.Looper
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

@Composable
fun WebsiteForgeScreen(
    settings: JackSettings,
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current

    val mainHandler = remember {
        Handler(Looper.getMainLooper())
    }

    var idea by remember { mutableStateOf("") }
    var html by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var showPreview by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF080D20))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onBack) {
                Text("← Back", color = Color(0xFF36C9FF))
            }

            Text(
                "WEBSITE FORGE",
                color = Color(0xFF36C9FF),
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        }

        Text(
            "Apni website ka idea likhein",
            color = Color.White,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = idea,
            onValueChange = { idea = it },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            maxLines = 5,
            enabled = !loading,
            placeholder = {
                Text(
                    "Example: Modern restaurant website with menu and contact section..."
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

        Spacer(Modifier.height(10.dp))

        Button(
            onClick = {
                val request = idea.trim()

                if (request.isNotEmpty() && !loading) {
                    loading = true
                    error = ""
                    html = ""
                    showPreview = false

                    val prompt = """
                        Create a complete, polished, responsive website for this idea:
                        $request

                        Return one complete self-contained HTML document only.
                        Include CSS inside a style tag and JavaScript inside a script tag.
                        Do not use external libraries, remote fonts, external images or external assets.
                        Use modern responsive design, accessible colors and realistic sample content.
                        Do not include Markdown fences or explanations.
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
                                html = current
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
                                html = buffer.toString()
                                loading = false
                                showPreview = true

                                if (html.isBlank()) {
                                    error = "JACK ne code return nahi kiya. Dobara try karein."
                                }
                            }
                        }
                    )
                }
            },
            enabled = idea.isNotBlank() && !loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (loading) {
                    "JACK website bana raha hai..."
                } else {
                    "Generate Website"
                }
            )
        }

        if (loading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF36C9FF)
            )
        }

        if (error.isNotBlank()) {
            Text(
                error,
                color = Color(0xFFFF8A80),
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }

        if (html.isNotBlank()) {
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = { showPreview = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Preview")
                }

                OutlinedButton(
                    onClick = { showPreview = false },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("HTML Code")
                }

                OutlinedButton(
                    onClick = {
                        clipboard.setText(
                            AnnotatedString(cleanHtml(html))
                        )
                    }
                ) {
                    Text("Copy")
                }
            }

            Spacer(Modifier.height(8.dp))

            if (showPreview) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(
                            Color.White,
                            RoundedCornerShape(10.dp)
                        ),
                    factory = { context ->
                        WebView(context).apply {
                            webViewClient = WebViewClient()
                            webChromeClient = WebChromeClient()

                            this.settings.apply {
                                javaScriptEnabled = true
                                allowFileAccess = false
                                allowContentAccess = false
                                blockNetworkLoads = true
                                domStorageEnabled = false
                            }

                            setBackgroundColor(
                                android.graphics.Color.WHITE
                            )
                        }
                    },
                    update = { webView ->
                        val document = cleanHtml(html)

                        if (webView.tag != document) {
                            webView.tag = document

                            webView.loadDataWithBaseURL(
                                null,
                                document,
                                "text/html",
                                "UTF-8",
                                null
                            )
                        }
                    }
                )
            } else {
                SelectionContainer {
                    Text(
                        cleanHtml(html),
                        color = Color(0xFFE1F4FF),
                        fontSize = 12.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(
                                Color(0xFF111A35),
                                RoundedCornerShape(10.dp)
                            )
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    )
                }
            }
        } else if (!loading) {
            Spacer(Modifier.height(14.dp))

            Text(
                "Website generate hone ke baad yahan preview aur code nazar aayega.",
                color = Color.LightGray,
                fontSize = 13.sp
            )
        }
    }
}

private fun cleanHtml(raw: String): String {
    return raw.trim()
        .removePrefix("```html")
        .removePrefix("```HTML")
        .removePrefix("```")
        .removeSuffix("```")
        .trim()
}
