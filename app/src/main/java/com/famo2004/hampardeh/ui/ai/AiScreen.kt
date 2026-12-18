package com.famo2004.hampardeh.ui.ai

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.data.AiCatalog
import com.famo2004.hampardeh.data.AiRecommender
import com.famo2004.hampardeh.data.MovieRec
import com.famo2004.hampardeh.data.PosterAssets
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiScreen(lang: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val fa = lang == "fa"
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences("hampardeh_prefs", android.content.Context.MODE_PRIVATE)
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

    BackHandler { onBack() }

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
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag(TestTags.AI_BACK)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.tab_watch))
            }
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = stringResource(R.string.home_ai_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.home_ai_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.Movie, BrandBlue, size = 40.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.home_ai_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.home_ai_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (fa) "ژانرهای مورد علاقه‌ی من" else "My favourite genres",
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyMedium
                )
                GenreChips(selected = myGenres, fa = fa, onToggle = { g -> myGenres = if (g in myGenres) myGenres - g else myGenres + g })
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (fa) "ژانرهای مورد علاقه‌ی پارتنر" else "Partner's favourite genres",
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyMedium
                )
                GenreChips(selected = partnerGenres, fa = fa, onToggle = { g -> partnerGenres = if (g in partnerGenres) partnerGenres - g else partnerGenres + g })
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = likedText,
                    onValueChange = { likedText = it.take(300) },
                    label = { Text(if (fa) "فیلم‌هایی که قبلاً دوست داشتی" else "Films you liked before", maxLines = 2) },
                    placeholder = { Text("Inception, Friends") },
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                GradientButton(
                    text = if (fa) "پیشنهاد بده" else "Recommend",
                    onClick = { runRecommend() },
                    icon = Icons.Rounded.AutoAwesome,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (searched) {
                if (results.isEmpty()) {
                    SoftCard {
                        Text(
                            text = if (fa) "چند ژانر انتخاب کن تا پیشنهاد بدهیم." else "Pick a few genres so we can suggest something.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    Text(
                        text = if (fa) "پیشنهادها برای شما دو نفر" else "Suggestions for you two",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    results.forEach { (movie, _) -> RecCard(movie = movie, fa = fa) }
                }
            }
            Spacer(Modifier.height(12.dp))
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
                modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { onToggle(g) }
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
            Image(
                painter = painterResource(PosterAssets.posterRes(movie.id)),
                contentDescription = movie.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.width(78.dp).height(117.dp).clip(RoundedCornerShape(12.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = movie.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${movie.year} · ${if (movie.type == "series") (if (fa) "سریال" else "Series") else (if (fa) "فیلم" else "Movie")}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = movie.genres.joinToString("، ") { if (fa) GENRE_FA[it] ?: it else it.replace('_', ' ') },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (fa) movie.descFa else movie.descEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
