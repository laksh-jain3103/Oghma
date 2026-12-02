package com.reader.oghma.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TranslationFlowTest {
    @Test
    fun installedTargetTranslatesWithoutDownloadingEnglish() {
        val engine = FakeEngine()
        val states = mutableListOf<TranslationFlow.State>()
        TranslationFlow(engine, listOf("es"), null, "en", states::add).start("Hello")
        assertTrue(states.last() is TranslationFlow.State.Done)
        assertTrue(engine.downloads.isEmpty())
        assertEquals(1, engine.translations)
    }

    @Test
    fun missingPackWaitsForConsentAndCanBeDownloaded() {
        val engine = FakeEngine(emptySet())
        val states = mutableListOf<TranslationFlow.State>()
        val flow = TranslationFlow(engine, listOf("es"), null, "en", states::add)
        flow.start("Hello")
        assertEquals(listOf("es"), (states.last() as TranslationFlow.State.NeedsDownload).missing)
        assertEquals(0, engine.translations)

        flow.confirmDownload()
        assertEquals(listOf("es"), engine.downloads)
        assertTrue(states.last() is TranslationFlow.State.Done)
    }

    @Test
    fun failedModelCheckCanRetryWithoutStartingAHiddenDownload() {
        val engine = FakeEngine(null)
        val states = mutableListOf<TranslationFlow.State>()
        val flow = TranslationFlow(engine, listOf("es"), null, "en", states::add)
        flow.start("Hello")
        assertTrue(states.last() is TranslationFlow.State.Failed)
        assertEquals(0, engine.translations)
        assertTrue(engine.downloads.isEmpty())

        engine.packs = setOf("es")
        flow.retry()
        assertTrue(states.last() is TranslationFlow.State.Done)
    }

    @Test
    fun unknownSourceMatchingTargetCanBeCorrected() {
        val engine = FakeEngine(setOf("es")).apply { detected = null }
        val states = mutableListOf<TranslationFlow.State>()
        val flow = TranslationFlow(engine, listOf("en"), null, "en", states::add)
        flow.start("Hola")
        assertTrue(states.last() is TranslationFlow.State.SameLanguage)
        flow.changeSource("es")
        assertEquals("es", (states.last() as TranslationFlow.State.Done).source)
    }

    private class FakeEngine(var packs: Set<String>? = setOf("es")) : TranslationEngine {
        var detected: String? = "en"
        var translations = 0
        val downloads = mutableListOf<String>()

        override fun supportedLanguages() = listOf("en", "es")
        override fun detectLanguage(text: String, callback: (String?) -> Unit) = callback(detected)
        override fun downloadedLanguages(callback: (Set<String>?) -> Unit) = callback(packs)
        override fun download(language: String, callback: (Boolean, String?) -> Unit) {
            downloads.add(language)
            packs = packs.orEmpty() + language
            callback(true, null)
        }

        override fun delete(language: String, callback: (Boolean) -> Unit) = callback(true)

        override fun translate(text: String, source: String, target: String, callback: (String?, String?) -> Unit) {
            translations++
            callback("Translated", null)
        }
    }
}
