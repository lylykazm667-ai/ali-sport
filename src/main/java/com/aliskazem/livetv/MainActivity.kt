package com.aliskazem.livetv

import android.Manifest
import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Rational
import android.view.Gravity
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

private const val REMOTE_CHANNELS_JSON_URL =
    "https://raw.githubusercontent.com/lylykazm667-ai/ali-sport/refs/heads/main/channels.json"
private const val REMOTE_UPDATE_URL =
    "https://raw.githubusercontent.com/lylykazm667-ai/ali-sport/main/update.json"
private const val CHANNELS_CACHE_PREFS = "alikazem_channels_cache"
private const val CHANNELS_CACHE_KEY = "channels_json_v2"

enum class CategoryId {
    BEIN, ALWAN, ALKASS, ABUDHABI, ALRABIAA, THMANYAH, SPORTS_MIX
}

enum class PlayerScaleMode(val labelAr: String, val labelEn: String) {
    STRETCH("تمديد", "Stretch"),
    FIT_16_9("16:9", "16:9")
}

data class RemoteMediaItem(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val image: String = "",
    val url: String = "",
    val category: String = "",
    val categoryImage: String = ""
)

data class RemoteMediaSections(
    val highlights: List<RemoteMediaItem> = emptyList(),
    val series: List<RemoteMediaItem> = emptyList(),
    val movies: List<RemoteMediaItem> = emptyList(),
    val games: List<RemoteMediaItem> = emptyList()
)

suspend fun fetchSectionList(jsonUrl: String): List<RemoteMediaItem> =
    withContext(Dispatchers.IO) {
        try {
            val connection = (URL(jsonUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Cache-Control", "no-cache")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            connection.disconnect()
            val arr = JSONArray(body)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        RemoteMediaItem(
                            id = obj.optString("id"),
                            title = obj.optString("title"),
                            subtitle = obj.optString("subtitle"),
                            image = obj.optString("image"),
                            url = obj.optString("url"),
                            category = obj.optString("category"),
                            categoryImage = obj.optString("categoryImage")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

suspend fun fetchAllRemoteMedia(): RemoteMediaSections =
    kotlinx.coroutines.coroutineScope {
        val h = async {
            fetchSectionList("https://raw.githubusercontent.com/lylykazm667-ai/ali-sport/main/highlights.json")
        }
        val s = async {
            fetchSectionList("https://raw.githubusercontent.com/lylykazm667-ai/ali-sport/main/series.json")
        }
        val m = async {
            fetchSectionList("https://raw.githubusercontent.com/lylykazm667-ai/ali-sport/main/movies.json")
        }
        val g = async {
            fetchSectionList("https://raw.githubusercontent.com/lylykazm667-ai/ali-sport/main/games.json")
        }
        RemoteMediaSections(
            highlights = h.await(),
            series = s.await(),
            movies = m.await(),
            games = g.await()
        )
    }

@Composable
private fun SeriesEpisodesDialog(
    series: RemoteMediaEntry,
    onSelectEpisode: (episode: EpisodeEntry, seriesTitle: String) -> Unit,
    onDownloadEpisode: (episode: EpisodeEntry, series: RemoteMediaEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val appTheme = LocalAppTheme.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.84f)
                .clip(RoundedCornerShape(20.dp))
                .background(appTheme.panel)
                .border(1.5.dp, appTheme.border, RoundedCornerShape(20.dp))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = series.title,
                    color = TextWhite,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = TextWhite)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(series.episodes, key = { "${it.episode}_${it.url}" }) { ep ->
                    val epImg = ep.image.ifBlank { series.image }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onDismiss()
                                onSelectEpisode(ep, series.title)
                            },
                        color = appTheme.tile,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, appTheme.border)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                            ) {
                                if (epImg.isNotBlank()) {
                                    RemoteCrestBadge(
                                        crestUrl = epImg,
                                        fallbackLabel = ep.title,
                                        modifier = Modifier.fillMaxSize(),
                                        fillPoster = true
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp)
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.65f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = appTheme.accent)
                                }
                            }
                            Text(
                                text = ep.title,
                                color = TextWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                            )
                            if (ep.url.isNotBlank()) {
                                Surface(
                                    modifier = Modifier
                                        .padding(bottom = 8.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onDownloadEpisode(ep, series) },
                                    color = appTheme.accent.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, appTheme.accent)
                                ) {
                                    Text(
                                        text = "⬇",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RemoteMediaTabScreen(
    items: List<RemoteMediaCategory>,
    emptyTitle: String,
    emptySubtitle: String,
    selectedCategoryId: String?,
    onSelectCategory: (String?) -> Unit,
    onItemClick: (RemoteMediaEntry) -> Unit,
    onDownloadClick: (RemoteMediaEntry) -> Unit = {},
    onDownloadEpisode: (RemoteMediaEntry) -> Unit = onDownloadClick,
    searchQuery: String = "",
    isLoading: Boolean = false
) {
    val nonEmptyCategories = remember(items) {
        items.filter { it.items.isNotEmpty() }
    }
    var selectedSeriesForEpisodes by remember { mutableStateOf<RemoteMediaEntry?>(null) }
    if (nonEmptyCategories.isEmpty()) {
        val appTheme = LocalAppTheme.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(color = appTheme.accent)
            } else {
                Surface(
                    color = appTheme.panel,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, appTheme.border)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = emptyTitle,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = emptySubtitle,
                            color = Color(0xFF9FB2D4),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        return
    }

    val currentCategory = nonEmptyCategories.firstOrNull { it.id == selectedCategoryId }
    BackHandler(enabled = currentCategory != null) {
        onSelectCategory(null)
    }
    val trimmedQuery = searchQuery.trim()
    val visibleCategoryItems = remember(currentCategory, trimmedQuery) {
        val baseItems = currentCategory?.items.orEmpty()
        if (trimmedQuery.isEmpty()) baseItems
        else baseItems.filter { matchesEntryExact(it, trimmedQuery) }
    }
    if (currentCategory == null) {
        val appTheme = LocalAppTheme.current
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 84.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(nonEmptyCategories, key = { it.id }) { category ->
                val catTitle = category.title.trim().ifBlank { emptyTitle }
                val catImage = category.logo.trim().ifBlank {
                    category.items.firstOrNull { it.image.isNotBlank() }?.image.orEmpty()
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectCategory(category.id) },
                    color = appTheme.panel,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, appTheme.border)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(105.dp)
                                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (catImage.isNotBlank()) {
                                RemoteCrestBadge(
                                    crestUrl = catImage,
                                    fallbackLabel = catTitle,
                                    modifier = Modifier.fillMaxSize(),
                                    fillPoster = false
                                )
                            } else {
                                Text(
                                    text = catTitle.take(2),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = catTitle,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5f.sp,
                            lineHeight = 12.sp,
                            maxLines = 3,
                            softWrap = true,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp, vertical = 4.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${category.items.size}",
                            color = Color(0xFFFFB2D4),
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    } else {
        val appTheme = LocalAppTheme.current
        val categoryItems = currentCategory.items
        val currentCategoryName = currentCategory.title.trim().ifBlank { emptyTitle }
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                color = appTheme.panel,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, appTheme.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = appTheme.tileInner,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "${categoryItems.size}",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Text(
                        text = currentCategoryName,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectCategory(null) },
                        color = appTheme.tileInner,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "الأقسام ←",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 84.dp)
            ) {
                items(visibleCategoryItems, key = { it.id.ifBlank { it.title + it.url } }) { item ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                if (item.episodes.isNotEmpty()) {
                                    selectedSeriesForEpisodes = item
                                } else {
                                    onItemClick(item)
                                }
                            },
                        color = appTheme.panel,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, appTheme.border)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val isSummaryCard = currentCategoryName.contains("ملخص", ignoreCase = true) ||
                                item.title.contains("ضد", ignoreCase = true)

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (isSummaryCard) 96.dp else 120.dp)
                                    .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (item.image.isNotBlank()) {
                                    RemoteCrestBadge(
                                        crestUrl = item.image,
                                        fallbackLabel = item.title,
                                        modifier = Modifier.fillMaxSize(),
                                        fillPoster = true
                                    )
                                } else {
                                    Text(
                                        text = item.title.take(2),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = item.title,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                lineHeight = 14.sp,
                                maxLines = 2,
                                softWrap = true,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp)
                            )
                            if (item.subtitle.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.subtitle,
                                    color = Color(0xFFFFB2D4),
                                    fontSize = 11.sp,
                                    maxLines = 2
                                )
                            }
                            val isSeriesWithEpisodes = item.episodes.isNotEmpty()
                            val downloadableUrl = if (isSeriesWithEpisodes) "" else item.url.trim()
                            if (downloadableUrl.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    modifier = Modifier
                                        .padding(bottom = 8.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onDownloadClick(item.copy(url = downloadableUrl)) },
                                    color = appTheme.accent.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, appTheme.accent)
                                ) {
                                    Text(
                                        text = "⬇",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    selectedSeriesForEpisodes?.let { seriesItem ->
        SeriesEpisodesDialog(
            series = seriesItem,
            onSelectEpisode = { ep, seriesTitle ->
                val episodeEntry = RemoteMediaEntry(
                    id = "${seriesItem.id}_ep_${ep.episode}",
                    title = "$seriesTitle - ${ep.title}",
                    subtitle = seriesTitle,
                    badge = "EP ${ep.episode}",
                    image = seriesItem.image,
                    url = ep.url,
                    landscape = seriesItem.landscape
                )
                selectedSeriesForEpisodes = null
                onItemClick(episodeEntry)
            },
            onDownloadEpisode = { ep, series ->
                val episodeDownloadItem = RemoteMediaEntry(
                    id = "${series.id}_ep_${ep.episode}",
                    title = "${series.title} - ${ep.title}",
                    subtitle = series.title,
                    badge = "EP ${ep.episode}",
                    image = series.image,
                    url = ep.url,
                    landscape = series.landscape
                )
                onDownloadEpisode(episodeDownloadItem)
            },
            onDismiss = { selectedSeriesForEpisodes = null }
        )
    }
}

fun RemoteMediaEntry.toChannelItem(defaultBadge: String): ChannelItem {
    val safeId = id.ifBlank { "media_${title.hashCode()}_${url.hashCode()}" }
    val safeName = title.ifBlank { subtitle.ifBlank { "Media" } }
    val resolvedBadge = badge.trim().ifBlank { defaultBadge }
    return ChannelItem(
        id = safeId,
        name = safeName,
        url = url.trim(),
        backupUrl = null,
        servers = emptyList(),
        logoAssetName = "",
        logoUrl = image.ifBlank { null },
        badgeText = resolvedBadge,
        badgeBg = Color(0xFF1565C0),
        badgeTextColor = Color.White
    )
}

data class StreamServerOption(
    val url: String,
    val active: Boolean = true
)

data class ChannelItem(
    val id: String,
    val name: String,
    val url: String,
    val backupUrl: String? = null,
    val servers: List<StreamServerOption> = emptyList(),
    val logoAssetName: String,
    val logoUrl: String? = null,
    val badgeText: String,
    val badgeBg: Color,
    val badgeTextColor: Color = Color.White
) {
    fun effectiveServers(): List<StreamServerOption> {
        if (servers.isNotEmpty()) return servers
        val list = mutableListOf(StreamServerOption(url = url, active = true))
        if (!backupUrl.isNullOrBlank()) {
            list.add(StreamServerOption(url = backupUrl, active = true))
        }
        return list
    }
}

data class CategoryItem(
    val id: CategoryId,
    val name: String,
    val logoAssetName: String,
    val logoUrl: String? = null,
    val badgeText: String,
    val badgeBg: Color,
    val badgeTextColor: Color = Color.White,
    val channels: List<ChannelItem>
)

data class EpisodeEntry(
    val episode: Int = 0,
    val title: String = "",
    val url: String = "",
    val image: String = ""
)

data class RemoteMediaEntry(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val badge: String = "",
    val image: String = "",
    val url: String = "",
    val landscape: Boolean = true,
    val episodes: List<EpisodeEntry> = emptyList()
)

data class RemoteMediaCategory(
    val id: String = "",
    val title: String = "",
    val logo: String = "",
    val items: List<RemoteMediaEntry> = emptyList()
)

data class AllRemoteMediaData(
    val highlights: List<RemoteMediaCategory> = emptyList(),
    val series: List<RemoteMediaCategory> = emptyList(),
    val movies: List<RemoteMediaCategory> = emptyList(),
    val games: List<RemoteMediaCategory> = emptyList()
)

data class BottomAdConfig(
    val enabled: Boolean = true,
    val title: String = "مساحة إعلانية متاحة",
    val subtitle: String = "للتواصل وطلب إعلان أسبوعي داخل التطبيق",
    val bannerUri: String? = null,
    val targetUrl: String? = "https://t.me/Alikazem200",
    val placeholderTitle: String = "مساحة إعلانية متاحة",
    val placeholderSubtitle: String = "للتواصل وطلب إعلان أسبوعي داخل التطبيق"
)

data class RemoteConfigData(
    val categories: List<CategoryItem>,
    val bottomAd: BottomAdConfig = BottomAdConfig(),
    val extraStreamPatterns: List<String> = emptyList(),
    val customStreamReferer: String? = null,
    val customStreamOrigin: String? = null
)

data class SocialAccountItem(
    val id: String,
    val title: String,
    val url: String,
    val logoAssetName: String,
    val logoUrl: String? = null,
    val fallbackGlyph: String,
    val badgeBg: Color,
    val badgeTextColor: Color = Color.White
)

enum class AppThemeColor(val id: String, val accent: Color, val panel: Color, val border: Color) {
    SKY("sky", Color(0xFF0EA5E9), Color(0xFF0A1633), Color(0xFF1E3A6E)),
    EMERALD("emerald", Color(0xFF10B981), Color(0xFF08221A), Color(0xFF14532D)),
    GOLD("gold", Color(0xFFE5A910), Color(0xFF221A06), Color(0xFF6B4E08)),
    CRIMSON("crimson", Color(0xFFEF4444), Color(0xFF240B10), Color(0xFF6E1D2B)),
    PURPLE("purple", Color(0xFFA855F7), Color(0xFF180C2B), Color(0xFF4C1D95));

    companion object {
        fun fromId(id: String?): AppThemeColor =
            entries.firstOrNull { it.id == id } ?: SKY
    }
}

data class AppThemeStyle(
    val accent: Color,
    val accentSoft: Color,
    val surfaceTint: Color,
    val borderTint: Color
)

fun themeStyleFor(theme: AppThemeColor): AppThemeStyle = when (theme) {
    AppThemeColor.SKY -> AppThemeStyle(
        accent = AppThemeColor.SKY.accent,
        accentSoft = Color(0xFF38BDF8),
        surfaceTint = Color.Transparent,
        borderTint = Color.Transparent
    )
    AppThemeColor.EMERALD -> AppThemeStyle(
        accent = Color(0xFF10B981),
        accentSoft = Color(0xFF34D399),
        surfaceTint = Color(0x1410B981),
        borderTint = Color(0x3810B981)
    )
    AppThemeColor.GOLD -> AppThemeStyle(
        accent = Color(0xFFE5A910),
        accentSoft = Color(0xFFFBBF24),
        surfaceTint = Color(0x14E5A910),
        borderTint = Color(0x38E5A910)
    )
    AppThemeColor.CRIMSON -> AppThemeStyle(
        accent = Color(0xFFEF4444),
        accentSoft = Color(0xFFF87171),
        surfaceTint = Color(0x14EF4444),
        borderTint = Color(0x38EF4444)
    )
    AppThemeColor.PURPLE -> AppThemeStyle(
        accent = Color(0xFFA855F7),
        accentSoft = Color(0xFFC084FC),
        surfaceTint = Color(0x14A855F7),
        borderTint = Color(0x38A855F7)
    )
}

data class AppDynamicTheme(
    val color: AppThemeColor = AppThemeColor.SKY,
    val accent: Color = SkyAccent,
    val accentSoft: Color = SkyAccentSoft,
    val panel: Color = PanelBg,
    val tile: Color = TileBg,
    val tileInner: Color = TileInnerBg,
    val border: Color = BorderGreen,
    val surfaceTint: Color = Color.Transparent
)

val LocalAppTheme = staticCompositionLocalOf { AppDynamicTheme() }

fun buildDynamicTheme(theme: AppThemeColor): AppDynamicTheme {
    val style = themeStyleFor(theme)
    return AppDynamicTheme(
        color = theme,
        accent = style.accent,
        accentSoft = style.accentSoft,
        panel = theme.panel,
        tile = Color(0xFF060E22).copy(alpha = 0.92f).compositeOver(style.surfaceTint),
        tileInner = Color(0xFF040917),
        border = theme.border,
        surfaceTint = style.surfaceTint
    )
}

data class DownloadedMediaItem(
    val id: String,
    val title: String,
    val type: String, // "ملخص" | "مسلسل" | "فيلم"
    val url: String,
    val image: String = "",
    val downloadId: Long = -1L,
    val localUri: String? = null,
    val addedAt: Long = System.currentTimeMillis()
)

object AppSettingsStore {
    private const val PREFS_NAME = "alikazem_settings_v1"
    private const val KEY_IS_ARABIC = "is_arabic"
    private const val KEY_THEME_ID = "theme_id"
    private const val KEY_DOWNLOADS = "downloads_json"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isArabic(context: Context): Boolean = prefs(context).getBoolean(KEY_IS_ARABIC, true)
    fun saveArabic(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_IS_ARABIC, value).apply()

    fun themeColor(context: Context): AppThemeColor =
        AppThemeColor.fromId(prefs(context).getString(KEY_THEME_ID, AppThemeColor.SKY.id))

    fun saveThemeColor(context: Context, theme: AppThemeColor) =
        prefs(context).edit().putString(KEY_THEME_ID, theme.id).apply()

    fun loadDownloads(context: Context): List<DownloadedMediaItem> {
        val raw = prefs(context).getString(KEY_DOWNLOADS, "[]").orEmpty()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        DownloadedMediaItem(
                            id = o.optString("id"),
                            title = o.optString("title"),
                            type = o.optString("type"),
                            url = o.optString("url"),
                            image = o.optString("image"),
                            downloadId = o.optLong("downloadId", -1L),
                            localUri = o.optString("localUri", "").ifBlank { null },
                            addedAt = o.optLong("addedAt", 0L)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveDownloads(context: Context, list: List<DownloadedMediaItem>) {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("type", item.type)
                put("url", item.url)
                put("image", item.image)
                put("downloadId", item.downloadId)
                put("localUri", item.localUri ?: "")
                put("addedAt", item.addedAt)
            })
        }
        prefs(context).edit().putString(KEY_DOWNLOADS, arr.toString()).apply()
    }
}

private fun triggerMediaDownload(
    context: Context,
    item: RemoteMediaEntry,
    typeLabel: String,
    currentDownloads: List<DownloadedMediaItem>,
    onUpdated: (List<DownloadedMediaItem>) -> Unit
) {
    val targetUrl = item.url.ifBlank { item.episodes.firstOrNull()?.url.orEmpty() }
    if (targetUrl.isBlank()) return

    val existing = currentDownloads.firstOrNull {
        it.id == item.id || (it.url.isNotBlank() && it.url == targetUrl)
    }

    val mediaItem = DownloadedMediaItem(
        id = existing?.id ?: item.id.ifBlank { "${typeLabel}_${item.title.hashCode()}" },
        title = item.title.ifBlank { item.subtitle.ifBlank { typeLabel } },
        type = typeLabel,
        url = targetUrl,
        image = item.image,
        downloadId = existing?.downloadId ?: -1L,
        localUri = existing?.localUri
    )

    val mergedList = listOf(mediaItem) + currentDownloads.filterNot { it.id == mediaItem.id }
    AppSettingsStore.saveDownloads(context, mergedList)
    onUpdated(mergedList)

    UnifiedDownloadHub.startOrResume(
        context = context,
        item = mediaItem,
        autoResume = false,
        onListUpdated = onUpdated
    )
}

private val ScreenBg = Color(0xFF050B1C)
private val PanelBg = Color(0xFF0A1633)
private val TileBg = Color(0xFF081229)
private val TileInnerBg = Color(0xFF040917)
private val BorderGreen = Color(0xFF1E3A6E)
private val ActiveGreen = Color(0xFFE5A910)
private val LiveRed = Color(0xFFEF4444)
private val TextWhite = Color(0xFFF3F6F4)
private val TextMuted = Color(0xFF93A8CC)
private val SkyAccent = Color(0xFF0EA5E9)
private val SkyAccentSoft = Color(0xFF38BDF8)

private val SOCIAL_ACCOUNTS = listOf(
    SocialAccountItem(
        id = "tiktok",
        title = "TikTok",
        url = "https://www.tiktok.com/@ali.kazem70",
        logoAssetName = "tiktok",
        fallbackGlyph = "♪",
        badgeBg = Color(0xFF0A140F),
        badgeTextColor = Color.White
    ),
    SocialAccountItem(
        id = "telegram",
        title = "Telegram",
        url = "https://t.me/Alikazem200",
        logoAssetName = "telegram",
        fallbackGlyph = "✈",
        badgeBg = Color(0xFF1D9BF0),
        badgeTextColor = Color.White
    ),
    SocialAccountItem(
        id = "store",
        title = "Ali Store",
        url = "https://alikazem2077-dev.github.io/ali-store/",
        logoAssetName = "a9754",
        fallbackGlyph = "🛒",
        badgeBg = Color(0xFF1E88E5),
        badgeTextColor = Color.White
    )
)

private fun applyScreenOrientationForMode(activity: Activity?, isLandscapeStream: Boolean) {
    val target = if (isLandscapeStream) {
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    } else {
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
    }
    if (activity != null && activity.requestedOrientation != target) {
        activity.requestedOrientation = target
    }
}

private fun openCastSettings(context: Context, activity: Activity?) {
    val candidateIntents = listOf(
        Intent("android.settings.CAST_SETTINGS").apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) },
        Intent(Settings.ACTION_DISPLAY_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    )
    for (intent in candidateIntents) {
        try {
            activity?.startActivity(intent) ?: context.startActivity(intent)
            return
        } catch (_: Exception) {
        }
    }
}

@Composable
private fun TvCastMarkIcon(
    tint: Color = TextWhite,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = minOf(w, h) * 0.11f
        val originX = w * 0.16f
        val originY = h * 0.84f

        drawArc(
            color = tint,
            startAngle = -90f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = androidx.compose.ui.geometry.Offset(
                x = originX - w * 0.68f,
                y = originY - h * 0.68f
            ),
            size = androidx.compose.ui.geometry.Size(
                width = w * 1.36f,
                height = h * 1.36f
            ),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )

        drawArc(
            color = tint,
            startAngle = -90f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = androidx.compose.ui.geometry.Offset(
                x = originX - w * 0.42f,
                y = originY - h * 0.42f
            ),
            size = androidx.compose.ui.geometry.Size(
                width = w * 0.84f,
                height = h * 0.84f
            ),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )

        drawCircle(
            color = tint,
            radius = stroke * 0.72f,
            center = androidx.compose.ui.geometry.Offset(originX, originY)
        )
    }
}

@Composable
private fun CastGuideDialog(
    isArabic: Boolean,
    onOpenCastSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        val dialogTheme = LocalAppTheme.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(PanelBg)
                .border(1.5.dp, BorderGreen, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isArabic) "ربط التطبيق بالتلفاز" else "Connect to TV",
                    color = dialogTheme.accent,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(dialogTheme.tileInner)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        tint = TextWhite,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Text(
                text = if (isArabic) {
                    "1. تأكد أن الهاتف والتلفاز متصلان بنفس شبكة Wi-Fi.\n" +
                        "2. فعّل خيار Smart View أو العرض اللاسلكي / Cast من الهاتف.\n" +
                        "3. اختر اسم التلفاز من القائمة وشغّل القناة داخل التطبيق."
                } else {
                    "1. Make sure your phone and TV are on the same Wi-Fi network.\n" +
                        "2. Enable Smart View or Screen Cast on your phone.\n" +
                        "3. Select your TV from the list and play any channel."
                },
                color = TextWhite,
                fontSize = 13.sp,
                lineHeight = 20.sp
            )

            Button(
                onClick = {
                    onDismiss()
                    onOpenCastSettings()
                },
                colors = ButtonDefaults.buttonColors(containerColor = dialogTheme.accent),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (isArabic) "فتح إعدادات العرض على الشاشة" else "Open Cast Settings",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun resolveCategoryId(raw: String, index: Int): CategoryId {
    return when (raw.trim().uppercase(Locale.ROOT)) {
        "BEIN" -> CategoryId.BEIN
        "ALWAN" -> CategoryId.ALWAN
        "ALKASS" -> CategoryId.ALKASS
        "ABUDHABI" -> CategoryId.ABUDHABI
        "THMANYAH" -> CategoryId.THMANYAH
        "ALRABIAA" -> CategoryId.ALRABIAA
        else -> CategoryId.entries.getOrElse(index) { CategoryId.BEIN }
    }
}

private fun parseChannelServers(
    item: JSONObject,
    primaryUrl: String,
    backupUrl: String?,
    fallbackServers: List<StreamServerOption>
): List<StreamServerOption> {
    val srvArr = item.optJSONArray("servers")
    if (srvArr != null && srvArr.length() > 0) {
        val list = mutableListOf<StreamServerOption>()
        for (k in 0 until srvArr.length()) {
            val sObj = srvArr.optJSONObject(k)
            if (sObj != null) {
                val sUrl = sObj.optString("url", "").trim()
                if (sUrl.isBlank()) continue
                val isActive = sObj.optBoolean("active", true) && !sObj.optBoolean("hiddenRandom", false)
                list.add(StreamServerOption(url = sUrl, active = isActive))
            } else {
                val sUrl = srvArr.optString(k, "").trim()
                if (sUrl.isNotBlank()) {
                    list.add(StreamServerOption(url = sUrl, active = true))
                }
            }
        }
        if (list.isNotEmpty()) return list
    }

    if (fallbackServers.isNotEmpty()) return fallbackServers

    val built = mutableListOf(StreamServerOption(url = primaryUrl, active = true))
    if (!backupUrl.isNullOrBlank()) {
        built.add(StreamServerOption(url = backupUrl, active = true))
    }
    return built
}

private fun parseBottomAdConfig(obj: JSONObject?): BottomAdConfig {
    if (obj == null) return BottomAdConfig()
    val rawUri = obj.optString("bannerUri", "").trim()
        .ifBlank { obj.optString("bannerUrl", "").trim() }
        .takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }

    return BottomAdConfig(
        enabled = obj.optBoolean("enabled", false),
        title = obj.optString("title", "").trim(),
        subtitle = obj.optString("subtitle", "").trim(),
        bannerUri = rawUri,
        targetUrl = obj.optString("targetUrl", "").trim().takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) },
        placeholderTitle = obj.optString("placeholderTitle", "متابعة المباريات والبث المباشر").trim()
            .ifBlank { "متابعة المباريات والبث المباشر" },
        placeholderSubtitle = obj.optString("placeholderSubtitle", "نتائج لحظية وجداول ترتيب لكل عشاق الرياضة").trim()
            .ifBlank { "نتائج لحظية وجداول ترتيب لكل عشاق الرياضة" }
    )
}

