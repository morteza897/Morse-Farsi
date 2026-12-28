package com.morsefarsi

import android.content.Context
import io.github.yinvoker.foxlet.ExternalModel
import io.github.yinvoker.foxlet.Foxlet
import io.github.yinvoker.foxlet.LanguagePair
import io.github.yinvoker.foxlet.ModelFiles
import io.github.yinvoker.foxlet.ModelRetention
import io.github.yinvoker.foxlet.Threading
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext

/**
 * Mozilla Bergamot fa->en model shipped in the APK assets.
 * No model downloads or network calls are performed by this class.
 */
internal object OfflineTranslationEngine {
    private val mutex = Mutex()
    private var foxlet: Foxlet? = null
    private var externalModel: ExternalModel? = null
    private var reverseExternalModel: ExternalModel? = null

    private val reverseExpectedHashes = mapOf(
        "model.enfa.intgemm.alphas.bin" to "456ad3952bcc59d208c76baba4dcef340ee4239416bd760d6fec27f9a16228f8",
    )

    private val expectedHashes = mapOf(
        "lex.50.50.faen.s2t.bin" to "4828cb060bd4375f8aabb85fed39c18aca52b738838394546f2ddbf707a6f28e",
        "model.faen.intgemm.alphas.bin" to "aa326306c177e11129de5bfeba518abc499c0b6005492766748a9c9ea6f4c712",
        "vocab.faen.spm" to "bf36943053883d6c0fc98c2985f676a0a37042e796bad0e3df0a813d9d5393f4",
    )

    suspend fun translate(context: Context, source: String): String = withContext(Dispatchers.IO) {
        mutex.lock()
        try {
            val app = context.applicationContext
            val directory = File(app.noBackupFilesDir, "morse-farsi/fa-en")
            ensureBundledModel(app, directory)
            val client = foxlet ?: Foxlet.create(app) {
                translation {
                    threading = Threading.Fixed(1)
                    retention = ModelRetention.AfterRequest
                    miniBatchWords = 256
                    cacheSize = 0
                }
            }.also { foxlet = it }
            val model = externalModel ?: ExternalModel(
                LanguagePair("fa", "en"),
                ModelFiles.fromDirectory(directory).copy(expectedSha256 = expectedHashes),
            ).also { externalModel = it }
            client.translator.translate(source, model).trim()
        } finally {
            mutex.unlock()
        }
    }

    suspend fun translateEnglishToPersian(context: Context, source: String): String = withContext(Dispatchers.IO) {
        require(source.isNotBlank()) { "متنی برای ترجمه وارد نشده است." }
        mutex.lock()
        try {
            val app = context.applicationContext
            val directory = File(app.noBackupFilesDir, "morse-farsi/en-fa")
            ensureBundledReverseModel(app, directory)
            val client = foxlet ?: Foxlet.create(app) {
                translation {
                    threading = Threading.Fixed(1)
                    retention = ModelRetention.AfterRequest
                    miniBatchWords = 256
                    cacheSize = 0
                }
            }.also { foxlet = it }
            val model = reverseExternalModel ?: ExternalModel(
                LanguagePair("en", "fa"),
                ModelFiles.fromDirectory(directory).copy(expectedSha256 = reverseExpectedHashes),
            ).also { reverseExternalModel = it }
            client.translator.translate(source, model).trim()
        } finally {
            mutex.unlock()
        }
    }

    private fun ensureBundledReverseModel(context: Context, directory: File) {
        if (!directory.exists() && !directory.mkdirs()) {
            error("فضای ذخیره‌سازی برای آماده‌سازی مدل کافی نیست.")
        }
        for ((name, expectedHash) in reverseExpectedHashes) {
            val target = File(directory, name)
            if (target.isFile && sha256(target) == expectedHash) continue
            val temporary = File(directory, "$name.tmp")
            context.assets.open("en-fa/$name").use { input ->
                temporary.outputStream().buffered().use { output -> input.copyTo(output) }
            }
            check(sha256(temporary) == expectedHash) { "فایل مدل $name سالم نیست." }
            if (target.exists() && !target.delete()) error("جایگزینی فایل مدل ممکن نشد: $name")
            check(temporary.renameTo(target)) { "ذخیره فایل مدل ممکن نشد: $name" }
        }
        for (name in listOf("lex.50.50.enfa.s2t.bin", "vocab.enfa.spm")) {
            val target = File(directory, name)
            if (target.isFile && target.length() > 0L) continue
            val temporary = File(directory, "$name.tmp")
            context.assets.open("en-fa/$name").use { input ->
                temporary.outputStream().buffered().use { output -> input.copyTo(output) }
            }
            check(temporary.isFile && temporary.length() > 0L) { "فایل مدل $name خالی است." }
            if (target.exists() && !target.delete()) error("جایگزینی فایل مدل ممکن نشد: $name")
            check(temporary.renameTo(target)) { "ذخیره فایل مدل ممکن نشد: $name" }
        }
    }

    private fun ensureBundledModel(context: Context, directory: File) {
        if (!directory.exists() && !directory.mkdirs()) {
            error("فضای ذخیره‌سازی برای آماده‌سازی مدل کافی نیست.")
        }
        for ((name, expectedHash) in expectedHashes) {
            val target = File(directory, name)
            if (target.isFile && sha256(target) == expectedHash) continue
            val temporary = File(directory, "$name.tmp")
            context.assets.open("fa-en/$name").use { input ->
                temporary.outputStream().buffered().use { output -> input.copyTo(output) }
            }
            check(sha256(temporary) == expectedHash) { "فایل مدل $name سالم نیست." }
            if (target.exists() && !target.delete()) error("جایگزینی فایل مدل ممکن نشد: $name")
            check(temporary.renameTo(target)) { "ذخیره فایل مدل ممکن نشد: $name" }
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
