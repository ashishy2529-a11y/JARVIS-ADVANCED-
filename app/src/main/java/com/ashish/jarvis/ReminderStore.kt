package com.ashish.jarvis

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ReminderEntry(val id: Int, val title: String, val triggerAt: Long)

class ReminderStore(context: Context) {
    private val prefs = context.getSharedPreferences("jarvis_reminders", Context.MODE_PRIVATE)

    fun all(): List<ReminderEntry> = runCatching {
        val array = JSONArray(prefs.getString("entries", "[]"))
        buildList {
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                add(ReminderEntry(item.getInt("id"), item.getString("title"), item.getLong("triggerAt")))
            }
        }
    }.getOrDefault(emptyList())

    fun put(entry: ReminderEntry) {
        val entries = all().filterNot { it.id == entry.id } + entry
        val array = JSONArray()
        entries.forEach { array.put(JSONObject().put("id", it.id).put("title", it.title).put("triggerAt", it.triggerAt)) }
        prefs.edit().putString("entries", array.toString()).apply()
    }

    fun remove(id: Int) {
        val array = JSONArray()
        all().filterNot { it.id == id }.forEach {
            array.put(JSONObject().put("id", it.id).put("title", it.title).put("triggerAt", it.triggerAt))
        }
        prefs.edit().putString("entries", array.toString()).apply()
    }
}
