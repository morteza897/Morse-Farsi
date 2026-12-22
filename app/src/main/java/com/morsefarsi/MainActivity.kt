package com.morsefarsi

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.text.Editable
import android.text.TextWatcher
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import kotlin.math.PI
import kotlin.math.sin

class MainActivity : Activity() {
    private lateinit var input: EditText
    private lateinit var translated: TextView
    private lateinit var morseOutput: TextView
    private lateinit var characterCount: TextView
    private lateinit var homeStatus: TextView
    private val maxInputCharacters = 2000
    private var currentMorse = ""
    private var translationRequestId = 0
    private val morse = mapOf(
        'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".",
        'F' to "..-.", 'G' to "--.", 'H' to "....", 'I' to "..", 'J' to ".---",
        'K' to "-.-", 'L' to ".-..", 'M' to "--", 'N' to "-.", 'O' to "---",
        'P' to ".--.", 'Q' to "--.-", 'R' to ".-.", 'S' to "...", 'T' to "-",
        'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-", 'Y' to "-.--",
        'Z' to "--..", '0' to "-----", '1' to ".----", '2' to "..---",
        '3' to "...--", '4' to "....-", '5' to ".....", '6' to "-....",
        '7' to "--...", '8' to "---..", '9' to "----.", '.' to ".-.-.-",
        ',' to "--..--", '?' to "..--..", '!' to "-.-.--", '/' to "-..-.",
        '-' to "-....-", '(' to "-.--.", ')' to "-.--.-", ':' to "---...",
        ';' to "-.-.-.", '=' to "-...-", '+' to ".-.-.", '@' to ".--.-."
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
    }

    private fun buildUi() {
        setContentView(R.layout.activity_main)
        input = findViewById(R.id.messageInput)
        translated = findViewById(R.id.translatedText)
        morseOutput = findViewById(R.id.morseText)
        characterCount = findViewById(R.id.inputCharacterCount)
        homeStatus = findViewById(R.id.homeStatus)
        updateCharacterCount(input.text.length)
        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                updateCharacterCount(s?.length ?: 0)
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        findViewById<Button>(R.id.clearInputButton).setOnClickListener {
            clearInputAndOutput()
        }
        findViewById<Button>(R.id.translateButton).setOnClickListener {
            translateAndEncode()
        }
        findViewById<Button>(R.id.flashButton).setOnClickListener {
            sendWithFlash()
        }
        findViewById<Button>(R.id.soundButton).setOnClickListener {
            sendWithSound()
        }
    }

    private fun clearInputAndOutput() {
        translationRequestId++
        input.text.clear()
        translated.text = "ترجمه انگلیسی پس از پردازش اینجا نمایش داده می‌شود."
        morseOutput.text = "کد مورس اینجا نمایش داده می‌شود."
        currentMorse = ""
        updateHomeStatus("آماده", R.color.mf_success)
        input.requestFocus()
        Toast.makeText(this, "متن و خروجی پاک شدند", Toast.LENGTH_SHORT).show()
    }

    private fun updateCharacterCount(length: Int) {
        characterCount.text = "$length از $maxInputCharacters نویسه"
    }

