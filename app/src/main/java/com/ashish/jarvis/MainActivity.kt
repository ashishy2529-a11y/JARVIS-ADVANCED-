package com.ashish.jarvis

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import java.util.concurrent.Executors
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Midnight = Color(0xFF07111F)
private val SurfaceBlue = Color(0xFF102238)
private val ElectricBlue = Color(0xFF58DDF5)
private val SoftBlue = Color(0xFF9BB2C9)

data class Message(val text: String, val user: Boolean)

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var recognizer: SpeechRecognizer? = null
    private lateinit var secureSettings: SecureSettings
    private lateinit var conversationStore: ConversationStore
    private val aiExecutor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        secureSettings = SecureSettings(this)
        conversationStore = ConversationStore(this)
        if (SpeechRecognizer.isRecognitionAvailable(this)) recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        setContent { AssistantScreen(::startVoice, ::speak, ::runDeviceCommand, ::askAi, secureSettings, conversationStore) }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) tts?.language = Locale.getDefault()
    }

    private fun runDeviceCommand(command: String): String? {
        val q = command.trim()
        val lower = q.lowercase(Locale.getDefault())
        return try {
            when {
                lower.contains("open settings") -> {
                    startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
                    "Opening Android settings."
                }
                lower.startsWith("open ") -> {
                    val requested = lower.removePrefix("open ").trim()
                    val apps = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
                    val match = apps.firstOrNull { packageManager.getApplicationLabel(it).toString().lowercase(Locale.getDefault()).contains(requested) }
                    val launch = match?.let { packageManager.getLaunchIntentForPackage(it.packageName) }
                    if (launch != null) {
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        startActivity(launch)
                        "Opening ${packageManager.getApplicationLabel(match!!)}."
                    } else "I couldn't find an installed app matching $requested."
                }
                lower.startsWith("search ") -> {
                    val search = Intent(Intent.ACTION_WEB_SEARCH).putExtra("query", q.removePrefix("search ").trim())
                    startActivity(search)
                    "Searching the web."
                }
                lower.contains("set an alarm") || lower.startsWith("set alarm") -> {
                    val time = Regex("(\\d{1,2}):(\\d{2})").find(q)
                    if (time == null) "Please say the alarm time like: set alarm for 07:30."
                    else {
                        val hour = time.groupValues[1].toInt()
                        val minute = time.groupValues[2].toInt()
                        if (hour !in 0..23 || minute !in 0..59) "That time is not valid."
                        else {
                            val label = q.substringAfter("alarm", "JARVIS alarm").trim().ifBlank { "JARVIS alarm" }
                            val intent = Intent(android.provider.AlarmClock.ACTION_SET_ALARM)
                                .putExtra(android.provider.AlarmClock.EXTRA_HOUR, hour)
                                .putExtra(android.provider.AlarmClock.EXTRA_MINUTES, minute)
                                .putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, label)
                            startActivity(intent)
                            "Opening the clock app to set your alarm for %02d:%02d.".format(hour, minute)
                        }
                    }
                }
                else -> null
            }
        } catch (_: Exception) {
            "Android couldn't complete that action. Please check that a compatible app is installed."
        }
    }

    private fun askAi(history: List<ChatTurn>, question: String, onResult: (String) -> Unit) {
        aiExecutor.execute {
            val result = try { AiClient(secureSettings).answer(history, question) }
            catch (e: Exception) { e.message ?: "I could not reach the AI service. Check your connection and settings." }
            runOnUiThread { onResult(result) }
        }
    }

    private fun speak(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis-response")
    }

    private fun startVoice(onText: (String) -> Unit) {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 77)
            onText("Microphone permission requested. Tap the microphone again after allowing it.")
            return
        }
        val sr = recognizer ?: run { onText("Speech recognition is not available on this device."); return }
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) { onText("I couldn't catch that. Please try again.") }
            override fun onResults(results: Bundle?) {
                onText(results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty())
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to JARVIS")
        }
        sr.startListening(intent)
    }

    override fun onDestroy() {
        aiExecutor.shutdownNow()
        recognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

@Composable
private fun AssistantScreen(voice: ((String) -> Unit) -> Unit, speak: (String) -> Unit, deviceCommand: (String) -> String?, askAi: (List<ChatTurn>, String, (String) -> Unit) -> Unit, secureSettings: SecureSettings, store: ConversationStore) {
    var input by remember { mutableStateOf("") }
    var listening by remember { mutableStateOf(false) }
    val messages = remember { mutableStateListOf(Message("JARVIS systems online. I can chat, listen when you tap the microphone, and speak my replies. What can I help you with?", false)) }

    fun send(raw: String) {
        val question = raw.trim()
        if (question.isBlank()) return
        messages.add(Message(question, true))
        input = ""
        val answer = deviceCommand(question) ?: LocalAssistant.reply(question)
        messages.add(Message(answer, false))
        speak(answer)
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = ElectricBlue, background = Midnight, surface = SurfaceBlue, onSurface = Color.White)) {
        Column(Modifier.fillMaxSize().background(Midnight).padding(18.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("J.A.R.V.I.S.", color = ElectricBlue, fontSize = 27.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    Text("PERSONAL ASSISTANT  /  BUILD 0.1", color = SoftBlue, fontSize = 10.sp, letterSpacing = 1.5.sp)
                }
                Surface(color = Color(0xFF123B3A), shape = RoundedCornerShape(20.dp)) {
                    Text("● READY", color = Color(0xFF69E9C0), fontSize = 10.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                }
            }
            Spacer(Modifier.height(22.dp))
            Box(Modifier.fillMaxWidth().padding(vertical = 2.dp), contentAlignment = Alignment.Center) {
                HudCore(listening = listening)
            }
            Text(if (listening) "LISTENING" else "AWAITING INSTRUCTIONS", color = ElectricBlue, fontSize = 10.sp, letterSpacing = 2.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 16.dp))
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(messages) { message ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.user) Arrangement.End else Arrangement.Start) {
                        Surface(color = if (message.user) Color(0xFF12364B) else SurfaceBlue, shape = RoundedCornerShape(15.dp)) {
                            Column(Modifier.widthIn(max = 310.dp).padding(13.dp)) {
                                Text(if (message.user) "YOU" else "JARVIS", color = ElectricBlue, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(5.dp))
                                Text(message.text, color = Color.White, fontSize = 14.sp, lineHeight = 20.sp)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(Modifier.weight(1f), color = SurfaceBlue, shape = RoundedCornerShape(25.dp)) {
                    BasicTextField(
                        value = input, onValueChange = { input = it }, modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 15.dp),
                        singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { send(input) }),
                        decorationBox = { inner -> if (input.isEmpty()) Text("Message JARVIS...", color = SoftBlue, fontSize = 14.sp); inner() }
                    )
                }
                IconButton(onClick = {
                    listening = true
                    voice { result -> listening = false; if (result.isNotBlank()) send(result) }
                }, modifier = Modifier.size(48.dp).background(Color(0xFF12364B), CircleShape)) {
                    Icon(Icons.Default.Mic, contentDescription = "Voice input", tint = ElectricBlue)
                }
                IconButton(onClick = { send(input) }, modifier = Modifier.size(48.dp).background(ElectricBlue, CircleShape)) {
                    Icon(Icons.Default.Send, contentDescription = "Send", tint = Midnight)
                }
            }
            Text("MICROPHONE ACTIVATES ONLY WHEN YOU TAP IT", color = Color(0xFF60758B), fontSize = 9.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp))
        }
    }
}

