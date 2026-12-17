package com.famo2004.hampardeh.ui.ai

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.famo2004.hampardeh.ui.TestTags
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.data.AiCatalog
import com.famo2004.hampardeh.data.AiRecommender
import com.famo2004.hampardeh.data.MovieRec
import com.famo2004.hampardeh.ui.components.GradientButton
import com.famo2004.hampardeh.ui.components.IconBadge
import com.famo2004.hampardeh.ui.components.SoftCard
import com.famo2004.hampardeh.ui.theme.BrandBlue
import com.famo2004.hampardeh.ui.theme.brandGradient
import org.json.JSONArray

private val GENRE_FA = mapOf(
    "action" to "اکشن", "adventure" to "ماجراجویی", "animation" to "انیمیشن", "comedy" to "کمدی",
    "crime" to "جنایی", "documentary" to "مستند", "drama" to "درام", "family" to "خانوادگی",
    "fantasy" to "فانتزی", "horror" to "ترسناک", "mystery" to "معمایی", "romance" to "عاشقانه",
    "sci_fi" to "علمی-تخیلی", "thriller" to "هیجان‌انگیز", "war" to "جنگی", "history" to "تاریخی",
    "music" to "موسیقی", "sport" to "ورزشی"
)

@Composable
fun AiScreen(lang: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val fa = lang == "fa"
    fun t(faText: String, enText: String) = if (fa) faText else enText
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE)
    }
    fun loadSet(key: String): Set<String> {
        val raw = prefs.getString(key, "") ?: ""
        return raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    var myGenres by remember { mutableStateOf(loadSet("ai_my_genres")) }
    var partnerGenres by remember { mutableStateOf(loadSet("ai_partner_genres")) }
    var likedText by remember { mutableStateOf(prefs.getString("ai_liked_text", "") ?: "") }
    var results by remember { mutableStateOf<List<Pair<MovieRec, Int>>>(emptyList()) }
    var searched by remember { mutableStateOf(false) }
    var openWeb by remember { mutableStateOf(false) }
    var webUrl by remember { mutableStateOf("https://chat.deepseek.com/") }

    fun saveGenres() {
        prefs.edit()
            .putString("ai_my_genres", myGenres.joinToString(","))
            .putString("ai_partner_genres", partnerGenres.joinToString(","))
            .putString("ai_liked_text", likedText)
            .apply()
    }

    fun runRecommend() {
        saveGenres()
        val likedTokens = likedText.lowercase().split(',', '\n').map { it.trim() }.filter { it.length >= 2 }
        val likedIds = AiCatalog.movies.filter { m ->
            likedTokens.any { tok -> m.title.lowercase().contains(tok) || tok.contains(m.title.lowercase()) }
        }.map { it.id }.toSet()
        results = AiRecommender.recommend(myGenres, partnerGenres, likedIds)
        searched = true
    }

    BackHandler(enabled = openWeb) { openWeb = false }

    if (openWeb) {
        Box(Modifier.fillMaxSize().background(Color(0xFF0B1024))) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF101528))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { openWeb = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = t("بستن", "Close"), tint = Color.White)
                    }
                    Text(
                        text = "DeepSeek",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { webUrl = "https://chat.deepseek.com/" }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = t("بازخوانی", "Reload"), tint = Color.White)
                    }
                }
                DeepSeekWebView(
                    url = webUrl,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag(TestTags.AI_SCREEN)
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.09f)
                    )
                )
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag(TestTags.AI_BACK)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = t("برگشت", "Back"))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = t("انتخاب فیلم با هوش مصنوعی", "Pick a film with AI"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = t("سلیقه‌ی تو و پارتنرت را بگو", "Tell us your and your partner's taste"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.AutoAwesome, BrandBlue)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = t("موتور پیشنهاد داخلی", "Built-in recommendation engine"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = t("بدون اینترنت کار می‌کند", "Works without internet"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(t("ژانرهای مورد علاقه‌ی من", "My favourite genres"), fontWeight = FontWeight.SemiBold)
                GenreChips(
                    selected = myGenres,
                    fa = fa,
                    onToggle = { g ->
                        myGenres = if (g in myGenres) myGenres - g else myGenres + g
                    }
                )
                Spacer(Modifier.height(10.dp))
                Text(t("ژانرهای مورد علاقه‌ی پارتنر", "Partner's favourite genres"), fontWeight = FontWeight.SemiBold)
                GenreChips(
                    selected = partnerGenres,
                    fa = fa,
                    onToggle = { g ->
                        partnerGenres = if (g in partnerGenres) partnerGenres - g else partnerGenres + g
                    }
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = likedText,
                    onValueChange = { likedText = it.take(300) },
                    label = { Text(t("فیلم‌هایی که قبلاً دوست داشتی", "Films you liked before")) },
                    placeholder = { Text(t("با ویرگول جدا کن: Inception, Friends", "Separate with commas: Inception, Friends")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                GradientButton(
                    text = t("پیشنهاد بده", "Recommend"),
                    onClick = { runRecommend() },
                    icon = Icons.Rounded.AutoAwesome,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.OpenInBrowser, MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = t("پرسش از دیپ‌سیک", "Ask DeepSeek"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = t(
                                "صفحه‌ی دیپ‌سیک داخل خود برنامه باز می‌شود؛ کپچا را خودت انجام بده.",
                                "DeepSeek opens inside the app; you solve the captcha yourself."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { openWeb = true },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(t("باز کردن chat.deepseek.com در مرورگر داخلی", "Open chat.deepseek.com in the in-app browser"))
                }
            }

            if (searched) {
                if (results.isEmpty()) {
                    SoftCard {
                        Text(
                            text = t(
                                "چند ژانر انتخاب کن تا پیشنهاد بدهیم.",
                                "Pick a few genres so we can suggest something."
                            ),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    Text(
                        text = t("پیشنهادها برای شما دو نفر", "Suggestions for you two"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    results.forEach { (movie, _) ->
                        RecCard(movie = movie, fa = fa)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun GenreChips(selected: Set<String>, fa: Boolean, onToggle: (String) -> Unit) {
    androidx.compose.foundation.layout.FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
    ) {
        for (g in AiCatalog.genres) {
            val isOn = g in selected
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                contentColor = if (isOn) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onToggle(g) }
            ) {
                Text(
                    text = if (fa) GENRE_FA[g] ?: g else g.replace('_', ' ').replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun RecCard(movie: MovieRec, fa: Boolean) {
    SoftCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.Movie, MaterialTheme.colorScheme.primary, size = 40.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = movie.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${movie.year} · ${if (movie.type == "series") (if (fa) "سریال" else "Series") else (if (fa) "فیلم" else "Movie")} · " +
                        movie.genres.joinToString(", ") { if (fa) GENRE_FA[it] ?: it else it.replace('_', ' ') },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (fa) movie.descFa else movie.descEn,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun DeepSeekWebView(url: String, modifier: Modifier = Modifier) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.databaseEnabled = true
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                settings.builtInZoomControls = true
                settings.displayZoomControls = false
                settings.mediaPlaybackRequiresUserGesture = false
                settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                CookieManager.getInstance().setAcceptCookie(true)
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: android.webkit.WebResourceRequest?): Boolean {
                        // Keep every navigation inside this in-app browser (never open an external browser).
                        return false
                    }
                }
                loadUrl(url)
                webViewRef = this
            }
        },
        update = { web ->
            if (web.url != url && url == "https://chat.deepseek.com/") {
                web.loadUrl(url)
            }
        }
    )
    DisposableEffect(Unit) {
        onDispose {
            runCatching { webViewRef?.stopLoading() }
            runCatching { webViewRef?.destroy() }
            webViewRef = null
        }
    }
}
