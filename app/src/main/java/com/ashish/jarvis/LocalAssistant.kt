package com.ashish.jarvis

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Helpful offline fallback while no AI provider key has been configured. */
internal object LocalAssistant {
    fun reply(message: String): String {
        val q = message.lowercase(Locale.getDefault())
        return when {
            listOf("hello", "hi jarvis", "hey jarvis", "good morning", "good evening").any { q.contains(it) } ->
                "Hello. JARVIS is online. How may I assist?"
            "time" in q -> "The time on your device is " + SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date()) + "."
            "date" in q || "day is it" in q -> "Today is " + SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date()) + "."
            "who are you" in q || "your name" in q -> "I am JARVIS, your personal Android assistant."
            q.trim() == "help" || "what can you do" in q ->
                "I can use AI after you configure a provider in Settings. I can also open apps, set alarms, schedule reminders, open the dialer, prepare message drafts and navigate to places."
            "thank" in q -> "You're welcome. Always ready."
            else -> "I received your message: $message. Configure an AI provider in JARVIS Settings to enable intelligent conversations."
        }
    }
}