private fun parseRemoteConfigJson(jsonText: String, fallbackCategories: List<CategoryItem>): RemoteConfigData {
    return try {
        val root = JSONObject(jsonText)
        val bottomAd = parseBottomAdConfig(root.optJSONObject("bottomAd"))
        val streamRulesObj = root.optJSONObject("remoteStreamRules")
        val extraStreamPatterns = mutableListOf<String>()
        val patternsArr = streamRulesObj?.optJSONArray("extraPatterns")
        if (patternsArr != null) {
            for (idx in 0 until patternsArr.length()) {
                val p = patternsArr.optString(idx, "").trim()
                if (p.isNotEmpty() && !p.equals("null", ignoreCase = true)) {
                    extraStreamPatterns.add(p)
                }
            }
        }
        val customStreamReferer = streamRulesObj?.optString("referer", "")?.trim()
            ?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
        val customStreamOrigin = streamRulesObj?.optString("origin", "")?.trim()
            ?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }

        val catsArr = root.optJSONArray("categories")
        if (catsArr == null) {
            return RemoteConfigData(
                categories = fallbackCategories,
                bottomAd = bottomAd,
                extraStreamPatterns = extraStreamPatterns,
                customStreamReferer = customStreamReferer,
                customStreamOrigin = customStreamOrigin
            )
        }

        val fallbackById = fallbackCategories.associateBy { it.id }
        val result = mutableListOf<CategoryItem>()

        for (i in 0 until catsArr.length()) {
            val cObj = catsArr.optJSONObject(i) ?: continue
            val catId = resolveCategoryId(cObj.optString("id", ""), i)
            val fallbackCat = fallbackById[catId]
            val catLogoUrl = cObj.optString("logoUrl", "").trim()
                .takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                ?: fallbackCat?.logoUrl
            val chArr = cObj.optJSONArray("channels") ?: JSONArray()
            val channels = mutableListOf<ChannelItem>()

            for (j in 0 until chArr.length()) {
                val item = chArr.optJSONObject(j) ?: continue
                val fallbackCh = fallbackCat?.channels?.getOrNull(j)
                val url = item.optString("url", "").trim().ifBlank { fallbackCh?.url.orEmpty() }
                if (url.isBlank()) continue
                val backupRaw = item.optString("backupUrl", "").trim()
                val backup = when {
                    backupRaw.equals("null", ignoreCase = true) -> null
                    backupRaw.isNotBlank() -> backupRaw
                    else -> fallbackCh?.backupUrl
                }
                val chLogoUrl = item.optString("logoUrl", "").trim()
                    .takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                val parsedServers = parseChannelServers(
                    item = item,
                    primaryUrl = url,
                    backupUrl = backup,
                    fallbackServers = fallbackCh?.servers.orEmpty()
                )

                channels.add(
                    ChannelItem(
                        id = item.optString("id", "").trim().ifBlank { "${catId.name.lowercase(Locale.ROOT)}_${j + 1}" },
                        name = item.optString("name", "").trim().ifBlank { fallbackCh?.name ?: "قناة ${j + 1}" },
                        url = url,
                        backupUrl = backup,
                        servers = parsedServers,
                        logoAssetName = item.optString("logoAssetName", "").trim().ifBlank {
                            fallbackCh?.logoAssetName ?: (fallbackCat?.logoAssetName ?: "bein")
                        },
                        logoUrl = chLogoUrl ?: fallbackCh?.logoUrl,
                        badgeText = item.optString("badgeText", "").trim().ifBlank {
                            fallbackCh?.badgeText ?: item.optString("name", "LIVE")
                        },
                        badgeBg = fallbackCh?.badgeBg ?: (fallbackCat?.badgeBg ?: PanelBg),
                        badgeTextColor = fallbackCh?.badgeTextColor ?: (fallbackCat?.badgeTextColor ?: Color.White)
                    )
                )
            }

            if (channels.isNotEmpty()) {
                result.add(
                    CategoryItem(
                        id = catId,
                        name = cObj.optString("name", "").trim().ifBlank { fallbackCat?.name ?: catId.name },
                        logoAssetName = cObj.optString("logoAssetName", "").trim().ifBlank {
                            fallbackCat?.logoAssetName ?: "bein"
                        },
                        logoUrl = catLogoUrl,
                        badgeText = cObj.optString("badgeText", "").trim().ifBlank {
                            fallbackCat?.badgeText ?: catId.name
                        },
                        badgeBg = fallbackCat?.badgeBg ?: PanelBg,
                        badgeTextColor = fallbackCat?.badgeTextColor ?: Color.White,
                        channels = channels
                    )
                )
            }
        }

        RemoteConfigData(
            categories = if (result.isNotEmpty()) result else fallbackCategories,
            bottomAd = bottomAd,
            extraStreamPatterns = extraStreamPatterns,
            customStreamReferer = customStreamReferer,
            customStreamOrigin = customStreamOrigin
        )
    } catch (_: Exception) {
        RemoteConfigData(
            categories = fallbackCategories,
            bottomAd = BottomAdConfig()
        )
    }
}

private fun saveCachedString(context: Context, key: String, value: String) {
    val prefs = context.getSharedPreferences(CHANNELS_CACHE_PREFS, Context.MODE_PRIVATE)
    prefs.edit().putString(key, value).apply()
}

private fun loadCachedString(context: Context, key: String): String? {
    val prefs = context.getSharedPreferences(CHANNELS_CACHE_PREFS, Context.MODE_PRIVATE)
    return prefs.getString(key, null)
}

private fun saveCachedChannelsJson(context: Context, jsonText: String) {
    saveCachedString(context, CHANNELS_CACHE_KEY, jsonText)
}

private fun loadCachedChannelsJson(context: Context): String? {
    return loadCachedString(context, CHANNELS_CACHE_KEY)
}

private fun httpGetJson(urlString: String, headers: Map<String, String> = emptyMap()): String? {
    var connection: HttpURLConnection? = null
    return try {
        val url = URL(urlString)
        connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            useCaches = false
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        if (connection.responseCode in 200..299) {
            connection.inputStream.bufferedReader().use { it.readText() }
        } else {
            null
        }
    } catch (_: Exception) {
        null
    } finally {
        connection?.disconnect()
    }
}

private suspend fun fetchRemoteConfig(
    context: Context,
    remoteUrl: String,
    fallbackCategories: List<CategoryItem>
): RemoteConfigData {
    if (remoteUrl.isBlank()) {
        val cached = loadCachedChannelsJson(context)
        return if (!cached.isNullOrBlank()) {
            parseRemoteConfigJson(cached, fallbackCategories)
        } else {
            RemoteConfigData(categories = fallbackCategories)
        }
    }
    return withContext(Dispatchers.IO) {
        val urlWithCacheBust = if (remoteUrl.contains("?")) {
            "$remoteUrl&_t=${System.currentTimeMillis()}"
        } else {
            "$remoteUrl?_t=${System.currentTimeMillis()}"
        }
        val body = httpGetJson(urlWithCacheBust, mapOf("User-Agent" to "Mozilla/5.0"))
        if (!body.isNullOrBlank()) {
            val parsed = parseRemoteConfigJson(body, fallbackCategories)
            saveCachedChannelsJson(context, body)
            parsed
        } else {
            val cached = loadCachedChannelsJson(context)
            if (!cached.isNullOrBlank()) {
                parseRemoteConfigJson(cached, fallbackCategories)
            } else {
                RemoteConfigData(categories = fallbackCategories)
            }
        }
    }
}

private object CrestMemoryCache {
    private val cache = mutableMapOf<String, Bitmap>()

    @Synchronized
    fun get(url: String): Bitmap? = cache[url]

    @Synchronized
    fun put(url: String, bitmap: Bitmap) {
        if (cache.size > 350) {
            cache.clear()
        }
        cache[url] = bitmap
    }
}

