package com.morsefarsi

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.content.ClipData
import android.content.ClipboardManager
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CaptureRequest
import android.graphics.SurfaceTexture
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface
import android.view.TextureView
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ImageReader
import android.graphics.ImageFormat
import android.os.Bundle
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import android.text.Editable
import android.text.TextWatcher
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.sin

class MainActivity : Activity() {
    // Editable English translation is kept in sync with its Morse representation.
    companion object {
        private const val KEY_AUTO_SAVE = "auto_save_enabled"
        private const val KEY_MESSAGE_HISTORY = "message_history"
        private const val KEY_FAVORITES = "message_favorites"
        private const val KEY_INPUT = "saved_input"
        private const val KEY_TRANSLATED = "saved_translation"
        private const val KEY_MORSE = "saved_morse"
        private const val KEY_FLASH_UNIT_MS = "flash_unit_duration_ms"
        private const val KEY_FLASH_DOT_MS = "flash_dot_duration_ms"
        private const val KEY_FLASH_DASH_MS = "flash_dash_duration_ms"
        private const val DEFAULT_FLASH_UNIT_MS = 600
        private const val DEFAULT_FLASH_DOT_MS = 600
        private const val DEFAULT_FLASH_DASH_MS = 1800
        private const val MIN_FLASH_UNIT_MS = 50
        private const val MAX_FLASH_UNIT_MS = 1000
        private const val KEY_SOUND_FREQUENCY_HZ = "sound_frequency_hz"
        private const val KEY_SOUND_VOLUME_PERCENT = "sound_volume_percent"
        private const val KEY_AUDIO_SENSITIVITY = "audio_reception_sensitivity"
        private const val KEY_CAMERA_LIGHT_SENSITIVITY = "camera_light_sensitivity"
        private const val DEFAULT_CAMERA_LIGHT_SENSITIVITY = 5
        private const val DEFAULT_AUDIO_SENSITIVITY = MorseSensitivity.DEFAULT_LEVEL
        private const val KEY_AUTO_REPEAT = "auto_repeat_transmission"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val DEFAULT_SOUND_FREQUENCY_HZ = 760
        private const val DEFAULT_SOUND_VOLUME_PERCENT = 70
    }

