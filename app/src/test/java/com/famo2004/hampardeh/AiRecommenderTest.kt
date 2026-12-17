package com.famo2004.hampardeh

import com.famo2004.hampardeh.data.AiCatalog
import com.famo2004.hampardeh.data.LocalAiAssistant
import com.famo2004.hampardeh.data.AiRecommender
import com.famo2004.hampardeh.util.AppLanguages
import com.famo2004.hampardeh.util.SyncPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiRecommenderTest {
    @Test
    fun recommendsSharedGenresAndSkipsLiked() {
        val recs = AiRecommender.recommend(
            myGenres = setOf("sci_fi", "action"),
            partnerGenres = setOf("sci_fi", "thriller"),
            likedIds = setOf(1)
        )
        assertTrue(recs.isNotEmpty())
        assertFalse(recs.any { it.first.id == 1 })
        assertTrue(recs.first().second >= 6)
    }

    @Test
    fun catalogueHasUniqueIdsAndGenres() {
        val ids = AiCatalog.movies.map { it.id }
        assertTrue(ids.size == ids.toSet().size)
        assertTrue(AiCatalog.movies.all { m -> m.genres.all { it in AiCatalog.genres } })
    }

    @Test
    fun fasterSyncPolicyKeepsTightDrift() {
        assertTrue(SyncPolicy.TICK_MS <= 1000)
        assertTrue(SyncPolicy.shouldCorrectDrift(1500L, 1000L, playing = true, lan = false, playbackReady = true, msSinceLastRemoteSeek = 3000L))
        assertFalse(SyncPolicy.shouldCorrectDrift(1100L, 1000L, playing = true, lan = false, playbackReady = true, msSinceLastRemoteSeek = 3000L))
    }

    @Test
    fun localAssistantSuggestsByGenreAndTitle() {
        val r1 = LocalAiAssistant.reply("یک فیلم ترسناک و معمایی می‌خواهم", "fa", emptySet(), emptySet())
        assertTrue(r1.contains("پیشنهاد"))
        val r2 = LocalAiAssistant.reply("شبیه Inception", "fa", emptySet(), emptySet())
        assertTrue(r2.contains("Inception"))
        val r3 = LocalAiAssistant.reply("hello", "en", emptySet(), emptySet())
        assertTrue(r3.contains("Hi"))
    }

    @Test
    fun languagesIncludeMainWorldLanguages() {
        val codes = AppLanguages.list.map { it.code }.toSet()
        assertTrue(codes.containsAll(setOf("fa", "en", "ar", "tr", "ru", "de", "fr", "es", "zh", "hi", "ur")))
        assertTrue(AppLanguages.isRtl("fa") && AppLanguages.isRtl("ar") && !AppLanguages.isRtl("en"))
    }
}
