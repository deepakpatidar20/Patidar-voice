package com.patidar.oceanvoice

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class GeminiResult(val ok: Boolean, val text: String)

object Gemini {
    fun ask(key: String, model: String, prompt: String): GeminiResult {
        return try {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/" + model.trim() + ":generateContent")
            val c = url.openConnection() as HttpURLConnection
            c.requestMethod = "POST"
            c.connectTimeout = 15000
            c.readTimeout = 30000
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.setRequestProperty("x-goog-api-key", key.trim())
            val body = JSONObject().put(
                "contents",
                JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt))))
            )
            c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val txt = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) {
                val msg = try {
                    JSONObject(txt).getJSONObject("error").getString("message")
                } catch (e: Exception) {
                    txt.take(150)
                }
                GeminiResult(false, "Error $code: $msg")
            } else {
                val out = JSONObject(txt)
                    .getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts")
                    .getJSONObject(0).getString("text")
                GeminiResult(true, out.trim())
            }
        } catch (e: Exception) {
            GeminiResult(false, "Internet / API problem: " + (e.message ?: e.javaClass.simpleName))
        }
    }
}