private suspend fun fetchBitmapFromUrl(urlString: String): Bitmap? {
    if (urlString.isBlank()) return null
    CrestMemoryCache.get(urlString)?.let { return it }
    return withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val url = URL(urlString)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7000
                readTimeout = 7000
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            if (conn.responseCode in 200..299) {
                val bmp = conn.inputStream.use { BitmapFactory.decodeStream(it) }
                if (bmp != null) {
                    CrestMemoryCache.put(urlString, bmp)
                }
                bmp
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}

private object PlaybackProgressStore {
    private const val PREFS_NAME = "alikazem_watch_progress_v1"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveProgress(context: Context, key: String, positionMs: Long, durationMs: Long) {
        if (key.isBlank() || positionMs < 5_000L) return
        val editor = prefs(context).edit()
        if (durationMs > 0L && positionMs >= (durationMs * 0.95).toLong()) {
            editor.remove("pos_$key").remove("dur_$key")
        } else {
            editor.putLong("pos_$key", positionMs)
            if (durationMs > 0L) editor.putLong("dur_$key", durationMs)
        }
        editor.apply()
    }

    fun getSavedPosition(context: Context, key: String): Long {
        if (key.isBlank()) return 0L
        return prefs(context).getLong("pos_$key", 0L).coerceAtLeast(0L)
    }

    fun getSavedDuration(context: Context, key: String): Long {
        if (key.isBlank()) return 0L
        return prefs(context).getLong("dur_$key", 0L).coerceAtLeast(0L)
    }
}

private object AppContextHolder {
    var appContext: Context? = null
}

@androidx.annotation.OptIn(UnstableApi::class)
private class SystemOverlayPipManager(
    private val context: Context,
    private val exoPlayer: ExoPlayer,
    private val onExpandToApp: (ChannelItem) -> Unit,
    private val onCloseOverlay: () -> Unit
) : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var currentChannel by mutableStateOf<ChannelItem?>(null)

    init {
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
    }

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val viewModelStore: ViewModelStore
        get() = store

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    fun hasOverlayPermission(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
    }

    fun requestOverlayPermission(activity: Activity?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            activity?.startActivity(intent) ?: context.startActivity(intent)
        }
    }

    fun show(channel: ChannelItem) {
        currentChannel = channel
        if (overlayView != null) {
            return
        }
        val typeFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val density = context.resources.displayMetrics.density
        val widthPx = (230f * density).roundToInt()
        val heightPx = (142f * density).roundToInt()

        val params = WindowManager.LayoutParams(
            widthPx,
            heightPx,
            typeFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.START
            x = 28
            y = 48
        }

        val view = ComposeView(context).apply {
            setViewTreeLifecycleOwner(this@SystemOverlayPipManager)
            setViewTreeViewModelStoreOwner(this@SystemOverlayPipManager)
            setViewTreeSavedStateRegistryOwner(this@SystemOverlayPipManager)
            setContent {
                val activeCh = currentChannel ?: return@setContent
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black)
                        .border(1.5.dp, LocalAppTheme.current.accent, RoundedCornerShape(14.dp))
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                params.x = (params.x + dragAmount.x.roundToInt()).coerceAtLeast(0)
                                params.y = (params.y - dragAmount.y.roundToInt()).coerceAtLeast(0)
                                try {
                                    windowManager.updateViewLayout(this@apply, params)
                                } catch (_: Exception) {
                                }
                            }
                        }
                ) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayer
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FILL
                            }
                        },
                        update = { pv ->
                            pv.player = exoPlayer
                            pv.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FILL
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .background(Color.Black.copy(alpha = 0.68f))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = activeCh.name,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(LocalAppTheme.current.accent)
                                    .clickable {
                                        val chToOpen = currentChannel
                                        dismiss()
                                        if (chToOpen != null) {
                                            onExpandToApp(chToOpen)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "⤢",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(LiveRed)
                                    .clickable {
                                        dismiss()
                                        onCloseOverlay()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "إغلاق",
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        lifecycleRegistry.currentState = Lifecycle.State.STARTED
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        try {
            windowManager.addView(view, params)
            overlayView = view
            layoutParams = params
        } catch (_: Exception) {
        }
    }

    fun dismiss() {
        val v = overlayView
        if (v != null) {
            try {
                windowManager.removeView(v)
            } catch (_: Exception) {
            }
            overlayView = null
            layoutParams = null
        }
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
    }

    fun destroy() {
        dismiss()
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        store.clear()
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
private class MediaOverlayPipManager(
    private val context: Context,
    private val exoPlayer: ExoPlayer,
    private val onExpandMedia: (mediaKey: String, title: String) -> Unit,
    private val onCloseOverlay: () -> Unit
) : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var currentMediaKey by mutableStateOf<String?>(null)
    private var overlayPlayerView: PlayerView? = null
    private var currentMediaTitle by mutableStateOf<String?>(null)

    init {
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
    }

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    fun hasOverlayPermission(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
    }

    fun requestOverlayPermission(activity: Activity?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            activity?.startActivity(intent) ?: context.startActivity(intent)
        }
    }

    fun showMedia(mediaKey: String, title: String) {
        currentMediaKey = mediaKey
        currentMediaTitle = title
        if (overlayView != null) {
            exoPlayer.playWhenReady = true
            exoPlayer.play()
            return
        }
        val typeFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val density = context.resources.displayMetrics.density
        val widthPx = (230f * density).roundToInt()
        val heightPx = (142f * density).roundToInt()

        val params = WindowManager.LayoutParams(
            widthPx,
            heightPx,
            typeFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.START
            x = 28
            y = 48
        }

        val view = ComposeView(context).apply {
            setViewTreeLifecycleOwner(this@MediaOverlayPipManager)
            setViewTreeViewModelStoreOwner(this@MediaOverlayPipManager)
            setViewTreeSavedStateRegistryOwner(this@MediaOverlayPipManager)
            setContent {
                val pipTheme = LocalAppTheme.current
                val activeTitle = currentMediaTitle ?: title
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black)
                        .border(1.5.dp, pipTheme.accent, RoundedCornerShape(14.dp))
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                params.x = (params.x + dragAmount.x.roundToInt()).coerceAtLeast(0)
                                params.y = (params.y - dragAmount.y.roundToInt()).coerceAtLeast(0)
                                try {
                                    windowManager.updateViewLayout(this@apply, params)
                                } catch (_: Exception) {
                                }
                            }
                        }
                ) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayer
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FILL
                                setKeepContentOnPlayerReset(true)
                                overlayPlayerView = this
                            }
                        },
                        update = { pv ->
                            if (pv.player !== exoPlayer) {
                                pv.player = exoPlayer
                            }
                            pv.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FILL
                            overlayPlayerView = pv
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .background(Color.Black.copy(alpha = 0.68f))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = activeTitle,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(pipTheme.accent)
                                    .clickable {
                                        val mKey = currentMediaKey
                                        val mTitle = currentMediaTitle
                                        dismiss()
                                        if (mKey != null && mTitle != null) {
                                            onExpandMedia(mKey, mTitle)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "⤢",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(LiveRed)
                                    .clickable {
                                        dismiss()
                                        onCloseOverlay()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "إغلاق",
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        lifecycleRegistry.currentState = Lifecycle.State.STARTED
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        try {
            windowManager.addView(view, params)
            overlayView = view
            layoutParams = params

            view.post {
                if (overlayView === view) {
                    overlayPlayerView?.let { pv ->
                        pv.setKeepContentOnPlayerReset(true)
                        if (pv.player !== exoPlayer) {
                            pv.player = exoPlayer
                        }
                    }
                    exoPlayer.playWhenReady = true
                    if (exoPlayer.playbackState == Player.STATE_IDLE && exoPlayer.currentMediaItem != null) {
                        exoPlayer.prepare()
                    }
                    exoPlayer.play()
                }
            }
        } catch (_: Exception) {
        }
    }

    fun dismiss() {
        overlayPlayerView?.player = null
        overlayPlayerView = null
        val v = overlayView
        if (v != null) {
            try {
                windowManager.removeView(v)
            } catch (_: Exception) {
            }
            overlayView = null
            layoutParams = null
        }
        currentMediaKey = null
        currentMediaTitle = null
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
    }

    fun destroy() {
        dismiss()
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        store.clear()
    }
}

class MainActivity : ComponentActivity() {
    internal var isInPipMode by mutableStateOf(false)
    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        super.onCreate(savedInstanceState)
        AppContextHolder.appContext = applicationContext

        val appLogoAsset = "img_1793667103213"

        val beinChannels = listOf(
            ChannelItem(
                id = "bein-1",
                name = "bein sport 1",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/153582",
                backupUrl = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/7256",
                servers = listOf(
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/153582", active = true),
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/7256", active = true),
                    StreamServerOption("http://8k26.site:80/Amerpro1/M57S4XT/149613", active = true),
                    StreamServerOption("http://smart-eagle.uk/live/CarthagePro/npxQ8Q922y3H/1055925.ts", active = true)
                ),
                logoAssetName = "bs1",
                badgeText = "beIN 1",
                badgeBg = Color(0xFF4C1D95)
            ),
            ChannelItem(
                id = "bein-2",
                name = "bein sport 2",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/153583",
                backupUrl = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/55414",
                servers = listOf(
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/153583", active = true),
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/55414", active = true),
                    StreamServerOption("http://8k26.site:80/Amerpro1/M57S4XT/149614", active = true),
                    StreamServerOption("http://smart-eagle.uk/live/CarthagePro/npx08Q922y3H/1055926.ts", active = true)
                ),
                logoAssetName = "bs2",
                badgeText = "beIN 2",
                badgeBg = Color(0xFF4C1D95)
            ),
            ChannelItem(
                id = "bein-3",
                name = "bein sport 3",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/153584",
                backupUrl = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/64692",
                servers = listOf(
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/153584", active = true),
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/64692", active = true),
                    StreamServerOption("http://8k26.site:80/Amerpro1/M57S4XT/149615", active = true),
                    StreamServerOption("http://smart-eagle.uk/live/CarthagePro/npx08Q922y3H/1055927.ts", active = true)
                ),
                logoAssetName = "bs3",
                badgeText = "beIN 3",
                badgeBg = Color(0xFF4C1D95)
            ),
            ChannelItem(
                id = "bein-4",
                name = "bein sport 4",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/7754",
                backupUrl = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/7262",
                servers = listOf(
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/7754", active = true),
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/7262", active = true),
                    StreamServerOption("http://8k26.site:80/Amerpro1/M57S4XT/149616", active = true),
                    StreamServerOption("http://smart-eagle.uk/live/CarthagePro/npx08Q922y3H/1055928.ts", active = true)
                ),
                logoAssetName = "bs4",
                badgeText = "beIN 4",
                badgeBg = Color(0xFF4C1D95)
            ),
            ChannelItem(
                id = "bein-5",
                name = "bein sport 5",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/153587",
                backupUrl = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/7261",
                servers = listOf(
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/153587", active = true),
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/7261", active = true),
                    StreamServerOption("http://8k26.site:80/Amerpro1/M57S4XT/149617", active = true),
                    StreamServerOption("http://smart-eagle.uk/live/CarthagePro/npx08Q922y3H/1055929.ts", active = true)
                ),
                logoAssetName = "bs5",
                badgeText = "beIN 5",
                badgeBg = Color(0xFF4C1D95)
            ),
            ChannelItem(
                id = "bein-6",
                name = "bein sport 6",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/153588",
                backupUrl = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/7260",
                servers = listOf(
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/153588", active = true),
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/7260", active = true),
                    StreamServerOption("http://8k26.site:80/Amerpro1/M57S4XT/149618", active = true),
                    StreamServerOption("http://smart-eagle.uk/live/CarthagePro/npx08Q922y3H/1055930.ts", active = true)
                ),
                logoAssetName = "bs6",
                badgeText = "beIN 6",
                badgeBg = Color(0xFF4C1D95)
            ),
            ChannelItem(
                id = "bein-7",
                name = "bein sport 7",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/153589",
                backupUrl = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/7259",
                servers = listOf(
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/153589", active = true),
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/7259", active = true),
                    StreamServerOption("http://8k26.site:80/Amerpro1/M57S4XT/149619", active = true),
                    StreamServerOption("http://smart-eagle.uk/live/CarthagePro/npx08Q922y3H/1055931.ts", active = true)
                ),
                logoAssetName = "bs7",
                badgeText = "beIN 7",
                badgeBg = Color(0xFF4C1D95)
            ),
            ChannelItem(
                id = "bein-8",
                name = "bein sport 8",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/153590",
                backupUrl = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/7258",
                servers = listOf(
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/153590", active = true),
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/7258", active = true),
                    StreamServerOption("http://8k26.site:80/Amerpro1/M57S4XT/986965", active = true),
                    StreamServerOption("http://smart-eagle.uk/live/CarthagePro/npx08Q922y3H/1055932.ts", active = true)
                ),
                logoAssetName = "bs8",
                badgeText = "beIN 8",
                badgeBg = Color(0xFF4C1D95)
            ),
            ChannelItem(
                id = "bein-9",
                name = "bein sport 9",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/153591",
                backupUrl = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/7257",
                servers = listOf(
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/153591", active = true),
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/7257", active = true),
                    StreamServerOption("http://8k26.site:80/Amerpro1/M57S4XT/987019", active = true),
                    StreamServerOption("http://smart-eagle.uk/live/CarthagePro/npx08Q922y3H/1055933.ts", active = true)
                ),
                logoAssetName = "bs9",
                badgeText = "beIN 9",
                badgeBg = Color(0xFF4C1D95)
            ),
            ChannelItem(
                id = "bein-10",
                name = "bein sport",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/237786",
                backupUrl = "http://8k26.site:80/Amerpro1/M57S4XT/673514",
                servers = listOf(
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/237786", active = true),
                    StreamServerOption("http://8k26.site:80/Amerpro1/M57S4XT/673514", active = true)
                ),
                logoAssetName = "bs10",
                badgeText = "beIN HD",
                badgeBg = Color(0xFF4C1D95)
            ),
            ChannelItem(
                id = "bein-news",
                name = "bein sport news",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/102546",
                backupUrl = "http://8k26.site:80/Amerpro1/M57S4XT/271226",
                servers = listOf(
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/102546", active = true),
                    StreamServerOption("http://8k26.site:80/Amerpro1/M57S4XT/271226", active = true)
                ),
                logoAssetName = "bs11",
                badgeText = "beIN NEWS",
                badgeBg = Color(0xFF4C1D95)
            )
        )

        val alwanChannels = listOf(
            ChannelItem(
                id = "alwan-1",
                name = "Alwan Sport 1",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/237015",
                backupUrl = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/237016",
                servers = listOf(
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/237015", active = true),
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/237016", active = true),
                    StreamServerOption("http://link4king.xyz:8080/NsIbRaCHiD@2026/puksMLBPBxNo4LR/237013", active = true)
                ),
                logoAssetName = "alw1",
                badgeText = "ALWAN 1",
                badgeBg = Color(0xFF002810),
                badgeTextColor = Color(0xFF4ADE80)
            ),
            ChannelItem(
                id = "alwan-2",
                name = "Alwan Sport 2",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/237018",
                backupUrl = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/237019",
                servers = listOf(
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/237018", active = true),
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/237019", active = true),
                    StreamServerOption("http://link4king.xyz:8080/NsIbRaCHiD@2026/puksMLBPBxNo4LR/237014", active = true)
                ),
                logoAssetName = "alw2",
                badgeText = "ALWAN 2",
                badgeBg = Color(0xFF002810),
                badgeTextColor = Color(0xFF4ADE80)
            ),
            ChannelItem(
                id = "alwan-3",
                name = "Alwan Sport 3",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/237021",
                backupUrl = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/237022",
                servers = listOf(
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/237021", active = true),
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/237022", active = true),
                    StreamServerOption("http://link4king.xyz:8080/NsIbRaCHiD@2026/puksMLBPBxNo4LR/237017", active = true)
                ),
                logoAssetName = "alw3",
                badgeText = "ALWAN 3",
                badgeBg = Color(0xFF002810),
                badgeTextColor = Color(0xFF4ADE80)
            ),
            ChannelItem(
                id = "alwan-4",
                name = "Alwan Sport 4",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/237024",
                backupUrl = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/237025",
                servers = listOf(
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/237024", active = true),
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/237025", active = true),
                    StreamServerOption("http://link4king.xyz:8080/NsIbRaCHiD@2026/puksMLBPBxNo4LR/237020", active = true)
                ),
                logoAssetName = "alw4",
                badgeText = "ALWAN 4",
                badgeBg = Color(0xFF002810),
                badgeTextColor = Color(0xFF4ADE80)
            ),
            ChannelItem(
                id = "alwan-5",
                name = "Alwan Sport 5",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/237027",
                backupUrl = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/237028",
                servers = listOf(
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/237027", active = true),
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/237028", active = true),
                    StreamServerOption("http://link4king.xyz:8080/NsIbRaCHiD@2026/puksMLBPBxNo4LR/237023", active = true)
                ),
                logoAssetName = "alw5",
                badgeText = "ALWAN 5",
                badgeBg = Color(0xFF002810),
                badgeTextColor = Color(0xFF4ADE80)
            ),
            ChannelItem(
                id = "alwan-6",
                name = "Alwan Sport 6",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/237029",
                backupUrl = "http://8k26.site:80/Amerpro1/MS754XT/1339218",
                servers = listOf(
                    StreamServerOption("http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/237029", active = true),
                    StreamServerOption("http://8k26.site:80/Amerpro1/MS754XT/1339218", active = true),
                    StreamServerOption("http://link4king.xyz:8080/NsIbRaCHiD@2026/puksMLBPBxNo4LR/237026", active = true)
                ),
                logoAssetName = "alw6",
                badgeText = "ALWAN 6",
                badgeBg = Color(0xFF002810),
                badgeTextColor = Color(0xFF4ADE80)
            ),
            ChannelItem(
                id = "alwan-7",
                name = "Alwan Sport 7",
                url = "http://8k26.site:80/Amrpro1/M57S4XT/1339219",
                logoAssetName = "alw7",
                badgeText = "ALWAN 7",
                badgeBg = Color(0xFF00281E),
                badgeTextColor = Color(0xFFFFD859)
            ),
            ChannelItem(
                id = "alwan-8",
                name = "Alwan Sport 8",
                url = "http://8k26.site:80/Amrpro1/M57S4XT/1339220",
                logoAssetName = "alw8",
                badgeText = "ALWAN 8",
                badgeBg = Color(0xFF00281E),
                badgeTextColor = Color(0xFFFFD859)
            ),
            ChannelItem(
                id = "alwan-9",
                name = "Alwan Sport 9",
                url = "http://8k26.site:80/Amrpro1/M57S4XT/1339221",
                logoAssetName = "alw9",
                badgeText = "ALWAN 9",
                badgeBg = Color(0xFF00281E),
                badgeTextColor = Color(0xFFFFD859)
            ),
            ChannelItem(
                id = "alwan-10",
                name = "Alwan Sport 10",
                url = "http://8k26.site:80/Amrpro1/M57S4XT/1339222",
                logoAssetName = "alw10",
                badgeText = "ALWAN 10",
                badgeBg = Color(0xFF00281E),
                badgeTextColor = Color(0xFFFFD859)
            )
        )

        val alkassChannels = listOf(
            ChannelItem(
                id = "alkass-1",
                name = "Alkass Sport 1",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/102199",
                logoAssetName = "alk1",
                badgeText = "الكأس 1",
                badgeBg = Color(0xFF881337)
            ),
            ChannelItem(
                id = "alkass-2",
                name = "Alkass Sport 2",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/102200",
                logoAssetName = "alk2",
                badgeText = "الكأس 2",
                badgeBg = Color(0xFF881337)
            ),
            ChannelItem(
                id = "alkass-3",
                name = "Alkass Sport 3",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/102201",
                logoAssetName = "alk3",
                badgeText = "الكأس 3",
                badgeBg = Color(0xFF881337)
            ),
            ChannelItem(
                id = "alkass-4",
                name = "Alkass Sport 4",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/102202",
                logoAssetName = "alk4",
                badgeText = "الكأس 4",
                badgeBg = Color(0xFF881337)
            ),
            ChannelItem(
                id = "alkass-5",
                name = "Alkass Sport 5",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/102203",
                logoAssetName = "alk5",
                badgeText = "الكأس 5",
                badgeBg = Color(0xFF881337)
            ),
            ChannelItem(
                id = "alkass-6",
                name = "Alkass Sport 6",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/164857",
                logoAssetName = "alk6",
                badgeText = "الكأس 6",
                badgeBg = Color(0xFF881337)
            ),
            ChannelItem(
                id = "alkass-7",
                name = "Alkass Sport 7",
                url = "http://link4king.xyz:8080/NsTbRaCHID@2026/puksWLBPBxNo4LR/270719",
                logoAssetName = "alk7",
                badgeText = "الكأس 7",
                badgeBg = Color(0xFF881337)
            ),
            ChannelItem(
                id = "alkass-8",
                name = "Alkass Sport 8",
                url = "http://link4king.xyz:8080/NsTbRaCHID@2026/puksWLBPBxNo4LR/270722",
                logoAssetName = "alk8",
                badgeText = "الكأس 8",
                badgeBg = Color(0xFF881337)
            ),
            ChannelItem(
                id = "alkass-9",
                name = "Alkass Sport 9",
                url = "http://link4king.xyz:8080/NsTbRaCHID@2026/puksWLBPBxNo4LR/270725",
                logoAssetName = "alk9",
                badgeText = "الكأس 9",
                badgeBg = Color(0xFF881337)
            ),
            ChannelItem(
                id = "alkass-10",
                name = "Alkass Sport 10",
                url = "http://link4king.xyz:8080/NsTbRaCHID@2026/puksWLBPBxNo4LR/270728",
                logoAssetName = "alk10",
                badgeText = "الكأس 10",
                badgeBg = Color(0xFF881337)
            )
        )

        val abudhabiChannels = listOf(
            ChannelItem(
                id = "ad-1",
                name = "Abu Dhabi Sports 1",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/3341",
                logoAssetName = "ad1",
                badgeText = "أبوظبي 1",
                badgeBg = Color(0xFF0B1C14)
            ),
            ChannelItem(
                id = "ad-2",
                name = "Abu Dhabi Sports 2",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/3340",
                logoAssetName = "ad2",
                badgeText = "أبوظبي 2",
                badgeBg = Color(0xFF0B1C14)
            ),
            ChannelItem(
                id = "adb-1",
                name = "Abu Dhabi Premium 1",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/177284",
                logoAssetName = "adb1",
                badgeText = "AD Prem 1",
                badgeBg = Color(0xFF0B1C14)
            ),
            ChannelItem(
                id = "adb-2",
                name = "Abu Dhabi Premium 2",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/177286",
                logoAssetName = "adb2",
                badgeText = "AD Prem 2",
                badgeBg = Color(0xFF0B1C14)
            )
        )

        val thmanyahChannels = listOf(
            ChannelItem(
                id = "thmanyah-1",
                name = "Thmanyah 1",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/236891",
                logoAssetName = "thmanyah",
                badgeText = "▲ 1",
                badgeBg = Color(0xFF0A1710)
            ),
            ChannelItem(
                id = "thmanyah-2",
                name = "Thmanyah 2",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/236892",
                logoAssetName = "thmanyah",
                badgeText = "▲ 2",
                badgeBg = Color(0xFF0A1710)
            ),
            ChannelItem(
                id = "thmanyah-3",
                name = "Thmanyah 3",
                url = "http://legendking.net:8080/yzidalaoui/1EH0eGLDvDas1Ba/236893",
                logoAssetName = "thmanyah",
                badgeText = "٨ ٣",
                badgeBg = Color(0xFF0A1710)
            )
        )

        val rabiaaChannels = listOf(
            ChannelItem(
                id = "rabiaa-1",
                name = "Alrabiaa Sport 1",
                url = "http://lk26.sito:80/Amerpro1/M5754KT/1027475",
                backupUrl = "http://lk26.sito:80/Amerpro1/M5754KT/1027475",
                servers = listOf(
                    StreamServerOption(
                        url = "http://lk26.sito:80/Amerpro1/M5754KT/1027475",
                        active = true
                    ),
                    StreamServerOption(
                        url = "http://live.lynxiptv.xyz/live/113303733235/KJwkWKKXpK/222598.m3u8",
                        active = true
                    )
                ),
                logoAssetName = "air1",
                badgeText = "1 الرابع",
                badgeBg = Color(0xFF051C14)
            ),
            ChannelItem(
                id = "rabiaa-2",
                name = "Alrabiaa Sport 2",
                url = "http://lk26.sito:80/Amerpro1/M5754KT/1027474",
                backupUrl = "http://lk26.sito:80/Amerpro1/M5754KT/1027474",
                servers = listOf(
                    StreamServerOption(
                        url = "http://lk26.sito:80/Amerpro1/M5754KT/1027474",
                        active = true
                    ),
                    StreamServerOption(
                        url = "http://lk26.sito:80/Amerpro1/M5754KT/1027474",
                        active = true
                    )
                ),
                logoAssetName = "air2",
                badgeText = "2 الرابع",
                badgeBg = Color(0xFF051C14)
            )
        )

        val sportsMixChannels = listOf(
            ChannelItem(
                id = "iraq-sport",
                name = "Iraq Sport",
                url = "http://195.128.27.253/sf8Yn3Df/kq7XqZy/2020102",
                backupUrl = "http://195.128.27.253/sf8Yn3Df/kq7XqZy/1509075",
                logoAssetName = "iraq",
                badgeText = "IRAQ",
                badgeBg = Color(0xFF1B5E20),
                badgeTextColor = Color.White
            ),
            ChannelItem(
                id = "dubai-sport-1",
                name = "Dubai Sport 1",
                url = "http://195.128.27.253/sf8Yn3Df/kq7XqZy/2020171",
                backupUrl = null,
                logoAssetName = "dubai",
                badgeText = "DUBAI 1",
                badgeBg = Color(0xFF0D47A1),
                badgeTextColor = Color.White
            ),
            ChannelItem(
                id = "dubai-sport-2",
                name = "Dubai Sport 2",
                url = "http://195.128.27.253/sf8Yn3Df/kq7XqZy/2020170",
                backupUrl = null,
                logoAssetName = "dubai",
                badgeText = "DUBAI 2",
                badgeBg = Color(0xFF0D47A1),
                badgeTextColor = Color.White
            ),
            ChannelItem(
                id = "shasha-sport-1",
                name = "Shasha 1",
                url = "http://195.128.27.253/sf8Yn3Df/kq7XqZy/2100415",
                backupUrl = null,
                logoAssetName = "shasha",
                badgeText = "SHASHA 1",
                badgeBg = Color(0xFF311B92),
                badgeTextColor = Color.White
            ),
            ChannelItem(
                id = "shasha-sport-2",
                name = "Shasha 2",
                url = "http://195.128.27.253/sf8Yn3Df/kq7XqZy/2100415",
                backupUrl = null,
                logoAssetName = "shasha",
                badgeText = "SHASHA 2",
                badgeBg = Color(0xFF311B92),
                badgeTextColor = Color.White
            ),
            ChannelItem(
                id = "shahid-sport-1",
                name = "Shahid Sport 1",
                url = "http://195.128.27.253/sf8Yn3Df/kq7XqZy/2095950",
                backupUrl = null,
                logoAssetName = "shahid",
                badgeText = "SHAHID 1",
                badgeBg = Color(0xFF00695C),
                badgeTextColor = Color.White
            ),
            ChannelItem(
                id = "shahid-sport-2",
                name = "Shahid Sport 2",
                url = "http://195.128.27.253/sf8Yn3Df/kq7XqZy/2095951",
                backupUrl = null,
                logoAssetName = "shahid",
                badgeText = "SHAHID 2",
                badgeBg = Color(0xFF00695C),
                badgeTextColor = Color.White
            )
        )

        val categories = listOf(
            CategoryItem(
                id = CategoryId.BEIN,
                name = "bein sport",
                logoAssetName = "bein",
                badgeText = "beIN\nSPORTS",
                badgeBg = Color(0xFF4C1D95),
                channels = beinChannels
            ),
            CategoryItem(
                id = CategoryId.ALWAN,
                name = "Alwan Sport",
                logoAssetName = "alwan",
                badgeText = "ALWAN\nSPORT",
                badgeBg = Color(0xFF0D2818),
                badgeTextColor = Color(0xFF4ADE80),
                channels = alwanChannels
            ),
            CategoryItem(
                id = CategoryId.ALKASS,
                name = "Alkass Sport",
                logoAssetName = "alkass",
                badgeText = "┐",
                badgeBg = Color(0xFF881337),
                channels = alkassChannels
            ),
            CategoryItem(
                id = CategoryId.ABUDHABI,
                name = "Abu Dhabi Sports",
                logoAssetName = "abudhabi",
                badgeText = "أبوظبي الرياضية",
                badgeBg = Color(0xFF0B1C14),
                channels = abudhabiChannels
            ),
            CategoryItem(
                id = CategoryId.THMANYAH,
                name = "Thmanyah Sports",
                logoAssetName = "thmanyah",
                badgeText = "▲",
                badgeBg = Color(0xFF0A1710),
                channels = thmanyahChannels
            ),
            CategoryItem(
                id = CategoryId.ALRABIAA,
                name = "Alrabiaa Sport",
                logoAssetName = "alrabiaa_sport",
                badgeText = "ALRABIAA",
                badgeBg = Color(0xFF0B1C14),
                channels = rabiaaChannels
            ),
            CategoryItem(
                id = CategoryId.SPORTS_MIX,
                name = "القنوات الرياضية",
                logoAssetName = "sport",
                badgeText = "SPORT",
                badgeBg = Color(0xFF1B5E20),
                badgeTextColor = Color.White,
                channels = sportsMixChannels
            )
        )

        val initialTheme = AppSettingsStore.themeColor(applicationContext)
        val initialDynamicTheme = buildDynamicTheme(initialTheme)

        setContent {
            CompositionLocalProvider(LocalAppTheme provides initialDynamicTheme) {
                val activeDynamicTheme = LocalAppTheme.current
                MaterialTheme(
                    colorScheme = darkColorScheme(
                        primary = activeDynamicTheme.accent,
                        secondary = activeDynamicTheme.accentSoft,
                        background = activeDynamicTheme.tileInner,
                        surface = activeDynamicTheme.panel,
                        outline = activeDynamicTheme.border
                    )
                ) {
                    AliKazemSportApp(
                        appLogoAsset = appLogoAsset,
                        categories = categories,
                        accounts = SOCIAL_ACCOUNTS
                    )
                }
            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
private fun buildCustomMediaSourceForNewFormats(
    context: Context,
    streamUrl: String,
    baseHttpFactory: DefaultHttpDataSource.Factory,
    remoteExtraPatterns: List<String> = emptyList(),
    remoteReferer: String? = null,
    remoteOrigin: String? = null
): androidx.media3.exoplayer.source.MediaSource? {
    val clean = streamUrl.trim()
    if (clean.isBlank()) return null
    val lower = clean.lowercase(Locale.ROOT)

    val matchesRemotePattern = remoteExtraPatterns
        .map { it.trim().lowercase(Locale.ROOT) }
        .filter { it.isNotEmpty() }
        .any { lower.contains(it) }

    val isMp4 = lower.substringBefore("?").endsWith(".mp4")
    val isHtmlStreamPage = lower.contains("/index.html") || lower.endsWith(".html") || lower.contains("/pages/")
    val isHlsOrProxy = lower.contains(".m3u8") || lower.contains("/api/proxy") || isMp4 || matchesRemotePattern

    if (!isHtmlStreamPage && !isHlsOrProxy) {
        return null
    }

    val uri = Uri.parse(clean)
    val isDailymotion = lower.contains("dailymotion.com")
    val defaultOrigin = when {
        isDailymotion -> "https://www.dailymotion.com"
        !uri.scheme.isNullOrBlank() && !uri.host.isNullOrBlank() -> "${uri.scheme}://${uri.host}"
        else -> null
    }
    val effectiveOrigin = remoteOrigin?.takeIf { it.isNotBlank() } ?: defaultOrigin
    val effectiveReferer = remoteReferer?.takeIf { it.isNotBlank() }
        ?: if (isDailymotion) "https://www.dailymotion.com/" else effectiveOrigin?.let { "$it/" }

    val isTwimg = lower.contains("twimg.com")
    val factoryToUse = if (isTwimg) {
        DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36")
            .setDefaultRequestProperties(
                mapOf(
                    "Referer" to "https://x.com/",
                    "Origin" to "https://x.com"
                )
            )
            .setConnectTimeoutMs(15000)
            .setReadTimeoutMs(20000)
            .setAllowCrossProtocolRedirects(true)
    } else if (isHtmlStreamPage || matchesRemotePattern) {
        DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
            .setDefaultRequestProperties(
                buildMap {
                    if (effectiveReferer != null) put("Referer", effectiveReferer)
                    if (effectiveOrigin != null) put("Origin", effectiveOrigin)
                    put("Accept", "*/*")
                }
            )
            .setConnectTimeoutMs(15000)
            .setReadTimeoutMs(20000)
            .setAllowCrossProtocolRedirects(true)
    } else {
        baseHttpFactory
    }

    val mediaItemBuilder = MediaItem.Builder().setUri(clean)
    if (!isMp4) {
        mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
    }
    val mediaItem = mediaItemBuilder.build()

    return if (isMp4) {
        DefaultMediaSourceFactory(context)
            .setDataSourceFactory(factoryToUse)
            .createMediaSource(mediaItem)
    } else {
        HlsMediaSource.Factory(factoryToUse)
            .setAllowChunklessPreparation(true)
            .createMediaSource(mediaItem)
    }
}

enum class MediaSeekStep(val seconds: Long, val label: String) {
    SEC_5(5L, "5 ثواني"),
    SEC_10(10L, "10 ثواني"),
    SEC_15(15L, "15 ثانية"),
    SEC_20(20L, "20 ثانية"),
    SEC_25(25L, "25 ثانية")
}

enum class MediaPlaybackSpeed(val speed: Float, val label: String) {
    X_0_25(0.25f, "0.25x"),
    X_0_5(0.5f, "0.5x"),
    X_0_75(0.75f, "0.75x"),
    NORMAL(1.0f, "الافتراضي"),
    X_1_25(1.25f, "1.25x")
}

enum class MediaResizeOption(val mode: Int, val label: String) {
    FIT(AspectRatioFrameLayout.RESIZE_MODE_FIT, "متناسق"),
    FILL(AspectRatioFrameLayout.RESIZE_MODE_FILL, "ممتلئ")
}

private enum class MediaSettingsSubMenu {
    MAIN, QUALITY, ASPECT, SEEK, SPEED
}

@OptIn(
    UnstableApi::class,
    ExperimentalMaterial3Api::class
)
@Composable
private fun StandardMediaPlayerOverlay(
    mediaKey: String,
    title: String,
    exoPlayer: ExoPlayer,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onEnterPip: (() -> Unit)? = null,
    onFallbackToOnline: (() -> Unit)? = null
) {
    var showControls by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(exoPlayer.isPlaying) }
    var currentPosMs by remember { mutableLongStateOf(exoPlayer.currentPosition.coerceAtLeast(0L)) }
    var durationMs by remember { mutableLongStateOf(exoPlayer.duration.coerceAtLeast(0L)) }
    var isBuffering by remember(exoPlayer) { mutableStateOf(exoPlayer.playbackState == Player.STATE_BUFFERING) }

    var showSettingsSheet by remember { mutableStateOf(false) }
    var activeSubMenu by remember { mutableStateOf(MediaSettingsSubMenu.MAIN) }

    var selectedQuality by remember { mutableStateOf("720p") }
    var selectedResize by remember { mutableStateOf(MediaResizeOption.FILL) }
    var selectedSeek by remember { mutableStateOf(MediaSeekStep.SEC_10) }
    var selectedSpeed by remember { mutableStateOf(MediaPlaybackSpeed.NORMAL) }

    val availableQualities = listOf("240p", "360p", "480p", "720p", "1080p")

    val context = LocalContext.current
    val activity = context as? Activity
    val window = activity?.window
    var hasRestoredPosition by remember(mediaKey) { mutableStateOf(false) }

    fun saveCurrentProgress() {
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        val dur = exoPlayer.duration.coerceAtLeast(0L)
        PlaybackProgressStore.saveProgress(context, mediaKey, pos, dur)
    }

    var fallbackTriggered by remember(mediaKey) { mutableStateOf(false) }

    DisposableEffect(exoPlayer, mediaKey) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY && !hasRestoredPosition) {
                    val savedPos = PlaybackProgressStore.getSavedPosition(context, mediaKey)
                    val dur = exoPlayer.duration
                    if (savedPos > 0L && (dur <= 0L || savedPos < dur - 3_000L)) {
                        exoPlayer.seekTo(savedPos)
                        currentPosMs = savedPos
                    }
                    hasRestoredPosition = true
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                if (!fallbackTriggered && onFallbackToOnline != null) {
                    fallbackTriggered = true
                    onFallbackToOnline.invoke()
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
        }
    }

    DisposableEffect(window) {
        val insetsController = window?.let { w ->
            WindowCompat.getInsetsController(w, w.decorView)
        }
        insetsController?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    LaunchedEffect(exoPlayer, mediaKey) {
        exoPlayer.playbackParameters = androidx.media3.common.PlaybackParameters(selectedSpeed.speed)
        var ticks = 0
        while (true) {
            isPlaying = exoPlayer.isPlaying
            currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration
            durationMs = if (dur > 0L) dur else 0L

            ticks++
            if (ticks % 6 == 0 && exoPlayer.isPlaying) {
                saveCurrentProgress()
            }
            delay(500L)
        }
    }

    fun formatDuration(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val minutes = (totalSec % 3600L) / 60L
        val seconds = totalSec % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun applyQualityConstraint(qualityLabel: String) {
        val maxHeight = when (qualityLabel) {
            "240p" -> 240
            "360p" -> 360
            "480p" -> 480
            "720p" -> 720
            "1080p" -> 1080
            else -> Int.MAX_VALUE
        }
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .clearVideoSizeConstraints()
            .setMaxVideoSize(Int.MAX_VALUE, maxHeight)
            .build()
        selectedQuality = qualityLabel
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (!showSettingsSheet) {
                        showControls = !showControls
                    }
                }
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = false
                        resizeMode = selectedResize.mode
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) {
                        view.player = exoPlayer
                    }
                    view.resizeMode = selectedResize.mode
                },
                modifier = Modifier.fillMaxSize()
            )

            if (showControls) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f))
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = {
                                saveCurrentProgress()
                                onBack()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "رجوع",
                                tint = Color.White
                            )
                        }
                        Text(
                            text = title,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    IconButton(
                        onClick = {
                            activeSubMenu = MediaSettingsSubMenu.MAIN
                            showSettingsSheet = true
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "الإعدادات",
                            tint = Color.White
                        )
                    }
                }

                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(44.dp)
                ) {
                    IconButton(
                        onClick = {
                            val target = (currentPosMs - selectedSeek.seconds * 1000L).coerceAtLeast(0L)
                            exoPlayer.seekTo(target)
                            currentPosMs = target
                        },
                        modifier = Modifier.size(52.dp)
                    ) {
                        Text(
                            text = "◀◀",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    IconButton(
                        onClick = {
                            if (!isBuffering) {
                                if (exoPlayer.isPlaying) {
                                    exoPlayer.pause()
                                    isPlaying = false
                                } else {
                                    exoPlayer.play()
                                    isPlaying = true
                                }
                            }
                        },
                        modifier = Modifier.size(64.dp)
                    ) {
                        if (isBuffering) {
                            CircularProgressIndicator(
                                color = LocalAppTheme.current.accent,
                                strokeWidth = 4.dp,
                                modifier = Modifier.size(46.dp)
                            )
                        } else if (isPlaying) {
                            Text(
                                text = "❚❚",
                                color = Color.White,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "تشغيل",
                                tint = Color.White,
                                modifier = Modifier.size(46.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            val maxPos = if (durationMs > 0L) durationMs else currentPosMs + selectedSeek.seconds * 1000L
                            val target = (currentPosMs + selectedSeek.seconds * 1000L).coerceAtMost(maxPos)
                            exoPlayer.seekTo(target)
                            currentPosMs = target
                        },
                        modifier = Modifier.size(52.dp)
                    ) {
                        Text(
                            text = "▶▶",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = formatDuration(currentPosMs),
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )

                        val progressFraction = if (durationMs > 0L) {
                            (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }

                        Slider(
                            value = progressFraction,
                            onValueChange = { frac ->
                                if (durationMs > 0L) {
                                    currentPosMs = (frac * durationMs).toLong()
                                }
                            },
                            onValueChangeFinished = {
                                if (durationMs > 0L) {
                                    exoPlayer.seekTo(currentPosMs)
                                }
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFFE50914),
                                activeTrackColor = Color(0xFFE50914),
                                inactiveTrackColor = Color.White.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.weight(1f)
                        )

                        Text(
                            text = formatDuration(durationMs),
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )

                        val pipActivity = LocalContext.current as? Activity
                        IconButton(
                            onClick = {
                                showSettingsSheet = false
                                if (onEnterPip != null) {
                                    onEnterPip()
                                } else if (pipActivity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    val params = PictureInPictureParams.Builder()
                                        .setAspectRatio(Rational(16, 9))
                                        .build()
                                    pipActivity.enterPictureInPictureMode(params)
                                }
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Text(
                                text = "⧉",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        IconButton(
                            onClick = {
                                selectedResize = if (selectedResize == MediaResizeOption.FILL) {
                                    MediaResizeOption.FIT
                                } else {
                                    MediaResizeOption.FILL
                                }
                            }
                        ) {
                            Text(
                                text = if (selectedResize == MediaResizeOption.FILL) "⛶" else "▭",
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (showSettingsSheet) {
                ModalBottomSheet(
                    onDismissRequest = {
                        showSettingsSheet = false
                        activeSubMenu = MediaSettingsSubMenu.MAIN
                    },
                    containerColor = Color(0xFF0C1622),
                    contentColor = Color.White
                ) {
                    when (activeSubMenu) {
                        MediaSettingsSubMenu.MAIN -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 20.dp)
                            ) {
                                MediaSettingRow(
                                    label = "دقة الفيديو",
                                    valueText = "<  $selectedQuality",
                                    iconGlyph = "⚙",
                                    onClick = { activeSubMenu = MediaSettingsSubMenu.QUALITY }
                                )
                                MediaSettingRow(
                                    label = "أبعاد الشاشة",
                                    valueText = "<  ${selectedResize.label}",
                                    iconGlyph = "⛶",
                                    onClick = { activeSubMenu = MediaSettingsSubMenu.ASPECT }
                                )
                                MediaSettingRow(
                                    label = "فترة تمرير الفيديو",
                                    valueText = "<  ${selectedSeek.label}",
                                    iconGlyph = "▶▶",
                                    onClick = { activeSubMenu = MediaSettingsSubMenu.SEEK }
                                )
                                MediaSettingRow(
                                    label = "سرعة العرض",
                                    valueText = "<  ${selectedSpeed.label}",
                                    iconGlyph = "⚡",
                                    onClick = { activeSubMenu = MediaSettingsSubMenu.SPEED }
                                )
                            }
                        }

                        MediaSettingsSubMenu.QUALITY -> {
                            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp)) {
                                availableQualities.forEach { q ->
                                    MediaChoiceRow(
                                        title = q,
                                        selected = selectedQuality == q,
                                        onClick = {
                                            applyQualityConstraint(q)
                                            activeSubMenu = MediaSettingsSubMenu.MAIN
                                        }
                                    )
                                }
                            }
                        }

                        MediaSettingsSubMenu.ASPECT -> {
                            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp)) {
                                MediaChoiceRow(
                                    title = MediaResizeOption.FIT.label,
                                    selected = selectedResize == MediaResizeOption.FIT,
                                    onClick = {
                                        selectedResize = MediaResizeOption.FIT
                                        activeSubMenu = MediaSettingsSubMenu.MAIN
                                    }
                                )
                                MediaChoiceRow(
                                    title = MediaResizeOption.FILL.label,
                                    selected = selectedResize == MediaResizeOption.FILL,
                                    onClick = {
                                        selectedResize = MediaResizeOption.FILL
                                        activeSubMenu = MediaSettingsSubMenu.MAIN
                                    }
                                )
                            }
                        }

                        MediaSettingsSubMenu.SEEK -> {
                            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp)) {
                                MediaSeekStep.entries.forEach { step ->
                                    MediaChoiceRow(
                                        title = step.label,
                                        selected = selectedSeek == step,
                                        onClick = {
                                            selectedSeek = step
                                            activeSubMenu = MediaSettingsSubMenu.MAIN
                                        }
                                    )
                                }
                            }
                        }

                        MediaSettingsSubMenu.SPEED -> {
                            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp)) {
                                MediaPlaybackSpeed.entries.forEach { spd ->
                                    MediaChoiceRow(
                                        title = spd.label,
                                        selected = selectedSpeed == spd,
                                        onClick = {
                                            selectedSpeed = spd
                                            exoPlayer.playbackParameters =
                                                androidx.media3.common.PlaybackParameters(spd.speed)
                                            activeSubMenu = MediaSettingsSubMenu.MAIN
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaSettingRow(
    label: String,
    valueText: String,
    iconGlyph: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = valueText,
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 14.sp
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = iconGlyph,
                color = Color.White,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
private fun MediaChoiceRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = if (selected) "✓" else "",
            color = Color(0xFF0099FF),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = title,
            color = if (selected) Color(0xFF0099FF) else Color.White,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun BottomPromoBanner(
    bottomAd: BottomAdConfig,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    if (!bottomAd.enabled) return
    val appTheme = LocalAppTheme.current
    val context = LocalContext.current
    val displayTitle = bottomAd.title.ifBlank {
        bottomAd.placeholderTitle.ifBlank {
            if (isArabic) "مساحة إعلانية متاحة" else "Ad Space Available"
        }
    }
    val displaySubtitle = bottomAd.subtitle.ifBlank {
        bottomAd.placeholderSubtitle.ifBlank {
            if (isArabic) "للتواصل وطلب إعلان أسبوعي داخل التطبيق" else "Contact to book a weekly ad inside the app"
        }
    }
    val linkUrl = bottomAd.targetUrl?.trim().orEmpty()

    val rawBanner = bottomAd.bannerUri?.trim().orEmpty()
    val cleanDrawableName = rawBanner
        .substringAfterLast("/")
        .substringBeforeLast(".")
        .trim()

    val drawableResId = remember(cleanDrawableName) {
        if (cleanDrawableName.isNotEmpty() && !rawBanner.startsWith("http", ignoreCase = true)) {
            context.resources.getIdentifier(cleanDrawableName, "drawable", context.packageName)
        } else {
            0
        }
    }

    val imageUrl = when {
        rawBanner.isEmpty() -> ""
        rawBanner.startsWith("http://", ignoreCase = true) || rawBanner.startsWith("https://", ignoreCase = true) -> rawBanner
        rawBanner.endsWith(".png", ignoreCase = true) ||
            rawBanner.endsWith(".jpg", ignoreCase = true) ||
            rawBanner.endsWith(".jpeg", ignoreCase = true) ||
            rawBanner.endsWith(".webp", ignoreCase = true) ->
            "https://raw.githubusercontent.com/lylykazm667-ai/ali-sport/main/$rawBanner"
        drawableResId != 0 -> ""
        else -> "https://raw.githubusercontent.com/lylykazm667-ai/ali-sport/main/$rawBanner.png"
    }

    var loadedBitmap by remember(imageUrl) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(imageUrl) {
        loadedBitmap = null
        if (imageUrl.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                try {
                    URL(imageUrl).openStream().use { input ->
                        loadedBitmap = BitmapFactory.decodeStream(input)
                    }
                } catch (_: Exception) {
                    loadedBitmap = null
                }
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "BannerVerticalFloat")
    val verticalOffsetDp by infiniteTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "BannerOffsetY"
    )

    val bannerVerticalBrush = Brush.verticalGradient(
        colors = listOf(
            appTheme.accent.copy(alpha = 0.55f),
            appTheme.panel,
            Color(0xFF050B1C),
            appTheme.accent.copy(alpha = 0.24f)
        )
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .offset(y = verticalOffsetDp.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(bannerVerticalBrush)
            .border(1.2.dp, appTheme.accent.copy(alpha = 0.85f), RoundedCornerShape(22.dp))
            .then(
                if (linkUrl.isNotEmpty()) {
                    Modifier.clickable {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(linkUrl)))
                        } catch (_: Exception) {
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Text(
                    text = displayTitle,
                    color = TextWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = displaySubtitle,
                    color = TextMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(appTheme.tileInner)
                    .border(1.dp, appTheme.accent, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                val bmp = loadedBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else if (drawableResId != 0) {
                    Image(
                        painter = painterResource(id = drawableResId),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = "AK",
                        color = appTheme.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun AliKazemSportApp(
    appLogoAsset: String,
    categories: List<CategoryItem>,
    accounts: List<SocialAccountItem>
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var selectedTab by remember { mutableIntStateOf(2) }
    var isArabic by remember { mutableStateOf(AppSettingsStore.isArabic(context)) }
    var activeCategoryId by remember { mutableStateOf<CategoryId?>(null) }
    var selectedChannelId by remember { mutableStateOf<String?>(null) }
    var activeMediaChannel by remember { mutableStateOf<ChannelItem?>(null) }
    var selectedServerIndex by remember { mutableIntStateOf(0) }
    var isMiniWindow by remember { mutableStateOf(false) }
    var isMediaMiniWindow by remember { mutableStateOf(false) }
    var miniMediaKey by remember { mutableStateOf<String?>(null) }
    var miniMediaTitle by remember { mutableStateOf<String?>(null) }
    var miniMediaChannel by remember { mutableStateOf<ChannelItem?>(null) }
    var isMuted by remember { mutableStateOf(false) }
    var scaleMode by remember { mutableStateOf(PlayerScaleMode.STRETCH) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var showCastDialog by remember { mutableStateOf(false) }
    var lastBackPressTime by remember { mutableLongStateOf(0L) }
    val tabHistory = remember { mutableStateListOf<Int>() }
    var selectedHighlightCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedSeriesCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedMoviesCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedGamesCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedTheme by remember { mutableStateOf(AppSettingsStore.themeColor(context)) }
    var downloads by remember { mutableStateOf(AppSettingsStore.loadDownloads(context)) }
    var showDownloadsScreen by rememberSaveable { mutableStateOf(false) }
    val themeStyle = remember(selectedTheme) { themeStyleFor(selectedTheme) }
    val dynamicTheme = remember(selectedTheme) { buildDynamicTheme(selectedTheme) }

    BackHandler(enabled = true) {
        when {
            showDownloadsScreen -> {
                showDownloadsScreen = false
            }
            activeMediaChannel != null -> {
                activeMediaChannel = null
                isMiniWindow = false
                applyScreenOrientationForMode(activity, isLandscapeStream = false)
            }
            selectedChannelId != null -> {
                selectedChannelId = null
                selectedServerIndex = 0
                isMiniWindow = false
                applyScreenOrientationForMode(activity, isLandscapeStream = false)
            }
            activeCategoryId != null -> {
                activeCategoryId = null
            }
            selectedTab == 3 && selectedHighlightCategoryId != null -> {
                selectedHighlightCategoryId = null
            }
            selectedTab == 4 && selectedSeriesCategoryId != null -> {
                selectedSeriesCategoryId = null
            }
            selectedTab == 5 && selectedMoviesCategoryId != null -> {
                selectedMoviesCategoryId = null
            }
            selectedTab == 7 && selectedGamesCategoryId != null -> {
                selectedGamesCategoryId = null
            }
            tabHistory.isNotEmpty() -> {
                selectedTab = tabHistory.removeAt(tabHistory.lastIndex)
            }
            selectedTab != 2 -> {
                selectedTab = 2
            }
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastBackPressTime <= 2000L) {
                    (context as? Activity)?.finish()
                } else {
                    lastBackPressTime = now
                    android.widget.Toast.makeText(
                        context,
                        "اضغط مرة أخرى للخروج من التطبيق",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    var remoteConfig by remember {
        mutableStateOf(
            loadCachedChannelsJson(context)?.let { parseRemoteConfigJson(it, categories) }
                ?: RemoteConfigData(categories = categories)
        )
    }

    LaunchedEffect(Unit) {
        remoteConfig = fetchRemoteConfig(context, REMOTE_CHANNELS_JSON_URL, remoteConfig.categories)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val updateConfig by produceState<RemoteUpdateConfig?>(initialValue = null) {
        value = fetchRemoteUpdateConfig(REMOTE_UPDATE_URL)
    }
    val currentVersionCode = remember(context) {
        try {
            val pInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pInfo.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                pInfo.versionCode
            }
        } catch (_: Exception) {
            0
        }
    }

    val showUpdateBanner = updateConfig?.let { cfg ->
        cfg.enabled && cfg.latestVersionCode > currentVersionCode && cfg.url.isNotBlank()
    } ?: false

    val liveCategories = remoteConfig.categories

    val activeCategory = remember(liveCategories, activeCategoryId) {
        activeCategoryId?.let { id -> liveCategories.find { it.id == id } }
    }

    val selectedChannel: ChannelItem? = activeMediaChannel ?: remember(liveCategories, activeCategory, selectedChannelId) {
        val chId = selectedChannelId
        if (chId.isNullOrBlank()) {
            null
        } else {
            activeCategory?.channels?.find { it.id == chId }
                ?: liveCategories.asSequence().flatMap { it.channels.asSequence() }.find { it.id == chId }
        }
    }

    val showFullScreenPlayer = (selectedChannel != null && !isMiniWindow) ||
        (activeMediaChannel != null && !isMediaMiniWindow)
    val serverOptions = remember(selectedChannel) {
        selectedChannel?.effectiveServers().orEmpty()
    }
    val safeServerIndex = selectedServerIndex.coerceIn(0, (serverOptions.size - 1).coerceAtLeast(0))
    val activeStreamUrl = selectedChannel?.let { ch ->
        serverOptions.getOrNull(safeServerIndex)?.url ?: ch.url
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            val previousUrl = activeStreamUrl
            val latestConfig = fetchRemoteConfig(
                context,
                REMOTE_CHANNELS_JSON_URL,
                remoteConfig.categories
            )
            if (latestConfig.categories.isNotEmpty() && latestConfig != remoteConfig) {
                remoteConfig = latestConfig
                if (!selectedChannelId.isNullOrBlank() &&
                    !activeStreamUrl.isNullOrBlank() &&
                    activeStreamUrl != previousUrl
                ) {
                    reloadNonce++
                }
            }
        }
    }

    val loadControl = remember {
        DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                15000,
                50000,
                2000,
                4000
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()
    }

    val httpDataSourceFactory = remember {
        DefaultHttpDataSource.Factory()
            .setUserAgent("VLC/3.0.20 LibVLC/3.0.20")
            .setDefaultRequestProperties(
                mapOf(
                    "Referer" to "http://smart-eagle.uk/",
                    "Origin" to "http://smart-eagle.uk"
                )
            )
            .setConnectTimeoutMs(15000)
            .setReadTimeoutMs(20000)
            .setAllowCrossProtocolRedirects(true)
    }

    val extractorsFactory = remember {
        DefaultExtractorsFactory()
    }

    val mediaSourceFactory = remember(httpDataSourceFactory, extractorsFactory) {
        DefaultMediaSourceFactory(context, extractorsFactory)
            .setDataSourceFactory(httpDataSourceFactory)
    }

    val sharedExoPlayer = remember {
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .build()
    }

    val overlayManager = remember(sharedExoPlayer) {
        SystemOverlayPipManager(
            context = context.applicationContext,
            exoPlayer = sharedExoPlayer,
            onExpandToApp = { ch ->
                selectedChannelId = ch.id
                isMiniWindow = false
                applyScreenOrientationForMode(activity, isLandscapeStream = true)
                val launchIntent = Intent(context.applicationContext, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                context.applicationContext.startActivity(launchIntent)
            },
            onCloseOverlay = {
                isMiniWindow = false
                selectedChannelId = null
                selectedServerIndex = 0
                applyScreenOrientationForMode(activity, isLandscapeStream = false)
                sharedExoPlayer.stop()
            }
        )
    }

    LaunchedEffect(isMiniWindow, selectedChannel) {
        if (isMiniWindow && selectedChannel != null) {
            if (overlayManager.hasOverlayPermission()) {
                overlayManager.show(selectedChannel)
            } else {
                isMiniWindow = false
                overlayManager.requestOverlayPermission(activity)
            }
        } else {
            overlayManager.dismiss()
        }
    }

    val mediaOverlayManager = remember(context, sharedExoPlayer) {
        MediaOverlayPipManager(
            context = context,
            exoPlayer = sharedExoPlayer,
            onExpandMedia = { mediaKey, title ->
                isMediaMiniWindow = false
                miniMediaKey = mediaKey
                miniMediaTitle = title
                activeMediaChannel = miniMediaChannel
                if (miniMediaChannel != null) {
                    applyScreenOrientationForMode(activity, isLandscapeStream = true)
                }
            },
            onCloseOverlay = {
                isMediaMiniWindow = false
                miniMediaKey = null
                miniMediaTitle = null
                miniMediaChannel = null
                if (activeMediaChannel == null && selectedChannelId == null) {
                    sharedExoPlayer.pause()
                }
            }
        )
    }

    DisposableEffect(mediaOverlayManager) {
        onDispose {
            mediaOverlayManager.destroy()
        }
    }

    LaunchedEffect(isMediaMiniWindow, miniMediaKey, miniMediaTitle, activeMediaChannel) {
        val key = miniMediaKey
        val title = miniMediaTitle
        if (isMediaMiniWindow && key != null && title != null) {
            if (!mediaOverlayManager.hasOverlayPermission()) {
                mediaOverlayManager.requestOverlayPermission(activity)
                isMediaMiniWindow = false
            } else {
                mediaOverlayManager.showMedia(mediaKey = key, title = title)
            }
        } else {
            mediaOverlayManager.dismiss()
        }
    }

    LaunchedEffect(sharedExoPlayer, isMuted) {
        sharedExoPlayer.volume = if (isMuted) 0f else 1f
    }

    LaunchedEffect(activeStreamUrl, reloadNonce) {
        val currentUrl = activeStreamUrl
        if (!currentUrl.isNullOrBlank()) {
            val isLocalFile = currentUrl.startsWith("file://", ignoreCase = true) ||
                currentUrl.startsWith("content://", ignoreCase = true) ||
                currentUrl.startsWith("/", ignoreCase = true)

            if (isLocalFile) {
                val localUri = when {
                    currentUrl.startsWith("content://", ignoreCase = true) -> Uri.parse(currentUrl)
                    currentUrl.startsWith("file://", ignoreCase = true) -> Uri.parse(currentUrl)
                    else -> {
                        val file = java.io.File(currentUrl)
                        if (!file.exists() || !file.isFile || file.length() <= 0L) {
                            sharedExoPlayer.stop()
                            val fallbackUrl = activeMediaChannel?.backupUrl?.trim().orEmpty()
                            if (fallbackUrl.isNotBlank() && fallbackUrl != currentUrl) {
                                activeMediaChannel = activeMediaChannel?.copy(
                                    url = fallbackUrl,
                                    backupUrl = null
                                )
                                reloadNonce++
                            }
                            return@LaunchedEffect
                        }
                        Uri.fromFile(file)
                    }
                }

                val isLocalHls = currentUrl.substringBefore("?").endsWith(".m3u8", ignoreCase = true)
                val localMediaItem = MediaItem.Builder()
                    .setUri(localUri)
                    .apply {
                        if (isLocalHls) {
                            setMimeType(MimeTypes.APPLICATION_M3U8)
                        }
                    }
                    .build()

                val localDataSourceFactory = androidx.media3.datasource.DefaultDataSource.Factory(context)
                val localSource = if (isLocalHls) {
                    HlsMediaSource.Factory(localDataSourceFactory)
                        .setAllowChunklessPreparation(true)
                        .createMediaSource(localMediaItem)
                } else {
                    DefaultMediaSourceFactory(context)
                        .setDataSourceFactory(localDataSourceFactory)
                        .createMediaSource(localMediaItem)
                }

                sharedExoPlayer.setMediaSource(localSource)
            } else {
                val customSource = buildCustomMediaSourceForNewFormats(
                    context = context,
                    streamUrl = currentUrl,
                    baseHttpFactory = httpDataSourceFactory,
                    remoteExtraPatterns = remoteConfig.extraStreamPatterns,
                    remoteReferer = remoteConfig.customStreamReferer,
                    remoteOrigin = remoteConfig.customStreamOrigin
                )
                if (customSource != null) {
                    sharedExoPlayer.setMediaSource(customSource)
                } else {
                    sharedExoPlayer.setMediaItem(MediaItem.fromUri(currentUrl))
                }
            }

            sharedExoPlayer.volume = if (isMuted) 0f else 1f
            sharedExoPlayer.prepare()
            sharedExoPlayer.playWhenReady = true
        } else {
            sharedExoPlayer.stop()
        }
    }

    DisposableEffect(sharedExoPlayer, safeServerIndex, serverOptions, activeStreamUrl) {
        var sameServerRetryCount = 0

        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                val url = activeStreamUrl ?: return
                val isLocalFile = url.startsWith("file://", ignoreCase = true) ||
                    url.startsWith("content://", ignoreCase = true) ||
                    url.startsWith("/", ignoreCase = true)
                if (isLocalFile) return

                if (sameServerRetryCount < 1) {
                    sameServerRetryCount++
                    val retrySource = buildCustomMediaSourceForNewFormats(
                        context = context,
                        streamUrl = url,
                        baseHttpFactory = httpDataSourceFactory,
                        remoteExtraPatterns = remoteConfig.extraStreamPatterns,
                        remoteReferer = remoteConfig.customStreamReferer,
                        remoteOrigin = remoteConfig.customStreamOrigin
                    )
                    sharedExoPlayer.stop()
                    if (retrySource != null) {
                        sharedExoPlayer.setMediaSource(retrySource)
                    } else {
                        sharedExoPlayer.setMediaItem(MediaItem.fromUri(url))
                    }
                    sharedExoPlayer.prepare()
                    sharedExoPlayer.playWhenReady = true
                } else {
                    val activeCandidateIndices = serverOptions.indices.filter { idx ->
                        idx != safeServerIndex && serverOptions[idx].active
                    }

                    if (activeCandidateIndices.isNotEmpty()) {
                        val nextIdx = activeCandidateIndices.firstOrNull { it > safeServerIndex }
                            ?: activeCandidateIndices.first()
                        selectedServerIndex = nextIdx
                        sameServerRetryCount = 0
                    } else {
                        sameServerRetryCount = 0
                        sharedExoPlayer.stop()
                    }
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    sameServerRetryCount = 0
                } else if (playbackState == Player.STATE_ENDED && !activeStreamUrl.isNullOrBlank()) {
                    sharedExoPlayer.seekToDefaultPosition()
                    sharedExoPlayer.prepare()
                    sharedExoPlayer.playWhenReady = true
                }
            }
        }

        sharedExoPlayer.addListener(listener)
        onDispose {
            sharedExoPlayer.removeListener(listener)
        }
    }

    DisposableEffect(sharedExoPlayer, overlayManager) {
        onDispose {
            overlayManager.destroy()
            sharedExoPlayer.release()
        }
    }

    val layoutDir = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDir,
        LocalAppTheme provides dynamicTheme
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(dynamicTheme.tileInner)
                .background(themeStyle.surfaceTint)
                .padding(
                    horizontal = if (showFullScreenPlayer) 0.dp else 14.dp,
                    vertical = if (showFullScreenPlayer) 0.dp else 12.dp
                )
        ) {
            if (showFullScreenPlayer && selectedChannel != null) {
                val activeMedia = activeMediaChannel
                if (activeMedia != null && !isMediaMiniWindow) {
                    val mediaKey = activeMedia.id.ifBlank { activeMedia.url }
                    LaunchedEffect(mediaKey) {
                        applyScreenOrientationForMode(activity, isLandscapeStream = true)
                    }
                    StandardMediaPlayerOverlay(
                        mediaKey = mediaKey,
                        title = activeMedia.name,
                        exoPlayer = sharedExoPlayer,
                        onBack = {
                            activeMediaChannel = null
                            isMiniWindow = false
                            isMediaMiniWindow = false
                            applyScreenOrientationForMode(activity, isLandscapeStream = false)
                        },
                        onEnterPip = {
                            val pos = sharedExoPlayer.currentPosition.coerceAtLeast(0L)
                            val dur = sharedExoPlayer.duration.coerceAtLeast(0L)
                            if (pos > 0L && dur > 0L) {
                                PlaybackProgressStore.saveProgress(
                                    context = context,
                                    key = mediaKey,
                                    positionMs = pos,
                                    durationMs = dur
                                )
                            }
                            miniMediaChannel = activeMedia
                            miniMediaKey = mediaKey
                            miniMediaTitle = activeMedia.name
                            isMiniWindow = false
                            isMediaMiniWindow = true
                            activeMediaChannel = null
                            applyScreenOrientationForMode(activity, isLandscapeStream = false)
                        },
                        onFallbackToOnline = {
                            val current = activeMediaChannel ?: activeMedia
                            val backup = current.backupUrl?.trim().orEmpty()
                            if (backup.isNotBlank() && backup != current.url) {
                                activeMediaChannel = current.copy(
                                    url = backup,
                                    backupUrl = null
                                )
                                reloadNonce++
                            }
                        }
                    )
                } else {
                    FullScreenStreamPlayer(
                        channel = selectedChannel,
                        exoPlayer = sharedExoPlayer,
                        selectedServerIndex = safeServerIndex,
                        isMuted = isMuted,
                        scaleMode = scaleMode,
                        isArabic = isArabic,
                        onToggleMute = { isMuted = !isMuted },
                        onCycleScaleMode = {
                            scaleMode = when (scaleMode) {
                                PlayerScaleMode.STRETCH -> PlayerScaleMode.FIT_16_9
                                PlayerScaleMode.FIT_16_9 -> PlayerScaleMode.STRETCH
                            }
                        },
                        onReload = { reloadNonce++ },
                        onEnterMiniWindow = {
                            if (overlayManager.hasOverlayPermission()) {
                                isMiniWindow = true
                                applyScreenOrientationForMode(activity, isLandscapeStream = false)
                            } else {
                                overlayManager.requestOverlayPermission(activity)
                            }
                        },
                        onSelectServer = { idx -> selectedServerIndex = idx },
                        onBackToChannels = {
                            selectedChannelId = null
                            activeMediaChannel = null
                            selectedServerIndex = 0
                            isMiniWindow = false
                            applyScreenOrientationForMode(activity, isLandscapeStream = false)
                        }
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    val appTheme = LocalAppTheme.current
                    if (showUpdateBanner) {
                        Surface(
                            color = Color(0xFF16A34A),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = updateConfig?.title?.takeIf { it.isNotBlank() } ?: "يتوفر تحديث جديد للتطبيق",
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(updateConfig!!.url))
                                        context.startActivity(intent)
                                    }
                                ) {
                                    Text("تحديث")
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(appTheme.panel)
                            .border(1.dp, appTheme.border, RoundedCornerShape(22.dp))
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(appTheme.tileInner)
                                    .border(1.dp, appTheme.accent, RoundedCornerShape(10.dp))
                                    .clickable { showCastDialog = true },
                                contentAlignment = Alignment.Center
                            ) {
                                TvCastMarkIcon(
                                    tint = TextWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Text(
                            text = if (isArabic) "علي كاظم سبورت" else "Ali Kazem Sport",
                            color = TextWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )

                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(appTheme.accent.copy(alpha = 0.85f), appTheme.tileInner)
                                    )
                                )
                                .border(2.dp, appTheme.accent, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            val logoDrawableId = rememberDrawableId(appLogoAsset)
                            if (logoDrawableId != 0) {
                                Image(
                                    painter = painterResource(id = logoDrawableId),
                                    contentDescription = "Ali Kazem SPORTS",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Text(
                                    text = "Ali Kazem\nSPORTS",
                                    color = Color(0xFFFEF5E9),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 9.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = 74.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // الصف الأول: قنوات البث | ملخصات
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(appTheme.panel)
                                        .border(1.dp, appTheme.border, RoundedCornerShape(20.dp))
                                        .padding(6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TopNavTab(
                                        label = if (isArabic) "قنوات البث" else "Live TV",
                                        iconGlyph = "▣",
                                        selected = selectedTab == 2,
                                        onClick = {
                                            if (selectedTab != 2) {
                                                if (tabHistory.lastOrNull() != selectedTab) tabHistory.add(selectedTab)
                                                selectedTab = 2
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        accentColor = appTheme.accent
                                    )
                                    TopNavTab(
                                        label = if (isArabic) "ملخصات" else "Highlights",
                                        iconGlyph = "▶",
                                        selected = selectedTab == 3,
                                        onClick = {
                                            if (selectedTab != 3) {
                                                if (tabHistory.lastOrNull() != selectedTab) tabHistory.add(selectedTab)
                                                selectedTab = 3
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        accentColor = appTheme.accent
                                    )
                                }

                                // الصف الثاني: ألعاب | مسلسلات | أفلام | اعدادات
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(appTheme.panel)
                                        .border(1.dp, appTheme.border, RoundedCornerShape(20.dp))
                                        .padding(6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TopNavTab(
                                        label = if (isArabic) "ألعاب" else "Games",
                                        iconGlyph = "❖",
                                        selected = selectedTab == 7,
                                        onClick = {
                                            if (selectedTab != 7) {
                                                if (tabHistory.lastOrNull() != selectedTab) tabHistory.add(selectedTab)
                                                selectedTab = 7
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        accentColor = appTheme.accent
                                    )
                                    TopNavTab(
                                        label = if (isArabic) "مسلسلات" else "Series",
                                        iconGlyph = "★",
                                        selected = selectedTab == 4,
                                        onClick = {
                                            if (selectedTab != 4) {
                                                if (tabHistory.lastOrNull() != selectedTab) tabHistory.add(selectedTab)
                                                selectedTab = 4
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        accentColor = appTheme.accent
                                    )
                                    TopNavTab(
                                        label = if (isArabic) "أفلام" else "Movies",
                                        iconGlyph = "◈",
                                        selected = selectedTab == 5,
                                        onClick = {
                                            if (selectedTab != 5) {
                                                if (tabHistory.lastOrNull() != selectedTab) tabHistory.add(selectedTab)
                                                selectedTab = 5
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        accentColor = appTheme.accent
                                    )
                                    TopNavTab(
                                        label = if (isArabic) "اعدادات" else "Accounts",
                                        iconGlyph = "◉",
                                        selected = selectedTab == 6,
                                        onClick = {
                                            if (selectedTab != 6) {
                                                if (tabHistory.lastOrNull() != selectedTab) tabHistory.add(selectedTab)
                                                selectedTab = 6
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        accentColor = appTheme.accent
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            val cachedMedia = remember(context) {
                                val ctx = context.applicationContext
                                AllRemoteMediaData(
                                    highlights = parseRemoteMediaCategories(loadMediaCache(ctx, "highlights.json")),
                                    series = parseRemoteMediaCategories(loadMediaCache(ctx, "series.json")),
                                    movies = parseRemoteMediaCategories(loadMediaCache(ctx, "movies.json")),
                                    games = parseRemoteMediaCategories(loadMediaCache(ctx, "games.json"))
                                )
                            }
                            var remoteMedia by remember { mutableStateOf(cachedMedia) }
                            var mediaReloadKey by remember { mutableIntStateOf(0) }
                            var isLoadingMedia by remember { mutableStateOf(false) }

                            LaunchedEffect(mediaReloadKey) {
                                val hasCached = remoteMedia.highlights.isNotEmpty() ||
                                    remoteMedia.series.isNotEmpty() ||
                                    remoteMedia.movies.isNotEmpty() ||
                                    remoteMedia.games.isNotEmpty()
                                if (!hasCached) isLoadingMedia = true
                                try {
                                    val latest = fetchAllRemoteMediaData()
                                    if (
                                        latest.highlights.isNotEmpty() ||
                                        latest.series.isNotEmpty() ||
                                        latest.movies.isNotEmpty() ||
                                        latest.games.isNotEmpty()
                                    ) {
                                        remoteMedia = latest
                                    }
                                } finally {
                                    isLoadingMedia = false
                                }
                            }

                            var searchQuery by remember { mutableStateOf("") }

                            LaunchedEffect(selectedTab) {
                                searchQuery = ""
                            }

                            if (selectedTab in listOf(3, 4, 5)) {
                                MediaSearchBox(
                                    query = searchQuery,
                                    onQueryChange = { searchQuery = it },
                                    accentColor = themeStyle.accent,
                                    borderTint = themeStyle.borderTint,
                                    isArabic = isArabic,
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )
                            }

                            val q = remember(searchQuery) { normalizeSearchText(searchQuery) }
                            when (selectedTab) {
                                2 -> {
                                    if (activeCategory == null) {
                                        CategoriesGridView(
                                            categories = liveCategories,
                                            onSelectCategory = { cat -> activeCategoryId = cat.id }
                                        )
                                    } else {
                                        CategoryChannelsGridView(
                                            category = activeCategory,
                                            selectedChannel = selectedChannel,
                                            isArabic = isArabic,
                                            onBackToCategories = { activeCategoryId = null },
                                            onSelectChannel = { ch ->
                                                val availableServers = ch.effectiveServers()
                                                val activeIndices = availableServers.indices.filter { availableServers[it].active }
                                                selectedServerIndex = if (activeIndices.isNotEmpty()) {
                                                    activeIndices[Random.nextInt(activeIndices.size)]
                                                } else {
                                                    0
                                                }
                                                selectedChannelId = ch.id
                                                isMiniWindow = false
                                                applyScreenOrientationForMode(activity, isLandscapeStream = true)
                                            }
                                        )
                                    }
                                }
                                3 -> {
                                    val filteredHighlights = remember(remoteMedia.highlights, q, selectedHighlightCategoryId) {
                                        if (q.isBlank()) {
                                            remoteMedia.highlights
                                        } else {
                                            remoteMedia.highlights.mapNotNull { cat ->
                                                if (cat.id == selectedHighlightCategoryId) {
                                                    cat.copy(items = cat.items.filter { matchesEntryExact(it, q) })
                                                } else {
                                                    val matchedItems = cat.items.filter { matchesEntryExact(it, q) }
                                                    val catMatches = normalizeSearchText(cat.title).contains(q)
                                                    when {
                                                        matchedItems.isNotEmpty() -> cat.copy(items = matchedItems)
                                                        catMatches -> cat
                                                        else -> null
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    RemoteMediaTabScreen(
                                        items = filteredHighlights,
                                        emptyTitle = if (isArabic) "لا توجد ملخصات حالياً" else "No highlights yet",
                                        emptySubtitle = if (isArabic) "سيتم إضافة الملخصات قريباً" else "Highlights will be added soon",
                                        selectedCategoryId = selectedHighlightCategoryId,
                                        isLoading = isLoadingMedia,
                                        searchQuery = q,
                                        onSelectCategory = { selectedHighlightCategoryId = it },
                                        onItemClick = { item ->
                                            if (item.url.isNotBlank()) {
                                                selectedChannelId = null
                                                selectedServerIndex = 0
                                                isMiniWindow = false
                                                isMediaMiniWindow = false
                                                activeMediaChannel = item.toChannelItem(
                                                    defaultBadge = if (isArabic) "ملخص" else "VOD"
                                                )
                                                applyScreenOrientationForMode(activity, isLandscapeStream = true)
                                            }
                                        },
                                        onDownloadClick = { mediaItem ->
                                            triggerMediaDownload(
                                                context = context,
                                                item = mediaItem,
                                                typeLabel = if (isArabic) "ملخص" else "VOD",
                                                currentDownloads = downloads,
                                                onUpdated = { downloads = it }
                                            )
                                        },
                                    )
                                }
                                4 -> {
                                    val filteredSeries = remember(remoteMedia.series, q, selectedSeriesCategoryId) {
                                        if (q.isBlank()) {
                                            remoteMedia.series
                                        } else {
                                            remoteMedia.series.mapNotNull { cat ->
                                                if (cat.id == selectedSeriesCategoryId) {
                                                    cat.copy(items = cat.items.filter { matchesEntryExact(it, q) })
                                                } else {
                                                    val matchedItems = cat.items.filter { matchesEntryExact(it, q) }
                                                    val catMatches = normalizeSearchText(cat.title).contains(q)
                                                    when {
                                                        matchedItems.isNotEmpty() -> cat.copy(items = matchedItems)
                                                        catMatches -> cat
                                                        else -> null
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    RemoteMediaTabScreen(
                                        items = filteredSeries,
                                        emptyTitle = if (isArabic) "لا توجد مسلسلات حالياً" else "No series yet",
                                        emptySubtitle = if (isArabic) "سيتم إضافة المسلسلات قريباً" else "Series will be added soon",
                                        selectedCategoryId = selectedSeriesCategoryId,
                                        isLoading = isLoadingMedia,
                                        searchQuery = q,
                                        onSelectCategory = { selectedSeriesCategoryId = it },
                                        onItemClick = { item ->
                                            val targetUrl = item.url.ifBlank { item.episodes.firstOrNull()?.url.orEmpty() }
                                            if (targetUrl.isNotBlank()) {
                                                val playableItem = if (item.url.isBlank()) item.copy(url = targetUrl) else item
                                                selectedChannelId = null
                                                selectedServerIndex = 0
                                                isMiniWindow = false
                                                isMediaMiniWindow = false
                                                activeMediaChannel = playableItem.toChannelItem(
                                                    defaultBadge = if (isArabic) "مسلسل" else "SERIES"
                                                )
                                                applyScreenOrientationForMode(activity, isLandscapeStream = playableItem.landscape)
                                            }
                                        },
                                        onDownloadClick = { mediaItem ->
                                            triggerMediaDownload(
                                                context = context,
                                                item = mediaItem,
                                                typeLabel = if (isArabic) "مسلسل" else "SERIES",
                                                currentDownloads = downloads,
                                                onUpdated = { downloads = it }
                                            )
                                        },
                                        onDownloadEpisode = { episodeItem ->
                                            triggerMediaDownload(
                                                context = context,
                                                item = episodeItem,
                                                typeLabel = if (isArabic) "مسلسل" else "SERIES",
                                                currentDownloads = downloads,
                                                onUpdated = { downloads = it }
                                            )
                                        }
                                    )
                                }
                                5 -> {
                                    val filteredMovies = remember(remoteMedia.movies, q, selectedMoviesCategoryId) {
                                        if (q.isBlank()) {
                                            remoteMedia.movies
                                        } else {
                                            remoteMedia.movies.mapNotNull { cat ->
                                                if (cat.id == selectedMoviesCategoryId) {
                                                    cat.copy(items = cat.items.filter { matchesEntryExact(it, q) })
                                                } else {
                                                    val matchedItems = cat.items.filter { matchesEntryExact(it, q) }
                                                    val catMatches = normalizeSearchText(cat.title).contains(q)
                                                    when {
                                                        matchedItems.isNotEmpty() -> cat.copy(items = matchedItems)
                                                        catMatches -> cat
                                                        else -> null
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    RemoteMediaTabScreen(
                                        items = filteredMovies,
                                        emptyTitle = if (isArabic) "لا توجد أفلام حالياً" else "No movies yet",
                                        emptySubtitle = if (isArabic) "سيتم إضافة الأفلام قريباً" else "Movies will be added soon",
                                        selectedCategoryId = selectedMoviesCategoryId,
                                        isLoading = isLoadingMedia,
                                        searchQuery = q,
                                        onSelectCategory = { selectedMoviesCategoryId = it },
                                        onItemClick = { item ->
                                            if (item.url.isNotBlank()) {
                                                selectedChannelId = null
                                                selectedServerIndex = 0
                                                isMiniWindow = false
                                                isMediaMiniWindow = false
                                                activeMediaChannel = item.toChannelItem(
                                                    defaultBadge = if (isArabic) "فيلم" else "MOVIE"
                                                )
                                                applyScreenOrientationForMode(activity, isLandscapeStream = true)
                                            }
                                        },
                                        onDownloadClick = { mediaItem ->
                                            triggerMediaDownload(
                                                context = context,
                                                item = mediaItem,
                                                typeLabel = if (isArabic) "فيلم" else "MOVIE",
                                                currentDownloads = downloads,
                                                onUpdated = { downloads = it }
                                            )
                                        },
                                    )
                                }
                                7 -> {
                                    RemoteMediaTabScreen(
                                        items = remoteMedia.games,
                                        emptyTitle = if (isArabic) "لا توجد ألعاب حالياً" else "No games yet",
                                        emptySubtitle = if (isArabic) "سيتم إضافة الألعاب قريباً" else "Games will be added soon",
                                        selectedCategoryId = selectedGamesCategoryId,
                                        isLoading = isLoadingMedia,
                                        onSelectCategory = { selectedGamesCategoryId = it },
                                        onItemClick = { item ->
                                            if (item.url.isNotBlank()) {
                                                selectedChannelId = null
                                                selectedServerIndex = 0
                                                isMiniWindow = false
                                                isMediaMiniWindow = false
                                                activeMediaChannel = item.toChannelItem(
                                                    defaultBadge = if (isArabic) "لعبة" else "GAME"
                                                )
                                                applyScreenOrientationForMode(activity, isLandscapeStream = true)
                                            }
                                        }
                                    )
                                }
                                6 -> {
                                    val playDownload: (DownloadedMediaItem) -> Unit = { item ->
                                        val rawLocal = item.localUri?.trim().orEmpty()
                                        val cleanedPath = rawLocal.removePrefix("file://")
                                        val localFile = if (cleanedPath.startsWith("/")) java.io.File(cleanedPath) else null

                                        val hasValidLocalFile = localFile != null && UnifiedDownloadHub.isValidMediaFile(localFile)

                                        val targetUrl = when {
                                            hasValidLocalFile -> Uri.fromFile(localFile!!).toString()
                                            rawLocal.startsWith("content://") -> rawLocal
                                            item.url.isNotBlank() -> item.url.trim()
                                            else -> ""
                                        }

                                        if (targetUrl.isNotBlank()) {
                                            selectedChannelId = null
                                            selectedServerIndex = 0
                                            isMiniWindow = false
                                            isMediaMiniWindow = false
                                            activeMediaChannel = ChannelItem(
                                                id = item.id,
                                                name = item.title,
                                                url = targetUrl,
                                                backupUrl = if (hasValidLocalFile && item.url.isNotBlank()) item.url.trim() else null,
                                                logoAssetName = "",
                                                logoUrl = item.image.ifBlank { null },
                                                badgeText = item.type,
                                                badgeBg = selectedTheme.accent
                                            )
                                            applyScreenOrientationForMode(activity, isLandscapeStream = true)
                                        } else {
                                            android.widget.Toast.makeText(
                                                context,
                                                if (isArabic) "الملف غير موجود أو غير مكتمل" else "File missing or incomplete",
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                    val deleteDownload: (DownloadedMediaItem) -> Unit = { item ->
                                        UnifiedDownloadHub.deleteDownload(context, item.id, item.localUri)
                                        downloads = downloads.filterNot { it.id == item.id }
                                        AppSettingsStore.saveDownloads(context, downloads)
                                    }

                                    if (showDownloadsScreen) {
                                        DownloadsScreenContent(
                                            isArabic = isArabic,
                                            selectedTheme = selectedTheme,
                                            downloads = downloads,
                                            onBack = { showDownloadsScreen = false },
                                            onPlayDownload = playDownload,
                                            onDeleteDownload = deleteDownload
                                        )
                                    } else {
                                        SettingsTabContent(
                                            isArabic = isArabic,
                                            selectedTheme = selectedTheme,
                                            downloads = downloads,
                                            socialAccounts = accounts,
                                            onOpenDownloads = { showDownloadsScreen = true },
                                            onToggleLanguage = { newIsArabic ->
                                                isArabic = newIsArabic
                                                AppSettingsStore.saveArabic(context, newIsArabic)
                                            },
                                            onSelectTheme = { theme ->
                                                selectedTheme = theme
                                                AppSettingsStore.saveThemeColor(context, theme)
                                            },
                                            onPlayDownload = playDownload,
                                            onDeleteDownload = deleteDownload,
                                            onOpenSocialLink = { acc ->
                                                if (acc.url.isNotBlank()) {
                                                    runCatching {
                                                        context.startActivity(
                                                            Intent(Intent.ACTION_VIEW, Uri.parse(acc.url))
                                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        )
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                                else -> {
                                    AccountsTabView(accounts = accounts)
                                }
                            }
                        }

                        BottomPromoBanner(
                            bottomAd = remoteConfig.bottomAd,
                            isArabic = isArabic,
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }

        if (showCastDialog) {
            CastGuideDialog(
                isArabic = isArabic,
                onOpenCastSettings = { openCastSettings(context, activity) },
                onDismiss = { showCastDialog = false }
            )
        }
    }
}

@Composable
fun MediaSearchBox(
    query: String,
    onQueryChange: (String) -> Unit,
    accentColor: Color,
    borderTint: Color,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        placeholder = {
            Text(
                text = if (isArabic) "ابحث ..." else "Search movies, series, or highlights...",
                color = Color.White.copy(alpha = 0.6f),
                maxLines = 1
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Text("✕", color = Color.White.copy(alpha = 0.85f))
                }
            }
        },
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = accentColor,
            unfocusedBorderColor = borderTint,
            focusedContainerColor = PanelBg,
            unfocusedContainerColor = PanelBg,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = accentColor
        ),
        modifier = modifier.fillMaxWidth()
    )
}

private fun normalizeSearchText(text: String): String {
    return text.lowercase()
        .replace("\u064B", "").replace("\u064C", "").replace("\u064D", "")
        .replace("\u064E", "").replace("\u064F", "").replace("\u0650", "")
        .replace("\u0651", "").replace("\u0652", "").replace("\u0670", "")
        .replace('\u0623', '\u0627')
        .replace('\u0625', '\u0627')
        .replace('\u0622', '\u0627')
        .replace('\u0649', '\u064A')
        .replace('\u0629', '\u0647')
        .replace('\u0624', '\u0648')
        .replace('\u0626', '\u064A')
        .trim()
}

private fun tokenizeMatchQuery(rawQuery: String): Pair<List<String>, Boolean> {
    val normalized = normalizeSearchText(rawQuery)
        .replace("ضد", " vs ")
        .replace("versus", " vs ")
        .replace(" - ", " vs ")
        .replace("—", " vs ")

    val hasVs = normalized.contains(" vs ")
    val tokens = normalized
        .split(Regex("[\\s\\-/|،,]+"))
        .map { it.trim() }
        .filter { it.isNotBlank() && it != "vs" && it.length >= 2 }
        .distinct()

    return tokens to hasVs
}

private fun matchesEntryExact(entry: RemoteMediaEntry, rawQuery: String): Boolean {
    val trimmed = rawQuery.trim()
    if (trimmed.isEmpty()) return true

    val normQuery = normalizeSearchText(trimmed)
    val titleNorm = normalizeSearchText(entry.title)
    val subtitleNorm = normalizeSearchText(entry.subtitle)
    val epTitlesNorm = entry.episodes.map { normalizeSearchText(it.title) }

    val (tokens, isMatchQuery) = tokenizeMatchQuery(trimmed)
    if (tokens.isEmpty()) return titleNorm.contains(normQuery)

    val allHaystacks = buildList {
        add(titleNorm)
        if (subtitleNorm.isNotBlank()) add(subtitleNorm)
        addAll(epTitlesNorm)
    }

    if (isMatchQuery || tokens.size >= 2) {
        return allHaystacks.any { hay -> tokens.all { token -> hay.contains(token) } }
    }

    val single = tokens.first()
    return titleNorm.contains(single) ||
        subtitleNorm.contains(single) ||
        epTitlesNorm.any { it.contains(single) }
}

@Composable
private fun DownloadsScreenContent(
    isArabic: Boolean,
    selectedTheme: AppThemeColor,
    downloads: List<DownloadedMediaItem>,
    onBack: () -> Unit,
    onPlayDownload: (DownloadedMediaItem) -> Unit,
    onDeleteDownload: (DownloadedMediaItem) -> Unit
) {
    val context = LocalContext.current
    val downloadStates by UnifiedDownloadHub.states.collectAsState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(selectedTheme.panel)
                .border(1.dp, selectedTheme.border, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.clickable(onClick = onBack)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = if (isArabic) "رجوع" else "Back",
                    tint = Color.White
                )
                Text(
                    text = if (isArabic) "رجوع" else "Back",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
            Text(
                text = if (isArabic) "التنزيلات (${downloads.size})" else "Downloads (${downloads.size})",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp
            )
        }

        if (downloads.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isArabic) "لا توجد تنزيلات حالياً" else "No downloads yet",
                    color = TextMuted,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(downloads, key = { it.id }) { item ->
                    val localFile = item.localUri
                        ?.takeIf { it.isNotBlank() }
                        ?.let { java.io.File(it.removePrefix("file://")) }
                    val isReady = localFile != null && UnifiedDownloadHub.isValidMediaFile(localFile)
                    val liveState = downloadStates[item.id]
                    val progress = liveState?.progress ?: if (isReady) 100 else 0
                    val status = liveState?.status

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = selectedTheme.panel,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, selectedTheme.border)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = if (isReady) {
                                            if (isArabic) "${item.type} • جاهز للتشغيل" else "${item.type} • Ready"
                                        } else {
                                            if (isArabic) "${item.type} • قيد التحميل أو غير مكتمل" else "${item.type} • Downloading"
                                        },
                                        color = if (isReady) selectedTheme.accent else TextMuted,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                IconButton(onClick = { onDeleteDownload(item) }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = if (isArabic) "حذف" else "Delete",
                                        tint = LiveRed
                                    )
                                }
                            }

                            if (status == DownloadStatus.RUNNING || status == DownloadStatus.PAUSED || status == DownloadStatus.QUEUED || !isReady) {
                                Text(
                                    text = if (isArabic) "التقدم: $progress%" else "Progress: $progress%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                                LinearProgressIndicator(
                                    progress = { (progress.coerceIn(0, 100)) / 100f },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { onPlayDownload(item) },
                                    colors = ButtonDefaults.buttonColors(containerColor = selectedTheme.accent),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (isArabic) "تشغيل" else "Play",
                                        color = Color.White,
                                        fontSize = 12.sp
                                    )
                                }

                                if (status == DownloadStatus.RUNNING || status == DownloadStatus.QUEUED) {
                                    TextButton(
                                        onClick = { UnifiedDownloadHub.togglePause(context, item.id) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(if (isArabic) "إيقاف مؤقت" else "Pause", fontSize = 12.sp)
                                    }
                                } else if (status == DownloadStatus.PAUSED || status == DownloadStatus.FAILED || !isReady) {
                                    TextButton(
                                        onClick = { UnifiedDownloadHub.startOrResume(context, item, autoResume = false) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(if (isArabic) "استئناف" else "Resume", fontSize = 12.sp)
                                    }
                                }

                                if (status == DownloadStatus.RUNNING || status == DownloadStatus.QUEUED || status == DownloadStatus.PAUSED || status == DownloadStatus.FAILED) {
                                    TextButton(
                                        onClick = { UnifiedDownloadHub.cancel(context, item.id) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (isArabic) "إلغاء" else "Cancel",
                                            color = LiveRed,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTabContent(
    isArabic: Boolean,
    selectedTheme: AppThemeColor,
    downloads: List<DownloadedMediaItem>,
    socialAccounts: List<SocialAccountItem>,
    onOpenDownloads: () -> Unit,
    onToggleLanguage: (Boolean) -> Unit,
    onSelectTheme: (AppThemeColor) -> Unit,
    onPlayDownload: (DownloadedMediaItem) -> Unit,
    onDeleteDownload: (DownloadedMediaItem) -> Unit,
    onOpenSocialLink: (SocialAccountItem) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (isArabic) "الإعدادات" else "Settings",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = selectedTheme.panel,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, selectedTheme.border)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "لغة التطبيق (العربية / English)" else "App Language (Arabic / English)",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                    Switch(
                        checked = !isArabic,
                        onCheckedChange = { checkedEn -> onToggleLanguage(!checkedEn) }
                    )
                }
                HorizontalDivider(color = selectedTheme.border.copy(alpha = 0.6f))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isArabic) "لون الواجهة" else "Theme Color",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppThemeColor.entries.forEach { theme ->
                            val active = theme == selectedTheme
                            Surface(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clickable { onSelectTheme(theme) },
                                shape = CircleShape,
                                color = theme.accent,
                                border = BorderStroke(
                                    width = if (active) 3.dp else 1.dp,
                                    color = if (active) Color.White else Color.Transparent
                                )
                            ) {}
                        }
                    }
                }
                HorizontalDivider(color = selectedTheme.border.copy(alpha = 0.6f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenDownloads)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "التنزيلات (${downloads.size})" else "Downloads (${downloads.size})",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (isArabic) "فتح الصفحة ←" else "Open →",
                        color = selectedTheme.accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                HorizontalDivider(color = selectedTheme.border.copy(alpha = 0.6f))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isArabic) "حساباتي" else "My Accounts",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                    socialAccounts.forEach { acc ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenSocialLink(acc) }
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(acc.title, color = Color.White)
                            Text(if (isArabic) "فتح" else "Open", color = selectedTheme.accent, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RemoteCrestBadge(
    crestUrl: String?,
    fallbackLabel: String,
    modifier: Modifier = Modifier,
    fillPoster: Boolean = false
) {
    var bitmap by remember(crestUrl) {
        mutableStateOf(crestUrl?.let { CrestMemoryCache.get(it) })
    }
    LaunchedEffect(crestUrl) {
        if (bitmap == null && !crestUrl.isNullOrBlank()) {
            bitmap = fetchBitmapFromUrl(crestUrl)
        }
    }
    Box(
        modifier = modifier
            .then(if (fillPoster) Modifier.fillMaxSize() else Modifier.size(36.dp))
            .clip(RoundedCornerShape(if (fillPoster) 0.dp else 10.dp))
            .background(Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = fallbackLabel,
                contentScale = if (fillPoster) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (fillPoster) Modifier else Modifier.padding(3.dp))
            )
        } else {
            Text(
                text = fallbackLabel.take(2),
                color = LocalAppTheme.current.accent,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TopNavTab(
    label: String,
    iconGlyph: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = LocalAppTheme.current.accent
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accentColor else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = iconGlyph,
                color = if (selected) Color.White else TextMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                color = if (selected) Color.White else TextMuted,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CategoriesGridView(
    categories: List<CategoryItem>,
    onSelectCategory: (CategoryItem) -> Unit
) {
    val appTheme = LocalAppTheme.current
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 84.dp)
    ) {
        items(categories, key = { it.id.name }) { category ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(appTheme.tile)
                    .border(1.dp, appTheme.border, RoundedCornerShape(12.dp))
                    .clickable { onSelectCategory(category) }
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Transparent),
                    contentAlignment = Alignment.Center
                ) {
                    BrandLogoBadge(
                        assetName = category.logoAssetName,
                        logoUrl = category.logoUrl,
                        badgeText = category.badgeText,
                        badgeBg = category.badgeBg,
                        badgeTextColor = category.badgeTextColor
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = category.name,
                    color = TextWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    lineHeight = 14.sp,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 28.dp)
                )
            }
        }
    }
}

@Composable
private fun CategoryChannelsGridView(
    category: CategoryItem,
    selectedChannel: ChannelItem?,
    isArabic: Boolean,
    onBackToCategories: () -> Unit,
    onSelectChannel: (ChannelItem) -> Unit
) {
    val appTheme = LocalAppTheme.current
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(appTheme.panel)
                .border(1.dp, appTheme.border, RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(appTheme.accent.copy(alpha = 0.16f))
                    .clickable(onClick = onBackToCategories)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = if (isArabic) "رجوع" else "Back",
                    tint = appTheme.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isArabic) "الباقات" else "Packages",
                    color = appTheme.accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            Text(
                text = category.name,
                color = TextWhite,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )

            Text(
                text = "${category.channels.size}",
                color = TextMuted,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(appTheme.tile)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 84.dp)
        ) {
            items(category.channels, key = { it.id }) { channel ->
                val isSelected = selectedChannel?.id == channel.id
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(appTheme.tile)
                        .border(
                            width = if (isSelected) 2.dp else 1.5.dp,
                            color = if (isSelected) appTheme.accent else appTheme.border,
                            shape = RoundedCornerShape(20.dp)
                        )
                        .clickable { onSelectChannel(channel) }
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp)
                            .background(Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        BrandLogoBadge(
                            assetName = channel.logoAssetName,
                            logoUrl = channel.logoUrl ?: category.logoUrl,
                            badgeText = channel.badgeText,
                            badgeBg = Color.Transparent,
                            badgeTextColor = channel.badgeTextColor
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = channel.name,
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        lineHeight = 13.5.sp,
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 28.dp)
                    )
                }
            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun FullScreenStreamPlayer(
    channel: ChannelItem,
    exoPlayer: ExoPlayer,
    selectedServerIndex: Int,
    isMuted: Boolean,
    scaleMode: PlayerScaleMode,
    isArabic: Boolean,
    onToggleMute: () -> Unit,
    onCycleScaleMode: () -> Unit,
    onReload: () -> Unit,
    onEnterMiniWindow: () -> Unit,
    onSelectServer: (Int) -> Unit,
    onBackToChannels: () -> Unit,
    onFallbackToOnline: (() -> Unit)? = null
) {
    var controlsVisible by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var hasError by remember { mutableStateOf(false) }
    val view = LocalView.current
    val appTheme = LocalAppTheme.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }
    val serverOptions = remember(channel) {
        channel.effectiveServers()
    }
    val activeServerIndices = remember(serverOptions) {
        serverOptions.indices.filter { serverOptions[it].active }
    }
    val displayServerIndices = remember(serverOptions, activeServerIndices) {
        if (activeServerIndices.isNotEmpty()) activeServerIndices else serverOptions.indices.toList()
    }

    DisposableEffect(exoPlayer) {
        isBuffering = exoPlayer.playbackState == Player.STATE_BUFFERING
        hasError = exoPlayer.playerError != null
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    hasError = false
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                hasError = true
                isBuffering = false
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
        }
    }

    LaunchedEffect(controlsVisible, isBuffering, hasError) {
        if (controlsVisible && !isBuffering && !hasError) {
            delay(4500)
            controlsVisible = false
        }
    }

    val resizeModeValue = when (scaleMode) {
        PlayerScaleMode.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        PlayerScaleMode.FIT_16_9 -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { controlsVisible = !controlsVisible }
                )
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = resizeModeValue
                    setKeepContentOnPlayerReset(true)
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                }
            },
            update = { playerView ->
                playerView.player = exoPlayer
                playerView.resizeMode = resizeModeValue
            },
            modifier = Modifier.fillMaxSize()
        )

        if (isBuffering && !hasError) {
            CircularProgressIndicator(
                color = appTheme.accent,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        if (hasError) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.82f))
                    .border(1.dp, appTheme.border, RoundedCornerShape(16.dp))
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isArabic) "تعذر تشغيل السيرفر حالياً" else "Stream unavailable on this server",
                    color = TextWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(appTheme.accent)
                            .clickable(onClick = onReload)
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = if (isArabic) "إعادة المحاولة" else "Retry",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    val fallbackAction = onFallbackToOnline
                    if (fallbackAction != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(PanelBg)
                                .border(1.dp, appTheme.accent, RoundedCornerShape(10.dp))
                                .clickable(onClick = fallbackAction)
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = if (isArabic) "تشغيل من الرابط" else "Play Online",
                                color = appTheme.accent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                    if (displayServerIndices.size > 1) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(PanelBg)
                                .border(1.dp, appTheme.accent, RoundedCornerShape(10.dp))
                                .clickable {
                                    val pos = displayServerIndices.indexOf(selectedServerIndex)
                                    val nextIdx = if (pos >= 0) {
                                        displayServerIndices[(pos + 1) % displayServerIndices.size]
                                    } else {
                                        displayServerIndices.first()
                                    }
                                    onSelectServer(nextIdx)
                                }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = if (isArabic) "تبديل السيرفر" else "Switch Server",
                                color = appTheme.accent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        if (controlsVisible) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(Color.Black.copy(alpha = 0.62f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onBackToChannels)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isArabic) "رجوع" else "Back",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = channel.name,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(appTheme.tileInner.copy(alpha = 0.85f))
                            .clickable(onClick = onReload),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "↻",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(appTheme.accent)
                            .clickable(onClick = onCycleScaleMode),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (scaleMode == PlayerScaleMode.STRETCH) "⛶" else "▭",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            maxLines = 1
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(appTheme.accent)
                            .clickable(onClick = onEnterMiniWindow),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "⧉",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (isMuted) LiveRed else appTheme.tileInner.copy(alpha = 0.85f))
                            .clickable(onClick = onToggleMute),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isMuted) "🔇" else "🔊",
                            color = Color.White,
                            fontSize = 14.sp
                        )
                    }

                    val reversedServerIndices = remember(displayServerIndices) {
                        displayServerIndices.asReversed()
                    }

                    androidx.compose.foundation.lazy.LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(
                            count = reversedServerIndices.size,
                            key = { revIdx -> reversedServerIndices[revIdx] }
                        ) { revIdx ->
                            val actualIdx = reversedServerIndices[revIdx]
                            val activeSrv = actualIdx == selectedServerIndex
                            val serverNumber = displayServerIndices.size - revIdx
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (activeSrv) appTheme.accent else Color(0xFF1A241E).copy(alpha = 0.85f))
                                    .clickable { onSelectServer(actualIdx) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$serverNumber",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountsTabView(accounts: List<SocialAccountItem>) {
    val context = LocalContext.current
    val appTheme = LocalAppTheme.current
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 20.dp)
    ) {
        items(accounts, key = { it.id }) { acc ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(appTheme.tile)
                    .border(1.5.dp, appTheme.border, RoundedCornerShape(20.dp))
                    .clickable {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(acc.url))
                        context.startActivity(intent)
                    }
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(appTheme.panel),
                    contentAlignment = Alignment.Center
                ) {
                    BrandLogoBadge(
                        assetName = acc.logoAssetName,
                        logoUrl = acc.logoUrl,
                        badgeText = acc.fallbackGlyph,
                        badgeBg = acc.badgeBg,
                        badgeTextColor = acc.badgeTextColor
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = acc.title,
                    color = TextWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BrandLogoBadge(
    assetName: String,
    logoUrl: String? = null,
    badgeText: String,
    badgeBg: Color,
    badgeTextColor: Color
) {
    val drawableId = rememberDrawableId(assetName)
    var remoteBitmap by remember(logoUrl) {
        mutableStateOf(logoUrl?.let { CrestMemoryCache.get(it) })
    }

    LaunchedEffect(logoUrl) {
        if (!logoUrl.isNullOrBlank()) {
            val cached = CrestMemoryCache.get(logoUrl)
            if (cached != null) {
                remoteBitmap = cached
            } else {
                val fetched = fetchBitmapFromUrl(logoUrl)
                if (fetched != null) {
                    CrestMemoryCache.put(logoUrl, fetched)
                    remoteBitmap = fetched
                }
            }
        } else {
            remoteBitmap = null
        }
    }

    if (remoteBitmap != null) {
        Image(
            bitmap = remoteBitmap!!.asImageBitmap(),
            contentDescription = badgeText,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        )
    } else if (drawableId != 0) {
        Image(
            painter = painterResource(id = drawableId),
            contentDescription = badgeText,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        )
    } else {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Transparent)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = badgeText,
                color = badgeTextColor,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun rememberDrawableId(name: String): Int {
    val context = LocalContext.current
    return remember(name) {
        if (name.isBlank()) 0
        else context.resources.getIdentifier(name, "drawable", context.packageName)
    }
}

data class RemoteUpdateConfig(
    val enabled: Boolean = false,
    val latestVersionCode: Int = 0,
    val latestVersionName: String = "",
    val title: String = "",
    val url: String = ""
)

suspend fun fetchRemoteUpdateConfig(configUrl: String): RemoteUpdateConfig? =
    withContext(Dispatchers.IO) {
        try {
            val separator = if (configUrl.contains("?")) "&" else "?"
            val noCacheUrl = "$configUrl${separator}t=${System.currentTimeMillis()}"
            val connection = (URL(noCacheUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
            }
            val raw = connection.inputStream.bufferedReader().use { it.readText() }
            connection.disconnect()

            val json = JSONObject(raw)
            RemoteUpdateConfig(
                enabled = json.optBoolean("enabled", false),
                latestVersionCode = json.optInt("latest_version_code", 0),
                latestVersionName = json.optString("latest_version_name", ""),
                title = json.optString("title", "يتوفر تحديث جديد للتطبيق"),
                url = json.optString("url", "https://alikazem2077-dev.github.io/ali-store/")
            )
        } catch (_: Exception) {
            null
        }
    }

private const val RAW_BASE_URL =
    "https://raw.githubusercontent.com/lylykazm667-ai/ali-sport/main"

private fun parseRemoteMediaEntry(obj: JSONObject?): RemoteMediaEntry? {
    if (obj == null) return null
    val id = obj.optString("id", "").trim()
    val title = obj.optString("title", "").trim()
    val subtitle = obj.optString("subtitle", "").trim()
    val badge = obj.optString("badge", "").trim()
    val image = obj.optString("image", "").trim()
    val url = obj.optString("url", "").trim()
    val landscape = obj.optBoolean("landscape", true)

    val episodesList = mutableListOf<EpisodeEntry>()
    val epArr = obj.optJSONArray("episodes")
    if (epArr != null) {
        for (i in 0 until epArr.length()) {
            val epObj = epArr.optJSONObject(i) ?: continue
            val epUrl = epObj.optString("url", "").trim()
            if (epUrl.isBlank()) continue
            episodesList.add(
                EpisodeEntry(
                    episode = epObj.optInt("episode", i + 1),
                    title = epObj.optString("title", "الحلقة ${i + 1}").trim(),
                    url = epUrl,
                    image = epObj.optString("image", "").trim()
                )
            )
        }
    }

    if (title.isBlank() && url.isBlank() && episodesList.isEmpty()) return null

    return RemoteMediaEntry(
        id = id,
        title = title,
        subtitle = subtitle,
        badge = badge,
        image = image,
        url = url,
        landscape = landscape,
        episodes = episodesList
    )
}

private fun parseRemoteMediaCategories(rawText: String): List<RemoteMediaCategory> {
    val trimmed = rawText.trim()
    if (trimmed.isEmpty()) return emptyList()

    return try {
        if (trimmed.startsWith("[")) {
            val array = JSONArray(trimmed)
            val entries = mutableListOf<RemoteMediaEntry>()
            for (i in 0 until array.length()) {
                parseRemoteMediaEntry(array.optJSONObject(i))?.let { entries.add(it) }
            }
            if (entries.isEmpty()) emptyList()
            else listOf(
                RemoteMediaCategory(
                    id = "default",
                    title = "",
                    logo = "",
                    items = entries
                )
            )
        } else {
            val root = JSONObject(trimmed)
            val sectionsArray = root.optJSONArray("sections") ?: return emptyList()
            val categories = mutableListOf<RemoteMediaCategory>()

            for (i in 0 until sectionsArray.length()) {
                val secObj = sectionsArray.optJSONObject(i) ?: continue
                val id = secObj.optString("id", "section_$i").trim()
                val title = secObj.optString("title", "").trim()
                val logo = secObj.optString("logo", "").trim()
                val itemsArray = secObj.optJSONArray("items") ?: JSONArray()

                val items = mutableListOf<RemoteMediaEntry>()
                for (j in 0 until itemsArray.length()) {
                    parseRemoteMediaEntry(itemsArray.optJSONObject(j))?.let { items.add(it) }
                }

                categories.add(
                    RemoteMediaCategory(
                        id = id,
                        title = title,
                        logo = logo,
                        items = items
                    )
                )
            }
            categories
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private fun fetchRawText(urlString: String): String {
    val bustUrl = if (urlString.contains("?")) {
        "$urlString&_t=${System.currentTimeMillis()}"
    } else {
        "$urlString?_t=${System.currentTimeMillis()}"
    }

    var lastError = ""
    repeat(2) { attempt ->
        try {
            val connection = (URL(bustUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
            }
            val code = connection.responseCode
            if (code in 200..299) {
                return connection.inputStream.bufferedReader().use { it.readText() }
            }
            lastError = "HTTP $code"
            connection.disconnect()
        } catch (e: Exception) {
            lastError = e.message ?: "error"
        }
        if (attempt == 0) Thread.sleep(400)
    }
    android.util.Log.w("RemoteMedia", "fetchRawText failed for $urlString: $lastError")
    return ""
}

private const val MEDIA_CACHE_PREFS = "alikazem_media_cache_v1"

private fun saveMediaCache(context: Context, key: String, raw: String) {
    if (raw.isBlank()) return
    context.getSharedPreferences(MEDIA_CACHE_PREFS, Context.MODE_PRIVATE)
        .edit().putString(key, raw).apply()
}

private fun loadMediaCache(context: Context, key: String): String {
    return context.getSharedPreferences(MEDIA_CACHE_PREFS, Context.MODE_PRIVATE)
        .getString(key, "").orEmpty()
}

suspend fun fetchAllRemoteMediaData(): AllRemoteMediaData = withContext(Dispatchers.IO) {
    val ctx = AppContextHolder.appContext

    suspend fun loadWithCache(fileName: String): List<RemoteMediaCategory> {
        val remote = fetchRawText("$RAW_BASE_URL/$fileName")
        val parsedRemote = parseRemoteMediaCategories(remote)
        if (parsedRemote.isNotEmpty()) {
            ctx?.let { saveMediaCache(it, fileName, remote) }
            return parsedRemote
        }

        val cachedRaw = ctx?.let { loadMediaCache(it, fileName) }.orEmpty()
        return parseRemoteMediaCategories(cachedRaw)
    }

    val highlightsDeferred = async { loadWithCache("highlights.json") }
    val seriesDeferred = async { loadWithCache("series.json") }
    val moviesDeferred = async { loadWithCache("movies.json") }
    val gamesDeferred = async { loadWithCache("games.json") }

    AllRemoteMediaData(
        highlights = highlightsDeferred.await(),
        series = seriesDeferred.await(),
        movies = moviesDeferred.await(),
        games = gamesDeferred.await()
    )
}

fun enterPipMode(activity: Activity) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val params = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .build()
        activity.enterPictureInPictureMode(params)
    }
}
