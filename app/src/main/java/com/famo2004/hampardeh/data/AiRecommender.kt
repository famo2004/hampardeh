package com.famo2004.hampardeh.data

/** A small offline catalogue used by the built-in recommendation engine (no internet needed). */
data class MovieRec(
    val id: Int,
    val title: String,
    val year: Int,
    val type: String, // "movie" or "series"
    val genres: List<String>,
    val descEn: String,
    val descFa: String
)

object AiCatalog {
    val genres: List<String> = listOf(
        "action", "adventure", "animation", "comedy", "crime", "documentary",
        "drama", "family", "fantasy", "horror", "mystery", "romance",
        "sci_fi", "thriller", "war", "history", "music", "sport"
    )

    val movies: List<MovieRec> = listOf(
        MovieRec(1, "Inception", 2010, "movie", listOf("sci_fi", "action", "thriller"), "A thief enters dreams to steal secrets.", "دزدی که وارد رویاها می‌شود تا رازها را بدزدد."),
        MovieRec(2, "Interstellar", 2014, "movie", listOf("sci_fi", "adventure", "drama"), "A team travels through a wormhole to save humanity.", "گروهی از میان کرم‌چاله می‌گذرند تا بشریت را نجات دهند."),
        MovieRec(3, "The Dark Knight", 2008, "movie", listOf("action", "crime", "drama", "thriller"), "Batman faces the Joker in Gotham.", "بتمن در گاتهام با جوکر روبه‌رو می‌شود."),
        MovieRec(4, "The Shawshank Redemption", 1994, "movie", listOf("drama", "crime"), "Hope and friendship inside a prison.", "امید و دوستی در زندان."),
        MovieRec(5, "Forrest Gump", 1994, "movie", listOf("drama", "romance", "comedy"), "A kind man witnesses decades of history.", "مردی مهربان دهه‌ها از تاریخ را می‌بیند."),
        MovieRec(6, "The Godfather", 1972, "movie", listOf("crime", "drama"), "The aging patriarch of a crime family.", "پدرسالار پیر یک خانواده‌ی مافیایی."),
        MovieRec(7, "Pulp Fiction", 1994, "movie", listOf("crime", "drama", "thriller"), "Interlocking stories of hitmen and gangsters.", "داستان‌های درهم‌تنیده‌ی آدمکش‌ها و گانگسترها."),
        MovieRec(8, "Fight Club", 1999, "movie", listOf("drama", "thriller"), "An insomniac forms an underground fight club.", "مردی بی‌خواب یک باشگاه مشت‌زنی زیرزمینی می‌سازد."),
        MovieRec(9, "Parasite", 2019, "movie", listOf("drama", "thriller", "comedy"), "A poor family infiltrates a rich household.", "خانواده‌ای فقیر در خانه‌ی خانواده‌ای ثروتمند نفوذ می‌کند."),
        MovieRec(10, "Spirited Away", 2001, "movie", listOf("animation", "fantasy", "adventure", "family"), "A girl enters a world of spirits.", "دختری وارد دنیای ارواح می‌شود."),
        MovieRec(11, "Your Name", 2016, "movie", listOf("animation", "romance", "fantasy", "drama"), "Two teenagers swap bodies and search for each other.", "دو نوجوان بدن‌هایشان را جابه‌جا می‌کنند و هم را می‌جویند."),
        MovieRec(12, "Toy Story", 1995, "movie", listOf("animation", "family", "comedy", "adventure"), "Toys come alive when humans are away.", "اسباب‌بازی‌ها وقتی آدم‌ها نیستند جان می‌گیرند."),
        MovieRec(13, "The Lion King", 1994, "movie", listOf("animation", "family", "drama", "music"), "A lion cub learns to take his place.", "شیربچه‌ای یاد می‌گیرد جایگاهش را پیدا کند."),
        MovieRec(14, "Gladiator", 2000, "movie", listOf("action", "drama", "history"), "A Roman general fights for revenge.", "سرداری رومی برای انتقام می‌جنگد."),
        MovieRec(15, "Titanic", 1997, "movie", listOf("romance", "drama", "history"), "Love on the doomed ocean liner.", "عشقی روی کشتی اقیانوس‌پیمای محکوم به غرق."),
        MovieRec(16, "The Matrix", 1999, "movie", listOf("sci_fi", "action", "adventure"), "A hacker discovers a simulated reality.", "هکری واقعیت شبیه‌سازی‌شده را کشف می‌کند."),
        MovieRec(17, "Avengers: Endgame", 2019, "movie", listOf("action", "adventure", "sci_fi", "fantasy"), "Heroes unite to undo a cosmic disaster.", "قهرمانان متحد می‌شوند تا فاجعه‌ای کیهانی را برگردانند."),
        MovieRec(18, "Harry Potter and the Sorcerer's Stone", 2001, "movie", listOf("fantasy", "family", "adventure"), "A boy discovers he is a wizard.", "پسری می‌فهمد که جادوگر است."),
        MovieRec(19, "The Lord of the Rings: The Fellowship of the Ring", 2001, "movie", listOf("fantasy", "adventure", "action", "drama"), "A fellowship sets out to destroy a ring.", "گروهی برای نابودی یک حلقه راه می‌افتند."),
        MovieRec(20, "Mad Max: Fury Road", 2015, "movie", listOf("action", "adventure", "sci_fi"), "A high-speed chase across a wasteland.", "تعقیب‌وگریزی پرسرعت در سرزمینی بایر."),
        MovieRec(21, "John Wick", 2014, "movie", listOf("action", "crime", "thriller"), "A retired hitman returns for revenge.", "آدمکش بازنشسته برای انتقام برمی‌گردد."),
        MovieRec(22, "Oppenheimer", 2023, "movie", listOf("drama", "history", "war"), "The scientist who built the atomic bomb.", "دانشمندی که بمب اتم را ساخت."),
        MovieRec(23, "Dune", 2021, "movie", listOf("sci_fi", "adventure", "drama"), "A young heir fights for a desert planet.", "وارثی جوان برای سیاره‌ای بیابانی می‌جنگد."),
        MovieRec(24, "Everything Everywhere All at Once", 2022, "movie", listOf("sci_fi", "comedy", "action", "drama"), "A woman battles across the multiverse.", "زنی در چندجهانی می‌جنگد."),
        MovieRec(25, "Coco", 2017, "movie", listOf("animation", "family", "fantasy", "music"), "A boy visits the Land of the Dead.", "پسری به سرزمین مردگان می‌رود."),
        MovieRec(26, "Up", 2009, "movie", listOf("animation", "family", "adventure", "comedy"), "An old man flies his house with balloons.", "پیرمردی خانه‌اش را با بادکنک به آسمان می‌برد."),
        MovieRec(27, "The Grand Budapest Hotel", 2014, "movie", listOf("comedy", "crime", "drama"), "A quirky concierge and a stolen painting.", "سرپیشخدمتی عجیب و یک نقاشی دزدیده‌شده."),
        MovieRec(28, "La La Land", 2016, "movie", listOf("romance", "music", "comedy", "drama"), "A jazz pianist and an aspiring actress in LA.", "پیانیست جاز و بازیگری نوپا در لس‌آنجلس."),
        MovieRec(29, "Whiplash", 2014, "movie", listOf("drama", "music"), "A drummer pushes himself against a harsh teacher.", "درامری که با استادی سخت‌گیر روبه‌رو می‌شود."),
        MovieRec(30, "The Silence of the Lambs", 1991, "movie", listOf("horror", "thriller", "crime", "mystery"), "An FBI trainee seeks help from a killer.", "کارآموز اف‌بی‌آی از یک قاتل کمک می‌خواهد."),
        MovieRec(31, "Get Out", 2017, "movie", listOf("horror", "thriller", "mystery"), "A weekend visit turns into a nightmare.", "دیدار آخر هفته به کابوس تبدیل می‌شود."),
        MovieRec(32, "Knives Out", 2019, "movie", listOf("mystery", "comedy", "crime", "drama"), "A detective investigates a wealthy family.", "کارآگاهی درباره‌ی یک خانواده‌ی ثروتمند تحقیق می‌کند."),
        MovieRec(33, "The Truman Show", 1998, "movie", listOf("comedy", "drama", "sci_fi"), "A man discovers his life is a TV show.", "مردی می‌فهمد زندگی‌اش یک برنامه‌ی تلویزیونی است."),
        MovieRec(34, "Spider-Man: Into the Spider-Verse", 2018, "movie", listOf("animation", "action", "adventure", "family"), "Teen heroes from different universes team up.", "قهرمانان نوجوان از جهان‌های مختلف متحد می‌شوند."),
        MovieRec(35, "Black Panther", 2018, "movie", listOf("action", "adventure", "sci_fi"), "The king of a hidden advanced nation.", "پادشاه کشوری پیشرفته و پنهان."),
        MovieRec(36, "The Wolf of Wall Street", 2013, "movie", listOf("comedy", "crime", "drama", "history"), "The rise and fall of a stockbroker.", "اوج و سقوط یک کارگزار بورس."),
        MovieRec(37, "Jurassic Park", 1993, "movie", listOf("adventure", "sci_fi", "thriller"), "Dinosaurs run wild in a theme park.", "دایناسورها در یک پارک تفریحی رها می‌شوند."),
        MovieRec(38, "Back to the Future", 1985, "movie", listOf("sci_fi", "adventure", "comedy"), "A teen travels to 1955 in a time machine.", "نوجوانی با ماشین زمان به سال ۱۹۵۵ می‌رود."),
        MovieRec(39, "The Pursuit of Happyness", 2006, "movie", listOf("drama", "family", "history"), "A father fights homelessness for his son.", "پدری برای پسرش با بی‌خانگی می‌جنگد."),
        MovieRec(40, "Slumdog Millionaire", 2008, "movie", listOf("drama", "romance", "thriller"), "A boy from the slums wins a quiz show.", "پسری از حلبی‌آباد در مسابقه‌ی تلویزیونی برنده می‌شود."),
        MovieRec(41, "Breaking Bad", 2008, "series", listOf("crime", "drama", "thriller"), "A chemistry teacher turns to making drugs.", "معلم شیمی به ساخت مواد مخدر روی می‌آورد."),
        MovieRec(42, "Stranger Things", 2016, "series", listOf("sci_fi", "horror", "drama", "mystery"), "Kids face monsters in a small town.", "بچه‌ها در شهر کوچکی با هیولاها روبه‌رو می‌شوند."),
        MovieRec(43, "Game of Thrones", 2011, "series", listOf("fantasy", "drama", "action", "adventure"), "Noble families fight for the Iron Throne.", "خانواده‌های اشرافی برای تخت آهنین می‌جنگند."),
        MovieRec(44, "The Office", 2005, "series", listOf("comedy", "drama"), "Everyday life at a paper company.", "زندگی روزمره در یک شرکت کاغذ."),
        MovieRec(45, "Friends", 1994, "series", listOf("comedy", "romance", "drama"), "Six friends navigate life in New York.", "شش دوست زندگی در نیویورک را می‌گذرانند."),
        MovieRec(46, "Sherlock", 2010, "series", listOf("mystery", "crime", "drama", "thriller"), "A modern Sherlock solves London crimes.", "شرلوک مدرن جنایت‌های لندن را حل می‌کند."),
        MovieRec(47, "The Mandalorian", 2019, "series", listOf("sci_fi", "action", "adventure", "fantasy"), "A bounty hunter protects a small alien.", "شکارچی جایزه‌بگیر از یک موجود کوچک محافظت می‌کند."),
        MovieRec(48, "Dark", 2017, "series", listOf("sci_fi", "thriller", "mystery", "drama"), "A missing child unravels time travel secrets.", "کودکی گم‌شده رازهای سفر در زمان را باز می‌کند."),
        MovieRec(49, "Chernobyl", 2019, "series", listOf("drama", "history", "thriller"), "The 1986 nuclear disaster and its cost.", "فاجعه‌ی هسته‌ای ۱۹۸۶ و بهای آن."),
        MovieRec(50, "Money Heist", 2017, "series", listOf("crime", "thriller", "action", "drama"), "A mastermind plans a royal mint heist.", "مغزی متفکر سرقت از ضرابخانه را طراحی می‌کند."),
        MovieRec(51, "Squid Game", 2021, "series", listOf("thriller", "drama", "action"), "Debt-ridden players compete in deadly games.", "بازیکنان بدهکار در بازی‌های مرگبار رقابت می‌کنند."),
        MovieRec(52, "The Queen's Gambit", 2020, "series", listOf("drama", "history"), "A chess prodigy rises in the 1960s.", "نابغه‌ی شطرنج در دهه‌ی ۱۹۶۰ بالا می‌آید."),
        MovieRec(53, "Planet Earth II", 2016, "series", listOf("documentary", "family"), "Wildlife across the planet in stunning detail.", "حیات وحش سیاره با جزئیات خیره‌کننده."),
        MovieRec(54, "Our Planet", 2019, "series", listOf("documentary", "family"), "The beauty and fragility of nature.", "زیبایی و شکنندگی طبیعت."),
        MovieRec(55, "Lion", 2016, "movie", listOf("drama", "family", "history"), "A lost boy finds his way home decades later.", "پسری گم‌شده دهه‌ها بعد راه خانه را پیدا می‌کند."),
        MovieRec(56, "Rocky", 1976, "movie", listOf("drama", "sport"), "A small-time boxer gets a title shot.", "بوکسور گمنامی شانس قهرمانی پیدا می‌کند."),
        MovieRec(57, "Ford v Ferrari", 2019, "movie", listOf("drama", "sport", "history", "action"), "Engineers race to win Le Mans.", "مهندسان برای بردن در لمانز مسابقه می‌دهند."),
        MovieRec(58, "Saving Private Ryan", 1998, "movie", listOf("war", "drama", "history", "action"), "Soldiers search for a missing paratrooper.", "سربازان به دنبال چتربازی گم‌شده می‌گردند."),
        MovieRec(59, "1917", 2019, "movie", listOf("war", "drama", "history"), "Two soldiers deliver a vital message.", "دو سرباز پیامی حیاتی را می‌رسانند."),
        MovieRec(60, "The Secret Life of Pets", 2016, "movie", listOf("animation", "comedy", "family"), "Pets' adventures when owners leave.", "ماجراهای حیوانات خانگی وقتی صاحبانشان نیستند.")
    )
}

object AiRecommender {
    /**
     * Suggests films/series from [AiCatalog] matching both people's favourite genres,
     * with extra weight for genres both chose and for the user's liked titles.
     */
    fun recommend(
        myGenres: Set<String>,
        partnerGenres: Set<String>,
        likedIds: Set<Int>,
        type: String? = null,
        limit: Int = 12
    ): List<Pair<MovieRec, Int>> {
        val likedGenres = AiCatalog.movies.filter { it.id in likedIds }.flatMap { it.genres }.toSet()
        val scored = ArrayList<Pair<MovieRec, Int>>()
        for (m in AiCatalog.movies) {
            if (m.id in likedIds) continue
            if (type != null && m.type != type) continue
            var score = 0
            for (g in m.genres) {
                if (g in myGenres) score += 3
                if (g in partnerGenres) score += 3
                if (g in myGenres && g in partnerGenres) score += 2
                if (g in likedGenres) score += 1
            }
            if (score > 0) scored.add(m to score)
        }
        return scored.sortedWith(
            compareByDescending<Pair<MovieRec, Int>> { it.second }
                .thenByDescending { it.first.year }
                .thenBy { it.first.id }
        ).take(limit)
    }
}
