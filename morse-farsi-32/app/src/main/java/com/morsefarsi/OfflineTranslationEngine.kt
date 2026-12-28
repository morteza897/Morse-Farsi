package com.morsefarsi

import android.content.Context
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * ARMv7-only SlimT runtime. The three verified model files are bundled in
 * the application; initialization and translation never access the network.
 */
internal object OfflineTranslationEngine {
    private val mutex = Mutex()
    @Volatile private var initialized = false
    @Volatile private var reverseInitialized = false

    private val reverseExpectedHashes = mapOf(
        "model.enfa.intgemm.alphas.bin" to "456ad3952bcc59d208c76baba4dcef340ee4239416bd760d6fec27f9a16228f8",
    )

    private val expectedHashes = mapOf(
        "model.faen.intgemm.alphas.bin" to "aa326306c177e11129de5bfeba518abc499c0b6005492766748a9c9ea6f4c712",
        "lex.50.50.faen.s2t.bin" to "4828cb060bd4375f8aabb85fed39c18aca52b738838394546f2ddbf707a6f28e",
        "vocab.faen.spm" to "bf36943053883d6c0fc98c2985f676a0a37042e796bad0e3df0a813d9d5393f4",
    )

    suspend fun translate(context: Context, source: String): String = withContext(Dispatchers.IO) {
        val text = source.trim()
        require(text.isNotEmpty()) { "متنی برای ترجمه وارد نشده است." }

        mutex.withLock {
            if (!initialized) {
                val app = context.applicationContext
                val modelDir = File(app.noBackupFilesDir, "morse-farsi/slimt-fa-en")
                if (!modelDir.exists() && !modelDir.mkdirs()) {
                    error("فضای ذخیره‌سازی برای آماده‌سازی مدل کافی نیست.")
                }

                val model = copyVerifiedAsset(app, modelDir, "model.faen.intgemm.alphas.bin")
                val vocab = copyVerifiedAsset(app, modelDir, "vocab.faen.spm")
                val shortlist = copyVerifiedAsset(app, modelDir, "lex.50.50.faen.s2t.bin")
                val nativeReady = try {
                    SlimtNative.nativeInitialize(model.absolutePath, vocab.absolutePath, shortlist.absolutePath)
                } catch (error: LinkageError) {
                    throw IllegalStateException(
                        "کتابخانهٔ ترجمهٔ ARMv7 بارگذاری نشد؛ نصب نسخهٔ ۳۲ بیتی سازگار را بررسی کنید.",
                        error
                    )
                }
                check(nativeReady) {
                    "راه‌اندازی موتور ترجمه آفلاین انجام نشد؛ فایل‌های مدل یا کتابخانهٔ ARMv7 معتبر نیستند."
                }
                initialized = true
            }

            val result = try {
                SlimtNative.nativeTranslate(text)?.trim()
            } catch (error: LinkageError) {
                throw IllegalStateException(
                    "ارتباط با کتابخانهٔ بومی ترجمه قطع شد؛ نسخهٔ برنامه یا کتابخانهٔ ARMv7 سازگار نیست.",
                    error
                )
            }
            check(!result.isNullOrEmpty()) { "موتور آفلاین پاسخی تولید نکرد." }
            result
        }
    }

    suspend fun translateEnglishToPersian(context: Context, source: String): String = withContext(Dispatchers.IO) {
        val text = source.trim()
        require(text.isNotEmpty()) { "متنی برای ترجمه وارد نشده است." }
        mutex.withLock {
            if (!reverseInitialized) {
                val app = context.applicationContext
                val modelDir = File(app.noBackupFilesDir, "morse-farsi/slimt-en-fa")
                if (!modelDir.exists() && !modelDir.mkdirs()) {
                    error("فضای ذخیره‌سازی برای آماده‌سازی مدل کافی نیست.")
                }
                val model = copyVerifiedAsset(
                    app, modelDir, "model.enfa.intgemm.alphas.bin", "en-fa",
                    reverseExpectedHashes["model.enfa.intgemm.alphas.bin"]
                )
                val vocab = copyVerifiedAsset(app, modelDir, "vocab.enfa.spm", "en-fa", null)
                val shortlist = copyVerifiedAsset(app, modelDir, "lex.50.50.enfa.s2t.bin", "en-fa", null)
                val nativeReady = try {
                    SlimtNative.nativeInitializeEnglishToPersian(model.absolutePath, vocab.absolutePath, shortlist.absolutePath)
                } catch (error: LinkageError) {
                    throw IllegalStateException("کتابخانهٔ ترجمهٔ معکوس ARMv7 بارگذاری نشد.", error)
                }
                check(nativeReady) { "راه‌اندازی موتور ترجمهٔ انگلیسی به فارسی انجام نشد." }
                reverseInitialized = true
            }
            val result = try {
                SlimtNative.nativeTranslateEnglishToPersian(text)?.trim()
            } catch (error: LinkageError) {
                throw IllegalStateException("ارتباط با موتور ترجمهٔ معکوس ARMv7 قطع شد.", error)
            }
            check(!result.isNullOrEmpty()) { "موتور آفلاین ترجمهٔ فارسی پاسخی تولید نکرد." }
            result
        }
    }

    private fun copyVerifiedAsset(
        context: Context,
        directory: File,
        name: String,
        assetFolder: String = "slimt-fa-en",
        expectedHash: String? = expectedHashes[name]
    ): File {
        val target = File(directory, name)
        if (target.isFile && sha256(target) == expectedHash) return target

        val temporary = File(directory, "$name.tmp")
        try {
            context.assets.open("$assetFolder/$name").use { input ->
                temporary.outputStream().buffered().use { output -> input.copyTo(output) }
            }
            check(temporary.isFile && temporary.length() > 0L) { "فایل مدل $name خالی است." }
            if (expectedHash != null) {
                check(sha256(temporary) == expectedHash) { "فایل مدل $name سالم نیست؛ هش SHA-256 مطابقت ندارد." }
            }
            if (target.exists() && !target.delete()) error("جایگزینی فایل مدل ممکن نشد: $name")
            check(temporary.renameTo(target)) { "ذخیره فایل مدل ممکن نشد: $name" }
            return target
        } finally {
            if (temporary.exists()) temporary.delete()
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
