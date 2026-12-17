package com.famo2004.hampardeh.ui.ai

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.data.AiCatalog
import com.famo2004.hampardeh.data.AiRecommender
import com.famo2004.hampardeh.data.LocalAiAssistant
import com.famo2004.hampardeh.data.MovieRec
import com.famo2004.hampardeh.ui.TestTags
import com.famo2004.hampardeh.ui.components.GradientButton
import com.famo2004.hampardeh.ui.components.IconBadge
import com.famo2004.hampardeh.ui.components.SoftCard
import com.famo2004.hampardeh.ui.theme.BrandBlue

private val GENRE_FA = mapOf(
    "action" to "اکشن", "adventure" to "ماجراجویی", "animation" to "انیمیشن", "comedy" to "کمدی",
    "crime" to "جنایی", "documentary" to "مستند", "drama" to "درام", "family" to "خانوادگی",
    "fantasy" to "فانتزی", "horror" to "ترسناک", "mystery" to "معمایی", "romance" to "عاشقانه",
    "sci_fi" to "علمی-تخیلی", "thriller" to "هیجان‌انگیز", "war" to "جنگی", "history" to "تاریخی",
    "music" to "موسیقی", "sport" to "ورزشی"
)

private data class AiChatTurn(val text: String, val mine: Boolean)