internal object LocalAssistant {
    fun reply(message: String): String {
        val q = message.lowercase(Locale.getDefault())
        return when {
            listOf("hello", "hi jarvis", "hey jarvis", "good morning", "good evening").any { q.contains(it) } ->
                "Hello. All starter systems are operational. How may I assist?"
            "time" in q -> "The time on your device is " + SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date()) + "."
            "date" in q || "day is it" in q -> "Today is " + SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date()) + "."
            "who are you" in q || "your name" in q -> "I am JARVIS, your personal Android assistant. This is the first functional build."
            "help" == q.trim() || "what can you do" in q -> "I can chat using starter local responses, tell you the time and date, accept voice input, and speak replies. AI connectivity, memory and Android actions are planned upgrades."
            "thank" in q -> "You're welcome. Always ready."
            q.startsWith("open ") -> "I understand you want to open " + q.removePrefix("open ") + ". App launching is planned for the next development milestone."
            else -> "I received your message: " + message + ". This starter build uses a small local response engine, not a connected AI model yet. The next milestone is optional AI connectivity and persistent memory."
        }
    }
}

@Composable
private fun HudCore(listening: Boolean) {
    val infinite = rememberInfiniteTransition(label = "hud")
    val rotation by infinite.animateFloat(0f, 360f, infiniteRepeatable(tween(18000, easing = LinearEasing)), label = "rotation")
    val pulse by infinite.animateFloat(0.92f, 1.04f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse")
    val cyan = if (listening) Color(0xFF8AFFFF) else ElectricBlue
    Canvas(Modifier.size(190.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.39f
        drawCircle(Color(0xFF0A2338), r * 1.25f)
        drawCircle(cyan.copy(alpha = 0.10f), r * pulse, style = Stroke(width = 1.5.dp.toPx()))
        drawCircle(cyan.copy(alpha = 0.22f), r * 1.16f, style = Stroke(width = 1.dp.toPx()))
        drawCircle(cyan.copy(alpha = 0.65f), r, style = Stroke(width = 1.4.dp.toPx()))
        drawCircle(cyan.copy(alpha = 0.22f), r * 0.76f, style = Stroke(width = 1.dp.toPx()))
        rotate(rotation, pivot = Offset(cx, cy)) {
            drawArc(cyan, -35f, 92f, false, Offset(cx-r*1.12f, cy-r*1.12f), androidx.compose.ui.geometry.Size(r*2.24f, r*2.24f), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            drawArc(cyan.copy(alpha = 0.55f), 150f, 58f, false, Offset(cx-r*1.12f, cy-r*1.12f), androidx.compose.ui.geometry.Size(r*2.24f, r*2.24f), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
            for (i in 0 until 48) {
                val a = Math.toRadians(i * 7.5)
                val inner = r * if (i % 4 == 0) 1.00f else 1.08f
                val outer = r * 1.15f
                drawLine(cyan.copy(alpha = if (i % 4 == 0) 0.8f else 0.25f), Offset(cx+kotlin.math.cos(a).toFloat()*inner, cy+kotlin.math.sin(a).toFloat()*inner), Offset(cx+kotlin.math.cos(a).toFloat()*outer, cy+kotlin.math.sin(a).toFloat()*outer), if (i % 4 == 0) 1.5.dp.toPx() else 0.7.dp.toPx())
            }
        }
        drawCircle(cyan.copy(alpha = 0.13f), r * 0.62f)
        drawCircle(cyan, r * 0.62f, style = Stroke(width = 1.5.dp.toPx()))
        drawCircle(cyan, 3.dp.toPx(), Offset(cx, cy))
        drawLine(cyan.copy(alpha = 0.55f), Offset(cx-r*0.48f, cy), Offset(cx+r*0.48f, cy), 1.dp.toPx())
        drawLine(cyan.copy(alpha = 0.55f), Offset(cx, cy-r*0.48f), Offset(cx, cy+r*0.48f), 1.dp.toPx())
    }
}
