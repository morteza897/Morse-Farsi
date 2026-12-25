package com.morsefarsi

import android.content.Context
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * ARMv7-only SlimT runtime. The three model files are packaged with this
 * application; no network access or model download is performed at runtime.
 */
internal object OfflineTranslationEngine {
    private val mutex = Mutex()
    @Volatile private var initialized = false

    suspend fun translate(context: Context, source: String): String = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!initialized) {
                val modelDir = File(context.noBackupFilesDir, "morse-farsi/slimt-fa-en")
                if (!modelDir.exists() && !modelDir.mkdirs()) {
                    error("فضای ذخیره‌سازی برای آماده‌سازی مدل کافی نیست.")
                }
                val model = copyAsset(context, modelDir, "model.faen.intgemm.alphas.bin")
                val vocab = copyAsset(context, modelDir, "vocab.faen.spm")
                val shortlist = copyAsset(context, modelDir, "lex.50.50.faen.s2t.bin")
                check(SlimtNative.nativeInitialize(model.absolutePath, vocab.absolutePath, shortlist.absolutePath)) {
                    "راه‌اندازی موتور ترجمه آفلاین انجام نشد."
                }
                initialized = true
            }
            SlimtNative.nativeTranslate(source)?.trim()
                ?: error("ترجمه با موتور آفلاین انجام نشد.")
        }
    }

    private fun copyAsset(context: Context, directory: File, name: String): File {
        val target = File(directory, name)
        if (!target.isFile || target.length() == 0L) {
            val temporary = File(directory, "$name.tmp")
            context.assets.open("slimt-fa-en/$name").use { input ->
                temporary.outputStream().buffered().use { output -> input.copyTo(output) }
            }
            check(temporary.length() > 0L) { "فایل مدل $name خالی است." }
            if (target.exists()) target.delete()
            check(temporary.renameTo(target)) { "ذخیره فایل مدل ممکن نشد: $name" }
        }
        return target
    }
}
