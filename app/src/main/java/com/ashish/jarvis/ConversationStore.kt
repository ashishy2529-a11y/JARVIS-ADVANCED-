package com.ashish.jarvis

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class ConversationStore(context: Context) {
    private val prefs = context.getSharedPreferences("jarvis_conversation", Context.MODE_PRIVATE)

    fun load(): List<Message> = runCatching {
        val array = JSONArray(prefs.getString("messages", "[]"))
        buildList {
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                add(Message(item.optString("text"), item.optBoolean("user")))
            }
        }
    }.getOrDefault(emptyList())

    fun save(messages: List<Message>) {
        val array = JSONArray()
        messages.takeLast(100).forEach { message ->
            array.put(JSONObject().put("text", message.text).put("user", message.user))
        }
        prefs.edit().putString("messages", array.toString()).apply()
    }

    fun clear() { prefs.edit().remove("messages").apply() }
}
