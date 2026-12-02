package com.reader.oghma.reader

import android.os.Handler
import android.os.Looper
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.languageid.LanguageIdentifier
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions

/**
 * Google ML Kit, running on the phone: translation between ~59 languages, with downloadable
 * language packs (about 30 MB each), plus automatic language detection.
 *
 * Once a pack is downloaded, translating needs no internet.
 */
class MlKitTranslationEngine : TranslationEngine {

    private val modelManager = RemoteModelManager.getInstance()

    private var identifier: LanguageIdentifier? = null


    override fun supportedLanguages(): List<String> = TranslateLanguage.getAllLanguages()


    private val mainHandler = Handler(Looper.getMainLooper())

    override fun detectLanguage(text: String, callback: (String?) -> Unit) {
        runTask(5_000, {
            val client = identifier ?: LanguageIdentification.getClient().also { identifier = it }
            client.identifyLanguage(text)
        }) { code, _ -> callback(code) }
    }

    override fun downloadedLanguages(callback: (Set<String>?) -> Unit) {
        runTask(8_000, { modelManager.getDownloadedModels(TranslateRemoteModel::class.java) }) { models, _ ->
            callback(models?.map { it.language }?.toSet())
        }
    }

    override fun download(language: String, callback: (Boolean, String?) -> Unit) {
        if (EasterEgg.blocks(language)) {
            callback(false, EasterEgg.MESSAGE)
            return
        }
        runTask(120_000, {
            val model = TranslateRemoteModel.Builder(language).build()
            modelManager.download(model, DownloadConditions.Builder().build())
        }) { _, error -> callback(error == null, error) }
    }

    override fun delete(language: String, callback: (Boolean) -> Unit) {
        runTask(12_000, {
            val model = TranslateRemoteModel.Builder(language).build()
            modelManager.deleteDownloadedModel(model)
        }) { _, error -> callback(error == null) }
    }

    override fun translate(
        text: String,
        source: String,
        target: String,
        callback: (String?, String?) -> Unit
    ) {
        val translator = try {
            val options = TranslatorOptions.Builder()
                .setSourceLanguage(source)
                .setTargetLanguage(target)
                .build()
            Translation.getClient(options)
        } catch (e: Exception) {
            callback(null, describe(e))
            return
        }

        // The flow checks and downloads packs before reaching this on-device operation.
        runTask(20_000, { translator.translate(text) }, translator::close, callback)
    }

    private fun <T> runTask(
        timeoutMs: Long,
        start: () -> Task<T>,
        release: () -> Unit = {},
        callback: (T?, String?) -> Unit
    ) {
        var completed = false
        val timeout = Runnable {
            if (!completed) {
                completed = true
                release()
                callback(null, "This took too long. Try again.")
            }
        }
        mainHandler.postDelayed(timeout, timeoutMs)

        fun finish(value: T?, error: String?) {
            if (completed) return
            completed = true
            mainHandler.removeCallbacks(timeout)
            release()
            callback(value, error)
        }

        try {
            start().addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    finish(task.result, null)
                } else {
                    finish(null, task.exception?.let(::describe) ?: "The operation was cancelled.")
                }
            }
        } catch (e: Exception) {
            finish(null, describe(e))
        }
    }


    override fun close() {

        try {
            identifier?.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        identifier = null
    }


    private fun describe(e: Exception): String =
        e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
}
