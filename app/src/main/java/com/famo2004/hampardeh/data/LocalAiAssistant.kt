package com.famo2004.hampardeh.data

/** A small offline "DeepSeek-like" film assistant used in the AI tab when the website is unavailable. */
object LocalAiAssistant {
    private val genreKeywords: Map<String, List<String>> = mapOf(
        "اکشن" to listOf("action"), "action" to listOf("action"),
        "ماجراجویی" to listOf("adventure"), "adventure" to listOf("adventure"),
        "انیمیشن" to listOf("animation"), "animation" to listOf("animation"), "کارتون" to listOf("animation"),
        "کمدی" to listOf("comedy"), "خنده" to listOf("comedy"), "comedy" to listOf("comedy"),
        "جنایی" to listOf("crime"), "crime" to listOf("crime"),
        "مستند" to listOf("documentary"), "documentary" to listOf("documentary"),
        "درام" to listOf("drama"), "drama" to listOf("drama"),
        "خانوادگی" to listOf("family"), "خانواده" to listOf("family"), "family" to listOf("family"),
        "فانتزی" to listOf("fantasy"), "fantasy" to listOf("fantasy"),
        "ترسناک" to listOf("horror"), "horror" to listOf("horror"),
        "معمایی" to listOf("mystery"), "mystery" to listOf("mystery"),
        "عاشقانه" to listOf("romance"), "رمانتیک" to listOf("romance"), "romance" to listOf("romance"),
        "علمی تخیلی" to listOf("sci_fi"), "علمی-تخیلی" to listOf("sci_fi"), "scifi" to listOf("sci_fi"), "sci-fi" to listOf("sci_fi"), "sci_fi" to listOf("sci_fi"),
        "هیجان" to listOf("thriller"), "هیجان انگیز" to listOf("thriller"), "thriller" to listOf("thriller"),
        "جنگی" to listOf("war"), "war" to listOf("war"),
        "تاریخی" to listOf("history"), "history" to listOf("history"),
        "موسیقی" to listOf("music"), "music" to listOf("music"),
        "ورزشی" to listOf("sport"), "sport" to listOf("sport")
    )

    fun reply(input: String, lang: String, savedMy: Set<String>, savedPartner: Set<String>): String {
        val fa = lang == "fa"
        val q = input.trim()
        val lower = q.lowercase()
        if (q.isEmpty()) return if (fa) "سؤالت را بنویس تا فیلم پیشنهاد بدهم." else "Write your question and I will suggest a film."
        val greetingWords = listOf("سلام", "درود", "hi", "hello", "hey")
        if (greetingWords.any { lower == it || lower.startsWith("$it ") || lower.startsWith("$it،") || lower.startsWith("$it,") }) {
            return if (fa) "سلام! بگو چه حال‌وهوایی داری یا چه ژانری دوست داری تا از کاتالوگ داخلی فیلم پیشنهاد بدهم. مثلاً: «یک فیلم علمی-تخیلی و هیجان‌انگیز»."
            else "Hi! Tell me your mood or favourite genre and I will suggest films from the offline catalogue, e.g. \"a sci-fi thriller\"."
        }
        // A specific title from the catalogue?
        val mentioned = AiCatalog.movies.firstOrNull { m ->
            val t = m.title.lowercase()
            lower.contains(t) || t.split(":")[0].trim().length > 3 && lower.contains(t.split(":")[0].trim())
        }
        if (mentioned != null) {
            val similar = AiRecommender.recommend(mentioned.genres.toSet(), emptySet(), setOf(mentioned.id), null, 4)
            val head = if (fa) "«${mentioned.title}» (${mentioned.year}) — ${mentioned.descFa}"
            else "${mentioned.title} (${mentioned.year}) — ${mentioned.descEn}"
            val lines = similar.joinToString("\n") { (m, _) ->
                "• ${m.title} (${m.year}) — ${if (fa) m.descFa else m.descEn}"
            }
            val tail = if (lines.isBlank()) "" else if (fa) "\n\nاگر این را دوست داشتی، این‌ها را هم ببین:\n$lines" else "\n\nIf you liked it, try:\n$lines"
            return head + tail
        }
        val genres = LinkedHashSet<String>()
        for ((k, v) in genreKeywords) {
            if (lower.contains(k.lowercase())) genres.addAll(v)
        }
        val isSeries = lower.contains("سریال") || lower.contains("series") || lower.contains("show")
        val isMovie = lower.contains("فیلم") || lower.contains("movie") || lower.contains("film")
        val type = when {
            isSeries && !isMovie -> "series"
            isMovie && !isSeries -> "movie"
            else -> null
        }
        val useGenres = if (genres.isNotEmpty()) genres else {
            if (savedMy.isNotEmpty() || savedPartner.isNotEmpty()) {
                if (fa) return recommendText(savedMy, savedPartner, type, true, fa)
                else return recommendText(savedMy, savedPartner, type, true, fa)
            } else emptySet()
        }
        if (useGenres.isEmpty()) {
            return if (fa) "بگو چه ژانری دوست داری (اکشن، کمدی، ترسناک، علمی-تخیلی، عاشقانه، انیمیشن، معمایی، هیجان‌انگیز و...) و اینکه فیلم می‌خواهی یا سریال."
            else "Tell me a genre (action, comedy, horror, sci-fi, romance, animation, mystery, thriller...) and whether you want a movie or a series."
        }
        return recommendText(useGenres, savedPartner, type, genres.isEmpty(), fa)
    }

    private fun recommendText(
        myGenres: Set<String>,
        partnerGenres: Set<String>,
        type: String?,
        fromSaved: Boolean,
        fa: Boolean
    ): String {
        val recs = AiRecommender.recommend(myGenres, partnerGenres, emptySet(), type, 5)
        if (recs.isEmpty()) return if (fa) "برای این ترکیب چیزی در کاتالوگ پیدا نکردم؛ یک ژانر دیگر امتحان کن." else "Nothing matched that combination; try another genre."
        val intro = when {
            fa && fromSaved -> "بر اساس سلیقه‌های ذخیره‌شده‌ی تو و پارتنرت، این‌ها را پیشنهاد می‌دهم:"
            fa -> "این چند تا را پیشنهاد می‌دهم:"
            fromSaved -> "Based on your saved tastes, I suggest:"
            else -> "Here are some suggestions:"
        }
        val body = recs.joinToString("\n") { (m, _) ->
            val kind = if (m.type == "series") (if (fa) "سریال" else "series") else (if (fa) "فیلم" else "movie")
            "• ${m.title} (${m.year}) — $kind — ${if (fa) m.descFa else m.descEn}"
        }
        return "$intro\n$body"
    }
}
