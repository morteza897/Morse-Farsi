package com.morsefarsi

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.ClipData
import android.content.ClipboardManager
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.text.Editable
import android.text.Html
import android.text.TextWatcher
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import kotlin.math.PI
import kotlin.math.sin

class MainActivity : Activity() {
    // Editable English translation is kept in sync with its Morse representation.
    companion object {
        private const val KEY_AUTO_SAVE = "auto_save_enabled"
        private const val KEY_INPUT = "saved_input"
        private const val KEY_TRANSLATED = "saved_translation"
        private const val KEY_MORSE = "saved_morse"
    }

    private lateinit var input: EditText
    private lateinit var translated: EditText
    private lateinit var morseOutput: TextView
    private lateinit var characterCount: TextView
    private lateinit var homeStatus: TextView
    private lateinit var autoSaveCheckBox: CheckBox
    // Local preferences keep the user's text and generated output between app launches.
    private val appPreferences by lazy { getSharedPreferences("morse_farsi_preferences", Context.MODE_PRIVATE) }
    private val maxInputCharacters = 2000
    private var currentMorse = ""
    private var translationIsEditable = false
    private var updatingTranslationProgrammatically = false
    private var translationRequestId = 0
    private val offlineTranslatorDelegate = lazy {
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(TranslateLanguage.PERSIAN)
            .setTargetLanguage(TranslateLanguage.ENGLISH)
            .build()
        Translation.getClient(options)
    }
    private val offlineTranslator by offlineTranslatorDelegate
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
        translated.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (!translationIsEditable || updatingTranslationProgrammatically) return
                currentMorse = encodeMorse(s?.toString().orEmpty())
                morseOutput.text = currentMorse.ifEmpty { "برای این متن کد مورس پشتیبانی‌شده‌ای پیدا نشد." }
                if (autoSaveCheckBox.isChecked) saveCurrentState()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
        characterCount = findViewById(R.id.inputCharacterCount)
        homeStatus = findViewById(R.id.homeStatus)
        autoSaveCheckBox = findViewById(R.id.autoSaveCheckBox)
        autoSaveCheckBox.isChecked = appPreferences.getBoolean(KEY_AUTO_SAVE, true)
        if (autoSaveCheckBox.isChecked) restoreSavedState()
        updateCharacterCount(input.text.length)
        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                updateCharacterCount(s?.length ?: 0)
                if (autoSaveCheckBox.isChecked) appPreferences.edit().putString(KEY_INPUT, s?.toString().orEmpty()).apply()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        autoSaveCheckBox.setOnCheckedChangeListener { _, enabled ->
            appPreferences.edit().putBoolean(KEY_AUTO_SAVE, enabled).apply()
            if (enabled) {
                saveCurrentState()
                Toast.makeText(this, "ذخیره خودکار فعال شد", Toast.LENGTH_SHORT).show()
            } else {
                appPreferences.edit().remove(KEY_INPUT).remove(KEY_TRANSLATED).remove(KEY_MORSE).apply()
                Toast.makeText(this, "ذخیره خودکار غیرفعال شد", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<Button>(R.id.clearInputButton).setOnClickListener {
            clearInputAndOutput()
        }
        findViewById<Button>(R.id.translateButton).setOnClickListener {
            confirmTranslationPrivacy()
        }
        findViewById<Button>(R.id.downloadOfflineModelButton).setOnClickListener {
            downloadOfflineModels()
        }
        findViewById<Button>(R.id.copyTranslationButton).setOnClickListener {
            copyTranslatedText()
        }
        findViewById<Button>(R.id.retranslateButton).setOnClickListener {
            retranslateCurrentInput()
        }
        findViewById<Button>(R.id.flashButton).setOnClickListener {
            sendWithFlash()
        }
        findViewById<Button>(R.id.soundButton).setOnClickListener {
            sendWithSound()
        }
    }

    // Re-translate the latest Persian input, not the previously displayed English result.
    // confirmTranslationPrivacy() also advances the request ID so older responses cannot overwrite it.
    private fun retranslateCurrentInput() {
        if (input.text.toString().trim().isEmpty()) {
            Toast.makeText(this, "برای ترجمه مجدد، ابتدا متن فارسی را وارد کنید.", Toast.LENGTH_SHORT).show()
            input.requestFocus()
            return
        }
        updateHomeStatus("آماده‌سازی ترجمه مجدد…", R.color.mf_primary)
        confirmTranslationPrivacy()
    }

    // Prefer fully on-device translation; ask consent before sending text to MyMemory.
    private fun confirmTranslationPrivacy() {
        val source = input.text.toString().trim()
        if (source.isEmpty()) {
            showTranslationMessage("برای شروع، متن فارسی وارد کنید.")
            updateHomeStatus("متن لازم است", R.color.mf_error)
            Toast.makeText(this, "ابتدا متن را وارد کنید", Toast.LENGTH_SHORT).show()
            return
        }
        val requestId = ++translationRequestId
        updateHomeStatus("بررسی بسته آفلاین…", R.color.mf_primary)
        CoroutineScope(Dispatchers.IO).launch {
            val modelReady = try {
                isOfflineModelReady()
            } catch (_: Exception) {
                false
            }
            withContext(Dispatchers.Main) {
                if (requestId != translationRequestId) return@withContext
                if (modelReady) {
                    translateOfflineAndEncode(source, requestId)
                } else if (!hasUsableInternetConnection()) {
                    showTranslationMessage("مدل ترجمه آفلاین هنوز دانلود نشده است. برای اولین دانلود به اینترنت Wi-Fi وصل شوید.")
                    updateHomeStatus("مدل آفلاین نصب نیست", R.color.mf_error)
                    Toast.makeText(this@MainActivity, "ابتدا مدل فارسی را با Wi-Fi دانلود کنید.", Toast.LENGTH_LONG).show()
                } else {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("حریم خصوصی ترجمه آنلاین")
                        .setMessage(
                            "بسته ترجمه آفلاین هنوز نصب نیست. اگر ادامه دهید، متن فارسی از طریق اتصال HTTPS برای سرویس بیرونی MyMemory فرستاده می‌شود. " +
                                "طبق شرایط رسمی MyMemory، بخش‌های متنی ارسال‌شده به‌صورت بلندمدت ذخیره می‌شوند؛ همچنین ممکن است اطلاعاتی مانند IP و زمان/مدت بازدید برای ثبت سرویس جمع‌آوری شود. " +
                                "سهمیه رایگان ناشناس ۵۰۰۰ نویسه در روز است و اندازه هر درخواست حداکثر ۵۰۰ بایت است؛ این سهمیه ممکن است با مصرف سایر کاربران/برنامه‌ها از همان IP یا شرایط سرویس محدود شود. " +
                                "متن محرمانه، رمز عبور، اطلاعات شخصی یا هر محتوایی را که نمی‌خواهید ذخیره شود ارسال نکنید. " +
                                "برای ترجمه بدون ارسال متن به MyMemory، ابتدا مدل آفلاین را دانلود کنید؛ پس از نصب مدل، ترجمه روی دستگاه انجام می‌شود."
                        )
                        .setPositiveButton("ادامه با ترجمه آنلاین") { _, _ -> translateAndEncode() }
                        .setNegativeButton("انصراف", null)
                        .show()
                }
            }
        }
    }

    private suspend fun isOfflineModelReady(): Boolean {
        val manager = RemoteModelManager.getInstance()
        // English is built into ML Kit and must not be managed as a downloadable model.
        val persian = TranslateRemoteModel.Builder(TranslateLanguage.PERSIAN).build()
        return manager.isModelDownloaded(persian).await()
    }

    private fun downloadOfflineModels() {
        if (!hasWifiConnection()) {
            Toast.makeText(this, "برای دانلود مدل ترجمه، به Wi-Fi وصل شوید.", Toast.LENGTH_LONG).show()
            return
        }
        val button = findViewById<Button>(R.id.downloadOfflineModelButton)
        button.isEnabled = false
        updateHomeStatus("در حال دانلود بسته زبان…", R.color.mf_primary)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val conditions = DownloadConditions.Builder().requireWifi().build()
                offlineTranslator.downloadModelIfNeeded(conditions).await()
                withContext(Dispatchers.Main) {
                    button.isEnabled = true
                    updateHomeStatus("ترجمه آفلاین آماده است", R.color.mf_success)
                    Toast.makeText(
                        this@MainActivity,
                        "مدل فارسی دانلود شد. از این پس ترجمه آفلاین در دسترس است.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    button.isEnabled = true
                    updateHomeStatus("دانلود بسته ناموفق بود", R.color.mf_error)
                    Toast.makeText(
                        this@MainActivity,
                        "دانلود بسته زبان ناموفق بود. اینترنت و فضای ذخیره‌سازی را بررسی کنید.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun translateOfflineAndEncode(source: String, requestId: Int) {
        showTranslationMessage("در حال ترجمه آفلاین روی دستگاه…")
        morseOutput.text = "پس از دریافت ترجمه آفلاین، کد مورس نمایش داده می‌شود."
        updateHomeStatus("ترجمه آفلاین…", R.color.mf_primary)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val english = offlineTranslator.translate(source).await().trim()
                if (english.isBlank()) throw java.io.IOException("ترجمه آفلاین خالی است.")
                withContext(Dispatchers.Main) {
                    if (requestId != translationRequestId) return@withContext
                    displayTranslationResult(english, "ترجمه آفلاین انجام شد")
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    if (requestId != translationRequestId) return@withContext
                    showTranslationMessage("ترجمه آفلاین انجام نشد. بسته زبان را بررسی و دوباره دانلود کنید.")
                    morseOutput.text = "ترجمه ناموفق بود؛ کد مورس ساخته نشد."
                    currentMorse = ""
                    updateHomeStatus("خطا در ترجمه آفلاین", R.color.mf_error)
                    Toast.makeText(this@MainActivity, "ترجمه آفلاین ناموفق بود.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun displayTranslationResult(english: String, status: String) {
        updatingTranslationProgrammatically = true
        translated.setText(english)
        updatingTranslationProgrammatically = false
        translated.hint = "برای اصلاح ترجمه انگلیسی، متن را ویرایش کنید."
        translationIsEditable = true
        currentMorse = encodeMorse(english)
        morseOutput.text = currentMorse.ifEmpty { "برای این متن کد مورس پشتیبانی‌شده‌ای پیدا نشد." }
        updateHomeStatus(status, R.color.mf_success)
        saveCurrentState()
    }

    private fun clearInputAndOutput() {
        translationRequestId++
        input.text.clear()
        translationIsEditable = false
        updatingTranslationProgrammatically = true
        translated.text.clear()
        updatingTranslationProgrammatically = false
        translated.hint = "ترجمه انگلیسی پس از پردازش اینجا نمایش داده می‌شود."
        morseOutput.text = "کد مورس اینجا نمایش داده می‌شود."
        currentMorse = ""
        if (autoSaveCheckBox.isChecked) {
            appPreferences.edit().remove(KEY_INPUT).remove(KEY_TRANSLATED).remove(KEY_MORSE).apply()
        }
        updateHomeStatus("آماده", R.color.mf_success)
        input.requestFocus()
        Toast.makeText(this, "متن و خروجی پاک شدند", Toast.LENGTH_SHORT).show()
    }

    private fun copyTranslatedText() {
        val textToCopy = translated.text.toString().trim()
        if (!translationIsEditable || textToCopy.isEmpty()) {
            Toast.makeText(this, "ابتدا یک ترجمه معتبر دریافت کنید.", Toast.LENGTH_SHORT).show()
            return
        }
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Morse Farsi translation", textToCopy))
        Toast.makeText(this, "متن ترجمه‌شده کپی شد.", Toast.LENGTH_SHORT).show()
    }

    private fun showTranslationMessage(message: String) {
        translationIsEditable = false
        updatingTranslationProgrammatically = true
        translated.setText(message)
        updatingTranslationProgrammatically = false
        translated.hint = ""
    }

    private fun updateCharacterCount(length: Int) {
        characterCount.text = "$length از $maxInputCharacters نویسه"
    }

    private fun translateAndEncode() {
        val source = input.text.toString().trim()
        if (!hasUsableInternetConnection()) {
            showTranslationMessage("اتصال اینترنت برقرار نیست. اینترنت یا شبکه دستگاه را بررسی کنید و دوباره تلاش کنید.")
            morseOutput.text = "پس از برقراری اینترنت، ترجمه و کد مورس ساخته می‌شود."
            currentMorse = ""
            updateHomeStatus("بدون اتصال اینترنت", R.color.mf_error)
            Toast.makeText(this, "اتصال اینترنت در دسترس نیست", Toast.LENGTH_LONG).show()
            return
        }
        if (source.isEmpty()) {
            showTranslationMessage("برای شروع، متن فارسی وارد کنید.")
            updateHomeStatus("متن لازم است", R.color.mf_error)
            Toast.makeText(this, "ابتدا متن را وارد کنید", Toast.LENGTH_SHORT).show()
            return
        }
        if (source.toByteArray(Charsets.UTF_8).size > 500) {
            showTranslationMessage("متن بیش از حد مجاز سرویس است. هر درخواست MyMemory حداکثر ۵۰۰ بایت می‌پذیرد؛ متن را کوتاه‌تر کنید.")
            updateHomeStatus("متن طولانی است", R.color.mf_error)
            Toast.makeText(this, "حداکثر اندازه هر درخواست ۵۰۰ بایت است", Toast.LENGTH_LONG).show()
            return
        }
        val requestId = ++translationRequestId
        showTranslationMessage("در حال ارسال درخواست ترجمه…")
        morseOutput.text = "پس از دریافت ترجمه، کد مورس نمایش داده می‌شود."
        if (autoSaveCheckBox.isChecked) {
            appPreferences.edit().putString(KEY_INPUT, source)
                .remove(KEY_TRANSLATED).remove(KEY_MORSE).apply()
        }
        updateHomeStatus("در حال ترجمه…", R.color.mf_primary)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val english = requestMyMemoryTranslation(source)
                val encoded = encodeMorse(english)
                withContext(Dispatchers.Main) {
                    if (requestId != translationRequestId) return@withContext
                    displayTranslationResult(english, "ترجمه آنلاین انجام شد")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    if (requestId != translationRequestId) return@withContext
                    val message = when (e) {
                        is java.net.SocketTimeoutException -> "زمان پاسخ‌گویی سرویس تمام شد. دوباره تلاش کنید."
                        is java.net.UnknownHostException -> "اینترنت در دسترس نیست یا سرور پیدا نشد."
                        is java.net.ConnectException -> "اتصال به سرویس ترجمه برقرار نشد. شبکه را بررسی کنید."
                        is java.net.SocketException -> "ارتباط اینترنت هنگام ترجمه قطع شد. دوباره تلاش کنید."
                        is java.io.IOException -> "سرویس ترجمه پاسخ معتبر نداد. کمی بعد دوباره تلاش کنید."
                        else -> "هنگام پردازش ترجمه خطایی رخ داد. دوباره تلاش کنید."
                    }
                    translationIsEditable = false
                    updatingTranslationProgrammatically = true
                    translated.setText("خطا: $message")
                    updatingTranslationProgrammatically = false
                    translated.hint = ""
                    morseOutput.text = "به دلیل ناموفق بودن ترجمه، کد مورس ساخته نشد."
                    currentMorse = ""
                    updateHomeStatus("خطا در ترجمه", R.color.mf_error)
                    if (autoSaveCheckBox.isChecked) saveCurrentState()
                    Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // Checks network availability and Android's validated internet capability.
    private fun hasUsableInternetConnection(): Boolean {
        val connectivityManager =
            getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun hasWifiConnection(): Boolean {
        val connectivityManager =
            getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI)
    }

    // Calls the online Persian-to-English translation service and validates its response.
    private fun requestMyMemoryTranslation(source: String): String {
        val query = URLEncoder.encode(source, "UTF-8")
        val url = URL("https://api.mymemory.translated.net/get?q=$query&langpair=fa%7Cen")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 15000
            setRequestProperty("Accept", "application/json")
        }
        try {
            val statusCode = connection.responseCode
            val stream = if (statusCode in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?: throw java.io.IOException("سرویس ترجمه پاسخ خالی فرستاد (HTTP $statusCode).")
            if (statusCode !in 200..299) {
                throw java.io.IOException("خطای سرویس ترجمه (HTTP $statusCode).")
            }

            val json = JSONObject(response)
            val serviceStatus = json.optInt("responseStatus", 200)
            if (serviceStatus != 200) {
                val details = json.optString("responseDetails", "پاسخ سرویس ترجمه ناموفق بود.")
                throw java.io.IOException(details)
            }

            val translatedText = json.optJSONObject("responseData")
                ?.optString("translatedText")
                ?.takeIf { it.isNotBlank() }
                ?: throw java.io.IOException("ترجمه‌ای از سرویس دریافت نشد.")
            return Html.fromHtml(translatedText, Html.FROM_HTML_MODE_LEGACY).toString().trim()
                .ifBlank { throw java.io.IOException("نتیجه ترجمه خالی است.") }
        } finally {
            connection.disconnect()
        }
    }

    private fun restoreSavedState() {
        input.setText(appPreferences.getString(KEY_INPUT, "").orEmpty())
        val savedTranslation = appPreferences.getString(KEY_TRANSLATED, "").orEmpty()
        val savedMorse = appPreferences.getString(KEY_MORSE, "").orEmpty()
        if (savedTranslation.isNotEmpty()) {
            val cleanTranslation = savedTranslation.removePrefix("ترجمه: ").trim()
            updatingTranslationProgrammatically = true
            translated.setText(cleanTranslation)
            updatingTranslationProgrammatically = false
            translated.hint = "برای اصلاح ترجمه انگلیسی، متن را ویرایش کنید."
            translationIsEditable = !cleanTranslation.startsWith("خطا:")
        }
        if (savedMorse.isNotEmpty()) {
            currentMorse = savedMorse
            morseOutput.text = savedMorse
            updateHomeStatus("خروجی ذخیره‌شده بازیابی شد", R.color.mf_success)
        }
    }

    private fun saveCurrentState() {
        if (!autoSaveCheckBox.isChecked) return
        appPreferences.edit()
            .putString(KEY_INPUT, input.text.toString())
            .putString(KEY_TRANSLATED, translated.text.toString())
            .putString(KEY_MORSE, currentMorse)
            .apply()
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

    override fun onDestroy() {
        if (offlineTranslatorDelegate.isInitialized()) offlineTranslator.close()
        super.onDestroy()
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
