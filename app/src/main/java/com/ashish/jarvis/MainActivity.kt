package com.ashish.jarvis

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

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
    private lateinit var memoryStore: PersonalMemoryStore
    private val aiExecutor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        secureSettings = SecureSettings(this)
        conversationStore = ConversationStore(this)
        memoryStore = PersonalMemoryStore(this)
        tts = TextToSpeech(this, this)
        if (SpeechRecognizer.isRecognitionAvailable(this)) recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        setContent { AssistantScreen(::startVoice, ::speak, ::runDeviceCommand, ::askAi, secureSettings, conversationStore) }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) tts?.language = Locale.getDefault()
    }

    private fun askAi(history: List<ChatTurn>, question: String, onResult: (String) -> Unit) {
        aiExecutor.execute {
            val result = try { AiClient(secureSettings).answer(history, question, memoryStore.all()) }
            catch (e: Exception) {\n                if (e.message?.startsWith("Add your AI API key") == true) LocalAssistant.reply(question)\n                else e.message ?: "I could not reach the AI service. Check your connection and settings."\n            }
            runOnUiThread { onResult(result) }
        }
    }

    private fun runDeviceCommand(command: String): String? {
        val q = command.trim()
        val lower = q.lowercase(Locale.getDefault())
        return try {
            when {
                lower in listOf("hi", "hello", "hey jarvis", "good morning", "good evening") -> "Hello. JARVIS is online. How can I assist?"
                lower == "help" || lower == "what can you do" -> "I can answer using your configured AI provider, listen when you tap the microphone, speak replies, open apps, search the web, set alarms, schedule reminders, open the dialer, prepare SMS drafts, open map directions and remember facts you explicitly ask me to save."
                lower == "who are you" || lower == "what is your name" -> "I am JARVIS, your Android personal assistant."
                lower.contains("what time is it") || lower == "time" -> {
                    "The time on your device is " + SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date()) + "."
                }
                lower.contains("what is the date") || lower.contains("today's date") || lower == "date" -> {
                    "Today is " + SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date()) + "."
                }
                lower.startsWith("remember that ") -> {
                    val fact = q.substringAfter("remember that ").trim()
                    if (memoryStore.remember(fact)) "I saved that information on this device. Say forget all memories to clear it."
                    else "Tell me what you would like me to remember."
                }
                lower == "what do you remember" || lower == "what do you remember about me" -> {
                    val facts = memoryStore.all()
                    if (facts.isEmpty()) "I do not have any saved personal memories."
                    else "Here is what I have saved: " + facts.joinToString(". ")
                }
                lower == "forget all memories" || lower == "forget everything you remember" -> {
                    memoryStore.clear()
                    "All saved personal memories on this device have been cleared."
                }
                lower == "open settings" || lower == "open phone settings" -> {
                    startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
                    "Opening Android settings."
                }
                lower.startsWith("open ") -> {
                    val requested = lower.removePrefix("open ").trim()
                    val apps = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
                    val match = apps.firstOrNull {
                        packageManager.getApplicationLabel(it).toString().lowercase(Locale.getDefault()).contains(requested)
                    }
                    val launch = match?.let { packageManager.getLaunchIntentForPackage(it.packageName) }
                    if (launch != null) {
                        startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        "Opening ${packageManager.getApplicationLabel(match)}."
                    } else "I couldn't find an installed app matching $requested."
                }
                lower.startsWith("call ") || lower.startsWith("dial ") -> {
                    val number = q.substringAfter(" ").trim()
                    val digits = number.filter { it.isDigit() || it == '+' }
                    if (digits.count { it.isDigit() } < 5) "Please provide a valid phone number. I will open the dialer without placing the call."
                    else {
                        startActivity(Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:$digits")))
                        "Opening the dialer. You can review and place the call yourself."
                    }
                }
                lower.startsWith("sms ") || lower.startsWith("text ") -> {
                    val parts = q.split(Regex("\\s+"), limit = 3)
                    if (parts.size < 3) "Try: sms 9876543210 Your message."
                    else {
                        val number = parts[1].filter { it.isDigit() || it == '+' }
                        if (number.count { it.isDigit() } < 5) "Please provide a valid phone number."
                        else {
                            val sms = Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("smsto:$number")).putExtra("sms_body", parts[2])
                            startActivity(sms)
                            "Opening your messaging app with the draft. Review it before sending."
                        }
                    }
                }
                lower.startsWith("navigate to ") || lower.startsWith("map ") -> {
                    val place = if (lower.startsWith("map ")) q.removePrefix("map ").trim() else q.substringAfter("navigate to ").trim()
                    if (place.isBlank()) "Tell me where you want to navigate."
                    else {
                        startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("geo:0,0?q=" + android.net.Uri.encode(place))))
                        "Opening maps for $place."
                    }
                }
                lower.startsWith("search ") -> {
                    startActivity(Intent(Intent.ACTION_WEB_SEARCH).putExtra("query", q.removePrefix("search ").trim()))
                    "Searching the web."
                }
                lower.startsWith("remind me in ") -> {
                    val match = Regex("remind me in (\\d+) (minutes?|hours?) to (.+)", RegexOption.IGNORE_CASE).find(q)
                    if (match == null) "Try: remind me in 20 minutes to call home."
                    else {
                        val amount = match.groupValues[1].toLong()
                        val unit = match.groupValues[2].lowercase(Locale.getDefault())
                        val delay = amount * if (unit.startsWith("hour")) 3600000L else 60000L
                        if (amount <= 0 || delay > 30L * 24 * 60 * 60 * 1000) "Choose a reminder between 1 minute and 30 days."
                        else {
                            scheduleReminder(match.groupValues[3], System.currentTimeMillis() + delay)
                            "Reminder scheduled: ${match.groupValues[3]}."
                        }
                    }
                }
                lower.startsWith("remind me at ") -> {
                    val match = Regex("remind me at (\\d{1,2}):(\\d{2}) to (.+)", RegexOption.IGNORE_CASE).find(q)
                    if (match == null) "Try: remind me at 18:30 to study."
                    else {
                        val hour = match.groupValues[1].toInt()
                        val minute = match.groupValues[2].toInt()
                        if (hour !in 0..23 || minute !in 0..59) "That reminder time is invalid."
                        else {
                            val calendar = Calendar.getInstance().apply {
                                set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                                if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
                            }
                            scheduleReminder(match.groupValues[3], calendar.timeInMillis)
                            "Reminder scheduled for %02d:%02d: %s.".format(hour, minute, match.groupValues[3])
                        }
                    }
                }
                lower.contains("set an alarm") || lower.startsWith("set alarm") -> {
                    val time = Regex("(\\d{1,2}):(\\d{2})").find(q)
                    if (time == null) "Say the alarm time like: set alarm for 07:30."
                    else {
                        val hour = time.groupValues[1].toInt()
                        val minute = time.groupValues[2].toInt()
                        if (hour !in 0..23 || minute !in 0..59) "That time is not valid."
                        else {
                            val intent = Intent(android.provider.AlarmClock.ACTION_SET_ALARM)
                                .putExtra(android.provider.AlarmClock.EXTRA_HOUR, hour)
                                .putExtra(android.provider.AlarmClock.EXTRA_MINUTES, minute)
                                .putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, "JARVIS alarm")
                            startActivity(intent)
                            "Opening Clock to set your alarm for %02d:%02d.".format(hour, minute)
                        }
                    }
                }
                else -> null
            }
        } catch (_: Exception) {
            "Android couldn't complete that action. Check that a compatible app is installed."
        }
    }

    private fun scheduleReminder(title: String, triggerAt: Long) {
        val id = (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
        ReminderStore(this).put(ReminderEntry(id, title, triggerAt))
        val intent = Intent(this, ReminderReceiver::class.java).putExtra("title", title).putExtra("id", id)
        val pending = PendingIntent.getBroadcast(this, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        (getSystemService(ALARM_SERVICE) as AlarmManager).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 78)
        }
    }

    private fun speak(text: String) { tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis-response") }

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
private fun AssistantScreen(
    voice: ((String) -> Unit) -> Unit,
    speak: (String) -> Unit,
    deviceCommand: (String) -> String?,
    askAi: (List<ChatTurn>, String, (String) -> Unit) -> Unit,
    settings: SecureSettings,
    store: ConversationStore
) {
    var input by remember { mutableStateOf("") }
    var listening by remember { mutableStateOf(false) }
    var waiting by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    val messages = remember { mutableStateListOf<Message>().apply { addAll(store.load()) } }
    if (messages.isEmpty()) messages.add(Message("JARVIS systems online. Configure an AI provider in Settings to enable intelligent conversations.", false))

    fun send(raw: String) {
        val question = raw.trim()
        if (question.isBlank() || waiting) return
        if (question.equals("clear chat", ignoreCase = true) || question.equals("delete chat history", ignoreCase = true)) {
            messages.clear()
            store.clear()
            val confirmation = Message("Conversation history cleared on this device.", false)
            messages.add(confirmation)
            store.save(messages)
            speak(confirmation.text)
            input = ""
            return
        }
        val previous = messages.map { ChatTurn(if (it.user) "user" else "assistant", it.text) }
        messages.add(Message(question, true))
        store.save(messages)
        input = ""
        val action = deviceCommand(question)
        if (action != null) {
            messages.add(Message(action, false))
            store.save(messages)
            speak(action)
        } else {
            waiting = true
            askAi(previous, question) { answer ->
                waiting = false
                messages.add(Message(answer, false))
                store.save(messages)
                speak(answer)
            }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = ElectricBlue, background = Midnight, surface = SurfaceBlue, onSurface = Color.White)) {
        Column(Modifier.fillMaxSize().background(Midnight).padding(18.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("J.A.R.V.I.S.", color = ElectricBlue, fontSize = 27.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    Text("PERSONAL ASSISTANT  /  BUILD 0.2", color = SoftBlue, fontSize = 10.sp, letterSpacing = 1.5.sp)
                }
                IconButton(onClick = { showSettings = true }) { Icon(Icons.Default.Settings, contentDescription = "Settings", tint = ElectricBlue) }
                Surface(color = Color(0xFF123B3A), shape = RoundedCornerShape(20.dp)) {
                    Text(if (waiting) "● THINKING" else "● READY", color = Color(0xFF69E9C0), fontSize = 10.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                }
            }
            Spacer(Modifier.height(18.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { HudCore(listening || waiting) }
            Text(if (listening) "LISTENING" else if (waiting) "PROCESSING REQUEST" else "AWAITING INSTRUCTIONS", color = ElectricBlue, fontSize = 10.sp, letterSpacing = 2.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 14.dp))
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
            if (showSettings) SettingsDialog(settings, onDismiss = { showSettings = false })
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(Modifier.weight(1f), color = SurfaceBlue, shape = RoundedCornerShape(25.dp)) {
                    BasicTextField(
                        value = input, onValueChange = { input = it },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 15.dp),
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp),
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
                IconButton(onClick = { send(input) }, enabled = !waiting, modifier = Modifier.size(48.dp).background(ElectricBlue, CircleShape)) {
                    Icon(Icons.Default.Send, contentDescription = "Send", tint = Midnight)
                }
            }
            Text("MICROPHONE ACTIVATES ONLY WHEN YOU TAP IT", color = Color(0xFF60758B), fontSize = 9.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp))
        }
    }
}

@Composable
private fun SettingsDialog(settings: SecureSettings, onDismiss: () -> Unit) {
    var key by remember { mutableStateOf("") }
    var endpoint by remember { mutableStateOf(settings.endpoint()) }
    var model by remember { mutableStateOf(settings.model()) }
    var reveal by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("JARVIS AI CONFIGURATION") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("The API key is encrypted with Android Keystore and stays on this device.", fontSize = 12.sp)
                OutlinedTextField(value = key, onValueChange = { key = it }, label = { Text("API key (blank keeps existing)") }, singleLine = true,
                    visualTransformation = if (reveal) VisualTransformation.None else PasswordVisualTransformation())
                TextButton(onClick = { reveal = !reveal }) { Text(if (reveal) "Hide key" else "Show key") }
                TextButton(onClick = { settings.saveApiKey(""); key = "" }) { Text("REMOVE SAVED API KEY") }
                OutlinedTextField(value = endpoint, onValueChange = { endpoint = it }, label = { Text("HTTPS chat completions endpoint") }, singleLine = true)
                OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Model identifier") }, singleLine = true)
                Text("Choose an OpenAI-compatible provider. Provider pricing and free quotas are controlled by that provider.", fontSize = 11.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (key.isNotBlank()) settings.saveApiKey(key)
                settings.saveEndpoint(endpoint)
                settings.saveModel(model)
                onDismiss()
            }) { Text("SAVE") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL") } }
    )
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
                val angle = Math.toRadians(i * 7.5)
                val inner = r * if (i % 4 == 0) 1.00f else 1.08f
                val outer = r * 1.15f
                drawLine(cyan.copy(alpha = if (i % 4 == 0) 0.8f else 0.25f),
                    Offset(cx+kotlin.math.cos(angle).toFloat()*inner, cy+kotlin.math.sin(angle).toFloat()*inner),
                    Offset(cx+kotlin.math.cos(angle).toFloat()*outer, cy+kotlin.math.sin(angle).toFloat()*outer),
                    if (i % 4 == 0) 1.5.dp.toPx() else 0.7.dp.toPx())
            }
        }
        drawCircle(cyan.copy(alpha = 0.13f), r * 0.62f)
        drawCircle(cyan, r * 0.62f, style = Stroke(width = 1.5.dp.toPx()))
        drawCircle(cyan, 3.dp.toPx(), Offset(cx, cy))
        drawLine(cyan.copy(alpha = 0.55f), Offset(cx-r*0.48f, cy), Offset(cx+r*0.48f, cy), 1.dp.toPx())
        drawLine(cyan.copy(alpha = 0.55f), Offset(cx, cy-r*0.48f), Offset(cx, cy+r*0.48f), 1.dp.toPx())
    }
}
