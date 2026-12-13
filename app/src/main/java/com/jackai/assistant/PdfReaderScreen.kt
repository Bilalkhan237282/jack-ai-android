
package com.jackai.assistant

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_PDF_TEXT_CHARS = 50000

@Composable
fun PdfReaderScreen(
    settings: JackSettings,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    var pdfName by remember { mutableStateOf("") }
    var pdfText by remember { mutableStateOf("") }
    var question by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var loadingPdf by remember { mutableStateOf(false) }
    var thinking by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                loadingPdf = true
                error = ""
                answer = ""
                pdfText = ""

                try {
                    val result = withContext(Dispatchers.IO) {
                        extractPdfText(context, uri)
                    }

                    pdfName = result.first
                    pdfText = result.second

                    if (pdfText.isBlank()) {
                        error = "Is PDF mein readable text nahi mila. Ho sakta hai yeh scanned image PDF ho."
                    }
                } catch (e: Exception) {
                    error = e.message ?: "PDF read nahi ho saki."
                } finally {
                    loadingPdf = false
                }
            }
        }
    }

    fun askJack(prompt: String) {
        if (pdfText.isBlank() || thinking) return

        thinking = true
        answer = ""
        error = ""

        val fullPrompt = """
            You are JACK AI, helping the user understand a PDF document.

            PDF file name: $pdfName

            PDF CONTENT:
            ${pdfText.take(MAX_PDF_TEXT_CHARS)}

            USER REQUEST:
            $prompt

            Instructions:
            - Answer using the PDF content where possible.
            - If the answer is not in the PDF, say so clearly.
            - Do not invent document facts.
            - Reply in natural Roman Urdu or English, matching the user's language.
            - Never use Urdu script.
            - Explain clearly and use headings or bullet points when useful.
        """.trimIndent()

        JackChatApi.streamReply(
            messages = listOf(
                JackChatMessage(
                    role = "user",
                    content = fullPrompt
                )
            ),
            personality = settings.personality,
            smartMemoryEnabled = false,
            smartMemories = emptyList(),
            onDelta = { part ->
                mainHandler.post {
                    answer += part
                }
            },
            onError = { message ->
                mainHandler.post {
                    error = message
                    thinking = false
                }
            },
            onComplete = {
                mainHandler.post {
                    thinking = false
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("← Back")
        }

        Text(
            "JACK PDF Reader",
            fontSize = 27.sp,
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(Modifier.height(8.dp))

        Text(
            "PDF select karo, summary lo aur document ke baare mein sawal poochho.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = {
                picker.launch(arrayOf("application/pdf"))
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !loadingPdf
        ) {
            Text("Select PDF from Phone")
        }

        if (loadingPdf) {
            Spacer(Modifier.height(14.dp))
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text("PDF read ho rahi hai...")
        }

        if (pdfName.isNotBlank()) {
            Spacer(Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Selected PDF", fontSize = 17.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(pdfName)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Extracted text: ${pdfText.length} characters",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            }
        }

        if (pdfText.isNotBlank()) {
            Spacer(Modifier.height(18.dp))

            Button(
                onClick = {
                    askJack(
                        "Is PDF ka clear aur useful summary banao. Main points, important details aur conclusion batao."
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !thinking
            ) {
                Text("Summarize This PDF")
            }

            Spacer(Modifier.height(18.dp))

            Text(
                "Ask JACK about this PDF",
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Apna sawal likho") },
                placeholder = {
                    Text("Is document ka main topic kya hai?")
                },
                minLines = 2
            )

            Spacer(Modifier.height(10.dp))

            Button(
                onClick = {
                    val prompt = question.trim()
                    if (prompt.isNotEmpty()) {
                        askJack(prompt)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = question.isNotBlank() && !thinking
            ) {
                Text("Ask JACK")
            }
        }

        if (thinking) {
            Spacer(Modifier.height(16.dp))
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text("JACK is reading and thinking...")
        }

        if (error.isNotBlank()) {
            Spacer(Modifier.height(16.dp))
            Text(
                error,
                color = MaterialTheme.colorScheme.error
            )
        }

        if (answer.isNotBlank()) {
            Spacer(Modifier.height(20.dp))

            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "JACK's Answer",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(answer)
                }
            }
        }

        Spacer(Modifier.height(30.dp))
    }
}

private fun extractPdfText(
    context: Context,
    uri: Uri
): Pair<String, String> {
    PDFBoxResourceLoader.init(context.applicationContext)

    val fileName = queryDisplayName(context, uri)

    context.contentResolver.openInputStream(uri).use { input ->
        requireNotNull(input) {
            "PDF file open nahi ho saki."
        }

        PDDocument.load(input).use { document ->
            require(!document.isEncrypted) {
                "Yeh password-protected PDF hai. Filhal unlocked PDF select karein."
            }

            val stripper = PDFTextStripper()
            val extractedText = stripper.getText(document)
                .take(MAX_PDF_TEXT_CHARS)

            return Pair(fileName, extractedText)
        }
    }
}

private fun queryDisplayName(
    context: Context,
    uri: Uri
): String {
    val cursor = context.contentResolver.query(
        uri,
        arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
        null,
        null,
        null
    )

    cursor?.use {
        if (it.moveToFirst()) {
            val index = it.getColumnIndex(
                android.provider.OpenableColumns.DISPLAY_NAME
            )
            if (index >= 0) {
                return it.getString(index) ?: "Selected PDF"
            }
        }
    }

    return "Selected PDF"
}
