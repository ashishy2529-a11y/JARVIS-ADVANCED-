package com.ashish.jarvis

import android.content.Context

/** Small, user-controlled local memory. Facts stay on this device unless sent as AI context. */
class PersonalMemoryStore(context: Context) {
    private val prefs = context.getSharedPreferences("jarvis_personal_memory", Context.MODE_PRIVATE)
    fun all(): List<String> = prefs.getStringSet("facts", emptySet())?.toList()?.sorted().orEmpty()
    fun remember(fact: String): Boolean {
        val clean = fact.trim().take(240)
        if (clean.isBlank()) return false
        val facts = all().toMutableSet()
        facts.add(clean)
        prefs.edit().putStringSet("facts", facts).apply()
        return true
    }
    fun clear() { prefs.edit().remove("facts").apply() }
}