@OptIn(ExperimentalLayoutApi::class)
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
    var section by remember { mutableStateOf(0) }
    var openWeb by remember { mutableStateOf(false) }
    var webError by remember { mutableStateOf(false) }
    var webLoading by remember { mutableStateOf(true) }
    val webRef = remember { arrayOfNulls<WebView>(1) }

    var chatInput by remember { mutableStateOf("") }
    var chat by remember {
        mutableStateOf(
            listOf(
                AiChatTurn(
                    if (fa) "سلام! من دستیار فیلم WMT هستم (شبیه‌سازی داخلی دیپ‌سیک). بگو چه ژانری دوست داری یا اسم یک فیلم را بنویس تا پیشنهاد بدهم."
                    else "Hi! I am the offline WMT film assistant (a local DeepSeek-like simulation). Tell me a genre or a film title.",
                    mine = false
                )
            )
        )
    }
    val listState = rememberLazyListState()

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

    val sendChat: (String) -> Unit = { raw ->
        val text = raw.trim()
        if (text.isNotEmpty()) {
            val answer = LocalAiAssistant.reply(text, lang, myGenres, partnerGenres)
            chat = chat + AiChatTurn(text, true) + AiChatTurn(answer, false)
            chatInput = ""
        }
    }

    BackHandler(enabled = openWeb) {
        val wv = webRef[0]
        if (wv != null && wv.canGoBack()) wv.goBack() else openWeb = false
    }

    if (openWeb) {
        Box(Modifier.fillMaxSize().background(Color(0xFF0B1024)).imePadding()) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF101528))
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { openWeb = false }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = t("برگشت", "Back"), tint = Color.White)
                    }
                    Text(
                        text = "DeepSeek",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(onClick = {
                        webError = false
                        webLoading = true
                        webRef[0]?.reload()
                    }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = t("بازخوانی", "Reload"), tint = Color.White)
                    }
                }
                if (webLoading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    DeepSeekWebView(
                        url = "https://chat.deepseek.com/",
                        webRef = webRef,
                        onLoading = { webLoading = it },
                        onError = { webError = it },
                        modifier = Modifier.fillMaxSize()
                    )
                    if (webError) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp,
                            modifier = Modifier.align(Alignment.Center).padding(18.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = t(
                                        "صفحه‌ی دیپ‌سیک در مرورگر داخلی باز نشد. می‌توانی دوباره تلاش کنی یا از دستیار شبیه‌سازی‌شده‌ی داخلی استفاده کنی.",
                                        "DeepSeek did not load in the in-app browser. Try again or use the built-in simulated assistant."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = {
                                        webError = false
                                        webLoading = true
                                        webRef[0]?.reload()
                                    }) { Text(t("تلاش دوباره", "Retry")) }
                                    GradientButton(
                                        text = t("دستیار داخلی", "Local assistant"),
                                        onClick = {
                                            openWeb = false
                                            section = 1
                                        },
                                        icon = Icons.Rounded.AutoAwesome
                                    )
                                }
                            }
                        }
                    }
                }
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
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag(TestTags.AI_BACK)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = t("برگشت", "Back"))
            }
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = t("انتخاب فیلم با هوش مصنوعی", "Pick a film with AI"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = t("سلیقه‌ی تو و پارتنرت را بگو", "Tell us your and your partner's taste"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionTab(
                text = t("پیشنهاد فیلم", "Film picker"),
                selected = section == 0,
                onClick = { section = 0 },
                modifier = Modifier.weight(1f)
            )
            SectionTab(
                text = t("چت با دستیار", "Assistant chat"),
                selected = section == 1,
                onClick = { section = 1 },
                modifier = Modifier.weight(1f)
            )
        }

        if (section == 0) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SoftCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.AutoAwesome, BrandBlue, size = 40.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = t("موتور پیشنهاد داخلی", "Built-in recommendation engine"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = t("بدون اینترنت کار می‌کند", "Works without internet"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(t("ژانرهای مورد علاقه‌ی من", "My favourite genres"), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    GenreChips(
                        selected = myGenres,
                        fa = fa,
                        onToggle = { g ->
                            myGenres = if (g in myGenres) myGenres - g else myGenres + g
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(t("ژانرهای مورد علاقه‌ی پارتنر", "Partner's favourite genres"), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    GenreChips(
                        selected = partnerGenres,
                        fa = fa,
                        onToggle = { g ->
                            partnerGenres = if (g in partnerGenres) partnerGenres - g else partnerGenres + g
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = likedText,
                        onValueChange = { likedText = it.take(300) },
                        label = { Text(t("فیلم‌هایی که قبلاً دوست داشتی", "Films you liked before"), maxLines = 2) },
                        placeholder = { Text(t("با ویرگول جدا کن: Inception, Friends", "Separate with commas: Inception, Friends")) },
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    GradientButton(
                        text = t("پیشنهاد بده", "Recommend"),
                        onClick = { runRecommend() },
                        icon = Icons.Rounded.AutoAwesome,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                SoftCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.OpenInBrowser, MaterialTheme.colorScheme.secondary, size = 40.dp)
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
                        onClick = {
                            webError = false
                            webLoading = true
                            openWeb = true
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = t("باز کردن دیپ‌سیک در مرورگر داخلی", "Open DeepSeek in the in-app browser"),
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f, fill = false)
                        )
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
                Spacer(Modifier.height(12.dp))
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item { Spacer(Modifier.height(4.dp)) }
                    items(chat) { turn ->
                        ChatBubble(turn)
                    }
                    item { Spacer(Modifier.height(4.dp)) }
                }
                LaunchedEffect(chat.size) {
                    if (chat.isNotEmpty()) {
                        runCatching { listState.animateScrollToItem(chat.size) }
                    }
                }
                val quickPrompts = listOf(
                    t("یک فیلم علمی-تخیلی و هیجان‌انگیز", "A sci-fi thriller"),
                    t("سریال کمدی", "A comedy series"),
                    t("فیلم خانوادگی", "A family movie"),
                    t("شبیه Inception", "Like Inception")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    quickPrompts.forEach { p ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { sendChat(p) }
                        ) {
                            Text(
                                text = p,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .navigationBarsPadding(),
                    verticalAlignment = Alignment.Bottom
                ) {
                    OutlinedTextField(
                        value = chatInput,
                        onValueChange = { chatInput = it.take(500) },
                        placeholder = { Text(t("سؤالت را بنویس...", "Write your question...")) },
                        shape = RoundedCornerShape(16.dp),
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { sendChat(chatInput) }),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    IconButton(
                        onClick = { sendChat(chatInput) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = t("ارسال", "Send"),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTab(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        modifier = modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun ChatBubble(turn: AiChatTurn) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (turn.mine) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (turn.mine) 16.dp else 4.dp,
                bottomEnd = if (turn.mine) 4.dp else 16.dp
            ),
            color = if (turn.mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            contentColor = if (turn.mine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            tonalElevation = if (turn.mine) 0.dp else 2.dp,
            modifier = Modifier.fillMaxWidth(0.88f)
        ) {
            Text(
                text = turn.text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GenreChips(selected: Set<String>, fa: Boolean, onToggle: (String) -> Unit) {
    FlowRow(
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
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun RecCard(movie: MovieRec, fa: Boolean) {
    SoftCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.Movie, MaterialTheme.colorScheme.primary, size = 38.dp)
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
private fun DeepSeekWebView(
    url: String,
    webRef: Array<WebView?>,
    onLoading: (Boolean) -> Unit,
    onError: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.databaseEnabled = true
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                settings.setSupportZoom(true)
                settings.builtInZoomControls = true
                settings.displayZoomControls = false
                settings.mediaPlaybackRequiresUserGesture = false
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                settings.setSupportMultipleWindows(false)
                settings.cacheMode = WebSettings.LOAD_DEFAULT
                CookieManager.getInstance().setAcceptCookie(true)
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        val u = request?.url?.toString().orEmpty()
                        // Keep http/https inside the in-app WebView; never jump to an external browser.
                        return !(u.startsWith("http://") || u.startsWith("https://"))
                    }

                    override fun onPageFinished(view: WebView?, pageUrl: String?) {
                        onLoading(false)
                    }

                    override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                        if (request?.isForMainFrame == true) {
                            onLoading(false)
                            onError(true)
                        }
                    }
                }
                webRef[0] = this
                loadUrl(url)
            }
        }
    )
    DisposableEffect(Unit) {
        onDispose {
            runCatching { webRef[0]?.stopLoading() }
            runCatching { webRef[0]?.destroy() }
            webRef[0] = null
        }
    }
}
