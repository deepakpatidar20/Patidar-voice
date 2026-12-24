package com.patidar.oceanvoice

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

data class HistoryItem(val time: Long, val heard: String, val reply: String)

object AppState {
    var listening by mutableStateOf(false)
    var serviceOn by mutableStateOf(false)
    var partial by mutableStateOf("")
    var lastHeard by mutableStateOf("")
    var lastReply by mutableStateOf("")
    var accessOn by mutableStateOf(false)
    var animations by mutableStateOf(true)
    var resumeTick by mutableIntStateOf(0)
    val history = mutableStateListOf<HistoryItem>()

    fun loadAll() {
        animations = Prefs.animations
        if (history.isEmpty()) {
            try {
                val a = JSONArray(Prefs.historyJson)
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    history.add(HistoryItem(o.getLong("t"), o.getString("h"), o.getString("r")))
                }
            } catch (e: Exception) {
            }
        }
    }

    fun addHistory(heard: String, reply: String) {
        history.add(0, HistoryItem(System.currentTimeMillis(), heard, reply))
        while (history.size > 60) history.removeAt(history.size - 1)
        save()
    }

    fun clearHistory() {
        history.clear()
        save()
    }

    private fun save() {
        val a = JSONArray()
        history.forEach { a.put(JSONObject().put("t", it.time).put("h", it.heard).put("r", it.reply)) }
        Prefs.historyJson = a.toString()
    }
}