    private lateinit var input: EditText
    private lateinit var translated: EditText
    private lateinit var morseOutput: TextView
    private lateinit var characterCount: TextView
    private lateinit var homeStatus: TextView
    private lateinit var autoSaveCheckBox: CheckBox
    // Local preferences keep the user's text and generated output between app launches.
    private val appPreferences by lazy { getSharedPreferences("morse_farsi_preferences", Context.MODE_PRIVATE) }
    private val messageHistory = MorseMessageHistory()
    private lateinit var messageHistoryView: TextView
    private lateinit var favoritesView: TextView
    private val favoritesManager = MorseFavorites()
    private val maxInputCharacters = 2000
    private var currentMorse = ""
    private var trainingIndex = 0
    private var flashUnitDurationMs = DEFAULT_FLASH_UNIT_MS
    private lateinit var flashSpeedValue: TextView
    private lateinit var flashDotValue: TextView
    private lateinit var flashDashValue: TextView
    private var flashDotDurationMs = DEFAULT_FLASH_DOT_MS
    private var flashDashDurationMs = DEFAULT_FLASH_DASH_MS
    private var soundFrequencyHz = DEFAULT_SOUND_FREQUENCY_HZ
    private var soundVolumePercent = DEFAULT_SOUND_VOLUME_PERCENT
    private lateinit var soundFrequencyValue: TextView
    private lateinit var soundVolumeValue: TextView
    private var translationIsEditable = false
    private var updatingTranslationProgrammatically = false
    private var translationRequestId = 0
    private var transmissionJob: Job? = null
    @Volatile private var activeTorchManager: CameraManager? = null
    @Volatile private var activeTorchCameraId: String? = null
    private lateinit var stopTransmissionButton: Button
    private lateinit var transmissionStatus: TextView
    private lateinit var autoRepeatCheckBox: CheckBox
    private var audioReceptionJob: Job? = null
    @Volatile private var latestAudioDecodedText = ""
    @Volatile private var pendingAudioTranslationText = ""
    @Volatile private var activeAudioRecorder: AudioRecord? = null
    private lateinit var audioReceptionStatus: TextView
    private lateinit var audioReceptionLevel: TextView
    private lateinit var audioSensitivityValue: TextView
    private var audioSensitivity = DEFAULT_AUDIO_SENSITIVITY
    @Volatile private var audioReceptionClearRequested = false
    private lateinit var liveMorseText: TextView
    private lateinit var liveDecodedText: TextView
    private lateinit var startAudioReceptionButton: Button
    private lateinit var stopAudioReceptionButton: Button
    private lateinit var cameraPreview: TextureView
    private lateinit var cameraReceptionStatus: TextView
    private lateinit var startCameraReceptionButton: Button
    private lateinit var stopCameraReceptionButton: Button
    private var cameraPreviewRequested = false
    private var cameraDevice: CameraDevice? = null
    private var cameraCaptureSession: CameraCaptureSession? = null
    private var cameraThread: HandlerThread? = null
    private var cameraHandler: Handler? = null
    private var cameraImageReader: ImageReader? = null
    private lateinit var cameraLightStatus: TextView
    private lateinit var cameraMorseText: TextView
    private lateinit var cameraDecodedText: TextView
    private lateinit var cameraLiveResult: TextView
    private var lastCameraHistoryText = ""
    private val cameraMorseBuffer = CameraMorseReceptionBuffer()
    private var cameraLightSensitivity = DEFAULT_CAMERA_LIGHT_SENSITIVITY
    private var cameraLightDetector = CameraLightStateDetector()
    private val cameraPulseDetector = CameraPulseDetector()
    private val cameraGapDetector = CameraGapDetector()
    private val cameraReceptionTracker = MorseSignalReceptionTracker(edgeDebounceMs = 45L)


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
    }


    /**
     * Home is a clean launcher. Each feature opens on its own screen.
     */
    private fun setupSectionNavigation() {
        val scroll = findViewById<ScrollView>(R.id.homeScroll)
        val content = scroll.getChildAt(0) as? LinearLayout ?: return
        val sectionHeadings = listOf(
            "پیامت را به مورس تبدیل کن",
            "تبدیل سریع متن انگلیسی به مورس",
            "روش ارسال",
            "دریافت مورس با میکروفون",
            "جدول کامل الفبای مورس",
            "تاریخچه پیام‌ها"
        )
        val starts = sectionHeadings.map { heading ->
            (0 until content.childCount).firstOrNull { index ->
                val child = content.getChildAt(index)
                child is TextView && child.text.toString().trim() == heading
            } ?: -1
        }
        if (starts.any { it < 0 } || starts != starts.sorted() || starts.toSet().size != starts.size) return

        val sections = arrayOfNulls<LinearLayout>(sectionHeadings.size)
        for (sectionIndex in sectionHeadings.indices.reversed()) {
            val startIndex = if (sectionIndex == 0) 0 else starts[sectionIndex]
            val endIndex = if (sectionIndex == starts.lastIndex) content.childCount else starts[sectionIndex + 1]
            val section = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(0, dp(12), 0, dp(20))
            }
            repeat(endIndex - startIndex) {
                val child = content.getChildAt(startIndex)
                content.removeViewAt(startIndex)
                section.addView(child)
            }
            content.addView(section, startIndex)
            sections[sectionIndex] = section
        }

        // The separate English shortcut is redundant: the main input accepts Persian and English.
        sections[1]?.visibility = View.GONE

        // Keep transmission controls simple on the main screen; advanced tuning remains in Settings.
        sections[2]?.let { sendSection ->
            listOf(
                R.id.autoRepeatCheckBox,
                R.id.flashSpeedValue, R.id.flashSpeedSeekBar,
                R.id.flashDotValue, R.id.flashDotSeekBar,
                R.id.flashDashValue, R.id.flashDashSeekBar,
                R.id.soundFrequencyValue, R.id.soundFrequencySeekBar,
                R.id.soundVolumeValue, R.id.soundVolumeSeekBar
            ).forEach { id -> sendSection.findViewById<View>(id)?.visibility = View.GONE }
        }
        // Reception needs only start/stop and the live decoded result; hide technical tuning.
        sections[3]?.let { receiveSection ->
            listOf(R.id.audioSensitivityValue, R.id.audioSensitivitySeekBar, R.id.audioReceptionLevel)
                .forEach { id -> receiveSection.findViewById<View>(id)?.visibility = View.GONE }
        }

        data class HomeGroup(val title: String, val description: String, val icon: String, val indices: List<Int>)
        val groups = listOf(
            HomeGroup("نوشتن و تبدیل پیام", "فارسی یا انگلیسی را در همان کادر بنویس و مورس بساز", "✎", listOf(0, 1)),
            HomeGroup("ارسال پیام", "ارسال ساده با فلش دوربین یا صدای بوق", "↗", listOf(2)),
            HomeGroup("دریافت پیام", "با میکروفون گوش بده و متن را ببین", "⌁", listOf(3)),
            HomeGroup("یادگیری مورس", "جدول الفبا و تمرین تعاملی", "✦", listOf(4)),
            HomeGroup("تاریخچه و ذخیره‌ها", "پیام‌های قبلی و موارد دلخواه", "◷", listOf(5))
        )

        val navigation = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(0, dp(12), 0, dp(24))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(4), dp(8), dp(4), dp(22))
        }
        val logo = TextView(this).apply {
            text = "M"
            textSize = 26f
            gravity = Gravity.CENTER
            setTextColor(0xff071b1a.toInt())
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(0xff35c9b0.toInt())
            }
            layoutParams = LinearLayout.LayoutParams(dp(54), dp(54))
        }
        val brandText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }
        brandText.addView(TextView(this).apply {
            text = "Morse Farsi"
            textSize = 21f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(0xfff4f7fa.toInt())
        })
        brandText.addView(TextView(this).apply {
            text = "ارتباطی ساده با زبان مورس"
            textSize = 12f
            setTextColor(0xffa9b8c8.toInt())
            setPadding(0, dp(3), 0, 0)
        })
        header.addView(logo)
        header.addView(brandText, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val settings = Button(this).apply {
            text = "⚙"
            textSize = 19f
            isAllCaps = false
            minWidth = dp(48)
            minHeight = dp(48)
            setPadding(0, 0, 0, 0)
            background = GradientDrawable().apply {
                cornerRadius = dp(15).toFloat()
                setColor(0xff1a2a3d.toInt())
                setStroke(dp(1), 0xff2a3b50.toInt())
            }
            setOnClickListener { showSettingsDialog() }
            contentDescription = "تنظیمات برنامه"
        }
        header.addView(settings)
        navigation.addView(header)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(20), dp(22), dp(20), dp(22))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xff173b49.toInt(), 0xff14283b.toInt(), 0xff17263a.toInt())
            ).apply {
                cornerRadius = dp(24).toFloat()
                setStroke(dp(1), 0xff315366.toInt())
            }
        }
        hero.addView(TextView(this).apply {
            text = "همه‌چیز برای\nیک ارتباط متفاوت"
            textSize = 25f
            setLineSpacing(dp(3).toFloat(), 1f)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(0xfff4f7fa.toInt())
        })
        hero.addView(TextView(this).apply {
            text = "متنت را بنویس، به مورس تبدیل کن و به‌آسانی بفرست."
            textSize = 13f
            setTextColor(0xffc2d2df.toInt())
            setPadding(0, dp(10), 0, dp(14))
        })
        val offlineTag = TextView(this).apply {
            text = "●  کاملاً آفلاین  ·  پردازش روی دستگاه"
            textSize = 11f
            setTextColor(0xff73e0c6.toInt())
            background = GradientDrawable().apply {
                cornerRadius = dp(30).toFloat()
                setColor(0x2635c9b0)
            }
            setPadding(dp(12), dp(7), dp(12), dp(7))
        }
        hero.addView(offlineTag)
        navigation.addView(hero)

        navigation.addView(TextView(this).apply {
            text = "چه کاری می‌خواهی انجام بدهی؟"
            textSize = 17f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(0xfff4f7fa.toInt())
            setPadding(dp(3), dp(26), dp(3), dp(10))
        })

        val pages = groups.map { group ->
            val page = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                visibility = View.GONE
                setPadding(0, dp(8), 0, dp(20))
            }
            val back = Button(this).apply {
                text = "→   صفحه اصلی"
                isAllCaps = false
                textSize = 14f
                setTextColor(0xff35c9b0.toInt())
                background = GradientDrawable().apply {
                    cornerRadius = dp(14).toFloat()
                    setColor(0xff1a2a3d.toInt())
                    setStroke(dp(1), 0xff2a3b50.toInt())
                }
                setOnClickListener {
                    page.visibility = View.GONE
                    navigation.visibility = View.VISIBLE
                    scroll.smoothScrollTo(0, 0)
                }
            }
            page.addView(back, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)))
            page.addView(TextView(this).apply {
                text = group.title
                textSize = 23f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(0xfff4f7fa.toInt())
                setPadding(dp(2), dp(22), dp(2), dp(5))
            })
            page.addView(TextView(this).apply {
                text = group.description
                textSize = 13f
                setTextColor(0xffa9b8c8.toInt())
                setPadding(dp(2), 0, dp(2), dp(12))
            })
            group.indices.forEach { index ->
                sections[index]?.let { section ->
                    (section.parent as? ViewGroup)?.removeView(section)
                    page.addView(section)
                }
            }
            page
        }

        groups.forEachIndexed { index, group ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                isClickable = true
                isFocusable = true
                setPadding(dp(14), dp(15), dp(14), dp(15))
                background = GradientDrawable().apply {
                    cornerRadius = dp(19).toFloat()
                    setColor(if (index == 0) 0xff173b3d.toInt() else 0xff131f30.toInt())
                    setStroke(dp(1), if (index == 0) 0xff2d786f.toInt() else 0xff2a3b50.toInt())
                }
                setOnClickListener {
                    navigation.visibility = View.GONE
                    pages.forEachIndexed { pageIndex, page ->
                        page.visibility = if (pageIndex == index) View.VISIBLE else View.GONE
                    }
                    scroll.smoothScrollTo(0, 0)
                }
            }
            val icon = TextView(this).apply {
                text = group.icon
                textSize = 22f
                gravity = Gravity.CENTER
                setTextColor(if (index == 0) 0xff35c9b0.toInt() else 0xffb7c8d8.toInt())
                background = GradientDrawable().apply {
                    cornerRadius = dp(14).toFloat()
                    setColor(if (index == 0) 0x2635c9b0 else 0xff1d2b3d.toInt())
                }
                layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
            }
            val copy = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), 0, 0, 0)
            }
            copy.addView(TextView(this).apply {
                text = group.title
                textSize = 15f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(0xfff4f7fa.toInt())
            })
            copy.addView(TextView(this).apply {
                text = group.description
                textSize = 11f
                setTextColor(0xffa9b8c8.toInt())
                setPadding(0, dp(5), 0, 0)
            })
            val arrow = TextView(this).apply {
                text = "‹"
                textSize = 27f
                setTextColor(0xff35c9b0.toInt())
            }
            tile.addView(icon)
            tile.addView(copy, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            tile.addView(arrow)
            navigation.addView(tile, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, dp(6), 0, dp(6))
            })
        }

        val footer = TextView(this).apply {
            text = "MORSE  ·  OFFLINE  ·  PRIVATE"
            textSize = 10f
            letterSpacing = 0.12f
            gravity = Gravity.CENTER
            setTextColor(0xff70869a.toInt())
            setPadding(0, dp(24), 0, dp(8))
        }
        navigation.addView(footer)
        while (content.childCount > 0) content.removeViewAt(0)
        content.addView(navigation)
        pages.forEach { content.addView(it) }
    }

    private fun navigationVisibility(visible: Boolean) {
        val scroll = findViewById<ScrollView>(R.id.homeScroll)
        val content = scroll.getChildAt(0) as? LinearLayout ?: return
        if (content.childCount > 0) content.getChildAt(0).visibility =
            if (visible) View.VISIBLE else View.GONE
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun buildUi() {
        setContentView(R.layout.activity_main)
        setupSectionNavigation()
        applySavedTheme()
        input = findViewById(R.id.messageInput)
        translated = findViewById(R.id.translatedText)
        morseOutput = findViewById(R.id.morseText)
        translated.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (!translationIsEditable || updatingTranslationProgrammatically) return
                currentMorse = encodeMorse(s?.toString().orEmpty())
                morseOutput.text = MorseDisplay.format(currentMorse).ifEmpty { "برای این متن کد مورس پشتیبانی‌شده‌ای پیدا نشد." }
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
        findViewById<Button>(R.id.pasteClipboardButton).setOnClickListener {
            loadCopiedTextForMorse()
        }
        findViewById<Button>(R.id.translateButton).setOnClickListener {
            confirmTranslationPrivacy()
        }
        findViewById<Button>(R.id.copyTranslationButton).setOnClickListener {
            copyTranslatedText()
        }
        findViewById<Button>(R.id.copyMorseButton).setOnClickListener {
            copyMorseCode()
        }
        findViewById<Button>(R.id.retranslateButton).setOnClickListener {
            retranslateCurrentInput()
        }
        findViewById<Button>(R.id.flashButton).setOnClickListener {
            sendWithFlash()
        }
        stopTransmissionButton = findViewById(R.id.stopTransmissionButton)
        autoRepeatCheckBox = findViewById(R.id.autoRepeatCheckBox)
        autoRepeatCheckBox.isChecked = appPreferences.getBoolean(KEY_AUTO_REPEAT, false)
        autoRepeatCheckBox.setOnCheckedChangeListener { _, enabled -> appPreferences.edit().putBoolean(KEY_AUTO_REPEAT, enabled).apply() }
        transmissionStatus = findViewById(R.id.transmissionStatus)
        updateTransmissionStatus("آماده ارسال", R.color.mf_text_secondary)
        stopTransmissionButton.isEnabled = false
        stopTransmissionButton.setOnClickListener { stopTransmission() }
        findViewById<Button>(R.id.soundButton).setOnClickListener {
            sendWithSound()
        }

        configureFlashSpeedControl()
        configureFlashSymbolDurations()
        configureSoundControls()
        configureAudioReceptionControls()
        configureMessageHistory()
        configureMorseTrainingControls()
        configureMorseAlphabetTable()
        configureQuickEnglishConversion()
        findViewById<Button>(R.id.settingsButton)?.setOnClickListener { showSettingsDialog() }

        findViewById<Button>(R.id.decodeMorseButton).setOnClickListener {
            val encoded = findViewById<EditText>(R.id.morseInput).text.toString()
            if (encoded.isBlank()) {
                Toast.makeText(this, "ابتدا کد مورس را وارد کنید.", Toast.LENGTH_SHORT).show()
            } else {
                val decoded = InternationalMorseDecoder.decode(encoded)
                findViewById<TextView>(R.id.decodedEnglishText).text = decoded
                if (decoded.contains('�')) {
                    Toast.makeText(this, "بعضی از کدها شناخته نشدند و با � مشخص شدند.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun showSettingsDialog() {
        val density = resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()
        val resetActions = mutableListOf<() -> Unit>()
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(12))
        }
        fun section(title: String, description: String? = null) {
            val heading = TextView(this).apply {
                text = title
                textSize = 16f
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.mf_primary))
                setPadding(0, dp(14), 0, dp(4))
            }
            content.addView(heading)
            if (description != null) {
                content.addView(TextView(this).apply {
                    text = description
                    textSize = 12f
                    setTextColor(ContextCompat.getColor(this@MainActivity, R.color.mf_text_secondary))
                })
            }
        }
        fun addSlider(
            title: String,
            minimum: Int,
            maximum: Int,
            current: Int,
            onChanged: (Int) -> Unit
        ) {
            val label = TextView(this).apply {
                text = "$title: $current"
                textSize = 13f
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.mf_text_primary))
                setPadding(0, dp(10), 0, 0)
            }
            content.addView(label)
            val slider = SeekBar(this).apply {
                max = maximum - minimum
                progress = (current - minimum).coerceIn(0, max)
            }
            content.addView(slider, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(42)
            ))
            slider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val value = minimum + progress
                    label.text = "$title: $value"
                    onChanged(value)
                }
                override fun onStartTrackingTouch(bar: SeekBar?) = Unit
                override fun onStopTrackingTouch(bar: SeekBar?) = Unit
            })
            resetActions.add { slider.progress = (currentDefault(title) - minimum).coerceIn(0, maximum - minimum) }
        }

        section("ظاهر برنامه", "حالت دلخواه را انتخاب کن؛ انتخابت روی همین گوشی ذخیره می‌شود.")
        val lightThemeCheck = CheckBox(this).apply {
            text = "فعال‌کردن حالت روشن"
            isChecked = MorseThemeMode.fromPreference(
                appPreferences.getString(KEY_THEME_MODE, MorseThemeMode.DARK.preferenceValue)
            ) == MorseThemeMode.LIGHT
        }
        content.addView(lightThemeCheck)

        section("عمومی", "تنظیمات روی همین گوشی ذخیره می‌شوند.")
        val saveCheck = CheckBox(this).apply {
            text = "ذخیره خودکار متن‌ها و خروجی‌ها"
            isChecked = autoSaveCheckBox.isChecked
        }
        content.addView(saveCheck)
        saveCheck.setOnCheckedChangeListener { _, checked -> autoSaveCheckBox.isChecked = checked }
        val repeatCheck = CheckBox(this).apply {
            text = "تکرار خودکار ارسال مورس"
            isChecked = autoRepeatCheckBox.isChecked
        }
        content.addView(repeatCheck)
        repeatCheck.setOnCheckedChangeListener { _, checked -> autoRepeatCheckBox.isChecked = checked }

        section("ارسال با فلش", "مدت‌ها بر حسب میلی‌ثانیه هستند.")
        addSlider("سرعت هر واحد مورس", 50, 1000, flashUnitDurationMs) { value ->
            findViewById<SeekBar>(R.id.flashSpeedSeekBar).progress = value - 50
            appPreferences.edit().putInt(KEY_FLASH_UNIT_MS, value).apply()
        }
        addSlider("مدت نقطه", 50, 1000, flashDotDurationMs) { value ->
            findViewById<SeekBar>(R.id.flashDotSeekBar).progress = value - 50
            appPreferences.edit().putInt(KEY_FLASH_DOT_MS, value).apply()
        }
        addSlider("مدت خط", 50, 3000, flashDashDurationMs) { value ->
            findViewById<SeekBar>(R.id.flashDashSeekBar).progress = value - 50
            appPreferences.edit().putInt(KEY_FLASH_DASH_MS, value).apply()
        }

        section("ارسال با صدا", "فرکانس بر حسب هرتز و بلندی صدا بر حسب درصد است.")
        addSlider("فرکانس بوق", MorseSoundSettings.MIN_FREQUENCY_HZ,
            MorseSoundSettings.MAX_FREQUENCY_HZ, soundFrequencyHz) { value ->
            findViewById<SeekBar>(R.id.soundFrequencySeekBar).progress =
                value - MorseSoundSettings.MIN_FREQUENCY_HZ
            appPreferences.edit().putInt(KEY_SOUND_FREQUENCY_HZ, value).apply()
        }
        addSlider("بلندی بوق", MorseSoundSettings.MIN_VOLUME_PERCENT,
            MorseSoundSettings.MAX_VOLUME_PERCENT, soundVolumePercent) { value ->
            findViewById<SeekBar>(R.id.soundVolumeSeekBar).progress = value
            appPreferences.edit().putInt(KEY_SOUND_VOLUME_PERCENT, value).apply()
        }

        section("دریافت مورس", "دریافت کد مورس از طریق میکروفون گوشی.")
        addSlider("حساسیت میکروفون", 1, 10, audioSensitivity) { value ->
            findViewById<SeekBar>(R.id.audioSensitivitySeekBar).progress = value - 1
            appPreferences.edit().putInt(KEY_AUDIO_SENSITIVITY, value).apply()
        }

        section("حریم خصوصی", "ترجمه و تبدیل مورس به‌صورت آفلاین روی دستگاه انجام می‌شود. هیچ متن یا تنظیمی برای پردازش به سرور ارسال نمی‌شود.")
        val resetButton = Button(this).apply {
            text = "بازگردانی تنظیمات به حالت پیش‌فرض"
            setOnClickListener {
                resetActions.forEach { it() }
                saveCheck.isChecked = true
                repeatCheck.isChecked = false
                Toast.makeText(this@MainActivity, "تنظیمات پیش‌فرض بازیابی شد.", Toast.LENGTH_SHORT).show()
            }
        }
        content.addView(resetButton)
        val scroll = ScrollView(this).apply {
            addView(content)
            isFillViewport = true
        }
        val settingsDialog = AlertDialog.Builder(this)
            .setTitle("تنظیمات Morse Farsi")
            .setView(scroll)
            .setPositiveButton("بستن", null)
            .show()
        val palette = currentThemePalette()
        applyThemeToTree(content, palette)
        settingsDialog.window?.setBackgroundDrawable(ColorDrawable(palette.surface))
        lightThemeCheck.setOnCheckedChangeListener { _, enabled ->
            val mode = if (enabled) MorseThemeMode.LIGHT else MorseThemeMode.DARK
            appPreferences.edit().putString(KEY_THEME_MODE, mode.preferenceValue).apply()
            settingsDialog.dismiss()
            recreate()
        }
    }

        private fun currentThemePalette(): MorseThemePalette {
        val light = MorseThemeMode.fromPreference(
            appPreferences.getString(KEY_THEME_MODE, MorseThemeMode.DARK.preferenceValue)
        ) == MorseThemeMode.LIGHT
        return if (light) MorseThemePalettes.light() else MorseThemePalette(
            ContextCompat.getColor(this, R.color.mf_background),
            ContextCompat.getColor(this, R.color.mf_surface),
            ContextCompat.getColor(this, R.color.mf_surface_input),
            ContextCompat.getColor(this, R.color.mf_primary),
            ContextCompat.getColor(this, R.color.mf_on_primary),
            ContextCompat.getColor(this, R.color.mf_text_primary),
            ContextCompat.getColor(this, R.color.mf_text_secondary),
            ContextCompat.getColor(this, R.color.mf_text_muted),
            ContextCompat.getColor(this, R.color.mf_outline),
            ContextCompat.getColor(this, R.color.mf_success),
            ContextCompat.getColor(this, R.color.mf_error)
        )
    }

    private fun applySavedTheme() {
        val palette = currentThemePalette()
        window.statusBarColor = palette.background
        window.navigationBarColor = palette.background
        val lightFlags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        window.decorView.systemUiVisibility = if (
            MorseThemeMode.fromPreference(
                appPreferences.getString(KEY_THEME_MODE, MorseThemeMode.DARK.preferenceValue)
            ) == MorseThemeMode.LIGHT
        ) {
            window.decorView.systemUiVisibility or lightFlags
        } else {
            window.decorView.systemUiVisibility and lightFlags.inv()
        }
        findViewById<View>(R.id.homeScroll)?.let { root ->
            root.setBackgroundColor(palette.background)
            applyThemeToTree(root, palette)
        }
    }

    private fun applyThemeToTree(view: View, palette: MorseThemePalette) {
        val background = view.background?.constantState
        val card = ContextCompat.getDrawable(this, R.drawable.bg_card)?.constantState
        val inputField = ContextCompat.getDrawable(this, R.drawable.bg_input_field)?.constantState
        val primaryButton = ContextCompat.getDrawable(this, R.drawable.bg_button_primary)?.constantState
        when {
            background != null && background == card ->
                view.backgroundTintList = ColorStateList.valueOf(palette.surface)
            background != null && background == inputField ->
                view.backgroundTintList = ColorStateList.valueOf(palette.surfaceInput)
            background != null && background == primaryButton ->
                view.backgroundTintList = ColorStateList.valueOf(palette.primary)
        }

        if (view is TextView) {
            val oldPrimary = ContextCompat.getColor(this, R.color.mf_text_primary)
            val oldSecondary = ContextCompat.getColor(this, R.color.mf_text_secondary)
            val oldMuted = ContextCompat.getColor(this, R.color.mf_text_muted)
            val oldAccent = ContextCompat.getColor(this, R.color.mf_primary)
            val oldOnAccent = ContextCompat.getColor(this, R.color.mf_on_primary)
            val oldSuccess = ContextCompat.getColor(this, R.color.mf_success)
            val oldError = ContextCompat.getColor(this, R.color.mf_error)
            val mapped = when (view.currentTextColor) {
                oldPrimary -> palette.textPrimary
                oldSecondary -> palette.textSecondary
                oldMuted -> palette.textMuted
                oldAccent -> palette.primary
                oldOnAccent -> palette.onPrimary
                oldSuccess -> palette.success
                oldError -> palette.error
                else -> null
            }
            if (mapped != null) view.setTextColor(mapped)
            if (view is EditText) {
                val oldHint = ContextCompat.getColor(this, R.color.mf_text_muted)
                if (view.hintTextColors.defaultColor == oldHint) {
                    view.setHintTextColor(palette.textMuted)
                }
            }
        }
        if (view is CheckBox) view.buttonTintList = ColorStateList.valueOf(palette.primary)
        if (view is SeekBar) {
            view.progressTintList = ColorStateList.valueOf(palette.primary)
            view.thumbTintList = ColorStateList.valueOf(palette.primary)
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                applyThemeToTree(view.getChildAt(index), palette)
            }
        }
    }

    private fun currentDefault(title: String): Int = when (title) {
        "سرعت هر واحد مورس" -> DEFAULT_FLASH_UNIT_MS
        "مدت نقطه" -> DEFAULT_FLASH_DOT_MS
        "مدت خط" -> DEFAULT_FLASH_DASH_MS
        "فرکانس بوق" -> DEFAULT_SOUND_FREQUENCY_HZ
        "بلندی بوق" -> DEFAULT_SOUND_VOLUME_PERCENT
        "حساسیت میکروفون", "حساسیت دوربین" -> 5
        else -> 0
    }

    private fun configureQuickEnglishConversion() {
        val source = findViewById<EditText>(R.id.quickEnglishInput)
        val output = findViewById<TextView>(R.id.quickEnglishMorse)
        val status = findViewById<TextView>(R.id.quickEnglishStatus)
        val copyButton = findViewById<Button>(R.id.copyQuickEnglishMorseButton)

        fun refresh(text: String) {
            val result = try {
                MorseQuickConverter.convert(text)
            } catch (error: IllegalArgumentException) {
                output.text = "متن بیش از حد مجاز است."
                status.text = error.message.orEmpty()
                copyButton.isEnabled = false
                return
            }
            output.text = result.morse.ifEmpty {
                "کد مورس اینجا نمایش داده می‌شود."
            }
            status.text = when {
                text.isBlank() -> "آماده تبدیل سریع"
                !result.hasOutput -> "هیچ نویسه انگلیسی یا علامت پشتیبانی‌شده‌ای پیدا نشد."
                result.ignoredCharacters > 0 ->
                    "تبدیل آفلاین انجام شد؛ ${result.ignoredCharacters} نویسه پشتیبانی‌نشده نادیده گرفته شد."
                else -> "تبدیل فوری و کاملاً آفلاین انجام شد."
            }
            copyButton.isEnabled = result.hasOutput
        }

        source.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(text: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(text: CharSequence?, start: Int, before: Int, count: Int) {
                refresh(text?.toString().orEmpty())
            }
            override fun afterTextChanged(editable: Editable?) = Unit
        })
        copyButton.setOnClickListener {
            val code = MorseQuickConverter.convert(source.text.toString()).morse
            if (code.isBlank()) {
                Toast.makeText(this, "ابتدا متن انگلیسی وارد کنید.", Toast.LENGTH_SHORT).show()
            } else {
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Quick Morse code", code))
                Toast.makeText(this, "کد مورس سریع کپی شد.", Toast.LENGTH_SHORT).show()
            }
        }
        refresh(source.text.toString())
    }

    private fun configureMorseAlphabetTable() {
        val search = findViewById<EditText>(R.id.morseAlphabetSearch)
        val table = findViewById<TextView>(R.id.morseAlphabetTable)
        val count = findViewById<TextView>(R.id.morseAlphabetCount)

        fun refresh(query: String) {
            table.text = MorseAlphabetTable.render(query)
            count.text = if (query.isBlank()) {
                "تعداد نمادهای استاندارد: " + MorseAlphabetTable.symbolCount()
            } else {
                "نتایج جست‌وجو"
            }
        }

        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(text: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(text: CharSequence?, start: Int, before: Int, count: Int) {
                refresh(text?.toString().orEmpty())
            }
            override fun afterTextChanged(editable: android.text.Editable?) = Unit
        })
        refresh("")
    }

    private fun configureMorseTrainingControls() {
        val lesson = findViewById<TextView>(R.id.morseTrainingLesson)
        val prompt = findViewById<TextView>(R.id.morseTrainingPrompt)
        val answer = findViewById<EditText>(R.id.morseTrainingAnswer)
        val result = findViewById<TextView>(R.id.morseTrainingResult)
        val progress = findViewById<TextView>(R.id.morseTrainingProgress)

        fun showCard() {
            val card = MorseTraining.card(trainingIndex)
            lesson.text = MorseTraining.lesson(trainingIndex)
            prompt.text = "این کد مورس مربوط به کدام حرف یا عدد است؟\n\n" + card.code
            progress.text = "تمرین " + (trainingIndex + 1) + " از " + MorseTraining.size()
            answer.text.clear()
            result.text = "پاسخت را وارد کن و دکمه بررسی را بزن."
        }

        findViewById<Button>(R.id.checkMorseTrainingButton).setOnClickListener {
            val value = answer.text.toString()
            if (value.isBlank()) {
                Toast.makeText(this, "ابتدا پاسخ را وارد کن.", Toast.LENGTH_SHORT).show()
            } else if (MorseTraining.check(trainingIndex, value)) {
                result.text = "آفرین! پاسخ درست است. ✓"
                addMessageToHistory("تمرین", value.trim().uppercase(), MorseTraining.card(trainingIndex).code)
            } else {
                result.text = "پاسخ درست نیست؛ دوباره تلاش کن. راهنما: " + MorseTraining.card(trainingIndex).hint
            }
        }
        findViewById<Button>(R.id.nextMorseTrainingButton).setOnClickListener {
            trainingIndex = (trainingIndex + 1) % MorseTraining.size()
            showCard()
        }
        findViewById<Button>(R.id.showMorseTrainingAnswerButton).setOnClickListener {
            val card = MorseTraining.card(trainingIndex)
            result.text = "پاسخ: " + card.character + " — " + card.code
        }
        showCard()
    }

    // Re-translate the latest Persian input using the bundled, fully offline model.
    private fun retranslateCurrentInput() {
        if (input.text.toString().trim().isEmpty()) {
            Toast.makeText(this, "برای ترجمه مجدد، ابتدا متن فارسی را وارد کنید.", Toast.LENGTH_SHORT).show()
            input.requestFocus()
            return
        }
        confirmTranslationPrivacy()
    }

    private fun confirmTranslationPrivacy() {
        val source = input.text.toString().trim()
        if (source.isEmpty()) {
            showTranslationMessage("برای شروع، متن فارسی وارد کنید.")
            updateHomeStatus("متن لازم است", R.color.mf_error)
            Toast.makeText(this, "ابتدا متن را وارد کنید", Toast.LENGTH_SHORT).show()
            return
        }
        val requestId = ++translationRequestId
        updateHomeStatus("آماده‌سازی موتور آفلاین…", R.color.mf_primary)
        showTranslationMessage("در حال ترجمه فارسی به انگلیسی روی همین دستگاه…")
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val english = OfflineTranslationEngine.translate(applicationContext, source).trim()
                if (english.isBlank()) throw java.io.IOException("ترجمه خالی است.")
                withContext(Dispatchers.Main) {
                    if (requestId != translationRequestId) return@withContext
                    displayTranslationResult(english, "ترجمه کاملاً آفلاین انجام شد")
                }
            } catch (error: Exception) {
                withContext(Dispatchers.Main) {
                    if (requestId != translationRequestId) return@withContext
                    val message = error.message ?: "موتور ترجمه آفلاین اجرا نشد."
                    showTranslationMessage("ترجمه انجام نشد: $message")
                    morseOutput.text = "ترجمه ناموفق بود؛ کد مورس ساخته نشد."
                    currentMorse = ""
                    translationIsEditable = false
                    updateHomeStatus("خطا در ترجمه آفلاین", R.color.mf_error)
                    Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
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
        morseOutput.text = MorseDisplay.format(currentMorse).ifEmpty { "برای این متن کد مورس پشتیبانی‌شده‌ای پیدا نشد." }
        updateHomeStatus(status, R.color.mf_success)
        addMessageToHistory("ارسالی", english, currentMorse)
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

    private fun loadCopiedTextForMorse() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = clipboard.primaryClip
        if (clip == null || clip.itemCount == 0) {
            Toast.makeText(this, "متنی در کلیپ‌بورد وجود ندارد.", Toast.LENGTH_SHORT).show()
            return
        }
        val copiedText = buildString {
            for (index in 0 until clip.itemCount) {
                val itemText = clip.getItemAt(index).text?.toString().orEmpty()
                if (itemText.isNotBlank()) {
                    if (isNotEmpty()) append('\n')
                    append(itemText)
                }
            }
        }
        val preparedText = MorseClipboardText.prepare(copiedText, maxInputCharacters)
        if (preparedText == null) {
            Toast.makeText(this, "کلیپ‌بورد متن قابل استفاده‌ای ندارد.", Toast.LENGTH_SHORT).show()
            return
        }
        input.setText(preparedText)
        input.setSelection(input.text.length)
        val containsPersian = preparedText.any { it in '\u0600'..'\u06ff' }
        if (containsPersian) {
            confirmTranslationPrivacy()
        } else {
            if (encodeMorse(preparedText).isBlank()) {
                Toast.makeText(this, "متن کپی‌شده شامل نویسه‌های قابل تبدیل به مورس نیست.", Toast.LENGTH_LONG).show()
                return
            }
            displayTranslationResult(preparedText, "متن کپی‌شده آماده ارسال مورس است")
            Toast.makeText(this, "متن کپی‌شده به کد مورس تبدیل شد.", Toast.LENGTH_SHORT).show()
        }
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

    private fun copyMorseCode() {
        val codeToCopy = currentMorse.trim()
        if (codeToCopy.isEmpty()) {
            Toast.makeText(this, "ابتدا یک متن را به کد مورس تبدیل کنید.", Toast.LENGTH_SHORT).show()
            return
        }
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Morse Farsi code", codeToCopy))
        Toast.makeText(this, "کد مورس استاندارد کپی شد.", Toast.LENGTH_SHORT).show()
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
            morseOutput.text = MorseDisplay.format(savedMorse)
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


    private fun configureMessageHistory() {
        messageHistoryView = findViewById(R.id.messageHistoryText)
        refreshMessageHistory()
        favoritesView = findViewById(R.id.messageFavoritesText)
        refreshFavorites()
        findViewById<Button>(R.id.addLatestFavoriteButton).setOnClickListener {
            val latest = messageHistory.decode(appPreferences.getString(KEY_MESSAGE_HISTORY, null)).firstOrNull()
            if (latest == null) {
                Toast.makeText(this, "ابتدا یک پیام در تاریخچه ثبت کنید.", Toast.LENGTH_SHORT).show()
            } else {
                val favorites = messageHistory.decode(appPreferences.getString(KEY_FAVORITES, null))
                val updated = favoritesManager.toggle(favorites, latest)
                appPreferences.edit().putString(KEY_FAVORITES, messageHistory.encode(updated)).apply()
                refreshFavorites()
                Toast.makeText(this, if (updated.size > favorites.size) "به علاقه‌مندی‌ها اضافه شد." else "از علاقه‌مندی‌ها حذف شد.", Toast.LENGTH_SHORT).show()
            }
        }
        findViewById<Button>(R.id.clearFavoritesButton).setOnClickListener {
            appPreferences.edit().remove(KEY_FAVORITES).apply()
            refreshFavorites()
            Toast.makeText(this, "علاقه‌مندی‌ها پاک شدند.", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.clearMessageHistoryButton).setOnClickListener {
            appPreferences.edit().remove(KEY_MESSAGE_HISTORY).apply()
            refreshMessageHistory()
            Toast.makeText(this, "تاریخچه پیام‌ها پاک شد.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun addMessageToHistory(direction: String, text: String, morse: String) {
        val current = messageHistory.decode(appPreferences.getString(KEY_MESSAGE_HISTORY, null))
        val updated = messageHistory.add(
            current,
            MorseMessageHistory.Entry(direction, text.trim(), morse.trim(), System.currentTimeMillis())
        )
        appPreferences.edit().putString(KEY_MESSAGE_HISTORY, messageHistory.encode(updated)).apply()
        if (::messageHistoryView.isInitialized) refreshMessageHistory()
    }

    private fun refreshMessageHistory() {
        val entries = messageHistory.decode(appPreferences.getString(KEY_MESSAGE_HISTORY, null))
        messageHistoryView.text = if (entries.isEmpty()) {
            "هنوز پیامی در تاریخچه ثبت نشده است."
        } else {
            entries.joinToString("\n\n") { entry ->
                val time = java.text.DateFormat.getDateTimeInstance(
                    java.text.DateFormat.SHORT, java.text.DateFormat.SHORT
                ).format(java.util.Date(entry.timestampMs))
                entry.direction + " • " + time + "\n" + entry.text + "\nمورس: " + entry.morse
            }
        }
    }

    private fun refreshFavorites() {
        val entries = messageHistory.decode(appPreferences.getString(KEY_FAVORITES, null))
        favoritesView.text = if (entries.isEmpty()) {
            "هنوز پیامی به علاقه‌مندی‌ها اضافه نشده است."
        } else {
            entries.joinToString("\n\n") { entry ->
                entry.direction + " • " + entry.text + "\nمورس: " + entry.morse
            }
        }
    }

    private fun updateHomeStatus(message: String, colorRes: Int) {
        homeStatus.text = message
        homeStatus.setTextColor(ContextCompat.getColor(this, colorRes))
    }

    private fun encodeMorse(text: String): String = InternationalMorse.encode(text)


    private fun configureFlashSpeedControl() {
        flashUnitDurationMs = appPreferences.getInt(KEY_FLASH_UNIT_MS, DEFAULT_FLASH_UNIT_MS)
            .coerceIn(MIN_FLASH_UNIT_MS, MAX_FLASH_UNIT_MS)
        flashSpeedValue = findViewById(R.id.flashSpeedValue)
        val speedSeekBar = findViewById<SeekBar>(R.id.flashSpeedSeekBar)
        speedSeekBar.max = MAX_FLASH_UNIT_MS - MIN_FLASH_UNIT_MS
        speedSeekBar.progress = flashUnitDurationMs - MIN_FLASH_UNIT_MS
        updateFlashSpeedLabel()
        speedSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                flashUnitDurationMs = (progress + MIN_FLASH_UNIT_MS).coerceIn(MIN_FLASH_UNIT_MS, MAX_FLASH_UNIT_MS)
                updateFlashSpeedLabel()
                if (fromUser) appPreferences.edit().putInt(KEY_FLASH_UNIT_MS, flashUnitDurationMs).apply()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })
    }

    private fun configureFlashSymbolDurations() {
        flashDotDurationMs = appPreferences.getInt(KEY_FLASH_DOT_MS, DEFAULT_FLASH_DOT_MS).coerceIn(50, 1000)
        flashDashDurationMs = appPreferences.getInt(KEY_FLASH_DASH_MS, DEFAULT_FLASH_DASH_MS).coerceIn(50, 3000)
        flashDotValue = findViewById(R.id.flashDotValue)
        flashDashValue = findViewById(R.id.flashDashValue)
        val dotSeekBar = findViewById<SeekBar>(R.id.flashDotSeekBar)
        val dashSeekBar = findViewById<SeekBar>(R.id.flashDashSeekBar)
        dotSeekBar.max = 950
        dotSeekBar.progress = flashDotDurationMs - 50
        dashSeekBar.max = 2950
        dashSeekBar.progress = flashDashDurationMs - 50
        updateFlashSymbolLabels()
        dotSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                flashDotDurationMs = (progress + 50).coerceIn(50, 1000)
                updateFlashSymbolLabels()
                if (fromUser) appPreferences.edit().putInt(KEY_FLASH_DOT_MS, flashDotDurationMs).apply()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })
        dashSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                flashDashDurationMs = (progress + 50).coerceIn(50, 3000)
                updateFlashSymbolLabels()
                if (fromUser) appPreferences.edit().putInt(KEY_FLASH_DASH_MS, flashDashDurationMs).apply()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })
    }

    private fun updateFlashSymbolLabels() {
        flashDotValue.text = "مدت نقطه: $flashDotDurationMs میلی‌ثانیه"
        flashDashValue.text = "مدت خط: $flashDashDurationMs میلی‌ثانیه"
    }
    private fun updateFlashSpeedLabel() {
        flashSpeedValue.text = "مدت هر واحد مورس: $flashUnitDurationMs میلی‌ثانیه"
    }


    private fun configureSoundControls() {
        soundFrequencyHz = appPreferences.getInt(KEY_SOUND_FREQUENCY_HZ, DEFAULT_SOUND_FREQUENCY_HZ)
            .coerceIn(MorseSoundSettings.MIN_FREQUENCY_HZ, MorseSoundSettings.MAX_FREQUENCY_HZ)
        soundVolumePercent = appPreferences.getInt(KEY_SOUND_VOLUME_PERCENT, DEFAULT_SOUND_VOLUME_PERCENT)
            .coerceIn(MorseSoundSettings.MIN_VOLUME_PERCENT, MorseSoundSettings.MAX_VOLUME_PERCENT)
        soundFrequencyValue = findViewById(R.id.soundFrequencyValue)
        soundVolumeValue = findViewById(R.id.soundVolumeValue)
        val frequencySeekBar = findViewById<SeekBar>(R.id.soundFrequencySeekBar)
        val volumeSeekBar = findViewById<SeekBar>(R.id.soundVolumeSeekBar)
        frequencySeekBar.max = MorseSoundSettings.MAX_FREQUENCY_HZ - MorseSoundSettings.MIN_FREQUENCY_HZ
        frequencySeekBar.progress = soundFrequencyHz - MorseSoundSettings.MIN_FREQUENCY_HZ
        volumeSeekBar.max = MorseSoundSettings.MAX_VOLUME_PERCENT
        volumeSeekBar.progress = soundVolumePercent
        updateSoundLabels()
        frequencySeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                soundFrequencyHz = (progress + MorseSoundSettings.MIN_FREQUENCY_HZ)
                    .coerceIn(MorseSoundSettings.MIN_FREQUENCY_HZ, MorseSoundSettings.MAX_FREQUENCY_HZ)
                updateSoundLabels()
                if (fromUser) appPreferences.edit().putInt(KEY_SOUND_FREQUENCY_HZ, soundFrequencyHz).apply()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })
        volumeSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                soundVolumePercent = progress.coerceIn(
                    MorseSoundSettings.MIN_VOLUME_PERCENT,
                    MorseSoundSettings.MAX_VOLUME_PERCENT
                )
                updateSoundLabels()
                if (fromUser) appPreferences.edit().putInt(KEY_SOUND_VOLUME_PERCENT, soundVolumePercent).apply()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })
    }

    private fun updateSoundLabels() {
        soundFrequencyValue.text = "فرکانس بوق: $soundFrequencyHz هرتز"
        soundVolumeValue.text = "بلندی بوق: $soundVolumePercent درصد"
    }

    private fun updateTransmissionStatus(message: String, colorRes: Int) {
        transmissionStatus.text = message
        transmissionStatus.setTextColor(ContextCompat.getColor(this, colorRes))
    }

    private fun setTransmissionRunning(running: Boolean) {
        stopTransmissionButton.isEnabled = running
        findViewById<Button>(R.id.flashButton).isEnabled = !running
        findViewById<Button>(R.id.soundButton).isEnabled = !running
    }

    private fun stopTransmission() {
        if (transmissionJob?.isActive == true) {
            transmissionJob?.cancel()
            updateTransmissionStatus("در حال توقف ارسال…", R.color.mf_error)
            Toast.makeText(this, "درخواست توقف ارسال ثبت شد.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun sendWithFlash() {
        if (transmissionJob?.isActive == true) {
            Toast.makeText(this, "یک ارسال در حال اجراست؛ ابتدا آن را متوقف کنید.", Toast.LENGTH_SHORT).show()
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), 41)
            Toast.makeText(this, "برای استفاده از فلش، مجوز دوربین را تأیید کنید و دوباره بزنید.", Toast.LENGTH_LONG).show()
            return
        }
        val morseToSend = currentMorse.trim()
        if (morseToSend.isEmpty()) {
            Toast.makeText(this, "ابتدا متن را به مورس تبدیل کنید", Toast.LENGTH_SHORT).show()
            return
        }
        val repeatEnabled = autoRepeatCheckBox.isChecked
        val intervals = try {
            MorseFlashPattern.fromMorse(morseToSend, flashDotDurationMs, flashDashDurationMs, flashUnitDurationMs)
        } catch (_: IllegalArgumentException) {
            Toast.makeText(this, "کد مورس شامل نشانه پشتیبانی‌نشده است.", Toast.LENGTH_LONG).show()
            return
        }
        if (intervals.isEmpty()) {
            Toast.makeText(this, "کد مورس معتبری برای ارسال وجود ندارد.", Toast.LENGTH_SHORT).show()
            return
        }
        val manager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val cameraId = try {
            manager.cameraIdList.firstOrNull { id ->
                manager.getCameraCharacteristics(id)
                    .get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (_: Exception) { null }
        if (cameraId == null) {
            Toast.makeText(this, "فلش دوربین در دسترس نیست", Toast.LENGTH_LONG).show()
            return
        }
        activeTorchManager = manager
        activeTorchCameraId = cameraId
        setTransmissionRunning(true)
        updateTransmissionStatus("در حال ارسال با فلش…", R.color.mf_primary)
        transmissionJob = CoroutineScope(Dispatchers.Default).launch {
            var completed = false
            var failed = false
            try {
                var pass = 0
                do {
                    pass++
                    for ((index, interval) in intervals.withIndex()) {
                    if (!isActive) break
                    withContext(Dispatchers.Main) {
                        updateTransmissionStatus("ارسال با فلش: بخش ${index + 1} از ${intervals.size}", R.color.mf_primary)
                    }
                    withContext(Dispatchers.Main) {
                        if (!isActive) throw CancellationException("Transmission cancelled")
                        manager.setTorchMode(cameraId, interval.torchOn)
                    }
                    delay(interval.durationMs.toLong())
                    }
                    withContext(Dispatchers.Main) { manager.setTorchMode(cameraId, false) }
                    if (isActive && repeatEnabled) delay(MorseRepeatSettings.messageGapMs(flashUnitDurationMs).toLong())
                } while (isActive && repeatEnabled)
                completed = isActive
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed = true
                withContext(NonCancellable + Dispatchers.Main) {
                    updateTransmissionStatus("خطا در ارسال با فلش", R.color.mf_error)
                    Toast.makeText(this@MainActivity, "ارسال با فلش ناموفق بود", Toast.LENGTH_LONG).show()
                }
            } finally {
                withContext(NonCancellable + Dispatchers.Main) {
                    forceTorchOff()
                    setTransmissionRunning(false)
                    updateTransmissionStatus(
                        if (completed) "ارسال با فلش کامل شد" else if (failed) "خطا در ارسال با فلش" else "ارسال با فلش متوقف شد",
                        if (completed) R.color.mf_success else R.color.mf_error
                    )
                    transmissionJob = null
                }
            }
        }
    }

    private fun forceTorchOff() {
        val manager = activeTorchManager
        val cameraId = activeTorchCameraId
        if (manager != null && cameraId != null) {
            try { manager.setTorchMode(cameraId, false) } catch (_: Exception) { }
        }
        activeTorchManager = null
        activeTorchCameraId = null
    }

    private fun stopAndReleaseTransmission() {
        transmissionJob?.cancel()
        forceTorchOff()
    }

    override fun onPause() {
        stopAndReleaseTransmission()
        stopAudioReception()
        stopCameraPreview()
        super.onPause()
    }

    override fun onStop() {
        stopAndReleaseTransmission()
        super.onStop()
    }

    override fun onDestroy() {
        stopAndReleaseTransmission()
        stopCameraPreview()
        super.onDestroy()
    }


    private fun configureCameraReceptionControls() {
        cameraPreview = findViewById(R.id.cameraReceptionPreview)
        cameraReceptionStatus = findViewById(R.id.cameraReceptionStatus)
        cameraLightStatus = findViewById(R.id.cameraLightStatus)
        cameraMorseText = findViewById(R.id.cameraMorseText)
        cameraDecodedText = findViewById(R.id.cameraDecodedText)
        cameraLiveResult = findViewById(R.id.cameraLiveResult)
        configureCameraLightSensitivityControl()
        cameraLightStatus.text = "وضعیت نور: هنوز تشخیص داده نشده"
        cameraMorseText.text = "کد مورس دریافتی از نور اینجا نمایش داده می‌شود."
        cameraDecodedText.text = "متن انگلیسی پس از تکمیل هر حرف اینجا نمایش داده می‌شود."
        cameraLiveResult.text = CameraLiveReceptionResult.format("", "")
        startCameraReceptionButton = findViewById(R.id.startCameraReceptionButton)
        stopCameraReceptionButton = findViewById(R.id.stopCameraReceptionButton)
        stopCameraReceptionButton.isEnabled = false
        cameraReceptionStatus.text = "آماده استفاده از دوربین"
        cameraPreview.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                if (cameraPreviewRequested) openCameraForPreview()
            }
            override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) = Unit
            override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                closeCameraResources()
                return true
            }
            override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
        }
        startCameraReceptionButton.setOnClickListener { requestCameraPermissionAndStart() }
        stopCameraReceptionButton.setOnClickListener { stopCameraPreview() }
    }

    private fun configureCameraLightSensitivityControl() {
        val value = findViewById<TextView>(R.id.cameraLightSensitivityValue)
        val seekBar = findViewById<SeekBar>(R.id.cameraLightSensitivitySeekBar)
        cameraLightSensitivity = appPreferences.getInt(KEY_CAMERA_LIGHT_SENSITIVITY, DEFAULT_CAMERA_LIGHT_SENSITIVITY)
            .coerceIn(CameraLightSensitivity.MIN_LEVEL, CameraLightSensitivity.MAX_LEVEL)
        seekBar.max = CameraLightSensitivity.MAX_LEVEL - CameraLightSensitivity.MIN_LEVEL
        seekBar.progress = cameraLightSensitivity - CameraLightSensitivity.MIN_LEVEL
        fun updateLabel() {
            value.text = "حساسیت تشخیص نور: $cameraLightSensitivity از ۱۰ (${CameraLightSensitivity.description(cameraLightSensitivity)})"
        }
        fun applySensitivity() {
            val thresholds = CameraLightSensitivity.thresholds(cameraLightSensitivity)
            cameraLightDetector = CameraLightStateDetector(thresholds.onThreshold, thresholds.offThreshold)
            cameraPulseDetector.reset()
            cameraGapDetector.reset()
            cameraReceptionTracker.reset()
        }
        updateLabel()
        applySensitivity()
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) {
                cameraLightSensitivity = (progress + CameraLightSensitivity.MIN_LEVEL)
                    .coerceIn(CameraLightSensitivity.MIN_LEVEL, CameraLightSensitivity.MAX_LEVEL)
                updateLabel()
                applySensitivity()
                if (fromUser) appPreferences.edit().putInt(KEY_CAMERA_LIGHT_SENSITIVITY, cameraLightSensitivity).apply()
                if (::cameraLightStatus.isInitialized) cameraLightStatus.text = "حساسیت تغییر کرد؛ برای تشخیص دقیق‌تر نور، دریافت را دوباره شروع کنید."
            }
            override fun onStartTrackingTouch(bar: SeekBar?) = Unit
            override fun onStopTrackingTouch(bar: SeekBar?) = Unit
        })
    }

    private fun requestCameraPermissionAndStart() {
        if (!packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
            cameraReceptionStatus.text = "این دستگاه دوربین پشتیبانی‌شده‌ای ندارد."
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), 44)
            return
        }
        startCameraPreview()
    }

    private fun startCameraPreview() {
        if (cameraPreviewRequested) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestCameraPermissionAndStart()
            return
        }
        cameraPreviewRequested = true
        startCameraReceptionButton.isEnabled = false
        stopCameraReceptionButton.isEnabled = true
        cameraReceptionStatus.text = "در حال آماده‌سازی دوربین…"
        if (cameraPreview.isAvailable) {
            openCameraForPreview()
        } else {
            cameraReceptionStatus.text = "در انتظار آماده‌شدن پیش‌نمایش دوربین…"
        }
    }

    private fun openCameraForPreview() {
        if (!cameraPreviewRequested || cameraDevice != null) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            cameraReceptionStatus.text = "مجوز دوربین در دسترس نیست."
            stopCameraPreview()
            return
        }
        try {
            val manager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = manager.cameraIdList.firstOrNull { id ->
                manager.getCameraCharacteristics(id).get(
                    android.hardware.camera2.CameraCharacteristics.LENS_FACING
                ) == android.hardware.camera2.CameraCharacteristics.LENS_FACING_BACK
            } ?: manager.cameraIdList.firstOrNull()
            if (cameraId == null) {
                cameraReceptionStatus.text = "هیچ دوربینی برای دریافت نور پیدا نشد."
                stopCameraPreview()
                return
            }
            val characteristics = manager.getCameraCharacteristics(cameraId)
            val map = characteristics.get(
                android.hardware.camera2.CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP
            )
            val previewSize = map?.getOutputSizes(SurfaceTexture::class.java)
                ?.minByOrNull { it.width.toLong() * it.height.toLong() }
            cameraThread = HandlerThread("MorseCameraPreview").also { it.start() }
            cameraHandler = Handler(cameraThread!!.looper)
            val yuvSize = map?.getOutputSizes(ImageFormat.YUV_420_888)?.minByOrNull { it.width.toLong() * it.height.toLong() }
                ?: throw IllegalStateException("قالب تصویر برای تحلیل نور پشتیبانی نمی‌شود.")
            cameraImageReader = ImageReader.newInstance(yuvSize.width, yuvSize.height, ImageFormat.YUV_420_888, 2).also { reader ->
                reader.setOnImageAvailableListener({ source -> processCameraLightFrame(source) }, cameraHandler)
            }
            cameraPreview.surfaceTexture?.setDefaultBufferSize(
                previewSize?.width ?: 640,
                previewSize?.height ?: 480
            )
            manager.openCamera(cameraId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    if (!cameraPreviewRequested) {
                        camera.close()
                        return
                    }
                    cameraDevice = camera
                    createCameraPreviewSession(camera)
                }

                override fun onDisconnected(camera: CameraDevice) {
                    camera.close()
                    if (cameraDevice === camera) cameraDevice = null
                    runOnUiThread {
                        cameraReceptionStatus.text = "اتصال دوربین قطع شد."
                        stopCameraPreview()
                    }
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    camera.close()
                    if (cameraDevice === camera) cameraDevice = null
                    runOnUiThread {
                        cameraReceptionStatus.text = "خطا در بازکردن دوربین (کد $error)."
                        stopCameraPreview()
                    }
                }
            }, cameraHandler)
        } catch (error: SecurityException) {
            cameraReceptionStatus.text = "دسترسی به دوربین مجاز نیست."
            stopCameraPreview()
        } catch (error: CameraAccessException) {
            cameraReceptionStatus.text = "دوربین در دسترس نیست: ${error.message ?: "خطای دسترسی"}"
            stopCameraPreview()
        } catch (error: Exception) {
            cameraReceptionStatus.text = "آماده‌سازی دوربین ناموفق بود: ${error.message ?: "خطای نامشخص"}"
            stopCameraPreview()
        }
    }

    private fun createCameraPreviewSession(camera: CameraDevice) {
        val texture = cameraPreview.surfaceTexture ?: return
        val surface = Surface(texture)
        try {
            val imageSurface = cameraImageReader?.surface ?: throw IllegalStateException("تحلیل تصویر دوربین آماده نیست.")
            camera.createCaptureSession(listOf(surface, imageSurface), object : CameraCaptureSession.StateCallback() {
                override fun onConfigured(session: CameraCaptureSession) {
                    if (!cameraPreviewRequested || cameraDevice !== camera) {
                        session.close()
                        surface.release()
                        return
                    }
                    cameraCaptureSession = session
                    try {
                        val request = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                            addTarget(surface)
                            addTarget(imageSurface)
                            set(
                                CaptureRequest.CONTROL_MODE,
                                android.hardware.camera2.CameraMetadata.CONTROL_MODE_AUTO
                            )
                        }.build()
                        session.setRepeatingRequest(request, null, cameraHandler)
                        runOnUiThread {
                            cameraLightDetector.reset()
                            cameraPulseDetector.reset()
                            cameraGapDetector.reset()
                            cameraReceptionTracker.reset()
                            cameraMorseBuffer.clear()
                            lastCameraHistoryText = ""
                            cameraMorseText.text = "در انتظار دریافت نور مورس…"
                            cameraDecodedText.text = "در انتظار دریافت پیام… "
                            cameraLiveResult.text = CameraLiveReceptionResult.format("", "")
                            cameraLightStatus.text = "وضعیت نور: در حال بررسی…"
                            cameraReceptionStatus.text = "دوربین فعال است؛ روشن و خاموش‌شدن نور در حال تشخیص است."
                        }
                    } catch (error: Exception) {
                        runOnUiThread {
                            cameraReceptionStatus.text = "شروع پیش‌نمایش دوربین ناموفق بود: ${error.message ?: "خطا"}"
                            stopCameraPreview()
                        }
                    }
                }

                override fun onConfigureFailed(session: CameraCaptureSession) {
                    session.close()
                    surface.release()
                    runOnUiThread {
                        cameraReceptionStatus.text = "پیکربندی پیش‌نمایش دوربین ناموفق بود."
                        stopCameraPreview()
                    }
                }
            }, cameraHandler)
        } catch (error: Exception) {
            surface.release()
            runOnUiThread {
                cameraReceptionStatus.text = "ساخت پیش‌نمایش دوربین ناموفق بود."
                stopCameraPreview()
            }
        }
    }

    private fun processCameraLightFrame(reader: ImageReader) {
        val image = try { reader.acquireLatestImage() } catch (_: Exception) { null } ?: return
        // Camera2 timestamps are captured with the frame, unlike callback arrival
        // time which can jitter when the camera thread is busy.
        val frameTimestampMs = image.timestamp.takeIf { it > 0L }?.div(1_000_000L)
            ?: SystemClock.elapsedRealtime()
        val brightness = try {
            val plane = image.planes.firstOrNull() ?: return
            val buffer = plane.buffer
            val width = image.width
            val height = image.height
            val rowStride = plane.rowStride
            val pixelStride = plane.pixelStride

            // The torch spot is normally centered. Averaging half of the whole
            // image diluted the signal with the darker surroundings; sample a
            // tighter central region and use its upper quartile instead.
            val left = width / 3
            val right = width * 2 / 3
            val top = height / 3
            val bottom = height * 2 / 3
            val samples = ArrayList<Int>()
            var y = top
            while (y < bottom) {
                var x = left
                while (x < right) {
                    val index = y * rowStride + x * pixelStride
                    if (index >= 0 && index < buffer.limit()) {
                        samples.add(buffer.get(index).toInt() and 0xff)
                    }
                    x += 2
                }
                y += 2
            }
            if (samples.isEmpty()) return else {
                samples.sort()
                samples[((samples.size - 1) * 3) / 4]
            }
        } catch (_: Exception) {
            return
        } finally {
            image.close()
        }
        val lightOn = cameraLightDetector.update(brightness) ?: return
        val receptionEvents = cameraReceptionTracker.update(lightOn, frameTimestampMs, flashUnitDurationMs)
        val pulseSymbol = receptionEvents.firstOrNull { it.symbol != null }?.symbol
        val detectedGap = receptionEvents.lastOrNull { it.gap != null }?.gap
        receptionEvents.forEach { event ->
            event.symbol?.let(cameraMorseBuffer::append)
            event.gap?.let(cameraMorseBuffer::markGap)
        }
        val receivedMorse = cameraMorseBuffer.text()
        val decodedText = MorseReceptionDecoder.decodeCompleted(receivedMorse)
        runOnUiThread {
            if (!cameraPreviewRequested || isFinishing) return@runOnUiThread
            val lightLabel = if (lightOn) "روشن" else "خاموش"
            val pulseLabel = when (pulseSymbol) {
                MorsePulseClassifier.Symbol.DOT -> "نقطه تشخیص داده شد (.)"
                MorsePulseClassifier.Symbol.DASH -> "خط تشخیص داده شد (-)"
                null -> null
            }
            val gapLabel = when (detectedGap) {
                MorseGapClassifier.Gap.LETTER -> "فاصله بین حروف تشخیص داده شد"
                MorseGapClassifier.Gap.WORD -> "فاصله بین کلمات تشخیص داده شد"
                null -> null
            }
            cameraMorseText.text = receivedMorse.ifEmpty { "در انتظار دریافت نور مورس…" }
            cameraDecodedText.text = decodedText.ifEmpty { "هنوز حرف کاملی دریافت نشده است." }
            if (decodedText.isNotBlank() && decodedText != lastCameraHistoryText) {
                addMessageToHistory("دریافتی", decodedText, receivedMorse)
                lastCameraHistoryText = decodedText
            }
            cameraLiveResult.text = CameraLiveReceptionResult.format(receivedMorse, decodedText)
            cameraLightStatus.text = buildString {
                append("وضعیت نور: $lightLabel  •  روشنایی مرکز تصویر: $brightness از ۲۵۵")
                if (pulseLabel != null) append("\nآخرین علامت: $pulseLabel")
                if (gapLabel != null) append("\n$gapLabel")
            }
        }
    }

    private fun stopCameraPreview() {
        cameraPreviewRequested = false
        closeCameraResources()
        if (::startCameraReceptionButton.isInitialized) startCameraReceptionButton.isEnabled = true
        if (::stopCameraReceptionButton.isInitialized) stopCameraReceptionButton.isEnabled = false
        if (::cameraReceptionStatus.isInitialized && !isFinishing) {
            cameraReceptionStatus.text = "دریافت نور با دوربین متوقف شد."
        }
    }

    private fun closeCameraResources() {
        try { cameraCaptureSession?.stopRepeating() } catch (_: Exception) { }
        try { cameraCaptureSession?.close() } catch (_: Exception) { }
        cameraCaptureSession = null
        try { cameraImageReader?.setOnImageAvailableListener(null, null) } catch (_: Exception) { }
        try { cameraImageReader?.close() } catch (_: Exception) { }
        cameraImageReader = null
        cameraLightDetector.reset()
        cameraPulseDetector.reset()
        cameraGapDetector.reset()
        cameraReceptionTracker.reset()
        try { cameraDevice?.close() } catch (_: Exception) { }
        cameraDevice = null
        cameraThread?.quitSafely()
        cameraThread = null
        cameraHandler = null
    }

    private fun configureAudioReceptionControls() {
        startAudioReceptionButton = findViewById(R.id.startAudioReceptionButton)
        stopAudioReceptionButton = findViewById(R.id.stopAudioReceptionButton)
        audioReceptionStatus = findViewById(R.id.audioReceptionStatus)
        audioReceptionLevel = findViewById(R.id.audioReceptionLevel)
        liveMorseText = findViewById(R.id.liveMorseText)
        liveDecodedText = findViewById(R.id.liveDecodedText)
        audioSensitivityValue = findViewById(R.id.audioSensitivityValue)
        val sensitivitySeekBar = findViewById<SeekBar>(R.id.audioSensitivitySeekBar)
        audioSensitivity = appPreferences.getInt(KEY_AUDIO_SENSITIVITY, DEFAULT_AUDIO_SENSITIVITY)
            .coerceIn(MorseSensitivity.MIN_LEVEL, MorseSensitivity.MAX_LEVEL)
        sensitivitySeekBar.max = MorseSensitivity.MAX_LEVEL - MorseSensitivity.MIN_LEVEL
        sensitivitySeekBar.progress = audioSensitivity - MorseSensitivity.MIN_LEVEL
        updateAudioSensitivityLabel()
        sensitivitySeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                audioSensitivity = (progress + MorseSensitivity.MIN_LEVEL).coerceIn(MorseSensitivity.MIN_LEVEL, MorseSensitivity.MAX_LEVEL)
                updateAudioSensitivityLabel()
                if (fromUser) appPreferences.edit().putInt(KEY_AUDIO_SENSITIVITY, audioSensitivity).apply()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })
        stopAudioReceptionButton.isEnabled = false
        audioReceptionStatus.text = "آماده دریافت صدا"
        liveMorseText.text = "کد مورس دریافتی اینجا به‌صورت زنده نمایش داده می‌شود."
        liveDecodedText.text = "متن انگلیسی پس از کامل‌شدن هر حرف نمایش داده می‌شود."
        startAudioReceptionButton.setOnClickListener { requestAudioReceptionPermissionAndStart() }
        stopAudioReceptionButton.setOnClickListener { stopAudioReception() }
        findViewById<Button>(R.id.clearAudioReceptionButton).setOnClickListener { clearAudioReceptionResults() }
    }

    private fun updateAudioSensitivityLabel() {
        val description = when (audioSensitivity) {
            in 1..3 -> "کم"
            in 4..7 -> "متوسط"
            else -> "زیاد"
        }
        audioSensitivityValue.text = "حساسیت تشخیص صدا: $audioSensitivity از ۱۰ ($description)"
    }

    private fun requestAudioReceptionPermissionAndStart() {
        if (audioReceptionJob?.isActive == true) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 43)
            return
        }
        startAudioReception()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 43) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startAudioReception()
            } else {
                Toast.makeText(this, "برای دریافت مورس، اجازه استفاده از میکروفون لازم است.", Toast.LENGTH_LONG).show()
            }
        }
        if (requestCode == 44) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startCameraPreview()
            } else {
                cameraReceptionStatus.text = "اجازه استفاده از دوربین داده نشد."
                Toast.makeText(this, "برای دریافت مورس با نور، اجازه استفاده از دوربین لازم است.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun startAudioReception() {
        if (audioReceptionJob?.isActive == true) return
        var audioTranslationJob: Job? = null
        audioReceptionJob = CoroutineScope(Dispatchers.IO).launch {
            var recorder: AudioRecord? = null
            var failed = false
            try {
                val sampleRate = 16000
                val minBuffer = AudioRecord.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                if (minBuffer <= 0) throw IllegalStateException("Microphone input is unavailable")
                recorder = AudioRecord(
                    android.media.MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    maxOf(minBuffer, sampleRate / 2)
                )
                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    throw IllegalStateException("AudioRecord initialization failed")
                }
                activeAudioRecorder = recorder
                recorder.startRecording()
                withContext(Dispatchers.Main) {
                    startAudioReceptionButton.isEnabled = false
                    stopAudioReceptionButton.isEnabled = true
                    audioReceptionStatus.text = "میکروفون فعال است؛ دریافت صدا روی همین گوشی انجام می‌شود."
                }
                // 256-sample frames provide ~16 ms timing resolution at 16 kHz.
                val samples = ShortArray(256)
                val liveMorseBuffer = MorseLiveBuffer()
                var lastSavedAudioText = ""
                latestAudioDecodedText = ""
                withContext(Dispatchers.Main) {
                    liveMorseText.text = "در انتظار دریافت کد مورس…"
                    liveDecodedText.text = "در انتظار دریافت مورس…"
                }
                val receptionTracker = MorseSignalReceptionTracker()
                var lastSymbolLabel = ""
                var lastGapLabel = ""
                val pulseUnitMs = MorseSoundPattern.DEFAULT_UNIT_MS
                while (isActive) {
                    if (audioReceptionClearRequested) {
                        audioReceptionClearRequested = false
                        liveMorseBuffer.clear()
                        audioTranslationJob?.cancel()
                        pendingAudioTranslationText = ""
                        latestAudioDecodedText = ""
                        receptionTracker.reset()
                        lastSymbolLabel = ""
                        lastGapLabel = ""
                        withContext(Dispatchers.Main) {
                            liveMorseText.text = "در انتظار دریافت کد مورس…"
                            liveDecodedText.text = "هنوز حرف کاملی دریافت نشده است."
                            audioReceptionStatus.text = "نتایج دریافت پاک شد؛ میکروفون همچنان فعال است."
                        }
                    }
                    val count = recorder.read(samples, 0, samples.size, AudioRecord.READ_BLOCKING)
                    if (count < 0) throw IllegalStateException("Microphone read failed: $count")
                    if (count == 0) continue
                    var sumSquares = 0.0
                    for (i in 0 until count) {
                        val value = samples[i].toDouble()
                        sumSquares += value * value
                    }
                    val rms = kotlin.math.sqrt(sumSquares / count).toInt()
                    val levelPercent = (rms * 100 / 12000).coerceIn(0, 100)
                    val toneDetected = MorseToneDetector.detect(
                        samples,
                        count,
                        sampleRate,
                        soundFrequencyHz,
                        minimumRms = MorseSensitivity.minimumRms(audioSensitivity),
                        minimumToneRatio = MorseSensitivity.minimumToneRatio(audioSensitivity)
                    )
                    val nowMs = SystemClock.elapsedRealtime()
                    val receptionEvents = receptionTracker.update(toneDetected, nowMs, pulseUnitMs)
                    val newlyClassified = receptionEvents.firstOrNull { it.symbol != null }?.symbol
                    val newlyDetectedGap = receptionEvents.lastOrNull { it.gap != null }?.gap
                    receptionEvents.forEach { event ->
                        event.symbol?.let(liveMorseBuffer::append)
                        event.gap?.let(liveMorseBuffer::markGap)
                    }
                    if (newlyClassified != null) {
                        lastSymbolLabel = if (newlyClassified == MorsePulseClassifier.Symbol.DOT) "نقطه" else "خط"
                        lastGapLabel = ""
                    }
                    if (newlyDetectedGap != null) {
                        lastGapLabel = if (newlyDetectedGap == MorseGapClassifier.Gap.WORD) "فاصله بین کلمات" else "فاصله بین حروف"
                    }
                    withContext(Dispatchers.Main) {
                        audioReceptionLevel.text = "سطح صدای ورودی: $levelPercent٪"
                        liveMorseText.text = liveMorseBuffer.text().ifEmpty { "در انتظار دریافت کد مورس…" }
                        val decodedLiveText = MorseReceptionDecoder.decodeCompleted(liveMorseBuffer.text())
                        if (decodedLiveText != latestAudioDecodedText) {
                            latestAudioDecodedText = decodedLiveText
                            audioTranslationJob?.cancel()
                            liveDecodedText.text = if (decodedLiveText.isBlank()) {
                                "هنوز حرف کاملی دریافت نشده است."
                            } else {
                                "English: $decodedLiveText\n\nفارسی: در حال ترجمه آفلاین…"
                            }
                            if (decodedLiveText.isNotBlank()) {
                                // Keep one debounce worker alive while letters arrive. Updating the
                                // decoded text must not cancel the pending Persian translation.
                                pendingAudioTranslationText = decodedLiveText
                                if (audioTranslationJob?.isActive != true) {
                                    audioTranslationJob = CoroutineScope(Dispatchers.IO).launch {
                                        try {
                                            while (isActive) {
                                                val translationSource = pendingAudioTranslationText
                                                delay(1200)
                                                if (translationSource != pendingAudioTranslationText) continue
                                                val persian = OfflineTranslationEngine.translateEnglishToPersian(
                                                    applicationContext, translationSource
                                                )
                                                if (translationSource == pendingAudioTranslationText) {
                                                    withContext(Dispatchers.Main) {
                                                        if (latestAudioDecodedText == translationSource) {
                                                            liveDecodedText.text = "English: $translationSource\\n\\nفارسی: $persian"
                                                        }
                                                    }
                                                    break
                                                }
                                            }
                                        } catch (cancelled: CancellationException) {
                                            throw cancelled
                                        } catch (error: Exception) {
                                            val translationSource = pendingAudioTranslationText
                                            withContext(Dispatchers.Main) {
                                                if (latestAudioDecodedText == translationSource) {
                                                    liveDecodedText.text =
                                                        "English: $translationSource\\n\\nترجمه فارسی انجام نشد: ${error.message ?: "خطای نامشخص"}"
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (decodedLiveText.isNotBlank() && decodedLiveText != lastSavedAudioText) {
                            addMessageToHistory("دریافتی", decodedLiveText, liveMorseBuffer.text())
                            lastSavedAudioText = decodedLiveText
                        }
                        audioReceptionStatus.text = when {
                            toneDetected -> "بوق مورس شناسایی شد؛ در حال اندازه‌گیری مدت…"
                            newlyDetectedGap == MorseGapClassifier.Gap.WORD -> "فاصله بین کلمات تشخیص داده شد."
                            newlyDetectedGap == MorseGapClassifier.Gap.LETTER -> "فاصله بین حروف تشخیص داده شد."
                            newlyClassified != null -> "$lastSymbolLabel تشخیص داده شد."
                            lastGapLabel.isNotEmpty() -> "$lastGapLabel؛ در انتظار بوق بعدی…"
                            lastSymbolLabel.isNotEmpty() -> "آخرین نماد: $lastSymbolLabel؛ در انتظار بوق بعدی…"
                            else -> "میکروفون فعال است؛ در انتظار بوق مورس…"
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                failed = true
                withContext(Dispatchers.Main) {
                    audioReceptionStatus.text = "خطا در دریافت صدا: ${error.message ?: "نامشخص"}"
                    Toast.makeText(this@MainActivity, "دریافت صدا آغاز نشد؛ دسترسی میکروفون و سخت‌افزار را بررسی کنید.", Toast.LENGTH_LONG).show()
                }
            } finally {
                audioTranslationJob?.cancel()
                try {
                    if (recorder?.recordingState == AudioRecord.RECORDSTATE_RECORDING) recorder.stop()
                } catch (_: Exception) { }
                try { recorder?.release() } catch (_: Exception) { }
                if (activeAudioRecorder === recorder) activeAudioRecorder = null
                withContext(NonCancellable + Dispatchers.Main) {
                    startAudioReceptionButton.isEnabled = true
                    stopAudioReceptionButton.isEnabled = false
                    if (!failed) audioReceptionStatus.text = "دریافت صدا متوقف شد."
                    audioReceptionJob = null
                }
            }
        }
    }

    private fun clearAudioReceptionResults() {
        audioReceptionClearRequested = true
        if (::liveMorseText.isInitialized) {
            liveMorseText.text = "کد مورس دریافتی اینجا به‌صورت زنده نمایش داده می‌شود."
            liveDecodedText.text = "متن انگلیسی دریافتی و ترجمه آفلاین فارسی اینجا نمایش داده می‌شوند."
            audioReceptionLevel.text = "سطح صدای ورودی: ۰٪"
            audioReceptionStatus.text = if (audioReceptionJob?.isActive == true) {
                "در حال پاک‌کردن نتایج؛ دریافت ادامه دارد…"
            } else {
                "نتایج دریافت پاک شد. آماده دریافت صدا"
            }
        }
        if (audioReceptionJob?.isActive != true) audioReceptionClearRequested = false
        Toast.makeText(this, "نتایج دریافت مورس پاک شد.", Toast.LENGTH_SHORT).show()
    }

    private fun stopAudioReception() {
        val recorder = activeAudioRecorder
        try {
            if (recorder?.recordingState == AudioRecord.RECORDSTATE_RECORDING) recorder.stop()
        } catch (_: Exception) { }
        audioReceptionJob?.cancel()
        if (::audioReceptionStatus.isInitialized && audioReceptionJob?.isActive == true) {
            audioReceptionStatus.text = "در حال توقف دریافت صدا…"
        }
    }

    private fun sendWithSound() {
        if (transmissionJob?.isActive == true) {
            Toast.makeText(this, "یک ارسال در حال اجراست؛ ابتدا آن را متوقف کنید.", Toast.LENGTH_SHORT).show()
            return
        }
        val morseToSend = currentMorse.trim()
        if (morseToSend.isBlank()) {
            Toast.makeText(this, "ابتدا متن را به مورس تبدیل کنید", Toast.LENGTH_SHORT).show()
            return
        }
        val repeatEnabled = autoRepeatCheckBox.isChecked
        val segments = try {
            MorseSoundPattern.fromMorse(morseToSend)
        } catch (_: IllegalArgumentException) {
            Toast.makeText(this, "کد مورس شامل نشانه پشتیبانی‌نشده است.", Toast.LENGTH_LONG).show()
            return
        }
        if (segments.isEmpty()) {
            Toast.makeText(this, "کد مورس معتبری برای پخش وجود ندارد.", Toast.LENGTH_SHORT).show()
            return
        }

        setTransmissionRunning(true)
        updateTransmissionStatus("در حال ارسال صوتی…", R.color.mf_primary)
        transmissionJob = CoroutineScope(Dispatchers.Default).launch {
            var track: AudioTrack? = null
            var completed = false
            var failed = false
            try {
                // 48 kHz is better supported by Android audio paths and gives finer timing resolution.
                val sampleRate = 48000
                val frequencyHz = soundFrequencyHz
                val volumePercent = soundVolumePercent
                val amplitude = MorseSoundSettings.amplitude(volumePercent)
                val minBuffer = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                if (minBuffer <= 0) throw IllegalStateException("Audio output is unavailable")
                track = AudioTrack(
                    AudioManager.STREAM_MUSIC,
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    maxOf(minBuffer, 2048),
                    AudioTrack.MODE_STREAM
                )
                if (track.state != AudioTrack.STATE_INITIALIZED) {
                    throw IllegalStateException("AudioTrack initialization failed")
                }
                track.play()

                // Write short 10 ms blocks to keep tone edges and timing consistent.
                val chunkSize = sampleRate / 100
                var pass = 0
                do {
                    pass++
                    for ((index, segment) in segments.withIndex()) {
                    if (!isActive) break
                    withContext(Dispatchers.Main) {
                        updateTransmissionStatus(
                            "ارسال صوتی: بخش ${index + 1} از ${segments.size}",
                            R.color.mf_primary
                        )
                    }
                    var remainingSamples = sampleRate * segment.durationMs / 1000
                    var sampleOffset = 0
                    while (remainingSamples > 0 && isActive) {
                        val count = minOf(chunkSize, remainingSamples)
                        val segmentTotalSamples = sampleRate * segment.durationMs / 1000
                        val samples = ShortArray(count) { sampleIndex ->
                            if (segment.toneOn) {
                                val position = sampleOffset + sampleIndex
                                // A 5 ms fade-in/fade-out prevents clicks and makes tone boundaries cleaner.
                                val rampSamples = (sampleRate * 5 / 1000).coerceAtLeast(1)
                                val envelope = minOf(
                                    1.0,
                                    position.toDouble() / rampSamples,
                                    (segmentTotalSamples - position - 1).toDouble() / rampSamples
                                ).coerceAtLeast(0.0)
                                (sin(2.0 * PI * frequencyHz * position / sampleRate) * amplitude * envelope)
                                    .toInt().toShort()
                            } else {
                                0
                            }
                        }
                        var written = 0
                        while (written < count && isActive) {
                            val result = track.write(samples, written, count - written)
                            if (result < 0) throw IllegalStateException("Audio output write failed: $result")
                            if (result == 0) delay(2)
                            else written += result
                        }
                        sampleOffset += count
                        remainingSamples -= count
                    }
                    }
                    if (isActive && repeatEnabled) delay(MorseRepeatSettings.messageGapMs(MorseSoundPattern.DEFAULT_UNIT_MS).toLong())
                } while (isActive && repeatEnabled)
                completed = isActive
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed = true
                withContext(NonCancellable + Dispatchers.Main) {
                    updateTransmissionStatus("خطا در ارسال صوتی", R.color.mf_error)
                    Toast.makeText(this@MainActivity, "ارسال صوتی ناموفق بود", Toast.LENGTH_LONG).show()
                }
            } finally {
                try { track?.pause() } catch (_: Exception) { }
                try { track?.flush() } catch (_: Exception) { }
                try { track?.release() } catch (_: Exception) { }
                withContext(NonCancellable + Dispatchers.Main) {
                    setTransmissionRunning(false)
                    updateTransmissionStatus(
                        if (completed) "ارسال صوتی کامل شد" else if (failed) "خطا در ارسال صوتی" else "ارسال صوتی متوقف شد",
                        if (completed) R.color.mf_success else R.color.mf_error
                    )
                    transmissionJob = null
                }
            }
        }
    }
}
