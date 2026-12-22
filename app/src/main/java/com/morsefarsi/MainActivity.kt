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
    private var currentMorse = ""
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
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 24, 22, 20)
            setBackgroundColor(ContextCompat.getColor(this@MainActivity, R.color.mf_background))
            layoutDirection = LinearLayout.LAYOUT_DIRECTION_RTL
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        fun label(value: String, size: Float = 16f) = TextView(this).apply {
            text = value
            textSize = size
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.mf_text_primary))
            gravity = Gravity.CENTER
            setPadding(4, 12, 4, 12)
        }
        fun button(value: String, action: () -> Unit) = Button(this).apply {
            text = value
            setOnClickListener { action() }
        }

        content.addView(label("Morse Farsi", 28f))
        content.addView(label("ترجمه فارسی به انگلیسی و تبدیل به کد مورس"))
        input = EditText(this).apply {
            hint = "متن فارسی را وارد کنید…"
            textSize = 17f
            minLines = 3
            gravity = Gravity.TOP or Gravity.RIGHT
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.mf_text_primary))
            setHintTextColor(ContextCompat.getColor(this@MainActivity, R.color.mf_text_muted))
            setPadding(14, 14, 14, 14)
            setBackgroundResource(R.drawable.bg_input_field)
        }
        content.addView(input, matchWrap())
        content.addView(button("ترجمه و تبدیل به مورس") { translateAndEncode() })
        translated = label("ترجمه انگلیسی اینجا نمایش داده می‌شود")
        content.addView(translated)
        morseOutput = label("کد مورس اینجا نمایش داده می‌شود", 18f)
        content.addView(morseOutput)
        content.addView(button("ارسال با فلش دوربین") { sendWithFlash() })
        content.addView(button("ارسال با صدای بوق") { sendWithSound() })
        content.addView(label("نکته: دریافت مورس از میکروفون و دوربین در نسخه بعدی اضافه می‌شود.", 13f))
        scroll.addView(content)
        root.addView(scroll)
        setContentView(root)
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    )

    private fun translateAndEncode() {
        val source = input.text.toString().trim()
        if (source.isEmpty()) {
            Toast.makeText(this, "ابتدا متن را وارد کنید", Toast.LENGTH_SHORT).show()
            return
        }
        translated.text = "در حال ترجمه…"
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
                    translated.text = "ترجمه: $english"
                    currentMorse = encoded
                    morseOutput.text = encoded.ifEmpty { "برای این متن کدی پیدا نشد." }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    translated.text = "ترجمه انجام نشد: اتصال اینترنت یا سرویس ترجمه را بررسی کنید."
                    Toast.makeText(this@MainActivity, e.localizedMessage ?: "خطا", Toast.LENGTH_LONG).show()
                }
            }
        }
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