    private fun translateAndEncode() {
        val source = input.text.toString().trim()
        if (source.isEmpty()) {
            translated.text = "برای شروع، متن فارسی وارد کنید."
            updateHomeStatus("متن لازم است", R.color.mf_error)
            Toast.makeText(this, "ابتدا متن را وارد کنید", Toast.LENGTH_SHORT).show()
            return
        }
        val requestId = ++translationRequestId
        translated.text = "در حال ارسال درخواست ترجمه…"
        morseOutput.text = "پس از دریافت ترجمه، کد مورس نمایش داده می‌شود."
        updateHomeStatus("در حال ترجمه…", R.color.mf_primary)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val query = URLEncoder.encode(source, "UTF-8")
                val url = URL("https://api.mymemory.translated.net/get?q=$query&langpair=fa%7Cen")
                val connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"; connectTimeout = 12000; readTimeout = 12000
                }
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                connection.disconnect()
                val english = JSONObject(response).getJSONObject("responseData")
                    .getString("translatedText").trim()
                val encoded = encodeMorse(english)
                withContext(Dispatchers.Main) {
                    if (requestId != translationRequestId) return@withContext
                    translated.text = "ترجمه: $english"
                    currentMorse = encoded
                    morseOutput.text = encoded.ifEmpty { "برای این متن کد مورس پشتیبانی‌شده‌ای پیدا نشد." }
                    updateHomeStatus("ترجمه انجام شد", R.color.mf_success)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    if (requestId != translationRequestId) return@withContext
                    val message = when (e) {
                        is java.net.SocketTimeoutException -> "زمان پاسخ‌گویی سرویس تمام شد. دوباره تلاش کنید."
                        is java.net.UnknownHostException -> "اینترنت در دسترس نیست یا سرور پیدا نشد."
                        is java.io.IOException -> "سرویس ترجمه پاسخ معتبر نداد. کمی بعد دوباره تلاش کنید."
                        else -> "هنگام پردازش ترجمه خطایی رخ داد. دوباره تلاش کنید."
                    }
                    translated.text = "خطا: $message"
                    morseOutput.text = "به دلیل ناموفق بودن ترجمه، کد مورس ساخته نشد."
                    currentMorse = ""
                    updateHomeStatus("خطا در ترجمه", R.color.mf_error)
                    Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun updateHomeStatus(message: String, colorRes: Int) {
        homeStatus.text = message
        homeStatus.setTextColor(ContextCompat.getColor(this, colorRes))
    }

    private fun encodeMorse(text: String): String = text.uppercase()
        .map { char -> if (char.isWhitespace()) "/" else morse[char] ?: "" }
        .filter { it.isNotEmpty() }.joinToString(" ")

    private fun sendWithFlash() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), 41)
            Toast.makeText(this, "برای استفاده از فلش، مجوز دوربین را تأیید کنید و دوباره بزنید.", Toast.LENGTH_LONG).show()
            return
        }
        if (currentMorse.isBlank()) {
            Toast.makeText(this, "ابتدا متن را به مورس تبدیل کنید", Toast.LENGTH_SHORT).show(); return
        }
        val manager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val cameraId = manager.cameraIdList.firstOrNull { id ->
            manager.getCameraCharacteristics(id).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
        if (cameraId == null) {
            Toast.makeText(this, "فلش دوربین در دسترس نیست", Toast.LENGTH_LONG).show(); return
        }
        CoroutineScope(Dispatchers.Default).launch {
            try {
                for (symbol in currentMorse) {
                    when (symbol) {
                        '.' -> { manager.setTorchMode(cameraId, true); Thread.sleep(180); manager.setTorchMode(cameraId, false); Thread.sleep(180) }
                        '-' -> { manager.setTorchMode(cameraId, true); Thread.sleep(540); manager.setTorchMode(cameraId, false); Thread.sleep(180) }
                        ' ' -> Thread.sleep(360)
                        '/' -> Thread.sleep(900)
                    }
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, "ارسال با فلش ناموفق بود", Toast.LENGTH_LONG).show()
                }
            } finally {
                try { manager.setTorchMode(cameraId, false) } catch (_: Exception) { }
            }
        }
    }

    private fun sendWithSound() {
        if (currentMorse.isBlank()) {
            Toast.makeText(this, "ابتدا متن را به مورس تبدیل کنید", Toast.LENGTH_SHORT).show()
            return
        }
        CoroutineScope(Dispatchers.Default).launch {
            val sampleRate = 16000
            val min = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val track = AudioTrack(AudioManager.STREAM_MUSIC, sampleRate, AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT, maxOf(min, 2048), AudioTrack.MODE_STREAM)
            try {
                track.play()
                for (symbol in currentMorse) {
                    when (symbol) {
                        '.', '-' -> {
                            val duration = if (symbol == '.') 180 else 540
                            val count = sampleRate * duration / 1000
                            val samples = ShortArray(count) { i ->
                                (sin(2.0 * PI * 760.0 * i / sampleRate) * 9000).toInt().toShort()
                            }
                            track.write(samples, 0, samples.size)
                            track.write(ShortArray(sampleRate * 180 / 1000), 0, sampleRate * 180 / 1000)
                        }
                        ' ' -> Thread.sleep(360)
                        '/' -> Thread.sleep(900)
                    }
                }
            } finally {
                track.stop()
                track.release()
            }
        }
    }
}
