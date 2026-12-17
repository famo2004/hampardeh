package com.famo2004.hampardeh.util

/** Selectable UI languages. Translations live in res/values-<code>/strings.xml; missing strings fall back to English. */
data class AppLanguage(val code: String, val nativeName: String, val englishName: String, val rtl: Boolean = false)

object AppLanguages {
    val list: List<AppLanguage> = listOf(
        AppLanguage("fa", "فارسی", "Persian", rtl = true),
        AppLanguage("en", "English", "English"),
        AppLanguage("ar", "العربية", "Arabic", rtl = true),
        AppLanguage("tr", "Türkçe", "Turkish"),
        AppLanguage("ru", "Русский", "Russian"),
        AppLanguage("de", "Deutsch", "German"),
        AppLanguage("fr", "Français", "French"),
        AppLanguage("es", "Español", "Spanish"),
        AppLanguage("pt", "Português", "Portuguese"),
        AppLanguage("it", "Italiano", "Italian"),
        AppLanguage("zh", "中文", "Chinese"),
        AppLanguage("ja", "日本語", "Japanese"),
        AppLanguage("ko", "한국어", "Korean"),
        AppLanguage("hi", "हिन्दी", "Hindi"),
        AppLanguage("ur", "اردو", "Urdu", rtl = true),
        AppLanguage("id", "Bahasa Indonesia", "Indonesian"),
        AppLanguage("ms", "Bahasa Melayu", "Malay"),
        AppLanguage("nl", "Nederlands", "Dutch"),
        AppLanguage("pl", "Polski", "Polish"),
        AppLanguage("uk", "Українська", "Ukrainian"),
        AppLanguage("sv", "Svenska", "Swedish"),
        AppLanguage("ro", "Română", "Romanian"),
        AppLanguage("el", "Ελληνικά", "Greek"),
        AppLanguage("he", "עברית", "Hebrew", rtl = true),
        AppLanguage("th", "ไทย", "Thai"),
        AppLanguage("vi", "Tiếng Việt", "Vietnamese"),
        AppLanguage("az", "Azərbaycanca", "Azerbaijani"),
        AppLanguage("tg", "Тоҷикӣ", "Tajik"),
        AppLanguage("ps", "پښتو", "Pashto", rtl = true),
        AppLanguage("ku", "Kurdî", "Kurdish"),
        AppLanguage("bn", "বাংলা", "Bengali"),
        AppLanguage("ta", "தமிழ்", "Tamil"),
        AppLanguage("sw", "Kiswahili", "Swahili")
    )

    fun byCode(code: String): AppLanguage =
        list.firstOrNull { it.code == code } ?: list.first()

    fun isRtl(code: String): Boolean = byCode(code).rtl
}
