package com.example.screenassist

import android.content.Context
import android.graphics.Bitmap
import android.os.Bundle
import android.service.voice.VoiceInteractionSession
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

class ScreenInteractionSession(context: Context) : VoiceInteractionSession(context) {

    private val client = OkHttpClient()
    private var lastOcrText: String = ""
    private var statusView: TextView? = null
    private var answerView: TextView? = null

    override fun onCreateContentView(): View {
        val inflater = LayoutInflater.from(context)
        val root = inflater.inflate(R.layout.session_overlay, null)
        statusView = root.findViewById(R.id.tv_status)
        answerView = root.findViewById(R.id.tv_answer)
        val inputEdit = root.findViewById<EditText>(R.id.et_prompt)
        val sendBtn = root.findViewById<Button>(R.id.btn_send)
        val closeBtn = root.findViewById<Button>(R.id.btn_close)

        sendBtn.setOnClickListener {
            val userPrompt = inputEdit.text.toString().trim()
            askDeepSeek(userPrompt, lastOcrText)
        }

        closeBtn.setOnClickListener {
            hide()
        }

        return root
    }

    override fun onHandleScreenshot(screenshot: Bitmap?) {
        super.onHandleScreenshot(screenshot)
        if (screenshot == null) {
            statusView?.text = "Скриншот недоступен"
            return
        }
        statusView?.text = "Распознаю текст..."
        val image = InputImage.fromBitmap(screenshot, 0)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                lastOcrText = visionText.text
                statusView?.text = if (lastOcrText.isNotBlank()) {
                    "Текст с экрана считан"
                } else {
                    "Текст на экране не найден"
                }
            }
            .addOnFailureListener {
                statusView?.text = "Ошибка OCR"
            }
    }

    private fun askDeepSeek(prompt: String, screenText: String) {
        val apiKey = context.getString(R.string.deepseek_api_key).trim()
        if (apiKey.isEmpty() || apiKey == "YOUR_DEEPSEEK_API_KEY") {
            answerView?.text = "Укажи DeepSeek API ключ в strings.xml"
            return
        }

        statusView?.text = "Отправляю запрос..."
        val fullContent = buildString {
            if (screenText.isNotBlank()) {
                append("Текст с экрана:\n$screenText\n\n")
            }
            append(if (prompt.isNotBlank()) prompt else "Объясни, что на экране.")
        }

        val payload = JSONObject().apply {
            put("model", "deepseek-chat")
            put("messages", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", fullContent)
                })
            })
        }

        val request = Request.Builder()
            .url("https://api.deepseek.com/chat/completions")
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                answerView?.post {
                    statusView?.text = "Ошибка сети"
                    answerView?.text = e.message ?: "Не удалось подключиться"
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val bodyStr = response.body?.string().orEmpty()
                val replyText = try {
                    val json = JSONObject(bodyStr)
                    json.optJSONArray("choices")
                        ?.optJSONObject(0)
                        ?.optJSONObject("message")
                        ?.optString("content")
                        ?: "Пустой ответ ($bodyStr)"
                } catch (_: Exception) {
                    "Ответ: $bodyStr"
                }

                answerView?.post {
                    statusView?.text = "Готово"
                    answerView?.text = replyText
                }
            }
        })
    }

    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        statusView?.text = "Ожидание экрана..."
    }
}
