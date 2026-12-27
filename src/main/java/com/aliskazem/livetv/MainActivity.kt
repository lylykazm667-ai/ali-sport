package com.aliskazem.livetv

import android.app.Activity
import android.Manifest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.core.app.NotificationCompat
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.PixelFormat
import android.net.Uri
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.mutableLongStateOf
import android.view.Gravity
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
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
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.ts.TsExtractor
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.File
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.BorderStroke
import android.app.PictureInPictureParams
import android.util.Rational
import androidx.compose.ui.graphics.compositeOver
import android.os.Environment
import java.io.BufferedOutputStream
import java.io.FileOutputStream
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.pm.ServiceInfo
import android.os.IBinder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CancellationException

private const val FOOTBALL_DATA_API_KEY = "b11ae4a8257e485a83389f1ef51b8df8"
private val REGIONAL_API_FOOTBALL_KEYS = listOf(
    "8280cbf00eb190937d74e819db251d80",
    "34b4b3a4b2ca1509fbc1a4fc3915298"
)
private val SEASONS_TO_TRY = listOf(2026, 2025)

private const val REMOTE_CHANNELS_JSON_URL =
    "https://raw.githubusercontent.com/lylykazm667-ai/ali-sport/refs/heads/main/channels.json"
private const val REMOTE_UPDATE_URL = "https://raw.githubusercontent.com/lylykazm667-ai/ali-sport/main/update.json"
private const val MANUAL_SPORTS_URL =
    "https://raw.githubusercontent.com/lylykazm667-ai/ali-sport/refs/heads/main/sports_manual.json"
private const val CHANNELS_CACHE_PREFS = "alikazem_channels_cache"
private const val CHANNELS_CACHE_KEY = "channels_json_v2"
private const val MATCHES_CACHE_KEY = "matches_feed_cache_v3"
private const val STANDINGS_CACHE_PREFIX = "standings_cache_v7_"
private const val SCORERS_CACHE_PREFIX = "scorers_cache_v5_"
private const val ASSISTS_CACHE_PREFIX = "assists_cache_v4_"
private const val MATCH_DETAILS_CACHE_PREFIX = "match_details_v2_"
private const val TEAM_SEASON_CACHE_PREFIX = "team_season_v2_"

enum class CategoryId {
        BEIN, ALWAN, ALKASS, ABUDHABI, ALRABIAA, THMANYAH, SPORTS_MIX
}

enum class MatchFeedStatus {
    SCHEDULED, LIVE, HALFTIME, FINISHED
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
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val connection = (java.net.URL(jsonUrl).openConnection() as java.net.HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Cache-Control", "no-cache")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            connection.disconnect()
            val arr = org.json.JSONArray(body)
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
    onDownloadEpisode: (RemoteMediaEntry) -> Unit = onDownloadClick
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
        return
    }

    val currentCategory = nonEmptyCategories.firstOrNull { it.id == selectedCategoryId }
    androidx.activity.compose.BackHandler(enabled = currentCategory != null) {
    onSelectCategory(null)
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
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
    columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(3),
    modifier = Modifier.fillMaxSize(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    contentPadding = PaddingValues(bottom = 84.dp)
) {
    items(categoryItems, key = { it.id.ifBlank { it.title + it.url } }) { item ->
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

data class LiveMatchItem(
    val id: String,
    val fixtureId: Int? = null,
    val fdMatchId: Int? = null,
    val homeTeamId: Int? = null,
    val awayTeamId: Int? = null,
    val utcIso: String,
    val baghdadDate: String,
    val timeText: String,
    val homeTeam: String,
    val awayTeam: String,
    val homeTeamRaw: String? = null,
    val awayTeamRaw: String? = null,
    val homeCrestUrl: String? = null,
    val awayCrestUrl: String? = null,
    val league: String,
    val leagueCode: String? = null,
    val leagueId: Int? = null,
    val leagueLogoUrl: String? = null,
    val status: MatchFeedStatus,
    val minute: String? = null,
    val homeScore: Int? = null,
    val awayScore: Int? = null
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

data class StandingRowItem(
    val position: Int,
    val teamName: String,
    val rawTeamName: String? = null,
    val teamId: Int? = null,
    val crestUrl: String? = null,
    val played: Int,
    val won: Int,
    val draw: Int,
    val lost: Int,
    val goalsFor: Int = 0,
    val goalsAgainst: Int = 0,
    val goalDiff: Int,
    val points: Int
)

data class ScorerRowItem(
    val rank: Int,
    val playerId: Int? = null,
    val playerName: String,
    val rawPlayerName: String? = null,
    val teamName: String,
    val rawTeamName: String? = null,
    val teamCrestUrl: String? = null,
    val goals: Int,
    val assists: Int = 0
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
data class MatchEventDetail(
    val minute: String,
    val type: String,
    val isHome: Boolean,
    val playerName: String,
    val rawPlayerName: String,
    val assistName: String? = null,
    val rawAssistName: String? = null,
    val detailText: String? = null
)

data class LineupPlayerItem(
    val playerId: Int? = null,
    val name: String,
    val rawName: String,
    val number: String?,
    val pos: String?,
    val rating: String?
)

data class TeamLineupBlock(
    val teamName: String,
    val formation: String?,
    val startingXI: List<LineupPlayerItem>,
    val substitutes: List<LineupPlayerItem>
)

data class MatchFullDetails(
    val events: List<MatchEventDetail> = emptyList(),
    val homeLineup: TeamLineupBlock? = null,
    val awayLineup: TeamLineupBlock? = null
)

data class TeamSeasonFixtureItem(
    val id: String,
    val dateBaghdad: String,
    val dayNameAr: String,
    val dayNameEn: String,
    val timeBaghdad: String,
    val opponentName: String,
    val rawOpponentName: String,
    val opponentCrestUrl: String?,
    val isHome: Boolean,
    val competitionName: String,
    val statusTextAr: String,
    val statusTextEn: String,
    val scoreText: String?
)

data class PlayerProfileStats(
    val playerId: Int?,
    val nameAr: String,
    val nameEn: String,
    val photoUrl: String?,
    val nationalityAr: String,
    val nationalityEn: String,
    val age: String?,
    val positionAr: String,
    val positionEn: String,
    val teamNameAr: String,
    val teamNameEn: String,
    val teamLogoUrl: String?,
    val leagueName: String,
    val appearances: Int,
    val minutes: Int,
    val goals: Int,
    val assists: Int,
    val rating: String?,
    val yellowCards: Int,
    val redCards: Int
)

data class SelectedPlayerQuery(
    val playerId: Int?,
    val rawPlayerName: String,
    val rawTeamName: String?,
    val leagueCode: String?
)

data class LeagueOption(
    val code: String,
    val shortLabelAr: String,
    val shortLabelEn: String
)

data class ExtraLeagueConfig(
    val code: String,
    val shortLabel: String,
    val name: String,
    val logoUrl: String? = null,
    val priority: Int = 50
)

data class RemoteConfigData(
    val categories: List<CategoryItem>,
    val teamOverrides: Map<String, String> = emptyMap(),
    val playerOverrides: Map<String, String> = emptyMap(),
    val extraLeagues: List<ExtraLeagueConfig> = emptyList(),
    val customStandings: Map<String, List<StandingRowItem>> = emptyMap(),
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

private object AppSettingsStore {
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
    internal fun isValidDownloadedMedia(file: File): Boolean {
        if (!file.exists() || file.length() < 1024L) return false

        return try {
            val headerBytes = ByteArray(256)
            val readCount = file.inputStream().use { it.read(headerBytes) }
            if (readCount <= 0) return false

            val headerText = String(headerBytes, 0, readCount, Charsets.UTF_8)
                .trimStart()
                .lowercase()

            val looksLikeTextOrPlaylist =
                headerText.startsWith("<!doctype") ||
                    headerText.startsWith("<html") ||
                    headerText.startsWith("<?xml") ||
                    headerText.startsWith("#extm3u") ||
                    headerText.contains("<head") ||
                    headerText.contains("<body")

            !looksLikeTextOrPlaylist
        } catch (_: Exception) {
            false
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
    private var cachedDownloadLogo: Bitmap? = null

private fun getDownloadLogo(context: Context): Bitmap {
    cachedDownloadLogo?.let { return it }
    val decoded = BitmapFactory.decodeResource(context.resources, R.drawable.img_1793667103213)
    cachedDownloadLogo = decoded
    return decoded
}

private val lastNotifUpdateMs = ConcurrentHashMap<Int, Long>()

private fun shouldUpdateNotif(notifId: Int, progress: Int): Boolean {
    if (progress <= 1 || progress >= 100) {
        lastNotifUpdateMs[notifId] = System.currentTimeMillis()
        return true
    }
    val now = System.currentTimeMillis()
    val prev = lastNotifUpdateMs[notifId] ?: 0L
    if (now - prev >= 900L) {
        lastNotifUpdateMs[notifId] = now
        return true
    }
    return false
}
        fun startDownload(
        context: Context,
        item: DownloadedMediaItem,
        current: List<DownloadedMediaItem>,
        onProgressUpdated: ((List<DownloadedMediaItem>) -> Unit)? = null
    ): List<DownloadedMediaItem> {
        val safeId = item.id.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val dir = java.io.File(context.filesDir, "offline_media").apply { mkdirs() }
        val targetFile = java.io.File(dir, "$safeId.mp4")
        val tempFile = java.io.File(dir, "$safeId.mp4.part")

        val initialEntry = item.copy(
            downloadId = -1L,
            localUri = item.localUri?.takeIf { java.io.File(it).exists() },
            addedAt = System.currentTimeMillis()
        )
        val initialList = listOf(initialEntry) + current.filterNot { it.id == item.id }
        saveDownloads(context, initialList)

        if (item.url.isNotBlank()) {
            val notifId = item.id.hashCode()
            val isArabic = isArabic(context)
            showDownloadProgressNotification(context, notifId, item.title, 1, isArabic)

            Thread {
                try {
                    val conn = (java.net.URL(item.url).openConnection() as java.net.HttpURLConnection).apply {
                        connectTimeout = 15_000
                        readTimeout = 30_000
                        instanceFollowRedirects = true
                    }
                    val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: -1L
                    var downloadedBytes = 0L
                    var lastReportedPercent = 1

                    conn.inputStream.use { input ->
                        java.io.FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloadedBytes += read

                                val percent = if (totalBytes > 0L) {
                                    ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(1, 99)
                                } else {
                                    (lastReportedPercent + 3).coerceIn(1, 95)
                                }

                                if (percent != lastReportedPercent) {
                                    lastReportedPercent = percent
                                    showDownloadProgressNotification(context, notifId, item.title, percent, isArabic)
                                }
                            }
                            output.flush()
                        }
                    }
                    conn.disconnect()

                    if (!isValidDownloadedMedia(tempFile)) {
                        tempFile.delete()
                        throw IllegalStateException("Downloaded file is not a valid video")
                    }

                    if (targetFile.exists()) {
                        targetFile.delete()
                    }
                    val moved = tempFile.renameTo(targetFile)
                    if (!moved) {
                        tempFile.copyTo(targetFile, overwrite = true)
                        tempFile.delete()
                    }

                    val latest = loadDownloads(context)
                    val completedEntry = initialEntry.copy(localUri = targetFile.absolutePath)
                    val finalList = listOf(completedEntry) + latest.filterNot { it.id == item.id }
                    saveDownloads(context, finalList)

                    showDownloadCompletedNotification(context, notifId, item.title, isArabic)

                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        android.widget.Toast.makeText(
                            context,
                            if (isArabic) "اكتمل التحميل: ${item.title}" else "Download complete: ${item.title}",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                        onProgressUpdated?.invoke(finalList)
                    }
                } catch (_: Exception) {
                    tempFile.delete()
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        android.widget.Toast.makeText(
                            context,
                            if (isArabic) "فشل التحميل: ${item.title}" else "Download failed: ${item.title}",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }.start()
        }

        return initialList
    }
        private const val DOWNLOAD_CHANNEL_ID = "alikazem_downloads_channel"

    private fun ensureDownloadNotificationChannel(context: Context, isArabic: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(DOWNLOAD_CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    DOWNLOAD_CHANNEL_ID,
                    if (isArabic) "تنزيلات الوسائط" else "Media Downloads",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun canPostNotifications(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }

    internal fun showDownloadStartedNotification(
        context: Context,
        notifId: Int,
        title: String,
        isArabic: Boolean
    ) {
        if (!canPostNotifications(context)) return
        ensureDownloadNotificationChannel(context, isArabic)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = NotificationCompat.Builder(context, DOWNLOAD_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(if (isArabic) "بدأ التنزيل: $title" else "Download started: $title")
            .setContentText("0%")
            .setProgress(100, 0, false)
            .setOngoing(true)
            .setOnlyAlertOnce(false)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        manager.notify(notifId, notification)
    }

    internal fun showDownloadProgressNotification(
    context: Context,
    notifId: Int,
    title: String,
    progress: Int,
    isArabic: Boolean,
    itemId: String = notifId.toString(),
    isPaused: Boolean = false
) {
    if (!canPostNotifications(context)) return
    ensureDownloadNotificationChannel(context, isArabic)
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val safeProgress = progress.coerceIn(1, 100)
    val logoBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.img_1793667103213)

    val contentIntent = PendingIntent.getActivity(
        context,
        notifId,
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val reqCodeBase = itemId.hashCode()
val pauseIntent = Intent(context, DownloadActionReceiver::class.java).apply {
    action = DownloadActionReceiver.ACTION_TOGGLE_PAUSE
    setPackage(context.packageName)
    putExtra(DownloadActionReceiver.EXTRA_ITEM_ID, itemId)
}
val pausePending = PendingIntent.getBroadcast(
    context,
    reqCodeBase * 10 + 1,
    pauseIntent,
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
)
val cancelIntent = Intent(context, DownloadActionReceiver::class.java).apply {
    action = DownloadActionReceiver.ACTION_CANCEL
    setPackage(context.packageName)
    putExtra(DownloadActionReceiver.EXTRA_ITEM_ID, itemId)
}
val cancelPending = PendingIntent.getBroadcast(
    context,
    reqCodeBase * 10 + 2,
    cancelIntent,
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
)
    val pauseLabel = if (isPaused) {
        if (isArabic) "استمرار" else "Resume"
    } else {
        if (isArabic) "إيقاف مؤقت" else "Pause"
    }
    val cancelLabel = if (isArabic) "إلغاء" else "Cancel"
    val statusText = if (isPaused) {
        if (isArabic) "متوقف مؤقتاً ($safeProgress%)" else "Paused ($safeProgress%)"
    } else {
        "$safeProgress%"
    }

    val notification = NotificationCompat.Builder(context, DOWNLOAD_CHANNEL_ID)
        .setSmallIcon(R.drawable.img_1793667103213)
        .setLargeIcon(logoBitmap)
        .setContentTitle(title)
        .setContentText(statusText)
        .setContentIntent(contentIntent)
        .setProgress(100, safeProgress, false)
        .setOngoing(!isPaused)
        .setOnlyAlertOnce(true)
        .addAction(0, pauseLabel, pausePending)
        .addAction(0, cancelLabel, cancelPending)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .build()

    manager.notify(notifId, notification)
}

    internal fun showDownloadCompletedNotification(
        context: Context,
        notifId: Int,
        title: String,
        isArabic: Boolean
    ) {
        if (!canPostNotifications(context)) return
        ensureDownloadNotificationChannel(context, isArabic)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = NotificationCompat.Builder(context, DOWNLOAD_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(if (isArabic) "اكتمل التحميل: $title" else "Download complete: $title")
            .setContentText("100%")
            .setProgress(0, 0, false)
            .setOngoing(false)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        manager.notify(notifId, notification)
    }
}
 fun triggerMediaDownload(
    context: Context,
    item: RemoteMediaEntry,
    typeLabel: String,
    currentDownloads: List<DownloadedMediaItem>,
    onUpdated: (List<DownloadedMediaItem>) -> Unit
) {
    val targetUrl = item.url.ifBlank { item.episodes.firstOrNull()?.url.orEmpty() }
    if (targetUrl.isBlank()) return

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val granted = context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            (context as? Activity)?.requestPermissions(
                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                1001
            )
        }
    }

    val mediaItem = DownloadedMediaItem(
        id = item.id.ifBlank { "${typeLabel}_${item.title.hashCode()}" },
        title = item.title.ifBlank { item.subtitle.ifBlank { typeLabel } },
        type = typeLabel,
        url = targetUrl,
        image = item.image
    )
    val isHlsUrl = mediaItem.url.contains(".m3u8", ignoreCase = true)
    if (isHlsUrl) {
        val referer = if (mediaItem.url.contains("twimg.com", ignoreCase = true)) "https://x.com/" else null
        AppSettingsStore.showDownloadStartedNotification(
            context = context,
            notifId = mediaItem.id.hashCode(),
            title = mediaItem.title,
            isArabic = AppSettingsStore.isArabic(context)
        )
        android.widget.Toast.makeText(
            context,
            "بدأ التنزيل : ${mediaItem.title}",
            android.widget.Toast.LENGTH_SHORT
        ).show()
val taskId = mediaItem.id
val notifId = taskId.hashCode()
var lastPct = 1

DownloadForegroundService.start(context, notifId, mediaItem.title)
        DownloadControlRegistry.register(
            id = taskId,
            notifId = notifId,
            onPauseToggle = { paused ->
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    AppSettingsStore.showDownloadProgressNotification(
                        context = context,
                        notifId = notifId,
                        title = mediaItem.title,
                        progress = lastPct,
                        isArabic = AppSettingsStore.isArabic(context),
                        itemId = taskId,
                        isPaused = paused
                    )
                }
            },
                                            onCancel = {
                    DownloadControlRegistry.unregister(taskId)
                    DownloadEngine.cancel(context, taskId) {}
                    DownloadManagerCore.cancel(context, taskId) {}
                    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    manager.cancel(notifId)
                    if (DownloadControlRegistry.tasksIsEmpty()) {
                        context.stopService(Intent(context, DownloadForegroundService::class.java))
                    }
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        android.widget.Toast.makeText(
                            context,
                            "تم إلغاء التحميل : ${mediaItem.title}",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                }
        )

                HlsDownloadEngine.downloadHls(
    context = context,
    title = mediaItem.title,
    playlistUrl = mediaItem.url,
    referer = referer,
    onProgress = { pct ->
        lastPct = pct.coerceIn(1, 100)
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            AppSettingsStore.showDownloadProgressNotification(
                context = context,
                notifId = notifId,
                title = mediaItem.title,
                progress = lastPct,
                isArabic = AppSettingsStore.isArabic(context),
                itemId = taskId,
                isPaused = DownloadControlRegistry.isPaused(taskId)
            )
        }
    },
    onComplete = { outFile ->
        DownloadControlRegistry.unregister(taskId)
        if (DownloadControlRegistry.tasksIsEmpty()) {
            context.stopService(Intent(context, DownloadForegroundService::class.java))
        }
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            val savedItem = mediaItem.copy(localUri = outFile.absolutePath)
val updated = currentDownloads.filterNot { it.id == mediaItem.id } + savedItem
            AppSettingsStore.saveDownloads(context, updated)
            onUpdated(updated)
            AppSettingsStore.showDownloadCompletedNotification(
                context = context,
                notifId = notifId,
                title = mediaItem.title,
                isArabic = AppSettingsStore.isArabic(context)
            )
        }
    },
    onError = { err ->
        DownloadControlRegistry.unregister(taskId)
        if (DownloadControlRegistry.tasksIsEmpty()) {
            context.stopService(Intent(context, DownloadForegroundService::class.java))
        }
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            android.widget.Toast.makeText(
                context,
                err,
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    }
)
        return
    }

    val taskId = mediaItem.id
val notifId = taskId.hashCode()
var lastPct = 1

AppSettingsStore.showDownloadStartedNotification(
    context = context,
    notifId = notifId,
    title = mediaItem.title,
    isArabic = AppSettingsStore.isArabic(context)
)

DownloadForegroundService.start(context, notifId, mediaItem.title)
DownloadControlRegistry.register(
    id = taskId,
    notifId = notifId,
    onPauseToggle = { paused ->
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            AppSettingsStore.showDownloadProgressNotification(
                context = context,
                notifId = notifId,
                title = mediaItem.title,
                progress = lastPct,
                isArabic = AppSettingsStore.isArabic(context),
                itemId = taskId,
                isPaused = paused
            )
        }
    },
    onCancel = {
        DownloadControlRegistry.unregister(taskId)
        DownloadEngine.cancel(context, taskId) {}
        DownloadManagerCore.cancel(context, taskId) {}
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(notifId)
        if (DownloadControlRegistry.tasksIsEmpty()) {
            context.stopService(Intent(context, DownloadForegroundService::class.java))
        }
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            android.widget.Toast.makeText(
                context,
                "تم إلغاء التحميل : ${mediaItem.title}",
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    }
)

DownloadManagerCore.start(context, mediaItem) { updatedList ->
    onUpdated(updatedList)
}
    
    android.widget.Toast.makeText(
        context,
        "بدأ التنزيل : ${mediaItem.title}",
        android.widget.Toast.LENGTH_SHORT
    ).show()
}
enum class DownloadStatus {
    QUEUED, DOWNLOADING, PAUSED, COMPLETED, CANCELLED, FAILED
}

data class DownloadProgressState(
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val progress: Int = 0,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L
)

private object DownloadEngine {
    private val controls = java.util.concurrent.ConcurrentHashMap<String, Control>()
    private val states = kotlinx.coroutines.flow.MutableStateFlow(mapOf<String, DownloadProgressState>())
    val stateFlow = states.asStateFlow()

    private class Control {
        @Volatile var paused = false
        @Volatile var cancelled = false
        @Volatile var active = false
    }

    fun updateState(id: String, transform: (DownloadProgressState) -> DownloadProgressState) {
        val current = states.value.toMutableMap()
        current[id] = transform(current[id] ?: DownloadProgressState())
        states.value = current
    }

    fun pause(context: android.content.Context, id: String) {
        controls[id]?.paused = true
        updateState(id) { it.copy(status = DownloadStatus.PAUSED) }
        val notifId = id.hashCode()
        (context.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager)
            .cancel(notifId)
    }

    fun cancel(
        context: android.content.Context,
        itemId: String,
        onListUpdated: (List<DownloadedMediaItem>) -> Unit
    ) {
        controls[itemId]?.apply {
            cancelled = true
            paused = false
        }
        val safeId = itemId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val dir = java.io.File(context.filesDir, "offline_media")
        java.io.File(dir, "$safeId.mp4.part").delete()
        java.io.File(dir, "$safeId.mp4").delete()

        val updated = AppSettingsStore.loadDownloads(context).filterNot { it.id == itemId }
        AppSettingsStore.saveDownloads(context, updated)
        onListUpdated(updated)

        val current = states.value.toMutableMap()
        current.remove(itemId)
        states.value = current
        (context.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager)
            .cancel(itemId.hashCode())
    }
    fun resumeAutoPaused(context: android.content.Context) {
        val saved = AppSettingsStore.loadDownloads(context)
        val currentStates = states.value
        saved.forEach { item ->
            val st = currentStates[item.id]?.status
            val isPausedOrFailed = st == DownloadStatus.PAUSED || st == DownloadStatus.FAILED
            val isAlreadyCompleted = !item.localUri.isNullOrBlank() &&
                java.io.File(item.localUri.removePrefix("file://")).exists()
            if (isPausedOrFailed && !isAlreadyCompleted && item.url.isNotBlank()) {
                enqueueOrResume(context, item) { /* يتم التحديث عبر AppSettingsStore / callbacks */ }
            }
        }
    }
    fun enqueueOrResume(
        context: android.content.Context,
        item: DownloadedMediaItem,
        onCompleted: (List<DownloadedMediaItem>) -> Unit
    ) {
        val id = item.id
        val existingCtrl = controls[id]
        if (existingCtrl != null && existingCtrl.active) {
            existingCtrl.paused = false
            updateState(id) { it.copy(status = DownloadStatus.DOWNLOADING) }
            return
        }

        val ctrl = Control().apply { active = true }
        controls[id] = ctrl

        val safeId = id.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val dir = java.io.File(context.filesDir, "offline_media").apply { mkdirs() }
        val targetFile = java.io.File(dir, "$safeId.mp4")
        val tempFile = java.io.File(dir, "$safeId.mp4.part")
        val notifId = id.hashCode()
        val isArabic = AppSettingsStore.isArabic(context)

        Thread {
            var attempt = 0
            while (!ctrl.cancelled) {
                if (ctrl.paused) {
                    updateState(id) { it.copy(status = DownloadStatus.PAUSED) }
                    try {
                        Thread.sleep(400)
                    } catch (_: InterruptedException) {
                        break
                    }
                    continue
                }

                try {
                    updateState(id) { it.copy(status = DownloadStatus.DOWNLOADING) }
                    val existingBytes = if (tempFile.exists()) tempFile.length() else 0L

                    val conn = (java.net.URL(item.url).openConnection() as java.net.HttpURLConnection).apply {
                        connectTimeout = 15_000
                        readTimeout = 30_000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "VLC/3.0.20 LibVLC/3.0.20")
                        if (existingBytes > 0L) {
                            setRequestProperty("Range", "bytes=$existingBytes-")
                        }
                    }

                    val code = conn.responseCode
val contentType = conn.contentType?.lowercase().orEmpty()

// 1) معالجة HTTP 416 (Range غير صالح) بحذف الملف الجزئي وإعادة المحاولة من البداية
if (code == 416) {
    if (tempFile.exists()) tempFile.delete()
    updateState(id) {
        it.copy(status = DownloadStatus.FAILED, downloadedBytes = 0L)
    }
    throw IllegalStateException("HTTP 416: Range not satisfiable, reset partial file")
}

// 2) رفض الاستجابات غير الناجحة أو روابط البث/صفحات HTML التي لا تُحفظ كملف مباشر
val isSuccessCode = code == java.net.HttpURLConnection.HTTP_OK ||
    code == java.net.HttpURLConnection.HTTP_PARTIAL
val isPlaylistOrHtml = contentType.contains("mpegurl") ||
    contentType.contains("vnd.apple.mpegurl") ||
    contentType.contains("text/html")

if (!isSuccessCode || isPlaylistOrHtml) {
    conn.disconnect()
    updateState(id) {
        it.copy(status = DownloadStatus.FAILED)
    }
    throw IllegalStateException("Unsupported response: HTTP $code ($contentType)")
}

val appendMode = (code == java.net.HttpURLConnection.HTTP_PARTIAL && existingBytes > 0L)
if (!appendMode && existingBytes > 0L && code == java.net.HttpURLConnection.HTTP_OK) {
    if (tempFile.exists()) tempFile.delete()
}

val contentLen = conn.contentLengthLong
val totalBytes = if (contentLen > 0L) {
    if (appendMode) existingBytes + contentLen else contentLen
} else {
    -1L
}

var downloaded = if (appendMode) existingBytes else 0L
var lastPercent = if (totalBytes > 0L) {
    ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 99)
} else {
    0
}
var lastNotifTime = 0L
var pausedByUser = false

try {
    conn.inputStream.use { input ->
        java.io.FileOutputStream(tempFile, appendMode).use { output ->
            val buffer = ByteArray(32 * 1024)
            while (!ctrl.cancelled) {
                if (ctrl.paused) {
    output.flush()
    pausedByUser = true
    break
}

                val read = input.read(buffer)
                if (read == -1) break

                output.write(buffer, 0, read)
                downloaded += read

                val percent = if (totalBytes > 0L) {
                    ((downloaded * 100L) / totalBytes).toInt().coerceIn(1, 99)
                } else {
                    (lastPercent + 1).coerceIn(1, 95)
                }

                val now = android.os.SystemClock.elapsedRealtime()
                val shouldUpdate = percent != lastPercent ||
                    (now - lastNotifTime >= 500L && downloaded % (512 * 1024) < buffer.size)

                if (shouldUpdate) {
                    lastPercent = percent
                    lastNotifTime = now

                    updateState(id) {
                        DownloadProgressState(
                            status = DownloadStatus.DOWNLOADING,
                            progress = percent,
                            downloadedBytes = downloaded,
                            totalBytes = totalBytes
                        )
                    }

                    AppSettingsStore.showDownloadProgressNotification(
                        context,
                        notifId,
                        item.title,
                        percent,
                        isArabic
                    )
                }
            }
            output.flush()
        }
    }
} finally {
    conn.disconnect()
}

// 3) الإلغاء النظيف
if (ctrl.cancelled) {
    if (tempFile.exists()) tempFile.delete()
    updateState(id) {
        it.copy(status = DownloadStatus.CANCELLED, downloadedBytes = 0L)
    }
    break
}

// 4) الإيقاف المؤقت الفعلي (بدون continue أو إعادة اتصال تلقائية)
if (ctrl.paused || pausedByUser) {
    val savedBytes = if (tempFile.exists()) tempFile.length() else downloaded
    updateState(id) {
        it.copy(
            status = DownloadStatus.PAUSED,
            downloadedBytes = savedBytes
        )
    }
    break
}

// التحقق من صحة الملف قبل النقل النهائي (5)
if (!AppSettingsStore.isValidDownloadedMedia(tempFile)) {
    if (tempFile.exists()) tempFile.delete()
    updateState(id) { it.copy(status = DownloadStatus.FAILED) }
    throw IllegalStateException("Invalid media content")
}

if (targetFile.exists()) targetFile.delete()
val moved = tempFile.renameTo(targetFile)
if (!moved) {
    tempFile.copyTo(targetFile, overwrite = true)
    if (tempFile.exists() && targetFile.exists() && targetFile.length() > 0L) {
        tempFile.delete()
    } else {
        throw IllegalStateException("Failed to move downloaded file")
    }
}

val finalSize = targetFile.length()
val completedEntry = item.copy(
    downloadId = -1L,
    localUri = targetFile.absolutePath
)

val updatedList = synchronized(this) {
    val latest = AppSettingsStore.loadDownloads(context)
    val merged = listOf(completedEntry) + latest.filterNot { it.id == id }
    AppSettingsStore.saveDownloads(context, merged)
    merged
}

updateState(id) {
    DownloadProgressState(
        status = DownloadStatus.COMPLETED,
        progress = 100,
        downloadedBytes = finalSize,
        totalBytes = finalSize
    )
}

android.os.Handler(android.os.Looper.getMainLooper()).post {
    AppSettingsStore.showDownloadCompletedNotification(context, notifId, item.title, isArabic)
    onCompleted(updatedList)
}
break
                } catch (e: Exception) {
    if (ctrl.cancelled) break

    val msg = e.message.orEmpty()
    val isNonRetryable = e is IllegalStateException && (
        msg.startsWith("HTTP 416") ||
        msg.startsWith("Unsupported response") ||
        msg == "Invalid media content"
    )

    if (isNonRetryable) {
        updateState(id) { it.copy(status = DownloadStatus.FAILED) }
        break
    }

    attempt++
    updateState(id) {
        it.copy(
            status = DownloadStatus.PAUSED,
            downloadedBytes = if (tempFile.exists()) tempFile.length() else it.downloadedBytes
        )
    }
    val backoffMs = (attempt * 3000L).coerceAtMost(15_000L)
    try {
        Thread.sleep(backoffMs)
    } catch (_: InterruptedException) {
        break
             }
        }
   }
            
            ctrl.active = false
            controls.remove(id)
        }.start()
    }
}

object HlsDownloadEngine {
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0.0.0 Mobile Safari/537.36"

    fun downloadHls(
        context: Context,
        taskId: String = "hls_${System.currentTimeMillis()}",
        title: String,
        playlistUrl: String,
        referer: String? = null,
        onProgress: (percent: Int) -> Unit = {},
        onComplete: (outputFile: File) -> Unit = {},
        onError: (reason: String) -> Unit = {}
    ) {
        DownloadTaskExecutor.submit {
            var tempDir: File? = null
            var completedSuccessfully = false
            try {
                if (DownloadControlRegistry.isCancelled(taskId)) {
                    throw java.util.concurrent.CancellationException("Cancelled")
                }

                val mediaPlaylistUrl = resolveMediaPlaylistUrl(playlistUrl, referer)
                val playlistText = fetchText(mediaPlaylistUrl, referer)
                if (playlistText.contains("#EXT-X-KEY", ignoreCase = true)) {
                    DownloadTaskExecutor.postMain {
                        onError("الرابط مشفر (DRM/AES) ولا يمكن تنزيله مباشرة")
                    }
                    return@submit
                }

                val lines = playlistText.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
                val initMapUri = lines.firstOrNull { it.startsWith("#EXT-X-MAP:") }
                    ?.substringAfter("URI=\"", "")
                    ?.substringBefore("\"", "")
                    ?.takeIf { it.isNotBlank() }
                    ?.let { resolveUrl(mediaPlaylistUrl, it) }

                val segmentUrls = lines.filter { !it.startsWith("#") }.map { resolveUrl(mediaPlaylistUrl, it) }
                if (segmentUrls.isEmpty()) {
                    DownloadTaskExecutor.postMain {
                        onError("لم يتم العثور على مقاطع فيديو داخل m3u8")
                    }
                    return@submit
                }

                val offlineDir = File(context.filesDir, "offline_media").apply { mkdirs() }
                val safeName = title.replace(Regex("[\"\\\\/:*?\"<>|]"), "_").ifBlank { "highlight" }
                val controlId = taskId
                tempDir = File(context.cacheDir, "hls_resume_${controlId.hashCode()}").apply { mkdirs() }
                val checkpointFile = File(tempDir, "checkpoint.txt")
                val initDoneFile = File(tempDir, "init.done")

                val outputExt = if (initMapUri != null) "mp4" else "ts"
                val finalFile = File(offlineDir, "${safeName}_${controlId.takeLast(6)}.$outputExt")
                val mergedTemp = File(tempDir, "merged.$outputExt")

                var startIndex = if (checkpointFile.exists()) {
                    checkpointFile.readText().trim().toIntOrNull()?.plus(1) ?: 0
                } else {
                    0
                }
                val total = segmentUrls.size
                if (startIndex >= total) startIndex = 0

                var cancelled = false
                BufferedOutputStream(FileOutputStream(mergedTemp, true), 64 * 1024).use { out ->
                    if (initMapUri != null && !initDoneFile.exists()) {
                        downloadSegmentWithRetry(initMapUri, referer, out, controlId)
                        initDoneFile.writeText("1")
                    }

                    for (index in startIndex until total) {
    if (DownloadControlRegistry.isCancelled(controlId)) {
        cancelled = true
        break
    }
    while (DownloadControlRegistry.isPaused(controlId)) {
        if (DownloadControlRegistry.isCancelled(controlId)) {
            cancelled = true
            break
        }
        Thread.sleep(300)
    }
    if (cancelled) break

    val segUrl = segmentUrls[index]
    downloadSegmentWithRetry(segUrl, referer, out, controlId)
    checkpointFile.writeText(index.toString())

    if (DownloadControlRegistry.isCancelled(controlId)) {
        cancelled = true
        break
    }
}
                    out.flush()
                }

                if (cancelled) {
                    tempDir?.deleteRecursively()
                    return@submit
                }

                mergedTemp.copyTo(finalFile, overwrite = true)
                completedSuccessfully = true
                DownloadTaskExecutor.postMain {
                    onComplete(finalFile)
                }
            } catch (_: java.util.concurrent.CancellationException) {
                tempDir?.deleteRecursively()
                DownloadTaskExecutor.postMain {
                    onError("تم إلغاء التنزيل")
                }
            } catch (_: Exception) {
                DownloadTaskExecutor.postMain {
                    onError("انقطع الاتصال أو فشل التنزيل، يمكنك إعادة المحاولة للاستئناف")
                }
            } finally {
                if (completedSuccessfully) {
                    tempDir?.deleteRecursively()
                }
            }
        }
    }

    private fun downloadSegmentWithRetry(
        segUrl: String,
        referer: String?,
        out: BufferedOutputStream,
        controlId: String,
        maxRetries: Int = 5
    ) {
        var attempt = 0
        while (true) {
            if (DownloadControlRegistry.isCancelled(controlId)) {
                throw java.util.concurrent.CancellationException("Cancelled")
            }
            while (DownloadControlRegistry.isPaused(controlId)) {
                if (DownloadControlRegistry.isCancelled(controlId)) {
                    throw java.util.concurrent.CancellationException("Cancelled")
                }
                Thread.sleep(300)
            }
            try {
                downloadBytesToStream(segUrl, referer, out)
                out.flush()
                return
            } catch (e: Exception) {
                attempt++
                if (attempt > maxRetries || DownloadControlRegistry.isCancelled(controlId)) {
                    throw e
                }
                val backoffMs = (1000L * (1 shl (attempt - 1))).coerceAtMost(8000L)
                Thread.sleep(backoffMs)
            }
        }
    }

    private fun resolveMediaPlaylistUrl(url: String, referer: String?): String {
        val content = fetchText(url, referer)
        if (!content.contains("#EXT-X-STREAM-INF")) return url
        val lines = content.lineSequence().map { it.trim() }.toList()
        var bestBandwidth = -1
        var bestUri: String? = null
        for (i in lines.indices) {
            val line = lines[i]
            if (line.startsWith("#EXT-X-STREAM-INF")) {
                val bw = Regex("""BANDWIDTH=(\d+)""").find(line)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
                val nextUri = lines.getOrNull(i + 1)?.takeIf { it.isNotBlank() && !it.startsWith("#") }
                if (nextUri != null && bw >= bestBandwidth) {
                    bestBandwidth = bw
                    bestUri = resolveUrl(url, nextUri)
                }
            }
        }
        return bestUri ?: url
    }

    private fun resolveUrl(baseUrl: String, relativeOrAbsolute: String): String =
        URL(URL(baseUrl), relativeOrAbsolute).toString()

    private fun openConnection(url: String, referer: String?): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 20_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            if (!referer.isNullOrBlank()) {
                setRequestProperty("Referer", referer)
            }
        }

    private fun fetchText(url: String, referer: String?): String {
        val conn = openConnection(url, referer)
        try {
            val code = conn.responseCode
            if (code !in 200..299) error("HTTP $code")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun downloadBytesToStream(url: String, referer: String?, out: BufferedOutputStream) {
        val conn = openConnection(url, referer)
        try {
            val code = conn.responseCode
            if (code !in 200..299) error("HTTP $code")
            conn.inputStream.use { input ->
                val buf = ByteArray(32 * 1024)
                while (true) {
                    val read = input.read(buf)
                    if (read == -1) break
                    out.write(buf, 0, read)
                }
            }
        } finally {
            conn.disconnect()
        }
    }
}

private object DownloadTaskExecutor {
    private val pool = java.util.concurrent.Executors.newFixedThreadPool(2)
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())

    fun submit(task: Runnable) {
        pool.execute(task)
    }

    fun postMain(task: Runnable) {
        mainHandler.post(task)
    }
}

object DownloadControlRegistry {
    private val pausedIds = ConcurrentHashMap<String, Boolean>()
    private val cancelledIds = ConcurrentHashMap<String, Boolean>()
    private val activeNotifIds = ConcurrentHashMap<String, Int>()
    private val pauseCallbacks = ConcurrentHashMap<String, (Boolean) -> Unit>()
    private val cancelCallbacks = ConcurrentHashMap<String, () -> Unit>()

    fun register(taskId: String, notifId: Int) {
        pausedIds.remove(taskId)
        cancelledIds.remove(taskId)
        activeNotifIds[taskId] = notifId
    }

    fun register(
        id: String,
        notifId: Int = id.hashCode(),
        onPauseToggle: ((Boolean) -> Unit)? = null,
        onCancel: (() -> Unit)? = null
    ) {
        register(id, notifId)
        if (onPauseToggle != null) pauseCallbacks[id] = onPauseToggle
        if (onCancel != null) cancelCallbacks[id] = onCancel
    }

    fun unregister(id: String) = clear(id)

    fun pause(taskId: String) {
        pausedIds[taskId] = true
        pauseCallbacks[taskId]?.invoke(true)
    }

    fun resume(taskId: String) {
        pausedIds.remove(taskId)
        cancelledIds.remove(taskId)
        pauseCallbacks[taskId]?.invoke(false)
    }

    fun togglePause(taskId: String) {
        if (isPaused(taskId)) resume(taskId) else pause(taskId)
    }

    fun cancel(taskId: String) {
        cancelledIds[taskId] = true
        pausedIds.remove(taskId)
        cancelCallbacks[taskId]?.invoke()
    }

    fun cancel(context: Context, taskId: String) {
        cancel(taskId)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(notifIdFor(taskId) ?: taskId.hashCode())
    }

    fun tasksIsEmpty(): Boolean = activeNotifIds.isEmpty()
    fun isPaused(taskId: String): Boolean = pausedIds[taskId] == true
    fun isCancelled(taskId: String): Boolean = cancelledIds[taskId] == true
    fun notifIdFor(taskId: String): Int? = activeNotifIds[taskId]

    fun clear(taskId: String) {
        pausedIds.remove(taskId)
        cancelledIds.remove(taskId)
        activeNotifIds.remove(taskId)
        pauseCallbacks.remove(taskId)
        cancelCallbacks.remove(taskId)
    }
}
private object DownloadManagerCore {
    private val scope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.SupervisorJob() + Dispatchers.IO
    )
    private val jobs = ConcurrentHashMap<String, kotlinx.coroutines.Job>()
    private val paused = ConcurrentHashMap<String, Boolean>()
    private val cancelled = ConcurrentHashMap<String, Boolean>()
    private val listeners = ConcurrentHashMap<String, (DownloadProgressState) -> Unit>()

    private val _states = kotlinx.coroutines.flow.MutableStateFlow(emptyMap<String, DownloadProgressState>())
    val states = _states.asStateFlow()

    fun registerListener(id: String, cb: (DownloadProgressState) -> Unit) {
        listeners[id] = cb
    }

    fun unregisterListener(id: String) {
        listeners.remove(id)
    }

    fun isPaused(id: String): Boolean = paused[id] == true
    fun isCancelled(id: String): Boolean = cancelled[id] == true

    private fun emit(context: Context, id: String, title: String, state: DownloadProgressState) {
        val map = _states.value.toMutableMap()
        map[id] = state
        _states.value = map
        listeners[id]?.invoke(state)

        val notifId = id.hashCode()
        val isAr = AppSettingsStore.isArabic(context)
        when (state.status) {
            DownloadStatus.DOWNLOADING, DownloadStatus.PAUSED ->
                AppSettingsStore.showDownloadProgressNotification(
                    context = context,
                    notifId = notifId,
                    title = title,
                    progress = state.progress.coerceIn(1, 99),
                    isArabic = isAr,
                    itemId = id,
                    isPaused = state.status == DownloadStatus.PAUSED
                )
            DownloadStatus.COMPLETED ->
                AppSettingsStore.showDownloadCompletedNotification(context, notifId, title, isAr)
            DownloadStatus.CANCELLED, DownloadStatus.FAILED ->
                (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(notifId)
            else -> Unit
        }
    }

    fun togglePause(context: Context, id: String, title: String = "") {
    val nextPaused = !(paused[id] == true)
    paused[id] = nextPaused
    if (nextPaused) {
        jobs[id]?.cancel()
        DownloadEngine.pause(context, id)
    } else {
        cancelled.remove(id)
        AppSettingsStore.loadDownloads(context).firstOrNull { it.id == id }?.let { item ->
            start(context, item) {}
        }
    }
    val cur = _states.value[id] ?: DownloadProgressState()
    emit(
        context,
        id,
        title,
        cur.copy(status = if (nextPaused) DownloadStatus.PAUSED else DownloadStatus.DOWNLOADING)
    )
}
    fun cancel(context: Context, id: String, onListUpdated: (List<DownloadedMediaItem>) -> Unit) {
        cancelled[id] = true
        paused.remove(id)
        jobs.remove(id)?.cancel()

        val safeId = id.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val offlineDir = File(context.filesDir, "offline_media")
        listOf("$safeId.mp4", "$safeId.mp4.part", "$safeId.ts", "$safeId.ts.part").forEach { name ->
            File(offlineDir, name).delete()
        }
        File(context.cacheDir, "hls_resume_${id.hashCode()}").deleteRecursively()

        val updated = AppSettingsStore.loadDownloads(context).filterNot { it.id == id }
        AppSettingsStore.saveDownloads(context, updated)
        onListUpdated(updated)

        val map = _states.value.toMutableMap()
        map.remove(id)
        _states.value = map
        listeners.remove(id)

        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(id.hashCode())
        if (jobs.isEmpty()) {
            context.stopService(Intent(context, DownloadForegroundService::class.java))
        }
    }

    fun start(
        context: Context,
        item: DownloadedMediaItem,
        onListUpdated: (List<DownloadedMediaItem>) -> Unit
    ) {
        val id = item.id
        if (jobs[id]?.isActive == true) {
            paused[id] = false
            return
        }
        cancelled[id] = false
        paused[id] = false

        val notifId = id.hashCode()
        DownloadForegroundService.start(context, notifId, item.title)

        val job = scope.launch {
            val safeId = id.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val dir = File(context.filesDir, "offline_media").apply { mkdirs() }
            val isHls = item.url.contains(".m3u8", ignoreCase = true)

            try {
                if (isHls) {
                    val referer = if (item.url.contains("twimg.com", true)) "https://x.com/" else null
                    val outFile = downloadHlsSuspend(
                        context = context,
                        taskId = id,
                        title = item.title,
                        playlistUrl = item.url,
                        referer = referer,
                        onProgress = { pct ->
                            emit(
                                context, id, item.title,
                                DownloadProgressState(
                                    status = if (isPaused(id)) DownloadStatus.PAUSED else DownloadStatus.DOWNLOADING,
                                    progress = pct
                                )
                            )
                        }
                    )
                    if (isCancelled(id)) return@launch
                    val saved = AppSettingsStore.loadDownloads(context).filterNot { it.id == id } +
                        item.copy(localUri = outFile.absolutePath)
                    AppSettingsStore.saveDownloads(context, saved)
                    withContext(Dispatchers.Main) { onListUpdated(saved) }
                    emit(context, id, item.title, DownloadProgressState(DownloadStatus.COMPLETED, 100))
                } else {
                    val targetFile = File(dir, "$safeId.mp4")
                    val partFile = File(dir, "$safeId.mp4.part")
                    val existing = if (partFile.exists()) partFile.length() else 0L

                    val conn = (URL(item.url).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 15_000
                        readTimeout = 30_000
                        instanceFollowRedirects = true
                        if (existing > 0L) setRequestProperty("Range", "bytes=$existing-")
                    }
                    val code = conn.responseCode
                    if (code == 416) {
                        partFile.delete()
                        throw IllegalStateException("HTTP 416")
                    }
                    val append = code == HttpURLConnection.HTTP_PARTIAL && existing > 0L
                    val total = if (conn.contentLengthLong > 0L) {
                        if (append) existing + conn.contentLengthLong else conn.contentLengthLong
                    } else -1L
                    var downloaded = if (append) existing else 0L
                    var lastPct = -1

                    conn.inputStream.use { input ->
                        FileOutputStream(partFile, append).use { out ->
                            val buf = ByteArray(32 * 1024)
                            while (kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]?.isActive == true && !isCancelled(id)) {
                                while (isPaused(id) && !isCancelled(id)) {
                                    delay(250)
                                }
                                if (isCancelled(id)) break
                                val n = input.read(buf)
                                if (n == -1) break
                                out.write(buf, 0, n)
                                downloaded += n
                                val pct = if (total > 0L) ((downloaded * 100L) / total).toInt().coerceIn(1, 99) else 50
                                if (pct != lastPct) {
                                    lastPct = pct
                                    emit(
                                        context, id, item.title,
                                        DownloadProgressState(DownloadStatus.DOWNLOADING, pct, downloaded, total)
                                    )
                                }
                            }
                            out.flush()
                        }
                    }
                    conn.disconnect()

                    if (isCancelled(id)) {
                        partFile.delete()
                        return@launch
                    }
                    if (!AppSettingsStore.isValidDownloadedMedia(partFile)) {
                        partFile.delete()
                        throw IllegalStateException("Invalid file")
                    }
                    if (targetFile.exists()) targetFile.delete()
                    partFile.renameTo(targetFile)

                    val saved = AppSettingsStore.loadDownloads(context).filterNot { it.id == id } +
                        item.copy(localUri = targetFile.absolutePath)
                    AppSettingsStore.saveDownloads(context, saved)
                    withContext(Dispatchers.Main) { onListUpdated(saved) }
                    emit(
                        context, id, item.title,
                        DownloadProgressState(DownloadStatus.COMPLETED, 100, targetFile.length(), targetFile.length())
                    )
                }
            } catch (_: CancellationException) {
                // إلغاء نظيف بدون خطأ
            } catch (_: Exception) {
                if (!isCancelled(id)) {
                    emit(context, id, item.title, DownloadProgressState(DownloadStatus.FAILED, 0))
                }
            } finally {
                jobs.remove(id)
                if (jobs.isEmpty()) {
                    context.stopService(Intent(context, DownloadForegroundService::class.java))
                }
            }
        }
        jobs[id] = job
    }

    private suspend fun downloadHlsSuspend(
        context: Context,
        taskId: String,
        title: String,
        playlistUrl: String,
        referer: String?,
        onProgress: (Int) -> Unit
    ): File {
        val mediaPlaylist = resolveMediaPlaylist(playlistUrl, referer)
        val text = fetchText(mediaPlaylist, referer)
        if (text.contains("#EXT-X-KEY", ignoreCase = true)) error("DRM/AES")
        val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        val initUri = lines.firstOrNull { it.startsWith("#EXT-X-MAP:") }
            ?.substringAfter("URI=\"", "")?.substringBefore("\"", "")
            ?.takeIf { it.isNotBlank() }?.let { resolveUrl(mediaPlaylist, it) }
        val segs = lines.filter { !it.startsWith("#") }.map { resolveUrl(mediaPlaylist, it) }
        require(segs.isNotEmpty()) { "No segments" }

        val offlineDir = File(context.filesDir, "offline_media").apply { mkdirs() }
        val safeId = taskId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val ext = if (initUri != null) "mp4" else "ts"
        val finalFile = File(offlineDir, "$safeId.$ext")
        val tempDir = File(context.cacheDir, "hls_${taskId.hashCode()}").apply { mkdirs() }
        val merged = File(tempDir, "merged.$ext")
        val ckpt = File(tempDir, "ckpt.txt")
        var start = if (ckpt.exists()) (ckpt.readText().trim().toIntOrNull() ?: -1) + 1 else 0
        if (start >= segs.size) start = 0

        BufferedOutputStream(FileOutputStream(merged, true), 64 * 1024).use { out ->
            if (initUri != null && start == 0) {
                downloadSegmentToStream(initUri, referer, out)
            }
            for (i in start until segs.size) {
                while (isPaused(taskId) && !isCancelled(taskId)) delay(250)
                if (isCancelled(taskId)) throw CancellationException("Cancelled")
                downloadSegmentToStream(segs[i], referer, out)
                ckpt.writeText(i.toString())
                onProgress((((i + 1) * 100f) / segs.size).toInt().coerceIn(1, 99))
            }
            out.flush()
        }
        merged.copyTo(finalFile, overwrite = true)
        tempDir.deleteRecursively()
        return finalFile
    }

    private fun resolveUrl(base: String, rel: String) = URL(URL(base), rel).toString()
    private fun openConn(url: String, referer: String?) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000; readTimeout = 20_000; instanceFollowRedirects = true
        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14)")
        if (!referer.isNullOrBlank()) setRequestProperty("Referer", referer)
    }
    private fun fetchText(url: String, referer: String?) = openConn(url, referer).run {
        try { inputStream.bufferedReader().use { it.readText() } } finally { disconnect() }
    }
    private fun resolveMediaPlaylist(url: String, referer: String?): String {
        val body = fetchText(url, referer)
        if (!body.contains("#EXT-X-STREAM-INF")) return url
        val lines = body.lineSequence().map { it.trim() }.toList()
        var bestBw = -1; var bestUrl: String? = null
        for (i in lines.indices) {
            if (lines[i].startsWith("#EXT-X-STREAM-INF")) {
                val bw = Regex("""BANDWIDTH=(\d+)""").find(lines[i])?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
                val next = lines.getOrNull(i + 1)?.takeIf { it.isNotBlank() && !it.startsWith("#") }
                if (next != null && bw >= bestBw) { bestBw = bw; bestUrl = resolveUrl(url, next) }
            }
        }
        return bestUrl ?: url
    }
    private fun downloadSegmentToStream(url: String, referer: String?, out: BufferedOutputStream) {
        val conn = openConn(url, referer)
        try {
            conn.inputStream.use { input ->
                val buf = ByteArray(32 * 1024)
                while (true) { val r = input.read(buf); if (r == -1) break; out.write(buf, 0, r) }
            }
        } finally { conn.disconnect() }
    }
}

class DownloadActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val itemId = intent.getStringExtra(EXTRA_ITEM_ID) ?: return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        when (intent.action) {
            ACTION_TOGGLE_PAUSE -> {
                if (DownloadControlRegistry.notifIdFor(itemId) != null) {
                    DownloadControlRegistry.togglePause(itemId)
                } else {
                    DownloadEngine.pause(context, itemId)
                    DownloadManagerCore.togglePause(context, itemId)
                }
            }
            ACTION_CANCEL -> {
                val notifId = DownloadControlRegistry.notifIdFor(itemId) ?: itemId.hashCode()
                DownloadControlRegistry.cancel(context, itemId)
                DownloadEngine.cancel(context, itemId) {}
                DownloadManagerCore.cancel(context, itemId) {}
                manager.cancel(notifId)
            }
        }
    }
    companion object {
        const val ACTION_TOGGLE_PAUSE = "com.aliskazem.livetv.ACTION_TOGGLE_PAUSE"
        const val ACTION_CANCEL = "com.aliskazem.livetv.ACTION_CANCEL"
        const val EXTRA_ITEM_ID = "extra_item_id"
    }
}

class DownloadForegroundService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notifId = intent?.getIntExtra(EXTRA_NOTIF_ID, DEFAULT_NOTIF_ID) ?: DEFAULT_NOTIF_ID
        val title = intent?.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Ali Kazem Live" }
        val notification = buildForegroundNotification(this, title)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                notifId,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(notifId, notification)
        }
        return START_NOT_STICKY
    }

    private fun buildForegroundNotification(context: Context, title: String): Notification {
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, "alikazem_downloads_channel")
            .setSmallIcon(R.drawable.img_1793667103213)
            .setContentTitle(title)
            .setContentText("جاري التحميل في الخلفية...")
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    companion object {
        const val EXTRA_NOTIF_ID = "extra_notif_id"
        const val EXTRA_TITLE = "extra_title"
        private const val DEFAULT_NOTIF_ID = 1001

        fun start(context: Context, notifId: Int, title: String) {
            val intent = Intent(context, DownloadForegroundService::class.java).apply {
                putExtra(EXTRA_NOTIF_ID, notifId)
                putExtra(EXTRA_TITLE, title)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}

 @Composable
private fun NetworkAutoResumeEffect(context: Context) {
    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                DownloadEngine.resumeAutoPaused(context)
            }
        }
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        try {
            cm?.registerNetworkCallback(request, callback)
        } catch (_: Exception) {
        }
        onDispose {
            try {
                cm?.unregisterNetworkCallback(callback)
            } catch (_: Exception) {
            }
        }
    }
}
private data class DayOption(
    val key: String,
    val dayTitleAr: String,
    val dayTitleEn: String,
    val dateLabelAr: String,
    val dateLabelEn: String
)

private sealed class MatchFeedListEntry {
    data class LeagueHeader(
        val leagueKey: String,
        val leagueNameAr: String,
        val leagueNameEn: String,
        val leagueCode: String?,
        val leagueLogoUrl: String?,
        val matchesCount: Int
    ) : MatchFeedListEntry()

    data class MatchCard(
        val match: LiveMatchItem
    ) : MatchFeedListEntry()
}

private val ScreenBg = Color(0xFF050B1C)
private val PanelBg = Color(0xFF0A1633)
private val TileBg = Color(0xFF081229)
private val TileInnerBg = Color(0xFF040917)
private val BorderGreen = Color(0xFF1E3A6E)
private val ActiveGreen = Color(0xFFE5A910)
private val LiveRed = Color(0xFFEF4444)
private val YellowCardColor = Color(0xFFFACC15)
private val TextWhite = Color(0xFFF3F6F4)
private val TextMuted = Color(0xFF93A8CC)
private val SkyAccent = Color(0xFF0EA5E9)
private val SkyAccentSoft = Color(0xFF38BDF8)

private val STANDING_LEAGUES = listOf(
    LeagueOption("PL", "الدوري الإنجليزي الممتاز", "Premier League"),
    LeagueOption("PD", "الدوري الإسباني", "La Liga"),
    LeagueOption("SA", "الدوري الإيطالي", "Serie A"),
    LeagueOption("BL1", "الدوري الألماني", "Bundesliga"),
    LeagueOption("FL1", "الدوري الفرنسي", "Ligue 1"),
    LeagueOption("CL", "دوري الأبطال", "Champions League"),
    LeagueOption("EL", "الدوري الأوروبي", "Europa League")
)

private val SCORER_LEAGUES = listOf(
    LeagueOption("PL", "الدوري الإنجليزي", "Premier League"),
    LeagueOption("PD", "الدوري الإسباني", "La Liga"),
    LeagueOption("SA", "الدوري الإيطالي", "Serie A"),
    LeagueOption("BL1", "الدوري الألماني", "Bundesliga"),
    LeagueOption("FL1", "الدوري الفرنسي", "Ligue 1"),
    LeagueOption("CL", "دوري الأبطال", "Champions League"),
    LeagueOption("EL", "الدوري الأوروبي", "Europa League")
)

private val LEAGUE_ORDER_PRIORITY: Map<String, Int> = mapOf(
    "CL" to 1,
    "EL" to 2,
    "PL" to 3,
    "PD" to 4,
    "SA" to 5,
    "BL1" to 6,
    "FL1" to 7,
    "SAU" to 8,
    "ACL" to 9,
    "CAFCL" to 10
)

private val LEAGUE_LOGO_URLS: Map<String, String> = mapOf(
    "PL" to "https://images.fotmob.com/image_resources/logo/leaguelogo/dark/47.png",
    "PD" to "https://images.fotmob.com/image_resources/logo/leaguelogo/dark/87.png",
    "SA" to "https://images.fotmob.com/image_resources/logo/leaguelogo/dark/55.png",
    "BL1" to "https://images.fotmob.com/image_resources/logo/leaguelogo/dark/54.png",
    "FL1" to "https://images.fotmob.com/image_resources/logo/leaguelogo/dark/53.png",
    "CL" to "https://images.fotmob.com/image_resources/logo/leaguelogo/dark/42.png",
    "EL" to "https://media.api-sports.io/football/leagues/3.png",
    "SAU" to "https://media.api-sports.io/football/leagues/307.png",
    "ACL" to "https://media.api-sports.io/football/leagues/17.png",
    "CAFCL" to "https://media.api-sports.io/football/leagues/12.png"
)

private val REGIONAL_API_FOOTBALL_LEAGUE_IDS: Map<String, List<Int>> = mapOf(
    "EL" to listOf(3),
    "SAU" to listOf(307),
    "ACL" to listOf(17, 946),
    "CAFCL" to listOf(12)
)

private val FOOTBALL_DATA_COMPETITION_MAP: Map<String, Int> = mapOf(
    "PL" to 39,
    "PD" to 140,
    "SA" to 135,
    "BL1" to 78,
    "FL1" to 61,
    "CL" to 2,
    "EL" to 3
)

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

private val COUNTRY_ARABIC_NAMES: Map<String, String> = mapOf(
    "spain" to "إسبانيا",
    "france" to "فرنسا",
    "england" to "إنجلترا",
    "portugal" to "البرتغال",
    "brazil" to "البرازيل",
    "argentina" to "الأرجنتين",
    "germany" to "ألمانيا",
    "italy" to "إيطاليا",
    "netherlands" to "هولندا",
    "belgium" to "بلجيكا",
    "croatia" to "كرواتيا",
    "morocco" to "المغرب",
    "egypt" to "مصر",
    "iraq" to "العراق",
    "saudi arabia" to "السعودية",
    "norway" to "النرويج",
    "sweden" to "السويد",
    "uruguay" to "الأوروغواي",
    "colombia" to "كولومبيا",
    "turkey" to "تركيا"
)

private val PLAYER_ARABIC_NAMES: Map<String, String> = mapOf(
    "lamine yamal" to "لامين يمال",
    "lamine yamal nasraoui ebana" to "لامين يمال",
    "yamal" to "لامين يمال",
    "لاميني يامال" to "لامين يمال",
    "ousmane dembele" to "عثمان دمبيلي",
    "dembele" to "عثمان دمبيلي",
    "ووسماني ديمبيلي" to "عثمان دمبيلي",
    "عثمان ديمبيلي" to "عثمان دمبيلي",
    "harry kane" to "هاري كاين",
    "kane" to "هاري كاين",
    "هارري كاني" to "هاري كاين",
    "هاري كين" to "هاري كاين",
    "erling haaland" to "إيرلينغ هالاند",
    "haaland" to "إيرلينغ هالاند",
    "يرلينغ هاالاند" to "إيرلينغ هالاند",
    "alexander isak" to "ألكسندر إيزاك",
    "isak" to "ألكسندر إيزاك",
    "اليكساندير يساك" to "ألكسندر إيزاك",
    "اليكساندر ايزاك" to "ألكسندر إيزاك",
    "thierno barry" to "ثيرنو باري",
    "barry" to "ثيرنو باري",
    "ثييرنو بارري" to "ثيرنو باري",
    "ثيرنو بارري" to "ثيرنو باري",
    "nicolas jackson" to "نيكولاس جاكسون",
    "jackson" to "نيكولاس جاكسون",
    "نيكولاس جاككسون" to "نيكولاس جاكسون",
    "kylian mbappe" to "كيليان مبابي",
    "mbappe" to "كيليان مبابي",
    "vinicius junior" to "فينيسيوس جونيور",
    "vinicius jr" to "فينيسيوس جونيور",
    "jude bellingham" to "جود بيلينغهام",
    "mohamed salah" to "محمد صلاح",
    "robert lewandowski" to "روبرت ليفاندوفسكي",
    "pedri" to "بيدري",
    "gavi" to "غافي"
)

private val TEAM_ARABIC_NAMES: Map<String, String> = mapOf(
    "arsenal" to "آرسنال",
    "brighton hove albion" to "برايتون",
    "brighton hove" to "برايتون",
    "brighton" to "برايتون",
    "manchester city" to "مانشستر سيتي",
    "man city" to "مانشستر سيتي",
    "liverpool" to "ليفربول",
    "bournemouth" to "بورنموث",
    "leeds united" to "ليدز يونايتد",
    "leeds" to "ليدز يونايتد",
    "everton" to "إيفرتون",
    "chelsea" to "تشيلسي",
    "tottenham hotspur" to "توتنهام",
    "tottenham" to "توتنهام",
    "brentford" to "برينتفورد",
    "aston villa" to "أستون فيلا",
    "newcastle united" to "نيوكاسل",
    "newcastle" to "نيوكاسل",
    "fulham" to "فولهام",
    "nottingham forest" to "نوتينغهام فورست",
    "nottingham" to "نوتينغهام فورست",
    "manchester united" to "مانشستر يونايتد",
    "man united" to "مانشستر يونايتد",
    "crystal palace" to "كريستال بالاس",
    "hull city" to "هال سيتي",
    "hull" to "هال سيتي",
    "coventry city" to "كوفنتري سيتي",
    "coventry" to "كوفنتري سيتي",
    "ipswich town" to "إيبسويتش تاون",
    "ipswich" to "إيبسويتش تاون",
    "sunderland" to "سندرلاند",
    "leicester city" to "ليستر سيتي",
    "southampton" to "ساوثهامبتون",
    "west ham united" to "وست هام",
    "west ham" to "وست هام",
    "wolverhampton wanderers" to "وولفرهامبتون",
    "wolves" to "وولفرهامبتون",
    "barcelona" to "برشلونة",
    "barca" to "برشلونة",
    "real madrid" to "ريال مدريد",
    "atletico madrid" to "أتلتيكو مدريد",
    "atleti" to "أتلتيكو مدريد",
    "real betis balompie" to "ريال بيتيس",
    "real betis" to "ريال بيتيس",
    "betis" to "ريال بيتيس",
    "real sociedad de futbol" to "ريال سوسيداد",
    "real sociedad" to "ريال سوسيداد",
    "sociedad" to "ريال سوسيداد",
    "sevilla" to "إشبيلية",
    "athletic bilbao" to "أتلتيك بيلباو",
    "athletic" to "أتلتيك بيلباو",
    "deportivo alaves" to "ديبورتيفو ألافيس",
    "alaves" to "ديبورتيفو ألافيس",
    "villarreal" to "فياريال",
    "espanyol" to "إسبانيول",
    "rcd espanyol" to "إسبانيول",
    "osasuna" to "أوساسونا",
    "ca osasuna" to "أوساسونا",
    "celta vigo" to "سيلتا فيغو",
    "celta" to "سيلتا فيغو",
    "rayo vallecano" to "رايو فاليكانو",
    "rayo" to "رايو فاليكانو",
    "valencia" to "فالنسيا",
    "getafe" to "خيتافي",
    "levante" to "ليفانتي",
    "elche" to "إلتشي",
    "real racing club" to "راسينغ سانتاندير",
    "racing santander" to "راسينغ سانتاندير",
    "santander" to "راسينغ سانتاندير",
    "deportivo la coruna" to "ديبورتيفو لاكورونيا",
    "deportivo" to "ديبورتيفو لاكورونيا",
    "malaga" to "ملقا",
    "girona" to "جيرونا",
    "mallorca" to "مايوركا",
    "lazio" to "لاتسيو",
    "ss lazio" to "لاتسيو",
    "roma" to "روما",
    "as roma" to "روما",
    "internazionale milano" to "إنتر ميلان",
    "inter milan" to "إنتر ميلان",
    "inter" to "إنتر ميلان",
    "milan" to "ميلان",
    "ac milan" to "ميلان",
    "como 1907" to "كومو",
    "como" to "كومو",
    "juventus" to "يوفنتوس",
    "ssc napoli" to "نابولي",
    "napoli" to "نابولي",
    "bologna 1909" to "بولونيا",
    "bologna" to "بولونيا",
    "genoa cfc" to "جنوى",
    "genoa" to "جنوى",
    "cagliari calcio" to "كالياري",
    "cagliari" to "كالياري",
    "atalanta" to "أتالانتا",
    "torino" to "تورينو",
    "lecce" to "ليتشي",
    "acf fiorentina" to "فيورنتينا",
    "fiorentina" to "فيورنتينا",
    "parma calcio 1913" to "بارما",
    "parma" to "بارما",
    "sassuolo calcio" to "ساسولو",
    "sassuolo" to "ساسولو",
    "monza" to "مونزا",
    "udinese calcio" to "أودينيزي",
    "udinese" to "أودينيزي",
    "frosinone calcio" to "فروسينوني",
    "frosinone" to "فروسينوني",
    "venezia" to "فينيزيا",
    "hellas verona" to "هيلاس فيرونا",
    "verona" to "هيلاس فيرونا",
    "borussia dortmund" to "بوروسيا دورتموند",
    "dortmund" to "بوروسيا دورتموند",
    "bayern munchen" to "بايرن ميونخ",
    "bayern munich" to "بايرن ميونخ",
    "bayern" to "بايرن ميونخ",
    "freiburg" to "فرايبورغ",
    "rb leipzig" to "لايبزيغ",
    "leipzig" to "لايبزيغ",
    "bayer 04 leverkusen" to "باير ليفركوزن",
    "bayer leverkusen" to "باير ليفركوزن",
    "leverkusen" to "باير ليفركوزن",
    "werder bremen" to "فيردر بريمن",
    "bremen" to "فيردر بريمن",
    "eintracht frankfurt" to "آينتراخت فرانكفورت",
    "frankfurt" to "آينتراخت فرانكفورت",
    "vfb stuttgart" to "شتوتغارت",
    "stuttgart" to "شتوتغارت",
    "augsburg" to "أوغسبورغ",
    "tsg 1899 hoffenheim" to "هوفنهايم",
    "hoffenheim" to "هوفنهايم",
    "hamburger sv" to "هامبورغ",
    "hamburger" to "هامبورغ",
    "hsv" to "هامبورغ",
    "1 fsv mainz 05" to "ماينتس",
    "mainz" to "ماينتس",
    "1 union berlin" to "يونيون برلين",
    "union berlin" to "يونيون برلين",
    "borussia monchengladbach" to "بوروسيا مونشنغلادباخ",
    "monchengladbach" to "بوروسيا مونشنغلادباخ",
    "m gladbach" to "بوروسيا مونشنغلادباخ",
    "gladbach" to "بوروسيا مونشنغلادباخ",
    "elversberg" to "إلفرسبيرغ",
    "1 fc koln" to "كولن",
    "koln" to "كولن",
    "paderborn" to "بادربورن",
    "sc paderborn" to "بادربورن",
    "schalke 04" to "شالكه",
    "schalke" to "شالكه",
    "paris saint germain" to "باريس سان جيرمان",
    "psg" to "باريس سان جيرمان",
    "paris fc" to "باريس إف سي",
    "lille osc" to "ليل",
    "lille" to "ليل",
    "olympique lyonnais" to "أولمبيك ليون",
    "olympique lyon" to "أولمبيك ليون",
    "lyon" to "أولمبيك ليون",
    "olympique marseille" to "مارسيليا",
    "marseille" to "مارسيليا",
    "stade brestois 29" to "بريست",
    "brest" to "بريست",
    "ogc nice" to "نيس",
    "nice" to "نيس",
    "as monaco" to "موناكو",
    "monaco" to "موناكو",
    "stade rennais fc 1901" to "رين",
    "stade rennais" to "رين",
    "rennes" to "رين",
    "lorient" to "لوريان",
    "racing club de lens" to "لانس",
    "rc lens" to "لانس",
    "lens" to "لانس",
    "toulouse" to "تولوز",
    "aj auxerre" to "أوكسير",
    "auxerre" to "أوكسير",
    "rc strasbourg alsace" to "ستراسبورغ",
    "strasbourg" to "ستراسبورغ",
    "angers sco" to "أنجيه",
    "angers" to "أنجيه",
    "le havre ac" to "لو هافر",
    "le havre" to "لو هافر",
    "le mans fc" to "لومان",
    "le mans" to "لومان",
    "es troyes ac" to "تروا",
    "troyes" to "تروا",
    "hilal" to "الهلال",
    "al hilal" to "الهلال",
    "nassr" to "النصر",
    "al nassr" to "النصر",
    "ittihad" to "الاتحاد",
    "al ittihad" to "الاتحاد",
    "ahli" to "الأهلي السعودي",
    "al ahli" to "الأهلي السعودي",
    "club brugge" to "كلوب بروج",
    "sporting cp" to "سبورتينغ لشبونة",
    "sporting clube de portugal" to "سبورتينغ لشبونة",
    "lask" to "لاسك",
    "galatasaray" to "غلطة سراي",
    "fenerbahce" to "فنربخشة",
    "shakhtar donetsk" to "شاختار دونيتسك",
    "viking" to "فايكنغ",
    "psv eindhoven" to "بي إس في آيندهوفن",
    "psv" to "بي إس في آيندهوفن",
    "bodo glimt" to "بودو غليمت",
    "porto" to "بورتو",
    "aek athens" to "أيك أثينا",
    "aek" to "أيك أثينا",
    "sabah" to "صباح",
    "feyenoord" to "فينورد",
    "slavia praha" to "سلافيا براغ",
    "slovan bratislava" to "سلوفان براتيسلافا",
    "sk slovan bratislava" to "سلوفان براتيسلافا",
    "bratislava" to "سلوفان براتيسلافا"
)

private val ARABIC_TO_ENGLISH_TEAMS: Map<String, String> by lazy {
    val map = mutableMapOf<String, String>()
    TEAM_ARABIC_NAMES.forEach { (enKey, arVal) ->
        val normAr = arVal.trim().lowercase(Locale.ROOT)
        if (!map.containsKey(normAr)) {
            map[normAr] = enKey.split(" ").joinToString(" ") { w ->
                w.replaceFirstChar { c -> c.titlecase(Locale.ROOT) }
            }
        }
    }
    map["ريال مدريد"] = "Real Madrid"
    map["برشلونة"] = "Barcelona"
    map
}

private val ARABIC_TO_ENGLISH_PLAYERS: Map<String, String> by lazy {
    val map = mutableMapOf<String, String>()
    PLAYER_ARABIC_NAMES.forEach { (enKey, arVal) ->
        val normAr = arVal.trim().lowercase(Locale.ROOT)
        if (!map.containsKey(normAr)) {
            map[normAr] = enKey.split(" ").joinToString(" ") { w ->
                w.replaceFirstChar { c -> c.titlecase(Locale.ROOT) }
            }
        }
    }
    map
}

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

private fun foldSpecialLatinChars(raw: String): String {
    return raw.lowercase(Locale.ROOT)
        .replace('á', 'a').replace('à', 'a').replace('â', 'a').replace('ä', 'a').replace('ã', 'a').replace('å', 'a')
        .replace('é', 'e').replace('è', 'e').replace('ê', 'e').replace('ë', 'e')
        .replace('í', 'i').replace('ì', 'i').replace('î', 'i').replace('ï', 'i')
        .replace('ó', 'o').replace('ò', 'o').replace('ô', 'o').replace('ö', 'o').replace('õ', 'o').replace('ø', 'o')
        .replace('ú', 'u').replace('ù', 'u').replace('û', 'u').replace('ü', 'u')
        .replace('ñ', 'n').replace('ç', 'c').replace('ý', 'y').replace('ÿ', 'y')
        .replace('ß', 's')
        .replace('’', '\'')
}

private fun normalizeTeamLookupKey(raw: String): String {
    val s = foldSpecialLatinChars(raw)
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .replace('-', ' ')
        .replace('/', ' ')
        .replace('.', ' ')
        .replace('&', ' ')

    if (s.trim() == "paris fc") return "paris fc"

    val stopWords = setOf(
        "fc", "cf", "sc", "ac", "afc", "cd", "ud", "sd", "rc", "osc", "ogc",
        "as", "ss", "us", "sv", "bv", "kv", "fk", "sk", "bc", "pae", "sl", "ca", "rcd", "ssc", "acf",
        "club", "de", "del", "la", "las", "los", "al"
    )
    val tokens = s.split(Regex("\\s+")).filter { it.isNotBlank() && it !in stopWords }
    return tokens.joinToString(" ").trim()
}

private fun transliterateToArabic(raw: String): String {
    val cleaned = foldSpecialLatinChars(raw)
        .replace(Regex("\\b(FC|CF|SC|AC|AFC|CD|UD|SD|RC|OSC|OGC|AS|SS|US|SV|BV|KV|FK|SK|BC|PAE|SL|CA|RCD|SSC|ACF)\\b", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\s+"), " ")
        .trim()
    if (cleaned.isBlank()) return "فريق"

    val lower = cleaned
        .replace("sh", "ش")
        .replace("ch", "تش")
        .replace("th", "ث")
        .replace("ph", "ف")
        .replace("gh", "غ")
        .replace("kh", "خ")
        .replace("oo", "و")
        .replace("ee", "ي")

    val sb = StringBuilder()
    for (ch in lower) {
        when (ch) {
            'a' -> sb.append('ا')
            'b' -> sb.append('ب')
            'c' -> sb.append('ك')
            'd' -> sb.append('د')
            'e' -> sb.append('ي')
            'f' -> sb.append('ف')
            'g' -> sb.append('غ')
            'h' -> sb.append('ه')
            'i' -> sb.append('ي')
            'j' -> sb.append('ج')
            'k' -> sb.append('ك')
            'l' -> sb.append('ل')
            'm' -> sb.append('م')
            'n' -> sb.append('ن')
            'o' -> sb.append('و')
            'p' -> sb.append('ب')
            'q' -> sb.append('ك')
            'r' -> sb.append('ر')
            's' -> sb.append('س')
            't' -> sb.append('ت')
            'u' -> sb.append('و')
            'v' -> sb.append('ف')
            'w' -> sb.append('و')
            'x' -> sb.append("كس")
            'y' -> sb.append('ي')
            'z' -> sb.append('ز')
            else -> sb.append(ch)
        }
    }
    return sb.toString().replace(Regex("\\s+"), " ").trim()
}

private fun translateCountry(rawCountry: String, isArabic: Boolean): String {
    val clean = rawCountry.trim()
    if (clean.isBlank()) return if (isArabic) "غير محدد" else "Unknown"
    if (!isArabic) return clean
    return COUNTRY_ARABIC_NAMES[foldSpecialLatinChars(clean)] ?: clean
}

private fun translatePosition(rawPos: String?, isArabic: Boolean): String {
    val p = rawPos?.trim()?.uppercase(Locale.ROOT).orEmpty()
    if (p.isBlank()) return if (isArabic) "لاعب" else "Player"
    return when {
        p.startsWith("G") -> if (isArabic) "حارس مرمى" else "Goalkeeper"
        p.startsWith("D") -> if (isArabic) "مدافع" else "Defender"
        p.startsWith("M") -> if (isArabic) "لاعب وسط" else "Midfielder"
        p.startsWith("F") || p.startsWith("A") -> if (isArabic) "مهاجم" else "Attacker"
        else -> p
    }
}

private fun parseStringMap(obj: JSONObject?): Map<String, String> {
    if (obj == null) return emptyMap()
    val map = mutableMapOf<String, String>()
    val keys = obj.keys()
    while (keys.hasNext()) {
        val k = keys.next()
        val v = obj.optString(k, "").trim()
        if (k.isNotBlank() && v.isNotBlank()) {
            map[foldSpecialLatinChars(k.trim())] = v
            map[normalizeTeamLookupKey(k)] = v
        }
    }
    return map
}

private fun parseExtraLeagues(arr: JSONArray?): List<ExtraLeagueConfig> {
    if (arr == null) return emptyList()
    val list = mutableListOf<ExtraLeagueConfig>()
    for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val code = obj.optString("code", "").trim().uppercase(Locale.ROOT)
        val name = obj.optString("name", "").trim()
        if (code.isBlank() || name.isBlank() || code == "IRQ") continue
        if (isExcludedCompetition(name, code)) continue
        val shortLabel = obj.optString("shortLabel", "").trim().ifBlank { name }
        val logoUrl = obj.optString("logoUrl", "").trim().takeIf { it.isNotBlank() && it != "null" }
        val priority = obj.optInt("priority", 50)
        list.add(
            ExtraLeagueConfig(
                code = code,
                shortLabel = shortLabel,
                name = name,
                logoUrl = logoUrl,
                priority = priority
            )
        )
    }
    return list
}

private fun parseCustomStandings(obj: JSONObject?): Map<String, List<StandingRowItem>> {
    if (obj == null) return emptyMap()
    val map = mutableMapOf<String, List<StandingRowItem>>()
    val keys = obj.keys()
    while (keys.hasNext()) {
        val rawCode = keys.next()
        val code = rawCode.trim().uppercase(Locale.ROOT)
        if (code == "IRQ" || isExcludedCompetition(code, code)) continue
        val rowsArr = obj.optJSONArray(rawCode) ?: continue
        val rows = mutableListOf<StandingRowItem>()
        for (i in 0 until rowsArr.length()) {
            val rObj = rowsArr.optJSONObject(i) ?: continue
            val teamName = rObj.optString("teamName", "").trim()
            if (teamName.isBlank()) continue
            val crestUrl = rObj.optString("crestUrl", "").trim().takeIf { it.isNotBlank() && it != "null" }
            val played = rObj.optInt("played", 0)
            val won = rObj.optInt("won", 0)
            val draw = rObj.optInt("draw", 0)
            val lost = rObj.optInt("lost", 0)
            val goalDiff = rObj.optInt("goalDiff", 0)
            val goalsFor = if (rObj.has("goalsFor")) {
                rObj.optInt("goalsFor", 0)
            } else {
                val against = rObj.optInt("goalsAgainst", 0)
                if (against > 0 || goalDiff != 0) (against + goalDiff).coerceAtLeast(0) else 0
            }
            val goalsAgainst = if (rObj.has("goalsAgainst")) {
                rObj.optInt("goalsAgainst", 0)
            } else {
                (goalsFor - goalDiff).coerceAtLeast(0)
            }
            rows.add(
                StandingRowItem(
                    position = rObj.optInt("position", i + 1),
                    teamName = teamName,
                    rawTeamName = teamName,
                    teamId = if (rObj.has("teamId")) rObj.optInt("teamId") else null,
                    crestUrl = crestUrl,
                    played = played,
                    won = won,
                    draw = draw,
                    lost = lost,
                    goalsFor = goalsFor,
                    goalsAgainst = goalsAgainst,
                    goalDiff = goalDiff,
                    points = rObj.optInt("points", 0)
                )
            )
        }
        if (rows.isNotEmpty()) {
            map[code] = sortStandingsRows(rows, code)
        }
    }
    return map
}

private fun sortStandingsRows(rows: List<StandingRowItem>, leagueCode: String): List<StandingRowItem> {
    val cleanCode = leagueCode.trim().uppercase(Locale.ROOT)
    val sorted = rows.sortedWith(
        compareByDescending<StandingRowItem> { it.points }
            .thenByDescending { it.goalDiff }
            .thenByDescending { it.goalsFor }
            .thenBy { it.position }
            .thenBy { it.teamName }
    )
    return if (cleanCode == "CL" || cleanCode == "EL") {
        sorted.mapIndexed { idx, row -> row.copy(position = idx + 1) }
    } else {
        sorted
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
        val teamOverrides = parseStringMap(root.optJSONObject("teamOverrides"))
        val playerOverrides = parseStringMap(root.optJSONObject("playerOverrides"))
        val extraLeagues = parseExtraLeagues(root.optJSONArray("extraLeagues"))
        val customStandings = parseCustomStandings(root.optJSONObject("customStandings"))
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
                teamOverrides = teamOverrides,
                playerOverrides = playerOverrides,
                extraLeagues = extraLeagues,
                customStandings = customStandings,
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
                teamOverrides = teamOverrides,
                playerOverrides = playerOverrides,
                extraLeagues = extraLeagues,
                customStandings = customStandings,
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

private fun saveMatchesCache(context: Context, list: List<LiveMatchItem>) {
    try {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("fixtureId", m.fixtureId ?: JSONObject.NULL)
                    put("fdMatchId", m.fdMatchId ?: JSONObject.NULL)
                    put("homeTeamId", m.homeTeamId ?: JSONObject.NULL)
                    put("awayTeamId", m.awayTeamId ?: JSONObject.NULL)
                    put("utcIso", m.utcIso)
                    put("baghdadDate", m.baghdadDate)
                    put("timeText", m.timeText)
                    put("homeTeam", m.homeTeam)
                    put("awayTeam", m.awayTeam)
                    put("homeTeamRaw", m.homeTeamRaw ?: JSONObject.NULL)
                    put("awayTeamRaw", m.awayTeamRaw ?: JSONObject.NULL)
                    put("homeCrestUrl", m.homeCrestUrl ?: JSONObject.NULL)
                    put("awayCrestUrl", m.awayCrestUrl ?: JSONObject.NULL)
                    put("league", m.league)
                    put("leagueCode", m.leagueCode ?: JSONObject.NULL)
                    put("leagueId", m.leagueId ?: JSONObject.NULL)
                    put("leagueLogoUrl", m.leagueLogoUrl ?: JSONObject.NULL)
                    put("status", m.status.name)
                    put("minute", m.minute ?: JSONObject.NULL)
                    put("homeScore", m.homeScore ?: JSONObject.NULL)
                    put("awayScore", m.awayScore ?: JSONObject.NULL)
                }
            )
        }
        saveCachedString(context, MATCHES_CACHE_KEY, arr.toString())
    } catch (_: Exception) {
    }
}

private fun loadMatchesCache(context: Context): List<LiveMatchItem> {
    val raw = loadCachedString(context, MATCHES_CACHE_KEY) ?: return emptyList()
    return try {
        val arr = JSONArray(raw)
        val out = mutableListOf<LiveMatchItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val statusStr = obj.optString("status", MatchFeedStatus.SCHEDULED.name)
            val status = try {
                MatchFeedStatus.valueOf(statusStr)
            } catch (_: Exception) {
                MatchFeedStatus.SCHEDULED
            }
            val code = obj.optString("leagueCode", "").takeIf { it.isNotBlank() && it != "null" }
            val league = obj.optString("league", "")
            if (isExcludedCompetition(league, code)) continue
            out.add(
                LiveMatchItem(
                    id = obj.optString("id", "cached_$i"),
                    fixtureId = if (obj.isNull("fixtureId")) null else obj.optInt("fixtureId"),
                    fdMatchId = if (obj.isNull("fdMatchId")) null else obj.optInt("fdMatchId"),
                    homeTeamId = if (obj.isNull("homeTeamId")) null else obj.optInt("homeTeamId"),
                    awayTeamId = if (obj.isNull("awayTeamId")) null else obj.optInt("awayTeamId"),
                    utcIso = obj.optString("utcIso", ""),
                    baghdadDate = obj.optString("baghdadDate", ""),
                    timeText = obj.optString("timeText", ""),
                    homeTeam = obj.optString("homeTeam", ""),
                    awayTeam = obj.optString("awayTeam", ""),
                    homeTeamRaw = obj.optString("homeTeamRaw", "").takeIf { it.isNotBlank() && it != "null" },
                    awayTeamRaw = obj.optString("awayTeamRaw", "").takeIf { it.isNotBlank() && it != "null" },
                    homeCrestUrl = obj.optString("homeCrestUrl", "").takeIf { it.isNotBlank() && it != "null" },
                    awayCrestUrl = obj.optString("awayCrestUrl", "").takeIf { it.isNotBlank() && it != "null" },
                    league = league,
                    leagueCode = code,
                    leagueId = if (obj.isNull("leagueId")) null else obj.optInt("leagueId"),
                    leagueLogoUrl = obj.optString("leagueLogoUrl", "").takeIf { it.isNotBlank() && it != "null" },
                    status = status,
                    minute = obj.optString("minute", "").takeIf { it.isNotBlank() && it != "null" },
                    homeScore = if (obj.isNull("homeScore")) null else obj.optInt("homeScore"),
                    awayScore = if (obj.isNull("awayScore")) null else obj.optInt("awayScore")
                )
            )
        }
        out
    } catch (_: Exception) {
        emptyList()
    }
}

private fun saveStandingsCache(context: Context, leagueCode: String, rows: List<StandingRowItem>) {
    try {
        val arr = JSONArray()
        rows.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("position", r.position)
                    put("teamName", r.teamName)
                    put("rawTeamName", r.rawTeamName ?: JSONObject.NULL)
                    put("teamId", r.teamId ?: JSONObject.NULL)
                    put("crestUrl", r.crestUrl ?: JSONObject.NULL)
                    put("played", r.played)
                    put("won", r.won)
                    put("draw", r.draw)
                    put("lost", r.lost)
                    put("goalsFor", r.goalsFor)
                    put("goalsAgainst", r.goalsAgainst)
                    put("goalDiff", r.goalDiff)
                    put("points", r.points)
                }
            )
        }
        saveCachedString(context, "$STANDINGS_CACHE_PREFIX${leagueCode.uppercase(Locale.ROOT)}", arr.toString())
    } catch (_: Exception) {
    }
}

private fun loadStandingsCache(context: Context, leagueCode: String): List<StandingRowItem> {
    val cleanCode = leagueCode.trim().uppercase(Locale.ROOT)
    if (cleanCode == "IRQ" || isExcludedCompetition(cleanCode, cleanCode)) return emptyList()
    val raw = loadCachedString(context, "$STANDINGS_CACHE_PREFIX$cleanCode")
        ?: return emptyList()
    return try {
        val arr = JSONArray(raw)
        val out = mutableListOf<StandingRowItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val goalsFor = obj.optInt("goalsFor", 0)
            val goalDiff = obj.optInt("goalDiff", 0)
            val goalsAgainst = if (obj.has("goalsAgainst")) {
                obj.optInt("goalsAgainst", 0)
            } else {
                (goalsFor - goalDiff).coerceAtLeast(0)
            }
            out.add(
                StandingRowItem(
                    position = obj.optInt("position", i + 1),
                    teamName = obj.optString("teamName", ""),
                    rawTeamName = obj.optString("rawTeamName", "").takeIf { it.isNotBlank() && it != "null" },
                    teamId = if (obj.isNull("teamId")) null else obj.optInt("teamId"),
                    crestUrl = obj.optString("crestUrl", "").takeIf { it.isNotBlank() && it != "null" },
                    played = obj.optInt("played", 0),
                    won = obj.optInt("won", 0),
                    draw = obj.optInt("draw", 0),
                    lost = obj.optInt("lost", 0),
                    goalsFor = goalsFor,
                    goalsAgainst = goalsAgainst,
                    goalDiff = goalDiff,
                    points = obj.optInt("points", 0)
                )
            )
        }
        sortStandingsRows(out, cleanCode)
    } catch (_: Exception) {
        emptyList()
    }
}

private fun saveScorersCache(context: Context, leagueCode: String, rows: List<ScorerRowItem>) {
    try {
        val arr = JSONArray()
        rows.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("rank", r.rank)
                    put("playerId", r.playerId ?: JSONObject.NULL)
                    put("playerName", r.playerName)
                    put("rawPlayerName", r.rawPlayerName ?: JSONObject.NULL)
                    put("teamName", r.teamName)
                    put("rawTeamName", r.rawTeamName ?: JSONObject.NULL)
                    put("teamCrestUrl", r.teamCrestUrl ?: JSONObject.NULL)
                    put("goals", r.goals)
                    put("assists", r.assists)
                }
            )
        }
        saveCachedString(context, "$SCORERS_CACHE_PREFIX${leagueCode.uppercase(Locale.ROOT)}", arr.toString())
    } catch (_: Exception) {
    }
}

private fun loadScorersCache(context: Context, leagueCode: String): List<ScorerRowItem> {
    val raw = loadCachedString(context, "$SCORERS_CACHE_PREFIX${leagueCode.uppercase(Locale.ROOT)}")
        ?: return emptyList()
    return try {
        val arr = JSONArray(raw)
        val out = mutableListOf<ScorerRowItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            out.add(
                ScorerRowItem(
                    rank = obj.optInt("rank", i + 1),
                    playerId = if (obj.isNull("playerId")) null else obj.optInt("playerId"),
                    playerName = obj.optString("playerName", ""),
                    rawPlayerName = obj.optString("rawPlayerName", "").takeIf { it.isNotBlank() && it != "null" },
                    teamName = obj.optString("teamName", ""),
                    rawTeamName = obj.optString("rawTeamName", "").takeIf { it.isNotBlank() && it != "null" },
                    teamCrestUrl = obj.optString("teamCrestUrl", "").takeIf { it.isNotBlank() && it != "null" },
                    goals = obj.optInt("goals", 0),
                    assists = obj.optInt("assists", 0)
                )
            )
        }
        out
    } catch (_: Exception) {
        emptyList()
    }
}

private fun saveAssistsCache(context: Context, leagueCode: String, rows: List<ScorerRowItem>) {
    try {
        val arr = JSONArray()
        rows.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("rank", r.rank)
                    put("playerId", r.playerId ?: JSONObject.NULL)
                    put("playerName", r.playerName)
                    put("rawPlayerName", r.rawPlayerName ?: JSONObject.NULL)
                    put("teamName", r.teamName)
                    put("rawTeamName", r.rawTeamName ?: JSONObject.NULL)
                    put("teamCrestUrl", r.teamCrestUrl ?: JSONObject.NULL)
                    put("goals", r.goals)
                    put("assists", r.assists)
                }
            )
        }
        saveCachedString(context, "$ASSISTS_CACHE_PREFIX${leagueCode.uppercase(Locale.ROOT)}", arr.toString())
    } catch (_: Exception) {
    }
}

private fun loadAssistsCache(context: Context, leagueCode: String): List<ScorerRowItem> {
    val raw = loadCachedString(context, "$ASSISTS_CACHE_PREFIX${leagueCode.uppercase(Locale.ROOT)}")
        ?: return emptyList()
    return try {
        val arr = JSONArray(raw)
        val out = mutableListOf<ScorerRowItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            out.add(
                ScorerRowItem(
                    rank = obj.optInt("rank", i + 1),
                    playerId = if (obj.isNull("playerId")) null else obj.optInt("playerId"),
                    playerName = obj.optString("playerName", ""),
                    rawPlayerName = obj.optString("rawPlayerName", "").takeIf { it.isNotBlank() && it != "null" },
                    teamName = obj.optString("teamName", ""),
                    rawTeamName = obj.optString("rawTeamName", "").takeIf { it.isNotBlank() && it != "null" },
                    teamCrestUrl = obj.optString("teamCrestUrl", "").takeIf { it.isNotBlank() && it != "null" },
                    goals = obj.optInt("goals", 0),
                    assists = obj.optInt("assists", 0)
                )
            )
        }
        out
    } catch (_: Exception) {
        emptyList()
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

private object DetailsSessionCache {
    private val matchCache = mutableMapOf<String, Pair<Long, MatchFullDetails>>()
    private val teamScheduleCache = mutableMapOf<String, Pair<Long, List<TeamSeasonFixtureItem>>>()
    private val playerProfileCache = mutableMapOf<String, Pair<Long, PlayerProfileStats>>()

    @Synchronized
    fun getMatch(key: String, maxAgeMs: Long): MatchFullDetails? {
        val entry = matchCache[key] ?: return null
        if (System.currentTimeMillis() - entry.first > maxAgeMs) return null
        return entry.second
    }

    @Synchronized
    fun putMatch(key: String, data: MatchFullDetails) {
        if (matchCache.size > 150) matchCache.clear()
        matchCache[key] = System.currentTimeMillis() to data
    }

    @Synchronized
    fun getTeamSchedule(key: String, maxAgeMs: Long): List<TeamSeasonFixtureItem>? {
        val entry = teamScheduleCache[key] ?: return null
        if (System.currentTimeMillis() - entry.first > maxAgeMs) return null
        return entry.second
    }

    @Synchronized
    fun putTeamSchedule(key: String, data: List<TeamSeasonFixtureItem>) {
        if (teamScheduleCache.size > 150) teamScheduleCache.clear()
        teamScheduleCache[key] = System.currentTimeMillis() to data
    }

    @Synchronized
    fun getPlayer(key: String, maxAgeMs: Long): PlayerProfileStats? {
        val entry = playerProfileCache[key] ?: return null
        if (System.currentTimeMillis() - entry.first > maxAgeMs) return null
        return entry.second
    }

    @Synchronized
    fun putPlayer(key: String, data: PlayerProfileStats) {
        if (playerProfileCache.size > 150) playerProfileCache.clear()
        playerProfileCache[key] = System.currentTimeMillis() to data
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

private fun isExcludedCompetition(text: String, code: String? = null): Boolean {
    val cleanCode = code?.trim()?.uppercase(Locale.ROOT)
    if (cleanCode == "ELC" || cleanCode == "BSA" || cleanCode == "IRQ") return true

    val normalized = foldSpecialLatinChars(text).trim()
    val blockedKeywords = listOf(
        "brazil",
        "brazilian",
        "brasileirao",
        "campeonato brasileiro",
        "serie a brazil",
        "الدوري البرازيلي",
        "البرازيلي",
        "برازيل",
        "championship",
        "efl championship",
        "league one",
        "league two",
        "درجة ثانية",
        "الدرجة الثانية",
        "iraq",
        "iraqi",
        "stars league",
        "الدوري العراقي",
        "دوري النجوم",
        "العراق"
    )
    return blockedKeywords.any { normalized.contains(it) }
}

private fun detectLeagueCode(
    rawName: String,
    code: String? = null,
    extraLeagues: List<ExtraLeagueConfig> = emptyList()
): String? {
    val cleanCode = code?.trim()?.uppercase(Locale.ROOT)
    if (!cleanCode.isNullOrBlank()) {
        if (cleanCode == "IRQ") return null
        if (extraLeagues.any { it.code.equals(cleanCode, ignoreCase = true) }) {
            return cleanCode
        }
        if (LEAGUE_LOGO_URLS.containsKey(cleanCode)) {
            return cleanCode
        }
    }
    val lower = foldSpecialLatinChars(rawName)
    extraLeagues.firstOrNull { ex ->
        ex.name.isNotBlank() && (rawName.contains(ex.name) || lower.contains(foldSpecialLatinChars(ex.name))) ||
            ex.shortLabel.isNotBlank() && (rawName.contains(ex.shortLabel) || lower.contains(foldSpecialLatinChars(ex.shortLabel)))
    }?.let { return it.code }

    return when {
        lower.contains("europa league") || rawName.contains("الدوري الأوروبي") || rawName.contains("الأوروبي") -> "EL"
        lower.contains("premier league") || rawName.contains("الإنجليزي") -> "PL"
        lower.contains("la liga") || lower.contains("primera") || rawName.contains("الإسباني") -> "PD"
        lower.contains("serie a") || rawName.contains("الإيطالي") -> "SA"
        lower.contains("bundesliga") || rawName.contains("الألماني") -> "BL1"
        lower.contains("ligue 1") || rawName.contains("الفرنسي") -> "FL1"
        lower.contains("champions league") || rawName.contains("أبطال أوروبا") || rawName.contains("الأبطال") -> "CL"
        lower.contains("saudi") || rawName.contains("pro league") || rawName.contains("السعودي") -> "SAU"
        lower.contains("afc champions") || rawName.contains("أبطال آسيا") || rawName.contains("الآسيوي") -> "ACL"
        lower.contains("caf champions") || rawName.contains("أبطال أفريقيا") || rawName.contains("الأفريقي") -> "CAFCL"
        else -> null
    }
}

private fun resolveLeagueLogoUrl(
    code: String?,
    extraLeagues: List<ExtraLeagueConfig> = emptyList()
): String? {
    val raw = code?.trim().orEmpty()
    if (raw.isEmpty()) return null
    val cleanUpper = raw.uppercase(Locale.ROOT)

    val matched = extraLeagues.firstOrNull { ex ->
        !ex.logoUrl.isNullOrBlank() && (
            ex.code.equals(raw, ignoreCase = true) ||
                ex.name.equals(raw, ignoreCase = true) ||
                ex.shortLabel.equals(raw, ignoreCase = true) ||
                (cleanUpper == "IRQ" &&
                    (ex.code.contains("العراقي", ignoreCase = true) ||
                        ex.name.contains("العراقي", ignoreCase = true) ||
                        ex.shortLabel.contains("العراقي", ignoreCase = true) ||
                        ex.code.equals("IRQ", ignoreCase = true)))
            )
    }
    if (matched != null) {
        return matched.logoUrl
    }

    return LEAGUE_LOGO_URLS[cleanUpper] ?: LEAGUE_LOGO_URLS[raw]
}
private fun translateCompetitionName(
    rawName: String,
    code: String? = null,
    extraLeagues: List<ExtraLeagueConfig> = emptyList(),
    isArabic: Boolean = true
): String {
    val resolvedCode = detectLeagueCode(rawName, code, extraLeagues)
    if (!isArabic) {
        return when (resolvedCode) {
            "PL" -> "Premier League"
            "PD" -> "La Liga"
            "SA" -> "Serie A"
            "BL1" -> "Bundesliga"
            "FL1" -> "Ligue 1"
            "CL" -> "UEFA Champions League"
            "EL" -> "UEFA Europa League"
            "SAU" -> "Saudi Pro League"
            "ACL" -> "AFC Champions League"
            "CAFCL" -> "CAF Champions League"
            else -> extraLeagues.firstOrNull { it.code.equals(resolvedCode, ignoreCase = true) }?.name
                ?: rawName.trim().ifBlank { "Football Competition" }
        }
    }

    extraLeagues.firstOrNull { it.code.equals(resolvedCode, ignoreCase = true) }?.let { return it.name }

    val clean = rawName.trim()
    val lower = foldSpecialLatinChars(clean)
    return when (resolvedCode) {
        "PL" -> "الدوري الإنجليزي الممتاز"
        "PD" -> "الدوري الإسباني"
        "SA" -> "الدوري الإيطالي"
        "BL1" -> "الدوري الألماني"
        "FL1" -> "الدوري الفرنسي"
        "CL" -> "دوري أبطال أوروبا"
        "EL" -> "الدوري الأوروبي"
        "SAU" -> "الدوري السعودي"
        "ACL" -> "دوري أبطال آسيا"
        "CAFCL" -> "دوري أبطال أفريقيا"
        else -> when {
            lower.contains("egypt") || clean.contains("المصري") -> "الدوري المصري"
            else -> clean.ifBlank { "بطولة رياضية" }
        }
    }
}

private fun translateTeamName(
    rawTeam: String,
    teamOverrides: Map<String, String> = emptyMap(),
    isArabic: Boolean = true
): String {
    val clean = rawTeam.trim()
    if (clean.isBlank()) return if (isArabic) "فريق" else "Team"
    val folded = foldSpecialLatinChars(clean)

    if (!isArabic) {
        val hasArabic = clean.any { it in '\u0600'..'\u06FF' }
        if (!hasArabic) return clean
        val arKey = clean.lowercase(Locale.ROOT).replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
        ARABIC_TO_ENGLISH_TEAMS[clean.lowercase(Locale.ROOT)]?.let { return it }
        ARABIC_TO_ENGLISH_TEAMS[arKey]?.let { return it }
        return clean
    }

    teamOverrides[folded]?.let { return it }
    TEAM_ARABIC_NAMES[folded]?.let { return it }

    val normalized = normalizeTeamLookupKey(clean)
    teamOverrides[normalized]?.let { return it }
    TEAM_ARABIC_NAMES[normalized]?.let { return it }

    val hasArabic = clean.any { it in '\u0600'..'\u06FF' }
    return if (hasArabic) clean else transliterateToArabic(clean)
}

private fun translatePlayerName(
    rawPlayer: String,
    playerOverrides: Map<String, String> = emptyMap(),
    teamOverrides: Map<String, String> = emptyMap(),
    isArabic: Boolean = true
): String {
    val clean = rawPlayer.trim()
    if (clean.isBlank()) return if (isArabic) "لاعب" else "Player"
    val folded = foldSpecialLatinChars(clean)

    if (!isArabic) {
        val hasArabic = clean.any { it in '\u0600'..'\u06FF' }
        if (!hasArabic) return clean
        ARABIC_TO_ENGLISH_PLAYERS[clean.lowercase(Locale.ROOT)]?.let { return it }
        return clean
    }

    playerOverrides[folded]?.let { return it }
    PLAYER_ARABIC_NAMES[folded]?.let { return it }

    val normalized = normalizeTeamLookupKey(clean)
    playerOverrides[normalized]?.let { return it }
    PLAYER_ARABIC_NAMES[normalized]?.let { return it }

    return translateTeamName(clean, teamOverrides, isArabic = true)
}

private fun currentBaghdadTodayKey(): String {
    return try {
        LocalDate.now(ZoneId.of("Asia/Baghdad")).format(DateTimeFormatter.ISO_LOCAL_DATE)
    } catch (_: Exception) {
        SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
    }
}

private fun buildBaghdadDays(): List<DayOption> {
    val baghdadZone = ZoneId.of("Asia/Baghdad")
    val today = LocalDate.now(baghdadZone)
    val arabicDays = mapOf(
        1 to "الإثنين",
        2 to "الثلاثاء",
        3 to "الأربعاء",
        4 to "الخميس",
        5 to "الجمعة",
        6 to "السبت",
        7 to "الأحد"
    )
    val englishDays = mapOf(
        1 to "Mon",
        2 to "Tue",
        3 to "Wed",
        4 to "Thu",
        5 to "Fri",
        6 to "Sat",
        7 to "Sun"
    )
    val arabicMonths = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )
    val englishMonths = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )
    val isoFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    return (-1L..6L).map { offset ->
        val d = today.plusDays(offset)
        val dayAr = arabicDays[d.dayOfWeek.value] ?: ""
        val dayEn = englishDays[d.dayOfWeek.value] ?: ""
        val monthAr = arabicMonths.getOrElse(d.monthValue - 1) { "" }
        val monthEn = englishMonths.getOrElse(d.monthValue - 1) { "" }
        DayOption(
            key = d.format(isoFormatter),
            dayTitleAr = dayAr,
            dayTitleEn = dayEn,
            dateLabelAr = "${d.dayOfMonth} $monthAr",
            dateLabelEn = "${d.dayOfMonth} $monthEn"
        )
    }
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

private suspend fun httpGetWithRegionalApiFootballKeys(endpointPathWithQuery: String): String? {
    for (apiKey in REGIONAL_API_FOOTBALL_KEYS) {
        val url = "https://v3.football.api-sports.io/$endpointPathWithQuery"
        val body = httpGetJson(url, mapOf("x-apisports-key" to apiKey))
        if (!body.isNullOrBlank()) {
            val root = try {
                JSONObject(body)
            } catch (_: Exception) {
                null
            }
            val errorsObj = root?.optJSONObject("errors")
            val hasErrors = errorsObj != null && errorsObj.length() > 0
            val resultsCount = root?.optInt("results", 0) ?: 0
            if (!hasErrors && resultsCount > 0) {
                return body
            }
        }
    }
    return null
}

private suspend fun fetchApiFootballAcrossSeasons(
    baseEndpoint: String,
    querySuffix: String = ""
): String? {
    for (season in SEASONS_TO_TRY) {
        val sep = if (baseEndpoint.contains("?")) "&" else "?"
        val fullQuery = "$baseEndpoint${sep}season=$season$querySuffix"
        val body = httpGetWithRegionalApiFootballKeys(fullQuery)
        if (!body.isNullOrBlank()) return body
    }
    return null
}

private fun parseFootballDataStatus(statusRaw: String): MatchFeedStatus {
    return when (statusRaw.uppercase(Locale.ROOT)) {
        "FINISHED", "AWARDED", "FT", "AET", "PEN" -> MatchFeedStatus.FINISHED
        "PAUSED", "HT" -> MatchFeedStatus.HALFTIME
        "IN_PLAY", "LIVE", "1H", "2H", "ET", "P" -> MatchFeedStatus.LIVE
        else -> MatchFeedStatus.SCHEDULED
    }
}

private suspend fun fetchRegionalMatchesForLeague(
    code: String,
    leagueId: Int,
    dateFrom: String,
    dateTo: String,
    teamOverrides: Map<String, String>,
    extraLeagues: List<ExtraLeagueConfig>
): List<LiveMatchItem> {
    return withContext(Dispatchers.IO) {
        val body = fetchApiFootballAcrossSeasons(
            baseEndpoint = "fixtures?league=$leagueId",
            querySuffix = "&from=$dateFrom&to=$dateTo&timezone=Asia/Baghdad"
        ) ?: return@withContext emptyList()

        val list = mutableListOf<LiveMatchItem>()
        val root = JSONObject(body)
        val respArr = root.optJSONArray("response") ?: JSONArray()
        val baghdadZone = ZoneId.of("Asia/Baghdad")
        val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE
        val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

        for (i in 0 until respArr.length()) {
            val item = respArr.optJSONObject(i) ?: continue
            val fixture = item.optJSONObject("fixture") ?: continue
            val teams = item.optJSONObject("teams") ?: continue
            val goals = item.optJSONObject("goals")
            val statusObj = fixture.optJSONObject("status")

            val dateStr = fixture.optString("date", "")
            if (dateStr.isBlank()) continue
            val instant = try {
                Instant.parse(dateStr)
            } catch (_: Exception) {
                continue
            }

            val zdt = instant.atZone(baghdadZone)
            val bDate = zdt.toLocalDate().format(dateFmt)
            val bTime = zdt.toLocalTime().format(timeFmt)

            val homeObj = teams.optJSONObject("home")
            val awayObj = teams.optJSONObject("away")
            val homeRaw = homeObj?.optString("name", "Home Team") ?: "Home Team"
            val awayRaw = awayObj?.optString("name", "Away Team") ?: "Away Team"
            val homeName = translateTeamName(homeRaw, teamOverrides, isArabic = true)
            val awayName = translateTeamName(awayRaw, teamOverrides, isArabic = true)
            val homeCrest = homeObj?.optString("logo")?.takeIf { it.isNotBlank() && it != "null" }
            val awayCrest = awayObj?.optString("logo")?.takeIf { it.isNotBlank() && it != "null" }
            val homeId = homeObj?.optInt("id")?.takeIf { it > 0 }
            val awayId = awayObj?.optInt("id")?.takeIf { it > 0 }
            val fxId = fixture.optInt("id", -1).takeIf { it > 0 }

            val shortStatus = statusObj?.optString("short", "NS") ?: "NS"
            val status = parseFootballDataStatus(shortStatus)
            val elapsed = statusObj?.opt("elapsed")?.takeIf { it != JSONObject.NULL }?.toString()
            val homeScore = goals?.opt("home")?.takeIf { it != JSONObject.NULL }?.toString()?.toIntOrNull()
            val awayScore = goals?.opt("away")?.takeIf { it != JSONObject.NULL }?.toString()?.toIntOrNull()

            list.add(
                LiveMatchItem(
                    id = "${code}_${leagueId}_${fxId ?: i}",
                    fixtureId = fxId,
                    fdMatchId = null,
                    homeTeamId = homeId,
                    awayTeamId = awayId,
                    utcIso = dateStr,
                    baghdadDate = bDate,
                    timeText = bTime,
                    homeTeam = homeName,
                    awayTeam = awayName,
                    homeTeamRaw = homeRaw,
                    awayTeamRaw = awayRaw,
                    homeCrestUrl = homeCrest,
                    awayCrestUrl = awayCrest,
                    league = translateCompetitionName("", code, extraLeagues, isArabic = true),
                    leagueCode = code,
                    leagueId = leagueId,
                    leagueLogoUrl = resolveLeagueLogoUrl(code, extraLeagues),
                    status = status,
                    minute = elapsed,
                    homeScore = homeScore,
                    awayScore = awayScore
                )
            )
        }
        list
    }
}

private suspend fun fetchMatchesFiltered(
    dateFrom: String,
    dateTo: String,
    teamOverrides: Map<String, String> = emptyMap(),
    extraLeagues: List<ExtraLeagueConfig> = emptyList()
): List<LiveMatchItem> {
    return withContext(Dispatchers.IO) {
        val fdDeferred = async {
            val cacheBust = System.currentTimeMillis()
            val url = "https://api.football-data.org/v4/matches?dateFrom=$dateFrom&dateTo=$dateTo&_cb=$cacheBust"
            val body = httpGetJson(url, mapOf("X-Auth-Token" to FOOTBALL_DATA_API_KEY)) ?: return@async emptyList()

            val list = mutableListOf<LiveMatchItem>()
            val root = JSONObject(body)
            val matchesArr = root.optJSONArray("matches") ?: JSONArray()

            val baghdadZone = ZoneId.of("Asia/Baghdad")
            val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE
            val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

            for (i in 0 until matchesArr.length()) {
                val item = matchesArr.optJSONObject(i) ?: continue
                val compObj = item.optJSONObject("competition")
                val areaObj = item.optJSONObject("area")

                val compNameRaw = compObj?.optString("name", "") ?: ""
                val compCode = compObj?.optString("code", "") ?: ""
                val areaNameRaw = areaObj?.optString("name", "") ?: ""

                if (
                    isExcludedCompetition(compNameRaw, compCode) ||
                    isExcludedCompetition(areaNameRaw, compCode)
                ) {
                    continue
                }

                val resolvedCode = detectLeagueCode(compNameRaw, compCode, extraLeagues)
                if (resolvedCode == null || resolvedCode in setOf("IRQ", "SAU", "ACL", "CAFCL", "EL")) {
                    continue
                }

                val utcDateStr = item.optString("utcDate", "")
                if (utcDateStr.isBlank()) continue

                val instant = try {
                    Instant.parse(utcDateStr)
                } catch (_: Exception) {
                    continue
                }

                val zdtBaghdad = instant.atZone(baghdadZone)
                val bDate = zdtBaghdad.toLocalDate().format(dateFmt)
                val bTime = zdtBaghdad.toLocalTime().format(timeFmt)

                val homeObj = item.optJSONObject("homeTeam")
                val awayObj = item.optJSONObject("awayTeam")
                val homeRaw = homeObj?.optString("name")?.takeIf { it.isNotBlank() }
                    ?: homeObj?.optString("shortName", "Home Team")
                    ?: "Home Team"
                val awayRaw = awayObj?.optString("name")?.takeIf { it.isNotBlank() }
                    ?: awayObj?.optString("shortName", "Away Team")
                    ?: "Away Team"
                val homeName = translateTeamName(homeRaw, teamOverrides, isArabic = true)
                val awayName = translateTeamName(awayRaw, teamOverrides, isArabic = true)
                val homeCrest = homeObj?.optString("crest")?.takeIf {
                    it.isNotBlank() && it != "null" && !it.endsWith(".svg", ignoreCase = true)
                }
                val awayCrest = awayObj?.optString("crest")?.takeIf {
                    it.isNotBlank() && it != "null" && !it.endsWith(".svg", ignoreCase = true)
                }

                val scoreObj = item.optJSONObject("score")
                val fullTimeObj = scoreObj?.optJSONObject("fullTime")
                val halfTimeObj = scoreObj?.optJSONObject("halfTime")
                val homeScore = fullTimeObj?.opt("home")?.takeIf { it != JSONObject.NULL }?.toString()?.toIntOrNull()
                    ?: halfTimeObj?.opt("home")?.takeIf { it != JSONObject.NULL }?.toString()?.toIntOrNull()
                val awayScore = fullTimeObj?.opt("away")?.takeIf { it != JSONObject.NULL }?.toString()?.toIntOrNull()
                    ?: halfTimeObj?.opt("away")?.takeIf { it != JSONObject.NULL }?.toString()?.toIntOrNull()

                val status = parseFootballDataStatus(item.optString("status", "SCHEDULED"))
                val minuteVal = item.opt("minute")?.takeIf { it != JSONObject.NULL }?.toString()?.takeIf { it.isNotBlank() }
                val fdId = item.optInt("id", -1).takeIf { it > 0 }

                list.add(
                    LiveMatchItem(
                        id = fdId?.toString() ?: "fd_$i",
                        fixtureId = null,
                        fdMatchId = fdId,
                        homeTeamId = null,
                        awayTeamId = null,
                        utcIso = utcDateStr,
                        baghdadDate = bDate,
                        timeText = bTime,
                        homeTeam = homeName,
                        awayTeam = awayName,
                        homeTeamRaw = homeRaw,
                        awayTeamRaw = awayRaw,
                        homeCrestUrl = homeCrest,
                        awayCrestUrl = awayCrest,
                        league = translateCompetitionName(compNameRaw, resolvedCode, extraLeagues, isArabic = true),
                        leagueCode = resolvedCode,
                        leagueId = FOOTBALL_DATA_COMPETITION_MAP[resolvedCode],
                        leagueLogoUrl = resolveLeagueLogoUrl(resolvedCode, extraLeagues),
                        status = status,
                        minute = minuteVal,
                        homeScore = homeScore,
                        awayScore = awayScore
                    )
                )
            }
            list
        }

        val regionalDeferreds = REGIONAL_API_FOOTBALL_LEAGUE_IDS.flatMap { (code, ids) ->
            ids.map { leagueId ->
                async {
                    fetchRegionalMatchesForLeague(code, leagueId, dateFrom, dateTo, teamOverrides, extraLeagues)
                }
            }
        }

        val combined = mutableListOf<LiveMatchItem>()
        combined.addAll(fdDeferred.await())
        regionalDeferreds.awaitAll().forEach { combined.addAll(it) }

        combined
            .distinctBy { "${it.baghdadDate}_${it.leagueCode}_${it.homeTeam}_${it.awayTeam}" }
            .sortedBy { it.utcIso }
    }
}

private suspend fun fetchStandingsForLeague(
    leagueCode: String,
    teamOverrides: Map<String, String> = emptyMap(),
    customStandings: Map<String, List<StandingRowItem>> = emptyMap()
): List<StandingRowItem> {
    val cleanCode = leagueCode.trim().uppercase(Locale.ROOT)
    val customRows = customStandings[cleanCode]?.map { row ->
        row.copy(
            teamName = translateTeamName(row.rawTeamName ?: row.teamName, teamOverrides, isArabic = true),
            rawTeamName = row.rawTeamName ?: row.teamName
        )
    }

    if (
        isExcludedCompetition(cleanCode, cleanCode) ||
        cleanCode in setOf("IRQ", "SAU", "ACL", "CAFCL")
    ) {
        return sortStandingsRows(customRows.orEmpty(), cleanCode)
    }

    if (cleanCode == "EL") {
        return withContext(Dispatchers.IO) {
            val body = fetchApiFootballAcrossSeasons("standings?league=3")
                ?: return@withContext sortStandingsRows(customRows.orEmpty(), cleanCode)
            val root = JSONObject(body)
            val respArr = root.optJSONArray("response") ?: JSONArray()
            val leagueObj = respArr.optJSONObject(0)?.optJSONObject("league")
            val standingsOuter = leagueObj?.optJSONArray("standings") ?: JSONArray()
            val rows = mutableListOf<StandingRowItem>()
            for (g in 0 until standingsOuter.length()) {
                val tableArr = standingsOuter.optJSONArray(g) ?: continue
                for (i in 0 until tableArr.length()) {
                    val rObj = tableArr.optJSONObject(i) ?: continue
                    val teamObj = rObj.optJSONObject("team")
                    val allObj = rObj.optJSONObject("all")
                    val rawTeam = teamObj?.optString("name", "") ?: ""
                    if (rawTeam.isBlank()) continue
                    val goalsFor = allObj?.optJSONObject("goals")?.optInt("for", 0) ?: 0
                    val goalsAgainst = allObj?.optJSONObject("goals")?.optInt("against", 0) ?: 0
                    val goalDiff = rObj.optInt("goalsDiff", goalsFor - goalsAgainst)
                    rows.add(
                        StandingRowItem(
                            position = rObj.optInt("rank", i + 1),
                            teamName = translateTeamName(rawTeam, teamOverrides, isArabic = true),
                            rawTeamName = rawTeam,
                            teamId = teamObj?.optInt("id")?.takeIf { it > 0 },
                            crestUrl = teamObj?.optString("logo")?.takeIf { it.isNotBlank() && it != "null" },
                            played = allObj?.optInt("played", 0) ?: 0,
                            won = allObj?.optInt("win", 0) ?: 0,
                            draw = allObj?.optInt("draw", 0) ?: 0,
                            lost = allObj?.optInt("lose", 0) ?: 0,
                            goalsFor = goalsFor,
                            goalsAgainst = goalsAgainst,
                            goalDiff = goalDiff,
                            points = rObj.optInt("points", 0)
                        )
                    )
                }
            }
            if (rows.isEmpty() && !customRows.isNullOrEmpty()) {
                return@withContext sortStandingsRows(customRows, cleanCode)
            }
            sortStandingsRows(rows, cleanCode)
        }
    }

    return withContext(Dispatchers.IO) {
        val url = "https://api.football-data.org/v4/competitions/$cleanCode/standings?_cb=${System.currentTimeMillis()}"
        val body = httpGetJson(url, mapOf("X-Auth-Token" to FOOTBALL_DATA_API_KEY))

        if (body.isNullOrBlank()) {
            return@withContext sortStandingsRows(customRows.orEmpty(), cleanCode)
        }

        val root = JSONObject(body)
        val standingsArr = root.optJSONArray("standings") ?: JSONArray()
        var totalStandingObj: JSONObject? = null
        for (i in 0 until standingsArr.length()) {
            val sObj = standingsArr.optJSONObject(i) ?: continue
            if (sObj.optString("type").equals("TOTAL", ignoreCase = true)) {
                totalStandingObj = sObj
                break
            }
        }
        val tableArr = (totalStandingObj ?: standingsArr.optJSONObject(0))?.optJSONArray("table") ?: JSONArray()

        val rows = mutableListOf<StandingRowItem>()
        for (i in 0 until tableArr.length()) {
            val row = tableArr.optJSONObject(i) ?: continue
            val teamObj = row.optJSONObject("team")
            val rawTeam = teamObj?.optString("name")?.takeIf { it.isNotBlank() }
                ?: teamObj?.optString("shortName", "")
                ?: ""
            val teamName = translateTeamName(rawTeam, teamOverrides, isArabic = true)
            if (teamName.isBlank()) continue
            val crest = teamObj?.optString("crest")?.takeIf {
                it.isNotBlank() && it != "null" && !it.endsWith(".svg", ignoreCase = true)
            }
            val goalsFor = row.optInt("goalsFor", 0)
            val goalDiff = row.optInt("goalDifference", 0)
            val goalsAgainst = if (row.has("goalsAgainst")) {
                row.optInt("goalsAgainst", 0)
            } else {
                (goalsFor - goalDiff).coerceAtLeast(0)
            }

            rows.add(
                StandingRowItem(
                    position = row.optInt("position", i + 1),
                    teamName = teamName,
                    rawTeamName = rawTeam,
                    teamId = teamObj?.optInt("id")?.takeIf { it > 0 },
                    crestUrl = crest,
                    played = row.optInt("playedGames", 0),
                    won = row.optInt("won", 0),
                    draw = row.optInt("draw", 0),
                    lost = row.optInt("lost", 0),
                    goalsFor = goalsFor,
                    goalsAgainst = goalsAgainst,
                    goalDiff = goalDiff,
                    points = row.optInt("points", 0)
                )
            )
        }

        if (rows.isEmpty() && !customRows.isNullOrEmpty()) {
            return@withContext sortStandingsRows(customRows, cleanCode)
        }

        if (!customRows.isNullOrEmpty()) {
            val overrideByTeam = customRows.associateBy { normalizeTeamLookupKey(it.teamName) }
            val merged = rows.map { base ->
                val ov = overrideByTeam[normalizeTeamLookupKey(base.teamName)]
                if (ov != null) {
                    base.copy(
                        position = ov.position,
                        teamName = ov.teamName,
                        rawTeamName = ov.rawTeamName ?: base.rawTeamName,
                        crestUrl = ov.crestUrl ?: base.crestUrl,
                        played = ov.played,
                        won = ov.won,
                        draw = ov.draw,
                        lost = ov.lost,
                        goalsFor = ov.goalsFor,
                        goalsAgainst = ov.goalsAgainst,
                        goalDiff = ov.goalDiff,
                        points = ov.points
                    )
                } else {
                    base
                }
            }
            return@withContext sortStandingsRows(merged, cleanCode)
        }

        sortStandingsRows(rows, cleanCode)
    }
}

private suspend fun fetchTopScorersForLeague(
    leagueCode: String,
    playerOverrides: Map<String, String> = emptyMap(),
    teamOverrides: Map<String, String> = emptyMap()
): List<ScorerRowItem> {
    if (isExcludedCompetition(leagueCode, leagueCode)) {
        return emptyList()
    }
    return withContext(Dispatchers.IO) {
        val regionalIds = REGIONAL_API_FOOTBALL_LEAGUE_IDS[leagueCode]
        if (regionalIds != null) {
            for (leagueId in regionalIds) {
                val body = fetchApiFootballAcrossSeasons("players/topscorers?league=$leagueId") ?: continue
                val root = JSONObject(body)
                val respArr = root.optJSONArray("response") ?: JSONArray()
                val rows = mutableListOf<ScorerRowItem>()
                for (i in 0 until respArr.length()) {
                    val entry = respArr.optJSONObject(i) ?: continue
                    val playerObj = entry.optJSONObject("player") ?: continue
                    val statsArr = entry.optJSONArray("statistics") ?: JSONArray()
                    val firstStat = statsArr.optJSONObject(0)
                    val teamObj = firstStat?.optJSONObject("team")
                    val goalsObj = firstStat?.optJSONObject("goals")

                    val pId = playerObj.optInt("id", -1).takeIf { it > 0 }
                    val rawPlayerName = playerObj.optString("name", "")
                        .ifBlank {
                            "${playerObj.optString("firstname", "")} ${playerObj.optString("lastname", "")}".trim()
                        }
                    if (rawPlayerName.isBlank()) continue

                    val rawTeamName = teamObj?.optString("name", "") ?: ""
                    val teamCrest = teamObj?.optString("logo")?.takeIf { it.isNotBlank() && it != "null" }
                    val goalsCount = goalsObj?.optInt("total", 0) ?: 0
                    val assistsCount = goalsObj?.optInt("assists", 0) ?: 0

                    rows.add(
                        ScorerRowItem(
                            rank = i + 1,
                            playerId = pId,
                            playerName = translatePlayerName(rawPlayerName, playerOverrides, teamOverrides, isArabic = true),
                            rawPlayerName = rawPlayerName,
                            teamName = translateTeamName(rawTeamName, teamOverrides, isArabic = true),
                            rawTeamName = rawTeamName,
                            teamCrestUrl = teamCrest,
                            goals = goalsCount,
                            assists = assistsCount
                        )
                    )
                }
                if (rows.isNotEmpty()) {
                    return@withContext rows
                }
            }
            return@withContext emptyList()
        }

        val url = "https://api.football-data.org/v4/competitions/$leagueCode/scorers?limit=25&_cb=${System.currentTimeMillis()}"
        val body = httpGetJson(url, mapOf("X-Auth-Token" to FOOTBALL_DATA_API_KEY)) ?: return@withContext emptyList()

        val root = JSONObject(body)
        val scorersArr = root.optJSONArray("scorers") ?: JSONArray()
        val rows = mutableListOf<ScorerRowItem>()

        for (i in 0 until scorersArr.length()) {
            val entry = scorersArr.optJSONObject(i) ?: continue
            val playerObj = entry.optJSONObject("player")
            val teamObj = entry.optJSONObject("team")

            val rawPlayerName = playerObj?.optString("name", "") ?: ""
            if (rawPlayerName.isBlank()) continue

            val rawTeamName = teamObj?.optString("name", "")
                ?.takeIf { it.isNotBlank() }
                ?: teamObj?.optString("shortName", "")
                ?: ""
            val teamCrest = teamObj?.optString("crest")?.takeIf {
                it.isNotBlank() && it != "null" && !it.endsWith(".svg", ignoreCase = true)
            }
            val goalsCount = entry.optInt("goals", 0)
            val assistsCount = if (entry.isNull("assists")) 0 else entry.optInt("assists", 0)

            rows.add(
                ScorerRowItem(
                    rank = i + 1,
                    playerId = null,
                    playerName = translatePlayerName(rawPlayerName, playerOverrides, teamOverrides, isArabic = true),
                    rawPlayerName = rawPlayerName,
                    teamName = translateTeamName(rawTeamName, teamOverrides, isArabic = true),
                    rawTeamName = rawTeamName,
                    teamCrestUrl = teamCrest,
                    goals = goalsCount,
                    assists = assistsCount
                )
            )
        }
        rows
    }
}

private suspend fun fetchTopAssistersForLeague(
    leagueCode: String,
    playerOverrides: Map<String, String> = emptyMap(),
    teamOverrides: Map<String, String> = emptyMap()
): List<ScorerRowItem> {
    if (isExcludedCompetition(leagueCode, leagueCode)) {
        return emptyList()
    }
    return withContext(Dispatchers.IO) {
        val regionalIds = REGIONAL_API_FOOTBALL_LEAGUE_IDS[leagueCode]
        if (regionalIds != null) {
            for (leagueId in regionalIds) {
                val body = fetchApiFootballAcrossSeasons("players/topassists?league=$leagueId") ?: continue
                val root = JSONObject(body)
                val respArr = root.optJSONArray("response") ?: JSONArray()
                val rows = mutableListOf<ScorerRowItem>()
                for (i in 0 until respArr.length()) {
                    val entry = respArr.optJSONObject(i) ?: continue
                    val playerObj = entry.optJSONObject("player") ?: continue
                    val statsArr = entry.optJSONArray("statistics") ?: JSONArray()
                    val firstStat = statsArr.optJSONObject(0)
                    val teamObj = firstStat?.optJSONObject("team")
                    val goalsObj = firstStat?.optJSONObject("goals")

                    val pId = playerObj.optInt("id", -1).takeIf { it > 0 }
                    val rawPlayerName = playerObj.optString("name", "")
                        .ifBlank {
                            "${playerObj.optString("firstname", "")} ${playerObj.optString("lastname", "")}".trim()
                        }
                    if (rawPlayerName.isBlank()) continue

                    val rawTeamName = teamObj?.optString("name", "") ?: ""
                    val teamCrest = teamObj?.optString("logo")?.takeIf { it.isNotBlank() && it != "null" }
                    val goalsCount = goalsObj?.optInt("total", 0) ?: 0
                    val assistsCount = goalsObj?.optInt("assists", 0) ?: 0

                    rows.add(
                        ScorerRowItem(
                            rank = i + 1,
                            playerId = pId,
                            playerName = translatePlayerName(rawPlayerName, playerOverrides, teamOverrides, isArabic = true),
                            rawPlayerName = rawPlayerName,
                            teamName = translateTeamName(rawTeamName, teamOverrides, isArabic = true),
                            rawTeamName = rawTeamName,
                            teamCrestUrl = teamCrest,
                            goals = goalsCount,
                            assists = assistsCount
                        )
                    )
                }
                if (rows.isNotEmpty()) {
                    return@withContext rows
                }
            }
        }

        val scorers = fetchTopScorersForLeague(leagueCode, playerOverrides, teamOverrides)
        scorers
            .filter { it.assists > 0 }
            .sortedByDescending { it.assists }
            .mapIndexed { idx, row -> row.copy(rank = idx + 1) }
    }
}

private suspend fun resolveApiFootballFixtureId(match: LiveMatchItem): Int? {
    match.fixtureId?.let { return it }
    val dateKey = match.baghdadDate.ifBlank { currentBaghdadTodayKey() }
    val leagueNum = match.leagueId ?: match.leagueCode?.let { FOOTBALL_DATA_COMPETITION_MAP[it.uppercase(Locale.ROOT)] }

    val queries = mutableListOf<String>()
    if (leagueNum != null) {
        queries.add("fixtures?league=$leagueNum&date=$dateKey&timezone=Asia/Baghdad")
    }
    queries.add("fixtures?date=$dateKey&timezone=Asia/Baghdad")

    val targetHome = normalizeTeamLookupKey(match.homeTeamRaw ?: match.homeTeam)
    val targetAway = normalizeTeamLookupKey(match.awayTeamRaw ?: match.awayTeam)

    for (q in queries) {
        val body = fetchApiFootballAcrossSeasons(q) ?: continue
        val root = try {
            JSONObject(body)
        } catch (_: Exception) {
            null
        } ?: continue
        val respArr = root.optJSONArray("response") ?: continue
        for (i in 0 until respArr.length()) {
            val item = respArr.optJSONObject(i) ?: continue
            val fxObj = item.optJSONObject("fixture") ?: continue
            val teamsObj = item.optJSONObject("teams") ?: continue
            val hName = normalizeTeamLookupKey(teamsObj.optJSONObject("home")?.optString("name", "") ?: "")
            val aName = normalizeTeamLookupKey(teamsObj.optJSONObject("away")?.optString("name", "") ?: "")
            val homeMatch = hName == targetHome || (hName.isNotBlank() && targetHome.isNotBlank() && (hName.contains(targetHome) || targetHome.contains(hName)))
            val awayMatch = aName == targetAway || (aName.isNotBlank() && targetAway.isNotBlank() && (aName.contains(targetAway) || targetAway.contains(aName)))
            if (homeMatch && awayMatch) {
                val idVal = fxObj.optInt("id", -1)
                if (idVal > 0) return idVal
            }
        }
    }
    return null
}

private suspend fun fetchFootballDataMatchDetailsFallback(
    match: LiveMatchItem,
    playerOverrides: Map<String, String>,
    teamOverrides: Map<String, String>
): MatchFullDetails? {
    val fdId = match.fdMatchId ?: return null
    val body = httpGetJson(
        "https://api.football-data.org/v4/matches/$fdId",
        mapOf("X-Auth-Token" to FOOTBALL_DATA_API_KEY)
    ) ?: return null

    return try {
        val root = JSONObject(body)
        val homeIdFd = root.optJSONObject("homeTeam")?.optInt("id", -1)
        val events = mutableListOf<MatchEventDetail>()

        val goalsArr = root.optJSONArray("goals") ?: JSONArray()
        for (i in 0 until goalsArr.length()) {
            val g = goalsArr.optJSONObject(i) ?: continue
            val min = g.optInt("minute", 0)
            val inj = g.optInt("injuryTime", 0)
            val minLbl = if (inj > 0) "$min+$inj'" else "$min'"
            val scorerRaw = g.optJSONObject("scorer")?.optString("name", "").orEmpty()
            if (scorerRaw.isBlank()) continue
            val assistRaw = g.optJSONObject("assist")?.optString("name", "")?.takeIf { it.isNotBlank() && it != "null" }
            val tId = g.optJSONObject("team")?.optInt("id", -1)
            val isHome = if (homeIdFd != null && homeIdFd > 0 && tId != null && tId > 0) tId == homeIdFd else i % 2 == 0
            events.add(
                MatchEventDetail(
                    minute = minLbl,
                    type = "GOAL",
                    isHome = isHome,
                    playerName = translatePlayerName(scorerRaw, playerOverrides, teamOverrides, isArabic = true),
                    rawPlayerName = scorerRaw,
                    assistName = assistRaw?.let { translatePlayerName(it, playerOverrides, teamOverrides, isArabic = true) },
                    rawAssistName = assistRaw,
                    detailText = g.optString("type", "")
                )
            )
        }

        val bookingsArr = root.optJSONArray("bookings") ?: JSONArray()
        for (i in 0 until bookingsArr.length()) {
            val b = bookingsArr.optJSONObject(i) ?: continue
            val min = b.optInt("minute", 0)
            val pRaw = b.optJSONObject("player")?.optString("name", "").orEmpty()
            if (pRaw.isBlank()) continue
            val cardTypeRaw = b.optString("card", "YELLOW_CARD")
            val mapped = if (cardTypeRaw.contains("RED", ignoreCase = true)) "RED_CARD" else "YELLOW_CARD"
            val tId = b.optJSONObject("team")?.optInt("id", -1)
            val isHome = if (homeIdFd != null && homeIdFd > 0 && tId != null && tId > 0) tId == homeIdFd else i % 2 == 0
            events.add(
                MatchEventDetail(
                    minute = "$min'",
                    type = mapped,
                    isHome = isHome,
                    playerName = translatePlayerName(pRaw, playerOverrides, teamOverrides, isArabic = true),
                    rawPlayerName = pRaw
                )
            )
        }

        fun buildFdLineup(teamKey: String, defaultRawName: String): TeamLineupBlock? {
            val tObj = root.optJSONObject(teamKey) ?: return null
            val tRaw = tObj.optString("name", defaultRawName)
            val formation = tObj.optString("formation", "").takeIf { it.isNotBlank() && it != "null" }
            val lineArr = tObj.optJSONArray("lineup") ?: JSONArray()
            val benchArr = tObj.optJSONArray("bench") ?: JSONArray()

            fun mapArr(arr: JSONArray): List<LineupPlayerItem> {
                val out = mutableListOf<LineupPlayerItem>()
                for (k in 0 until arr.length()) {
                    val p = arr.optJSONObject(k) ?: continue
                    val nameRaw = p.optString("name", "").trim()
                    if (nameRaw.isBlank()) continue
                    val num = p.opt("shirtNumber")?.takeIf { it != JSONObject.NULL }?.toString()
                    val pos = p.optString("position", "").takeIf { it.isNotBlank() && it != "null" }
                    out.add(
                        LineupPlayerItem(
                            playerId = null,
                            name = translatePlayerName(nameRaw, playerOverrides, teamOverrides, isArabic = true),
                            rawName = nameRaw,
                            number = num,
                            pos = pos,
                            rating = null
                        )
                    )
                }
                return out
            }

            val startXI = mapArr(lineArr)
            val subs = mapArr(benchArr)
            if (startXI.isEmpty() && subs.isEmpty() && formation == null) return null
            return TeamLineupBlock(
                teamName = translateTeamName(tRaw, teamOverrides, isArabic = true),
                formation = formation,
                startingXI = startXI,
                substitutes = subs
            )
        }

        val hBlock = buildFdLineup("homeTeam", match.homeTeamRaw ?: match.homeTeam)
        val aBlock = buildFdLineup("awayTeam", match.awayTeamRaw ?: match.awayTeam)
        if (events.isEmpty() && hBlock == null && aBlock == null) null
        else MatchFullDetails(events = events, homeLineup = hBlock, awayLineup = aBlock)
    } catch (_: Exception) {
        null
    }
}

private suspend fun fetchMatchFullDetails(
    match: LiveMatchItem,
    playerOverrides: Map<String, String>,
    teamOverrides: Map<String, String>
): MatchFullDetails {
    val cacheKey = "${MATCH_DETAILS_CACHE_PREFIX}${match.id}"
    DetailsSessionCache.getMatch(cacheKey, maxAgeMs = 120_000L)?.let { return it }

    val savedRaw = loadCachedString(AppContextHolder.appContext ?: return MatchFullDetails(), cacheKey)
    if (savedRaw != null && match.status == MatchFeedStatus.FINISHED) {
        parseMatchDetailsJson(savedRaw, playerOverrides, teamOverrides)?.let { return it }
    }

    return withContext(Dispatchers.IO) {
        val fxId = resolveApiFootballFixtureId(match)
        if (fxId != null) {
            val eventsDeferred = async { httpGetWithRegionalApiFootballKeys("fixtures/events?fixture=$fxId") }
            val lineupsDeferred = async { httpGetWithRegionalApiFootballKeys("fixtures/lineups?fixture=$fxId") }
            val playersDeferred = async { httpGetWithRegionalApiFootballKeys("fixtures/players?fixture=$fxId") }

            val eventsJson = eventsDeferred.await()
            val lineupsJson = lineupsDeferred.await()
            val playersJson = playersDeferred.await()

            val ratingsByPlayerName = mutableMapOf<String, String>()
            val idsByPlayerName = mutableMapOf<String, Int>()
            if (!playersJson.isNullOrBlank()) {
                try {
                    val pRoot = JSONObject(playersJson)
                    val pResp = pRoot.optJSONArray("response") ?: JSONArray()
                    for (t in 0 until pResp.length()) {
                        val tObj = pResp.optJSONObject(t) ?: continue
                        val pList = tObj.optJSONArray("players") ?: JSONArray()
                        for (p in 0 until pList.length()) {
                            val pEntry = pList.optJSONObject(p) ?: continue
                            val pObj = pEntry.optJSONObject("player")
                            val pName = pObj?.optString("name", "")?.trim().orEmpty()
                            val pId = pObj?.optInt("id", -1)?.takeIf { it > 0 }
                            val stat0 = pEntry.optJSONArray("statistics")?.optJSONObject(0)
                            val ratingStr = stat0?.optString("rating", "")?.takeIf { it.isNotBlank() && it != "null" }
                            if (pName.isNotBlank()) {
                                val key = foldSpecialLatinChars(pName)
                                if (ratingStr != null) ratingsByPlayerName[key] = ratingStr
                                if (pId != null) idsByPlayerName[key] = pId
                            }
                        }
                    }
                } catch (_: Exception) {
                }
            }

            val parsedEvents = mutableListOf<MatchEventDetail>()
            if (!eventsJson.isNullOrBlank()) {
                try {
                    val eRoot = JSONObject(eventsJson)
                    val eResp = eRoot.optJSONArray("response") ?: JSONArray()
                    val homeId = match.homeTeamId
                    for (i in 0 until eResp.length()) {
                        val ev = eResp.optJSONObject(i) ?: continue
                        val typeRaw = ev.optString("type", "").trim()
                        val detailRaw = ev.optString("detail", "").trim()
                        val timeObj = ev.optJSONObject("time")
                        val elapsed = timeObj?.optInt("elapsed", 0) ?: 0
                        val extra = timeObj?.optInt("extra", 0) ?: 0
                        val minFormatted = if (extra > 0) "$elapsed+$extra'" else "$elapsed'"

                        val teamObj = ev.optJSONObject("team")
                        val evTeamId = teamObj?.optInt("id", -1)
                        val evTeamName = teamObj?.optString("name", "") ?: ""
                        val isHome = when {
                            homeId != null && evTeamId != null && evTeamId > 0 -> evTeamId == homeId
                            !match.homeTeamRaw.isNullOrBlank() -> normalizeTeamLookupKey(evTeamName) == normalizeTeamLookupKey(match.homeTeamRaw)
                            else -> i % 2 == 0
                        }

                        val playerRaw = ev.optJSONObject("player")?.optString("name", "")?.trim().orEmpty()
                        if (playerRaw.isBlank()) continue
                        val assistRaw = ev.optJSONObject("assist")?.optString("name", "")?.trim()?.takeIf { it.isNotBlank() && it != "null" }

                        val mappedType = when {
                            typeRaw.equals("Goal", ignoreCase = true) -> "GOAL"
                            typeRaw.equals("Card", ignoreCase = true) && detailRaw.contains("Red", ignoreCase = true) -> "RED_CARD"
                            typeRaw.equals("Card", ignoreCase = true) -> "YELLOW_CARD"
                            else -> null
                        } ?: continue

                        parsedEvents.add(
                            MatchEventDetail(
                                minute = minFormatted,
                                type = mappedType,
                                isHome = isHome,
                                playerName = translatePlayerName(playerRaw, playerOverrides, teamOverrides, isArabic = true),
                                rawPlayerName = playerRaw,
                                assistName = assistRaw?.let { translatePlayerName(it, playerOverrides, teamOverrides, isArabic = true) },
                                rawAssistName = assistRaw,
                                detailText = detailRaw
                            )
                        )
                    }
                } catch (_: Exception) {
                }
            }

            var homeLineupBlock: TeamLineupBlock? = null
            var awayLineupBlock: TeamLineupBlock? = null
            if (!lineupsJson.isNullOrBlank()) {
                try {
                    val lRoot = JSONObject(lineupsJson)
                    val lResp = lRoot.optJSONArray("response") ?: JSONArray()
                    for (idx in 0 until minOf(lResp.length(), 2)) {
                        val lObj = lResp.optJSONObject(idx) ?: continue
                        val tNameRaw = lObj.optJSONObject("team")?.optString("name", "") ?: ""
                        val formation = lObj.optString("formation", "").takeIf { it.isNotBlank() && it != "null" }

                        fun parseLineupList(arr: JSONArray?): List<LineupPlayerItem> {
                            if (arr == null) return emptyList()
                            val list = mutableListOf<LineupPlayerItem>()
                            for (k in 0 until arr.length()) {
                                val pl = arr.optJSONObject(k)?.optJSONObject("player") ?: continue
                                val pRaw = pl.optString("name", "").trim()
                                if (pRaw.isBlank()) continue
                                val pId = pl.optInt("id", -1).takeIf { it > 0 } ?: idsByPlayerName[foldSpecialLatinChars(pRaw)]
                                val numStr = pl.optInt("number", -1).takeIf { it > 0 }?.toString()
                                val posStr = pl.optString("pos", "").takeIf { it.isNotBlank() && it != "null" }
                                val rt = ratingsByPlayerName[foldSpecialLatinChars(pRaw)]
                                list.add(
                                    LineupPlayerItem(
                                        playerId = pId,
                                        name = translatePlayerName(pRaw, playerOverrides, teamOverrides, isArabic = true),
                                        rawName = pRaw,
                                        number = numStr,
                                        pos = posStr,
                                        rating = rt
                                    )
                                )
                            }
                            return list
                        }

                        val block = TeamLineupBlock(
                            teamName = translateTeamName(tNameRaw, teamOverrides, isArabic = true),
                            formation = formation,
                            startingXI = parseLineupList(lObj.optJSONArray("startXI")),
                            substitutes = parseLineupList(lObj.optJSONArray("substitutes"))
                        )
                        if (idx == 0) homeLineupBlock = block else awayLineupBlock = block
                    }
                } catch (_: Exception) {
                }
            }

            if (parsedEvents.isNotEmpty() || homeLineupBlock != null || awayLineupBlock != null) {
                val full = MatchFullDetails(
                    events = parsedEvents,
                    homeLineup = homeLineupBlock,
                    awayLineup = awayLineupBlock
                )
                DetailsSessionCache.putMatch(cacheKey, full)
                AppContextHolder.appContext?.let { ctx ->
                    saveCachedString(ctx, cacheKey, serializeMatchDetails(full))
                }
                return@withContext full
            }
        }

        val fdFallback = fetchFootballDataMatchDetailsFallback(match, playerOverrides, teamOverrides)
        if (fdFallback != null) {
            DetailsSessionCache.putMatch(cacheKey, fdFallback)
            AppContextHolder.appContext?.let { ctx ->
                saveCachedString(ctx, cacheKey, serializeMatchDetails(fdFallback))
            }
            return@withContext fdFallback
        }

        MatchFullDetails()
    }
}

private fun serializeMatchDetails(d: MatchFullDetails): String {
    return JSONObject().apply {
        put("events", JSONArray().apply {
            d.events.forEach { ev ->
                put(JSONObject().apply {
                    put("minute", ev.minute)
                    put("type", ev.type)
                    put("isHome", ev.isHome)
                    put("rawPlayerName", ev.rawPlayerName)
                    put("rawAssistName", ev.rawAssistName ?: JSONObject.NULL)
                    put("detailText", ev.detailText ?: JSONObject.NULL)
                })
            }
        })
        fun serializeLineup(b: TeamLineupBlock?): Any {
            if (b == null) return JSONObject.NULL
            fun serPlayers(list: List<LineupPlayerItem>) = JSONArray().apply {
                list.forEach { p ->
                    put(JSONObject().apply {
                        put("playerId", p.playerId ?: JSONObject.NULL)
                        put("rawName", p.rawName)
                        put("number", p.number ?: JSONObject.NULL)
                        put("pos", p.pos ?: JSONObject.NULL)
                        put("rating", p.rating ?: JSONObject.NULL)
                    })
                }
            }
            return JSONObject().apply {
                put("rawTeamName", b.teamName)
                put("formation", b.formation ?: JSONObject.NULL)
                put("startXI", serPlayers(b.startingXI))
                put("substitutes", serPlayers(b.substitutes))
            }
        }
        put("homeLineup", serializeLineup(d.homeLineup))
        put("awayLineup", serializeLineup(d.awayLineup))
    }.toString()
}

private fun parseMatchDetailsJson(
    raw: String,
    playerOverrides: Map<String, String>,
    teamOverrides: Map<String, String>
): MatchFullDetails? {
    return try {
        val root = JSONObject(raw)
        val evArr = root.optJSONArray("events") ?: JSONArray()
        val events = mutableListOf<MatchEventDetail>()
        for (i in 0 until evArr.length()) {
            val o = evArr.optJSONObject(i) ?: continue
            val pRaw = o.optString("rawPlayerName", "")
            if (pRaw.isBlank()) continue
            val aRaw = o.optString("rawAssistName", "").takeIf { it.isNotBlank() && it != "null" }
            events.add(
                MatchEventDetail(
                    minute = o.optString("minute", ""),
                    type = o.optString("type", "GOAL"),
                    isHome = o.optBoolean("isHome", true),
                    playerName = translatePlayerName(pRaw, playerOverrides, teamOverrides, isArabic = true),
                    rawPlayerName = pRaw,
                    assistName = aRaw?.let { translatePlayerName(it, playerOverrides, teamOverrides, isArabic = true) },
                    rawAssistName = aRaw,
                    detailText = o.optString("detailText", "").takeIf { it.isNotBlank() && it != "null" }
                )
            )
        }
        fun parseBlock(obj: JSONObject?): TeamLineupBlock? {
            if (obj == null) return null
            fun parseList(arr: JSONArray?): List<LineupPlayerItem> {
                if (arr == null) return emptyList()
                val out = mutableListOf<LineupPlayerItem>()
                for (k in 0 until arr.length()) {
                    val p = arr.optJSONObject(k) ?: continue
                    val rName = p.optString("rawName", "")
                    if (rName.isBlank()) continue
                    out.add(
                        LineupPlayerItem(
                            playerId = if (p.isNull("playerId")) null else p.optInt("playerId"),
                            name = translatePlayerName(rName, playerOverrides, teamOverrides, isArabic = true),
                            rawName = rName,
                            number = p.optString("number", "").takeIf { it.isNotBlank() && it != "null" },
                            pos = p.optString("pos", "").takeIf { it.isNotBlank() && it != "null" },
                            rating = p.optString("rating", "").takeIf { it.isNotBlank() && it != "null" }
                        )
                    )
                }
                return out
            }
            val tRaw = obj.optString("rawTeamName", "")
            return TeamLineupBlock(
                teamName = translateTeamName(tRaw, teamOverrides, isArabic = true),
                formation = obj.optString("formation", "").takeIf { it.isNotBlank() && it != "null" },
                startingXI = parseList(obj.optJSONArray("startXI")),
                substitutes = parseList(obj.optJSONArray("substitutes"))
            )
        }
        MatchFullDetails(
            events = events,
            homeLineup = parseBlock(root.optJSONObject("homeLineup")),
            awayLineup = parseBlock(root.optJSONObject("awayLineup"))
        )
    } catch (_: Exception) {
        null
    }
}

private suspend fun resolveApiFootballTeamId(
    rawTeamName: String,
    leagueCode: String?,
    knownTeamId: Int?
): Int? {
    knownTeamId?.let { if (it > 0) return it }
    val targetNorm = normalizeTeamLookupKey(rawTeamName)
    val leagueNum = leagueCode?.uppercase(Locale.ROOT)?.let {
        REGIONAL_API_FOOTBALL_LEAGUE_IDS[it]?.firstOrNull() ?: FOOTBALL_DATA_COMPETITION_MAP[it]
    }
    if (leagueNum != null) {
        val tBody = fetchApiFootballAcrossSeasons("teams?league=$leagueNum")
        if (!tBody.isNullOrBlank()) {
            try {
                val arr = JSONObject(tBody).optJSONArray("response") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val tObj = arr.optJSONObject(i)?.optJSONObject("team") ?: continue
                    val cand = normalizeTeamLookupKey(tObj.optString("name", ""))
                    if (cand == targetNorm || (cand.isNotBlank() && targetNorm.isNotBlank() && (cand.contains(targetNorm) || targetNorm.contains(cand)))) {
                        val idVal = tObj.optInt("id", -1)
                        if (idVal > 0) return idVal
                    }
                }
            } catch (_: Exception) {
            }
        }
    }
    val searchBody = httpGetWithRegionalApiFootballKeys("teams?search=${Uri.encode(rawTeamName)}") ?: return null
    return try {
        val arr = JSONObject(searchBody).optJSONArray("response") ?: JSONArray()
        for (i in 0 until arr.length()) {
            val tObj = arr.optJSONObject(i)?.optJSONObject("team") ?: continue
            val cand = normalizeTeamLookupKey(tObj.optString("name", ""))
            if (cand == targetNorm || cand.contains(targetNorm) || targetNorm.contains(cand)) {
                val idVal = tObj.optInt("id", -1)
                if (idVal > 0) return idVal
            }
        }
        arr.optJSONObject(0)?.optJSONObject("team")?.optInt("id", -1)?.takeIf { it > 0 }
    } catch (_: Exception) {
        null
    }
}

private suspend fun fetchTeamSeasonFixtures(
    teamNameDisplay: String,
    rawTeamName: String?,
    knownTeamId: Int?,
    leagueCode: String?,
    teamOverrides: Map<String, String>,
    extraLeagues: List<ExtraLeagueConfig>
): List<TeamSeasonFixtureItem> {
    val cleanRaw = (rawTeamName ?: teamNameDisplay).trim()
    val cacheKey = "${TEAM_SEASON_CACHE_PREFIX}${normalizeTeamLookupKey(cleanRaw)}_${leagueCode.orEmpty()}"
    DetailsSessionCache.getTeamSchedule(cacheKey, maxAgeMs = 300_000L)?.let { return it }

    return withContext(Dispatchers.IO) {
        val teamId = resolveApiFootballTeamId(cleanRaw, leagueCode, knownTeamId)
        val body = if (teamId != null) {
            fetchApiFootballAcrossSeasons("fixtures?team=$teamId", "&timezone=Asia/Baghdad")
        } else {
            null
        }

        if (!body.isNullOrBlank()) {
            val root = JSONObject(body)
            val respArr = root.optJSONArray("response") ?: JSONArray()
            val baghdadZone = ZoneId.of("Asia/Baghdad")
            val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE
            val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

            val dayArMap = mapOf(
                1 to "الإثنين", 2 to "الثلاثاء", 3 to "الأربعاء",
                4 to "الخميس", 5 to "الجمعة", 6 to "السبت", 7 to "الأحد"
            )
            val dayEnMap = mapOf(
                1 to "Mon", 2 to "Tue", 3 to "Wed",
                4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun"
            )

            val out = mutableListOf<TeamSeasonFixtureItem>()
            for (i in 0 until respArr.length()) {
                val item = respArr.optJSONObject(i) ?: continue
                val fx = item.optJSONObject("fixture") ?: continue
                val teams = item.optJSONObject("teams") ?: continue
                val goals = item.optJSONObject("goals")
                val leagueObj = item.optJSONObject("league")
                val statusObj = fx.optJSONObject("status")

                val dateStr = fx.optString("date", "")
                if (dateStr.isBlank()) continue
                val instant = try {
                    Instant.parse(dateStr)
                } catch (_: Exception) {
                    continue
                }
                val zdt = instant.atZone(baghdadZone)
                val bDate = zdt.toLocalDate().format(dateFmt)
                val bTime = zdt.toLocalTime().format(timeFmt)
                val dayAr = dayArMap[zdt.dayOfWeek.value] ?: ""
                val dayEn = dayEnMap[zdt.dayOfWeek.value] ?: ""

                val homeObj = teams.optJSONObject("home")
                val awayObj = teams.optJSONObject("away")
                val hId = homeObj?.optInt("id", -1)
                val isHome = hId == teamId

                val oppObj = if (isHome) awayObj else homeObj
                val oppRaw = oppObj?.optString("name", "Opponent") ?: "Opponent"
                val oppCrest = oppObj?.optString("logo")?.takeIf { it.isNotBlank() && it != "null" }

                val lNameRaw = leagueObj?.optString("name", "") ?: ""
                val lId = leagueObj?.optInt("id", -1)
                val lCode = REGIONAL_API_FOOTBALL_LEAGUE_IDS.entries.firstOrNull { lId in it.value }?.key
                    ?: FOOTBALL_DATA_COMPETITION_MAP.entries.firstOrNull { it.value == lId }?.key

                val shortSt = statusObj?.optString("short", "NS") ?: "NS"
                val stEnum = parseFootballDataStatus(shortSt)
                val hScore = goals?.opt("home")?.takeIf { it != JSONObject.NULL }?.toString()?.toIntOrNull()
                val aScore = goals?.opt("away")?.takeIf { it != JSONObject.NULL }?.toString()?.toIntOrNull()

                val scoreTxt = if (stEnum != MatchFeedStatus.SCHEDULED && hScore != null && aScore != null) {
                    "$hScore - $aScore"
                } else {
                    null
                }

                val (stAr, stEn) = when (stEnum) {
                    MatchFeedStatus.FINISHED -> "انتهت" to "FT"
                    MatchFeedStatus.HALFTIME -> "استراحة" to "HT"
                    MatchFeedStatus.LIVE -> {
                        val el = statusObj?.opt("elapsed")?.takeIf { it != JSONObject.NULL }?.toString()
                        if (!el.isNullOrBlank()) "$el'" to "$el'" else "مباشر" to "LIVE"
                    }
                    MatchFeedStatus.SCHEDULED -> bTime to bTime
                }

                out.add(
                    TeamSeasonFixtureItem(
                        id = fx.optInt("id", i).toString(),
                        dateBaghdad = bDate,
                        dayNameAr = dayAr,
                        dayNameEn = dayEn,
                        timeBaghdad = bTime,
                        opponentName = translateTeamName(oppRaw, teamOverrides, isArabic = true),
                        rawOpponentName = oppRaw,
                        opponentCrestUrl = oppCrest,
                        isHome = isHome,
                        competitionName = translateCompetitionName(lNameRaw, lCode, extraLeagues, isArabic = true),
                        statusTextAr = stAr,
                        statusTextEn = stEn,
                        scoreText = scoreTxt
                    )
                )
            }
            if (out.isNotEmpty()) {
                val sorted = out.distinctBy { "${it.dateBaghdad}_${it.rawOpponentName}" }.sortedBy { it.dateBaghdad }
                DetailsSessionCache.putTeamSchedule(cacheKey, sorted)
                return@withContext sorted
            }
        }

        val compCode = leagueCode?.uppercase(Locale.ROOT)
        if (!compCode.isNullOrBlank() && FOOTBALL_DATA_COMPETITION_MAP.containsKey(compCode)) {
            val tListBody = httpGetJson(
                "https://api.football-data.org/v4/competitions/$compCode/teams",
                mapOf("X-Auth-Token" to FOOTBALL_DATA_API_KEY)
            )
            if (!tListBody.isNullOrBlank()) {
                val targetNorm = normalizeTeamLookupKey(cleanRaw)
                val teamsArr = JSONObject(tListBody).optJSONArray("teams") ?: JSONArray()
                var fdTeamId: Int? = null
                for (i in 0 until teamsArr.length()) {
                    val tObj = teamsArr.optJSONObject(i) ?: continue
                    val cand = normalizeTeamLookupKey(tObj.optString("name", ""))
                    if (cand == targetNorm || cand.contains(targetNorm) || targetNorm.contains(cand)) {
                        fdTeamId = tObj.optInt("id", -1).takeIf { it > 0 }
                        if (fdTeamId != null) break
                    }
                }
                if (fdTeamId != null) {
                    val mBody = httpGetJson(
                        "https://api.football-data.org/v4/teams/$fdTeamId/matches",
                        mapOf("X-Auth-Token" to FOOTBALL_DATA_API_KEY)
                    )
                    if (!mBody.isNullOrBlank()) {
                        val mArr = JSONObject(mBody).optJSONArray("matches") ?: JSONArray()
                        val baghdadZone = ZoneId.of("Asia/Baghdad")
                        val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE
                        val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
                        val dayArMap = mapOf(
                            1 to "الإثنين", 2 to "الثلاثاء", 3 to "الأربعاء",
                            4 to "الخميس", 5 to "الجمعة", 6 to "السبت", 7 to "الأحد"
                        )
                        val dayEnMap = mapOf(
                            1 to "Mon", 2 to "Tue", 3 to "Wed",
                            4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun"
                        )
                        val fdOut = mutableListOf<TeamSeasonFixtureItem>()
                        for (i in 0 until mArr.length()) {
                            val mObj = mArr.optJSONObject(i) ?: continue
                            val utcStr = mObj.optString("utcDate", "")
                            if (utcStr.isBlank()) continue
                            val instant = try { Instant.parse(utcStr) } catch (_: Exception) { continue }
                            val zdt = instant.atZone(baghdadZone)
                            val bDate = zdt.toLocalDate().format(dateFmt)
                            val bTime = zdt.toLocalTime().format(timeFmt)
                            val hObj = mObj.optJSONObject("homeTeam")
                            val aObj = mObj.optJSONObject("awayTeam")
                            val isHome = hObj?.optInt("id", -1) == fdTeamId
                            val oppObj = if (isHome) aObj else hObj
                            val oppRaw = oppObj?.optString("name", "Opponent") ?: "Opponent"
                            val oppCrest = oppObj?.optString("crest")?.takeIf { it.isNotBlank() && !it.endsWith(".svg", true) }
                            val stEnum = parseFootballDataStatus(mObj.optString("status", "SCHEDULED"))
                            val ft = mObj.optJSONObject("score")?.optJSONObject("fullTime")
                            val hSc = ft?.opt("home")?.takeIf { it != JSONObject.NULL }?.toString()?.toIntOrNull()
                            val aSc = ft?.opt("away")?.takeIf { it != JSONObject.NULL }?.toString()?.toIntOrNull()
                            val scTxt = if (stEnum != MatchFeedStatus.SCHEDULED && hSc != null && aSc != null) "$hSc - $aSc" else null
                            val (stAr, stEn) = when (stEnum) {
                                MatchFeedStatus.FINISHED -> "انتهت" to "FT"
                                MatchFeedStatus.HALFTIME -> "استراحة" to "HT"
                                MatchFeedStatus.LIVE -> "مباشر" to "LIVE"
                                MatchFeedStatus.SCHEDULED -> bTime to bTime
                            }
                            fdOut.add(
                                TeamSeasonFixtureItem(
                                    id = mObj.optInt("id", i).toString(),
                                    dateBaghdad = bDate,
                                    dayNameAr = dayArMap[zdt.dayOfWeek.value] ?: "",
                                    dayNameEn = dayEnMap[zdt.dayOfWeek.value] ?: "",
                                    timeBaghdad = bTime,
                                    opponentName = translateTeamName(oppRaw, teamOverrides, isArabic = true),
                                    rawOpponentName = oppRaw,
                                    opponentCrestUrl = oppCrest,
                                    isHome = isHome,
                                    competitionName = translateCompetitionName(mObj.optJSONObject("competition")?.optString("name", "") ?: "", compCode, extraLeagues, isArabic = true),
                                    statusTextAr = stAr,
                                    statusTextEn = stEn,
                                    scoreText = scTxt
                                )
                            )
                        }
                        if (fdOut.isNotEmpty()) {
                            DetailsSessionCache.putTeamSchedule(cacheKey, fdOut)
                            return@withContext fdOut
                        }
                    }
                }
            }
        }

        emptyList()
    }
}

private suspend fun fetchPlayerProfileAndStats(
    query: SelectedPlayerQuery,
    playerOverrides: Map<String, String>,
    teamOverrides: Map<String, String>
): PlayerProfileStats? {
    val cacheKey = "player_stats_${query.playerId ?: normalizeTeamLookupKey(query.rawPlayerName)}_${query.leagueCode.orEmpty()}"
    DetailsSessionCache.getPlayer(cacheKey, maxAgeMs = 300_000L)?.let { return it }

    return withContext(Dispatchers.IO) {
        val searchCandidates = mutableListOf<String>()
        if (query.playerId != null && query.playerId > 0) {
            searchCandidates.add("players?id=${query.playerId}")
        }
        searchCandidates.add("players?search=${Uri.encode(query.rawPlayerName)}")
        val enName = translatePlayerName(query.rawPlayerName, playerOverrides, teamOverrides, isArabic = false)
        if (enName.isNotBlank() && !enName.equals(query.rawPlayerName, ignoreCase = true)) {
            searchCandidates.add("players?search=${Uri.encode(enName)}")
        }

        var respArr: JSONArray? = null
        for (ep in searchCandidates) {
            val body = fetchApiFootballAcrossSeasons(ep) ?: continue
            val arr = JSONObject(body).optJSONArray("response")
            if (arr != null && arr.length() > 0) {
                respArr = arr
                break
            }
        }
        if (respArr == null || respArr.length() == 0) return@withContext null

        var chosenEntry = respArr.optJSONObject(0)
        if (!query.rawTeamName.isNullOrBlank()) {
            val targetTeamNorm = normalizeTeamLookupKey(query.rawTeamName)
            for (i in 0 until respArr.length()) {
                val cand = respArr.optJSONObject(i) ?: continue
                val st0 = cand.optJSONArray("statistics")?.optJSONObject(0)
                val tCand = normalizeTeamLookupKey(st0?.optJSONObject("team")?.optString("name", "") ?: "")
                if (tCand.isNotBlank() && (tCand == targetTeamNorm || tCand.contains(targetTeamNorm) || targetTeamNorm.contains(tCand))) {
                    chosenEntry = cand
                    break
                }
            }
        }

        val entry = chosenEntry ?: return@withContext null
        val pObj = entry.optJSONObject("player") ?: return@withContext null
        val statsArr = entry.optJSONArray("statistics") ?: JSONArray()

        var chosenStat = statsArr.optJSONObject(0)
        val targetLeagueId = query.leagueCode?.uppercase(Locale.ROOT)?.let {
            REGIONAL_API_FOOTBALL_LEAGUE_IDS[it]?.firstOrNull() ?: FOOTBALL_DATA_COMPETITION_MAP[it]
        }
        if (targetLeagueId != null) {
            for (i in 0 until statsArr.length()) {
                val st = statsArr.optJSONObject(i) ?: continue
                if (st.optJSONObject("league")?.optInt("id", -1) == targetLeagueId) {
                    chosenStat = st
                    break
                }
            }
        }

        val rawName = pObj.optString("name", query.rawPlayerName)
            .ifBlank { "${pObj.optString("firstname", "")} ${pObj.optString("lastname", "")}".trim() }
            .ifBlank { query.rawPlayerName }

        val photoUrl = pObj.optString("photo", "").takeIf { it.isNotBlank() && it != "null" }
        val nationalityRaw = pObj.optString("nationality", "")
        val ageVal = pObj.opt("age")?.takeIf { it != JSONObject.NULL }?.toString()
        val posRaw = chosenStat?.optJSONObject("games")?.optString("position", "")
            ?.takeIf { it.isNotBlank() && it != "null" }
            ?: pObj.optString("position", "")

        val teamObj = chosenStat?.optJSONObject("team")
        val rawTeam = teamObj?.optString("name", query.rawTeamName.orEmpty()).orEmpty()
        val teamLogo = teamObj?.optString("logo", "")?.takeIf { it.isNotBlank() && it != "null" }
        val leagueObj = chosenStat?.optJSONObject("league")
        val leagueName = leagueObj?.optString("name", "")?.takeIf { it.isNotBlank() }
            ?: translateCompetitionName("", query.leagueCode, emptyList(), isArabic = true)

        val gamesObj = chosenStat?.optJSONObject("games")
        val goalsObj = chosenStat?.optJSONObject("goals")
        val cardsObj = chosenStat?.optJSONObject("cards")

        val apps = gamesObj?.optInt("appearences", 0) ?: 0
        val mins = gamesObj?.optInt("minutes", 0) ?: 0
        val ratingStr = gamesObj?.optString("rating", "")?.takeIf { it.isNotBlank() && it != "null" }
            ?.toDoubleOrNull()?.let { String.format(Locale.ROOT, "%.1f", it) }
        val goalsCnt = goalsObj?.optInt("total", 0) ?: 0
        val assistsCnt = goalsObj?.optInt("assists", 0) ?: 0
        val yellowCnt = cardsObj?.optInt("yellow", 0) ?: 0
        val redCnt = cardsObj?.optInt("red", 0) ?: 0

        val profile = PlayerProfileStats(
            playerId = pObj.optInt("id", -1).takeIf { it > 0 } ?: query.playerId,
            nameAr = translatePlayerName(rawName, playerOverrides, teamOverrides, isArabic = true),
            nameEn = translatePlayerName(rawName, playerOverrides, teamOverrides, isArabic = false),
            photoUrl = photoUrl,
            nationalityAr = translateCountry(nationalityRaw, isArabic = true),
            nationalityEn = translateCountry(nationalityRaw, isArabic = false),
            age = ageVal,
            positionAr = translatePosition(posRaw, isArabic = true),
            positionEn = translatePosition(posRaw, isArabic = false),
            teamNameAr = translateTeamName(rawTeam, teamOverrides, isArabic = true),
            teamNameEn = translateTeamName(rawTeam, teamOverrides, isArabic = false),
            teamLogoUrl = teamLogo,
            leagueName = leagueName,
            appearances = apps,
            minutes = mins,
            goals = goalsCnt,
            assists = assistsCnt,
            rating = ratingStr,
            yellowCards = yellowCnt,
            redCards = redCnt
        )

        DetailsSessionCache.putPlayer(cacheKey, profile)
        profile
    }
}

private fun groupMatchesByLeagueOrdered(
    dayMatches: List<LiveMatchItem>,
    extraLeagues: List<ExtraLeagueConfig> = emptyList()
): List<MatchFeedListEntry> {
    if (dayMatches.isEmpty()) return emptyList()

    val customPriorities = extraLeagues.associate { it.code.uppercase(Locale.ROOT) to it.priority }

    val grouped = dayMatches.groupBy { it.leagueCode ?: it.league }
    val sortedKeys = grouped.keys.sortedWith { k1, k2 ->
        val p1 = customPriorities[k1?.uppercase(Locale.ROOT)] ?: LEAGUE_ORDER_PRIORITY[k1] ?: 99
        val p2 = customPriorities[k2?.uppercase(Locale.ROOT)] ?: LEAGUE_ORDER_PRIORITY[k2] ?: 99
        if (p1 != p2) p1.compareTo(p2) else (k1 ?: "").compareTo(k2 ?: "")
    }

    val entries = mutableListOf<MatchFeedListEntry>()
    for (key in sortedKeys) {
        val listForLeague = grouped[key].orEmpty().sortedBy { it.utcIso }
        if (listForLeague.isEmpty()) continue
        val sample = listForLeague.first()
        val resolvedCode = detectLeagueCode(sample.league, sample.leagueCode, extraLeagues)
            ?: sample.leagueCode
        val resolvedLogo = resolveLeagueLogoUrl(resolvedCode, extraLeagues)
            ?: sample.leagueLogoUrl

        entries.add(
            MatchFeedListEntry.LeagueHeader(
                leagueKey = key,
                leagueNameAr = translateCompetitionName(sample.league, resolvedCode, extraLeagues, isArabic = true),
                leagueNameEn = translateCompetitionName(sample.league, resolvedCode, extraLeagues, isArabic = false),
                leagueCode = resolvedCode,
                leagueLogoUrl = resolvedLogo,
                matchesCount = listForLeague.size
            )
        )
        listForLeague.forEach { m ->
            entries.add(MatchFeedListEntry.MatchCard(m))
        }
    }
    return entries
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
    private val notifPermissionLauncher =
    registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

fun ensureNotificationPermission(activity: Activity) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS)
        != PackageManager.PERMISSION_GRANTED
    ) {
        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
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
            ensureNotificationPermission(this)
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

val todayStr = currentBaghdadTodayKey()

        val fallbackMatches = listOf(
            LiveMatchItem(
                id = "m3",
                utcIso = "2026-11-26T20:00:00Z",
                baghdadDate = todayStr,
                timeText = "23:00",
                homeTeam = "ريال مدريد",
                awayTeam = "برشلونة",
                homeTeamRaw = "Real Madrid",
                awayTeamRaw = "Barcelona",
                league = "الدوري الإسباني",
                leagueCode = "PD",
                leagueId = 140,
                leagueLogoUrl = LEAGUE_LOGO_URLS["PD"],
                status = MatchFeedStatus.SCHEDULED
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
                fallbackMatches = fallbackMatches,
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

    val uri = Uri.parse(clean)
    val scheme = uri.scheme?.lowercase(Locale.ROOT).orEmpty()
    if (scheme == "file" || scheme == "content" || clean.startsWith("/")) {
        val localUri = if (clean.startsWith("/")) Uri.fromFile(File(clean)) else uri
        return androidx.media3.exoplayer.source.DefaultMediaSourceFactory(context)
            .createMediaSource(androidx.media3.common.MediaItem.fromUri(localUri))
    }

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
            androidx.media3.exoplayer.source.DefaultMediaSourceFactory(context)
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
    FIT(androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT, "متناسق"),
    FILL(androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FILL, "ممتلئ")
}

private enum class MediaSettingsSubMenu {
    MAIN, QUALITY, ASPECT, SEEK, SPEED
}

@OptIn(
    androidx.media3.common.util.UnstableApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class
)
@Composable
private fun StandardMediaPlayerOverlay(
    mediaKey: String,
    title: String,
    exoPlayer: androidx.media3.exoplayer.ExoPlayer,
    onBack: () -> Unit,
        modifier: Modifier = Modifier,
    onEnterPip: (() -> Unit)? = null
) {
    var showControls by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(exoPlayer.isPlaying) }
    var currentPosMs by remember { mutableLongStateOf(exoPlayer.currentPosition.coerceAtLeast(0L)) }
    var durationMs by remember { mutableLongStateOf(exoPlayer.duration.coerceAtLeast(0L)) }
    var isBuffering by remember(exoPlayer) {
    mutableStateOf(exoPlayer.playbackState == androidx.media3.common.Player.STATE_BUFFERING)
}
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

        DisposableEffect(exoPlayer, mediaKey) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == androidx.media3.common.Player.STATE_BUFFERING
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
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (playing) isBuffering = false
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            saveCurrentProgress()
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
            if (ticks % 6 == 0 && exoPlayer.isPlaying) { // كل 3 ثوانٍ تقريباً (6 * 500ms)
                saveCurrentProgress()
            }
            kotlinx.coroutines.delay(500L)
        }
    }

    fun formatDuration(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val minutes = (totalSec % 3600L) / 60L
        val seconds = totalSec % 60L
        return if (hours > 0L) {
            String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(java.util.Locale.US, "%02d:%02d", minutes, seconds)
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
    androidx.media3.ui.PlayerView(ctx).apply {
        player = exoPlayer
        useController = false
        resizeMode = selectedResize.mode
        setKeepContentOnPlayerReset(true)
        setShutterBackgroundColor(android.graphics.Color.BLACK)
    }
},
                update = { view ->
                    view.player = exoPlayer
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
                        val activity = LocalContext.current as? Activity
IconButton(
    onClick = {
    showSettingsSheet = false
    if (onEnterPip != null) {
        onEnterPip()
    } else if (activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val params = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .build()
        activity.enterPictureInPictureMode(params)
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
    fallbackMatches: List<LiveMatchItem>,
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
    NetworkAutoResumeEffect(context = context)

    BackHandler(enabled = true) {
        when {
            // 1. إذا كنت داخل مشغل قناة، ارجع لقائمة قنوات الباقة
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

            // 2. إذا كنت داخل باقة معينة في قنوات البث، ارجع لقائمة الباقات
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

                    // 3. إذا كان هناك تبويب سابق مسجل في السجل، ارجع إليه خطوة واحدة
        tabHistory.isNotEmpty() -> {
            selectedTab = tabHistory.removeAt(tabHistory.lastIndex)
        }
        // احتياطي: إذا لم يكن هناك سجل سابق ولسنا في التبويب الرئيسي (2)، ارجع للتبويب الرئيسي (2)
        selectedTab != 2 -> {
            selectedTab = 2
        }

            // 4. عندما تصل إلى التبويب الرئيسي ولا يوجد أي قسم فرعي مفتوح: خروج بضغطتين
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
            val previousUrl = activeStreamUrl
            val latestConfig = fetchRemoteConfig(
                context,
                REMOTE_CHANNELS_JSON_URL,
                remoteConfig.categories
            )
            remoteConfig = latestConfig
            if (!selectedChannelId.isNullOrBlank() && activeStreamUrl != previousUrl) {
                reloadNonce++
            }
            kotlinx.coroutines.delay(10_000L)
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
    val url = activeStreamUrl?.trim().orEmpty()
    if (url.isNotBlank()) {
        val parsedUri = Uri.parse(url)
        val isLocalMedia = parsedUri.scheme.equals("file", ignoreCase = true) ||
            parsedUri.scheme.equals("content", ignoreCase = true) ||
            url.startsWith("/")

        sharedExoPlayer.stop()
        sharedExoPlayer.clearMediaItems()

        if (isLocalMedia) {
            val localUri = if (url.startsWith("/")) {
                Uri.fromFile(java.io.File(url))
            } else {
                parsedUri
            }
            sharedExoPlayer.setMediaItem(MediaItem.fromUri(localUri))
        } else {
            val customSource = buildCustomMediaSourceForNewFormats(
                context = context,
                streamUrl = url,
                baseHttpFactory = httpDataSourceFactory,
                remoteExtraPatterns = remoteConfig.extraStreamPatterns,
                remoteReferer = remoteConfig.customStreamReferer,
                remoteOrigin = remoteConfig.customStreamOrigin
            )
            if (customSource != null) {
                sharedExoPlayer.setMediaSource(customSource)
            } else {
                sharedExoPlayer.setMediaItem(MediaItem.fromUri(url))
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
val isLocalUrl = url.startsWith("file://", ignoreCase = true) ||
    url.startsWith("content://", ignoreCase = true) ||
    url.startsWith("/")

if (isLocalUrl) {
    sameServerRetryCount = 0
    sharedExoPlayer.stop()
    return
}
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
                                // الصف الأول: قنوات البث | جدول المباريات | ملخصات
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
                    modifier = Modifier.weight(0.95f),
                    accentColor = appTheme.accent
                )
                TopNavTab(
                    label = if (isArabic) "جدول المباريات" else "Matches",
                    iconGlyph = "▦",
                    selected = selectedTab == 1,
                    onClick = {
                        if (selectedTab != 1) {
                            if (tabHistory.lastOrNull() != selectedTab) tabHistory.add(selectedTab)
                            selectedTab = 1
                        }
                    },
                    modifier = Modifier.weight(1.25f),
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
                    modifier = Modifier.weight(0.95f),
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

                            var remoteMedia by remember { mutableStateOf(AllRemoteMediaData()) }
var mediaReloadKey by remember { mutableIntStateOf(0) }

LaunchedEffect(selectedTab, mediaReloadKey) {
    if (selectedTab in listOf(3, 4, 5, 7)) {
        val latest = fetchAllRemoteMediaData()
        if (
            latest.series.isNotEmpty() ||
            latest.movies.isNotEmpty() ||
            latest.highlights.isNotEmpty() ||
            latest.games.isNotEmpty()
        ) {
            remoteMedia = latest
        }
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
                                1 -> {
                                    MatchesAndStandingsView(
                                        fallbackMatches = fallbackMatches,
                                        remoteConfig = remoteConfig,
                                        isArabic = isArabic
                                    )
                                }
                                        3 -> {
            val filteredHighlights = remember(remoteMedia.highlights, q) {
    if (q.isBlank()) remoteMedia.highlights
    else remoteMedia.highlights.filter { cat ->
        normalizeSearchText(cat.title).contains(q) ||
            cat.items.any { entry ->
                normalizeSearchText(entry.title).contains(q) ||
                    normalizeSearchText(entry.subtitle).contains(q)
            }
    }
}
RemoteMediaTabScreen(
    items = filteredHighlights,
                emptyTitle = if (isArabic) "لا توجد ملخصات حالياً" else "No highlights yet",
                emptySubtitle = if (isArabic) "سيتم إضافة الملخصات قريباً" else "Highlights will be added soon",
                selectedCategoryId = selectedHighlightCategoryId,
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
        }        4 -> {
                    val filteredSeries = remember(remoteMedia.series, q) {
    if (q.isBlank()) remoteMedia.series
    else remoteMedia.series.filter { cat ->
        normalizeSearchText(cat.title).contains(q) ||
            cat.items.any { entry ->
                normalizeSearchText(entry.title).contains(q) ||
                    normalizeSearchText(entry.subtitle).contains(q) ||
                    entry.episodes.any { ep -> normalizeSearchText(ep.title).contains(q) }
            }
    }
}
        RemoteMediaTabScreen(
            items = filteredSeries,
                emptyTitle = if (isArabic) "لا توجد مسلسلات حالياً" else "No series yet",
                emptySubtitle = if (isArabic) "سيتم إضافة المسلسلات قريباً" else "Series will be added soon",
                selectedCategoryId = selectedSeriesCategoryId,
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
                    val filteredMovies = remember(remoteMedia.movies, q) {
    if (q.isBlank()) remoteMedia.movies
    else remoteMedia.movies.filter { cat ->
        normalizeSearchText(cat.title).contains(q) ||
            cat.items.any { entry ->
                normalizeSearchText(entry.title).contains(q) ||
                    normalizeSearchText(entry.subtitle).contains(q)
            }
    }
}
        RemoteMediaTabScreen(
            items = filteredMovies,
                emptyTitle = if (isArabic) "لا توجد أفلام حالياً" else "No movies yet",
                emptySubtitle = if (isArabic) "سيتم إضافة الأفلام قريباً" else "Movies will be added soon",
                selectedCategoryId = selectedMoviesCategoryId,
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
                val localFile = item.localUri
                    ?.takeIf { it.isNotBlank() }
                    ?.let { raw ->
                        val cleaned = raw.removePrefix("file://")
                        java.io.File(cleaned)
                    }
                val hasLocalFile = localFile != null && AppSettingsStore.isValidDownloadedMedia(localFile)
val targetUrl = when {
    hasLocalFile -> android.net.Uri.fromFile(localFile).toString()
    item.url.isNotBlank() -> item.url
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
                        backupUrl = if (hasLocalFile) null else item.url.takeIf { it.isNotBlank() && it != targetUrl },
                        logoAssetName = "",
                        logoUrl = item.image.ifBlank { null },
                        badgeText = item.type,
                        badgeBg = selectedTheme.accent
                    )
                    applyScreenOrientationForMode(activity, isLandscapeStream = true)
                } else {
                    android.widget.Toast.makeText(
                        context,
                        if (isArabic) "الملف غير موجود على الجهاز" else "Local file not found",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            }

            val deleteDownload: (DownloadedMediaItem) -> Unit = { item ->
    DownloadManagerCore.cancel(context, item.id) { updatedList ->
        downloads = updatedList
        AppSettingsStore.saveDownloads(context, downloads)
    }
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
                                    android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(acc.url))
                                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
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
                    val isReady = localFile != null && AppSettingsStore.isValidDownloadedMedia(localFile)

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = selectedTheme.panel,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, selectedTheme.border)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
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
                                        if (isArabic) "${item.type} • قيد التحميل أو غير مكتمل" else "${item.type} • Downloading / Incomplete"
                                    },
                                    color = if (isReady) selectedTheme.accent else TextMuted,
                                    fontSize = 12.sp
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
        if (!isReady) {
    IconButton(
        onClick = {
            DownloadManagerCore.togglePause(context, item.id, item.title)
        }
    ) {
        Text(
            text = "||",
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}
                                IconButton(onClick = { onDeleteDownload(item) }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = if (isArabic) "حذف" else "Delete",
                                        tint = LiveRed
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
                // 1) اللغة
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

                // 2) لون الواجهة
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

                            // 3) التنزيلات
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
                // 4) حساباتي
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
private fun LeagueFallbackMark(
    leagueCode: String?,
    fallbackLabel: String,
    modifier: Modifier = Modifier
) {
    val code = leagueCode?.trim()?.uppercase(Locale.ROOT)
        ?: detectLeagueCode(fallbackLabel, null)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val accentColor = LocalAppTheme.current.accent
        if (code != null && LEAGUE_LOGO_URLS.containsKey(code)) {
            Canvas(modifier = Modifier.fillMaxSize().padding(2.dp)) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val cy = h / 2f
                val r = minOf(w, h) / 2f

                when (code) {
                    "PL" -> {
                        drawCircle(color = Color(0xFF3D195B), radius = r * 0.94f)
                        val crownPath = Path().apply {
                            moveTo(cx - r * 0.46f, cy + r * 0.25f)
                            lineTo(cx - r * 0.50f, cy - r * 0.24f)
                            lineTo(cx - r * 0.17f, cy + r * 0.02f)
                            lineTo(cx, cy - r * 0.38f)
                            lineTo(cx + r * 0.17f, cy + r * 0.02f)
                            lineTo(cx + r * 0.50f, cy - r * 0.24f)
                            lineTo(cx + r * 0.46f, cy + r * 0.25f)
                            close()
                        }
                        drawPath(path = crownPath, color = Color(0xFF00FF85))
                    }
                    "CL" -> {
                        drawCircle(
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFF0A2E8A), Color(0xFF1A73E8))
                            ),
                            radius = r * 0.94f
                        )
                        val starR = r * 0.34f
                        val starPath = Path()
                        for (i in 0 until 10) {
                            val rad = if (i % 2 == 0) starR else starR * 0.45f
                            val angle = (i * 36.0 - 90.0) * PI / 180.0
                            val px = cx + (rad * cos(angle)).toFloat()
                            val py = cy + (rad * sin(angle)).toFloat()
                            if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
                        }
                        starPath.close()
                        drawPath(path = starPath, color = Color.White)
                    }
                    "EL" -> {
                        drawCircle(color = Color(0xFFEA580C), radius = r * 0.94f)
                        val starR = r * 0.32f
                        val starPath = Path()
                        for (i in 0 until 10) {
                            val rad = if (i % 2 == 0) starR else starR * 0.45f
                            val angle = (i * 36.0 - 90.0) * PI / 180.0
                            val px = cx + (rad * cos(angle)).toFloat()
                            val py = cy + (rad * sin(angle)).toFloat()
                            if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
                        }
                        starPath.close()
                        drawPath(path = starPath, color = Color.White)
                    }
                    "FL1" -> {
                        drawCircle(color = Color(0xFF071C24), radius = r * 0.94f)
                        val wave = Path().apply {
                            moveTo(cx - r * 0.46f, cy + r * 0.05f)
                            quadraticBezierTo(cx - r * 0.15f, cy - r * 0.36f, cx, cy)
                            quadraticBezierTo(cx + r * 0.15f, cy + r * 0.36f, cx + r * 0.46f, cy - r * 0.05f)
                        }
                        drawPath(
                            path = wave,
                            color = Color(0xFF00E676),
                            style = Stroke(width = r * 0.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                    else -> {
    drawCircle(color = accentColor, radius = r * 0.72f)
                  }
                }
            }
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
private fun RemoteCrestBadge(
    crestUrl: String?,
    fallbackLabel: String,
    modifier: Modifier = Modifier,
    leagueCode: String? = null,
    fillPoster: Boolean = false
) {
    val resolvedCode = leagueCode ?: detectLeagueCode(fallbackLabel, null)
    val effectiveUrl = crestUrl ?: resolvedCode?.let { LEAGUE_LOGO_URLS[it] }
    var bitmap by remember(effectiveUrl) {
        mutableStateOf(effectiveUrl?.let { CrestMemoryCache.get(it) })
    }
    LaunchedEffect(effectiveUrl) {
        if (bitmap == null && !effectiveUrl.isNullOrBlank()) {
            bitmap = fetchBitmapFromUrl(effectiveUrl)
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
        LeagueFallbackMark(
            leagueCode = resolvedCode,
            fallbackLabel = fallbackLabel
            )
        }
    }
}

@Composable
private fun PlayerStatsDialog(
    query: SelectedPlayerQuery,
    remoteConfig: RemoteConfigData,
    isArabic: Boolean,
    onDismiss: () -> Unit
) {
    var profile by remember(query) { mutableStateOf<PlayerProfileStats?>(null) }
    var isLoading by remember(query) { mutableStateOf(true) }
val appTheme = LocalAppTheme.current
    LaunchedEffect(query) {
        isLoading = true
        profile = fetchPlayerProfileAndStats(
            query = query,
            playerOverrides = remoteConfig.playerOverrides,
            teamOverrides = remoteConfig.teamOverrides
        )
        isLoading = false
    }

    val fallbackName = translatePlayerName(query.rawPlayerName, remoteConfig.playerOverrides, remoteConfig.teamOverrides, isArabic)
    val fallbackTeam = query.rawTeamName?.let { translateTeamName(it, remoteConfig.teamOverrides, isArabic) }.orEmpty()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.78f))
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(appTheme.panel)
                     .border(1.5.dp, appTheme.border, RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isArabic) "ملف اللاعب وإحصائياته" else "Player Profile & Stats",
                        color = appTheme.accent,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(appTheme.tileInner)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isArabic) "إغلاق" else "Close",
                            tint = TextWhite,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = LocalAppTheme.current.accent)
                    }
                } else {
                    val p = profile
                    val displayName = p?.let { if (isArabic) it.nameAr else it.nameEn } ?: fallbackName
                    val displayTeam = p?.let { if (isArabic) it.teamNameAr else it.teamNameEn } ?: fallbackTeam
                    val displayCountry = p?.let { if (isArabic) it.nationalityAr else it.nationalityEn }
                        ?: (if (isArabic) "غير محدد" else "Unknown")
                    val displayPos = p?.let { if (isArabic) it.positionAr else it.positionEn }
                        ?: (if (isArabic) "لاعب" else "Player")

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(TileBg)
                            .border(1.dp, BorderGreen, RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RemoteCrestBadge(
                            crestUrl = p?.photoUrl ?: p?.teamLogoUrl,
                            fallbackLabel = displayName,
                            modifier = Modifier.size(64.dp)
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName,
                                color = TextWhite,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                RemoteCrestBadge(
                                    crestUrl = p?.teamLogoUrl,
                                    fallbackLabel = displayTeam,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = displayTeam.ifBlank { if (isArabic) "غير محدد" else "Unknown" },
                                    color = LocalAppTheme.current.accent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isArabic) {
                                    "الدولة: $displayCountry • المركز: $displayPos${p?.age?.let { " • العمر: $it" } ?: ""}"
                                } else {
                                    "Country: $displayCountry • Pos: $displayPos${p?.age?.let { " • Age: $it" } ?: ""}"
                                },
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (p != null) {
                        Text(
                            text = p.leagueName,
                            color = TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        val statRows = listOf(
                            listOf(
                                (if (isArabic) "الأهداف" else "Goals") to "${p.goals}",
                                (if (isArabic) "اسيست" else "Assists") to "${p.assists}",
                                (if (isArabic) "التقييم" else "Rating") to (p.rating ?: "-")
                            ),
                            listOf(
                                (if (isArabic) "المباريات" else "Apps") to "${p.appearances}",
                                (if (isArabic) "الدقائق" else "Minutes") to "${p.minutes}",
                                (if (isArabic) "البطاقات" else "Cards") to "${p.yellowCards}🟨 / ${p.redCards}🟥"
                            )
                        )

                        statRows.forEach { rowCells ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowCells.forEach { (title, value) ->
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(appTheme.tile)
                                            .border(1.dp, appTheme.border, RoundedCornerShape(12.dp))
                                            .padding(vertical = 10.dp, horizontal = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = value,
                                            color = appTheme.accent,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = title,
                                            color = TextMuted,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isArabic) "تعذر جلب تفاصيل اللاعب حالياً" else "Player statistics currently unavailable",
                                color = TextMuted,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchDetailsDialog(
    match: LiveMatchItem,
    remoteConfig: RemoteConfigData,
    isArabic: Boolean,
    onSelectPlayer: (SelectedPlayerQuery) -> Unit,
    onDismiss: () -> Unit
) {
    var details by remember(match.id) { mutableStateOf<MatchFullDetails?>(null) }
    var isLoading by remember(match.id) { mutableStateOf(true) }
    var activeSection by remember(match.id) { mutableIntStateOf(0) }
    val appTheme = LocalAppTheme.current
    LaunchedEffect(match.id) {
        isLoading = true
        details = fetchMatchFullDetails(
            match = match,
            playerOverrides = remoteConfig.playerOverrides,
            teamOverrides = remoteConfig.teamOverrides
        )
        isLoading = false
    }

    val homeDisplay = translateTeamName(match.homeTeamRaw ?: match.homeTeam, remoteConfig.teamOverrides, isArabic)
    val awayDisplay = translateTeamName(match.awayTeamRaw ?: match.awayTeam, remoteConfig.teamOverrides, isArabic)
    val leagueDisplay = translateCompetitionName(match.league, match.leagueCode, remoteConfig.extraLeagues, isArabic)
    val statusBadge = buildMatchStatusBadge(match, isArabic)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.75f))
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.88f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(appTheme.panel)
                    .border(1.5.dp, appTheme.border, RoundedCornerShape(20.dp))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = leagueDisplay,
                        color = appTheme.accent,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(appTheme.tile)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isArabic) "إغلاق" else "Close",
                            tint = TextWhite,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(appTheme.tile)
                        .border(1.dp, appTheme.border, RoundedCornerShape(14.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        RemoteCrestBadge(crestUrl = match.homeCrestUrl, fallbackLabel = homeDisplay, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = homeDisplay,
                            color = TextWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 2,
                            textAlign = TextAlign.Center
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        val scoreStr = if (match.homeScore != null || match.awayScore != null) {
                            "${match.homeScore ?: 0} - ${match.awayScore ?: 0}"
                        } else {
                            match.timeText
                        }
                        Text(
                            text = scoreStr,
                            color = appTheme.accent,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = statusBadge.label,
                            color = if (statusBadge.isLive) Color.White else TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (statusBadge.isLive) LiveRed else appTheme.tile)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        RemoteCrestBadge(crestUrl = match.awayCrestUrl, fallbackLabel = awayDisplay, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = awayDisplay,
                            color = TextWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 2,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(appTheme.tile)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (activeSection == 0) appTheme.accent else Color.Transparent)
                            .clickable { activeSection = 0 }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isArabic) "الأهداف والبطاقات" else "Goals & Cards",
                            color = if (activeSection == 0) Color.White else TextMuted,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (activeSection == 1) appTheme.accent else Color.Transparent)
                            .clickable { activeSection = 1 }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isArabic) "التشكيلة والتقييمات" else "Lineups & Ratings",
                            color = if (activeSection == 1) Color.White else TextMuted,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = appTheme.accent)
                    }
                } else {
                    val d = details ?: MatchFullDetails()
                    if (activeSection == 0) {
                        val goalAndCardEvents = d.events.filter { it.type in setOf("GOAL", "YELLOW_CARD", "RED_CARD") }
                        if (goalAndCardEvents.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (isArabic) "لا توجد أهداف أو بطاقات مسجلة حتى الآن" else "No goals or cards recorded yet",
                                    color = TextMuted,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 12.dp)
                            ) {
                                items(goalAndCardEvents) { ev ->
                                    val playerLbl = translatePlayerName(ev.rawPlayerName, remoteConfig.playerOverrides, remoteConfig.teamOverrides, isArabic)
                                    val assistLbl = ev.rawAssistName?.let {
                                        translatePlayerName(it, remoteConfig.playerOverrides, remoteConfig.teamOverrides, isArabic)
                                    }
                                    val sideLbl = if (ev.isHome) homeDisplay else awayDisplay
                                    val rawTeamSide = if (ev.isHome) (match.homeTeamRaw ?: match.homeTeam) else (match.awayTeamRaw ?: match.awayTeam)

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(appTheme.tile)
                                            .border(1.dp, appTheme.border, RoundedCornerShape(12.dp))
                                            .clickable {
                                                onSelectPlayer(
                                                    SelectedPlayerQuery(
                                                        playerId = null,
                                                        rawPlayerName = ev.rawPlayerName,
                                                        rawTeamName = rawTeamSide,
                                                        leagueCode = match.leagueCode
                                                    )
                                                )
                                            }
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            when (ev.type) {
                                                "GOAL" -> Text("⚽", fontSize = 15.sp)
                                                "RED_CARD" -> Box(
                                                    modifier = Modifier
                                                        .size(width = 12.dp, height = 16.dp)
                                                        .clip(RoundedCornerShape(2.dp))
                                                        .background(LiveRed)
                                                )
                                                else -> Box(
                                                    modifier = Modifier
                                                        .size(width = 12.dp, height = 16.dp)
                                                        .clip(RoundedCornerShape(2.dp))
                                                        .background(YellowCardColor)
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = playerLbl,
                                                    color = TextWhite,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                                if (ev.type == "GOAL" && !assistLbl.isNullOrBlank()) {
                                                    Text(
                                                        text = if (isArabic) "اسيست: $assistLbl" else "Assist: $assistLbl",
                                                        color = appTheme.accent,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                                Text(
                                                    text = sideLbl,
                                                    color = TextMuted,
                                                    fontSize = 10.sp
                                                )
                                            }
                                        }

                                        Text(
                                            text = ev.minute,
                                            color = appTheme.accent,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(appTheme.tile)
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        val blocks = listOfNotNull(d.homeLineup, d.awayLineup)
                        if (blocks.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (isArabic) "التشكيلة غير متاحة حالياً لهذه المباراة" else "Lineups not available for this match yet",
                                    color = TextMuted,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 12.dp)
                            ) {
                                items(blocks) { block ->
                                    val tTitle = translateTeamName(block.teamName, remoteConfig.teamOverrides, isArabic)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(appTheme.tile)
                                            .border(1.dp, appTheme.border, RoundedCornerShape(14.dp))
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = tTitle,
                                                color = appTheme.accent,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.sp
                                            )
                                            if (!block.formation.isNullOrBlank()) {
                                                Text(
                                                    text = block.formation,
                                                    color = TextWhite,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(appTheme.tile)
                                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }

                                        Text(
                                            text = if (isArabic) "التشكيلة الأساسية" else "Starting XI",
                                            color = TextMuted,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )

                                        block.startingXI.forEach { pl ->
                                            val pName = translatePlayerName(pl.rawName, remoteConfig.playerOverrides, remoteConfig.teamOverrides, isArabic)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(appTheme.tile)
                                                    .clickable {
                                                        onSelectPlayer(
                                                            SelectedPlayerQuery(
                                                                playerId = pl.playerId,
                                                                rawPlayerName = pl.rawName,
                                                                rawTeamName = block.teamName,
                                                                leagueCode = match.leagueCode
                                                            )
                                                        )
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${pl.number?.let { "$it. " } ?: ""}$pName",
                                                    color = TextWhite,
                                                    fontSize = 12.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (!pl.rating.isNullOrBlank()) {
                                                    Text(
                                                        text = pl.rating,
                                                        color = appTheme.accent,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 11.sp,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(appTheme.accent.copy(alpha = 0.16f))
                                                            .padding(horizontal = 6.dp, vertical = 2.dp)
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
        }
    }
}

@Composable
private fun TeamSeasonScheduleDialog(
    teamNameDisplay: String,
    rawTeamName: String?,
    knownTeamId: Int?,
    leagueCode: String?,
    remoteConfig: RemoteConfigData,
    isArabic: Boolean,
    onDismiss: () -> Unit
) {
    var fixtures by remember(rawTeamName, teamNameDisplay, leagueCode) {
        mutableStateOf<List<TeamSeasonFixtureItem>>(emptyList())
    }
    var isLoading by remember(rawTeamName, teamNameDisplay, leagueCode) { mutableStateOf(true) }
    val appTheme = LocalAppTheme.current
    LaunchedEffect(rawTeamName, teamNameDisplay, leagueCode) {
        isLoading = true
        fixtures = fetchTeamSeasonFixtures(
            teamNameDisplay = teamNameDisplay,
            rawTeamName = rawTeamName,
            knownTeamId = knownTeamId,
            leagueCode = leagueCode,
            teamOverrides = remoteConfig.teamOverrides,
            extraLeagues = remoteConfig.extraLeagues
        )
        isLoading = false
    }

    val teamTitle = translateTeamName(rawTeamName ?: teamNameDisplay, remoteConfig.teamOverrides, isArabic)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.75f))
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.88f)
                    .clip(RoundedCornerShape(20.dp))   
                    .background(appTheme.panel)
                   .border(1.5.dp, appTheme.border, RoundedCornerShape(20.dp))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
    text = teamTitle,
    color = TextWhite,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 15.sp
)
                        Text(
                            text = if (isArabic) "جدول مباريات الموسم" else "Season Schedule",
                            color = appTheme.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(appTheme.tileInner)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
    imageVector = Icons.Default.Close,
    contentDescription = if (isArabic) "إغلاق" else "Close",
    tint = TextWhite,
    modifier = Modifier.size(16.dp)
                      )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = appTheme.accent)
                    }
                } else if (fixtures.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
    text = if (isArabic) "لا توجد مباريات مسجلة لهذا الفريق في الموسم الحالي" else "No season fixtures found for this team",
    color = TextMuted,
    fontSize = 13.sp,
    textAlign = TextAlign.Center
                      )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        items(fixtures, key = { it.id }) { fx ->
                            val oppTitle = translateTeamName(fx.rawOpponentName, remoteConfig.teamOverrides, isArabic)
                            val dayLabel = if (isArabic) "${fx.dayNameAr} • ${fx.dateBaghdad}" else "${fx.dayNameEn} • ${fx.dateBaghdad}"
                            val statusLabel = if (isArabic) fx.statusTextAr else fx.statusTextEn
                            val badgeCenter = fx.scoreText ?: statusLabel

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(appTheme.tile)
                                    .border(1.dp, appTheme.border, RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        RemoteCrestBadge(
                                            crestUrl = fx.opponentCrestUrl,
                                            fallbackLabel = oppTitle,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Text(
    text = if (isArabic) "ضد $oppTitle" else "vs $oppTitle",
    color = TextWhite,
    fontWeight = FontWeight.Bold,
    fontSize = 13.sp,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis
                                      )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
    text = "$dayLabel • ${fx.competitionName}",
    color = TextMuted,
    fontSize = 10.sp,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis
                                  )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Text(
    text = badgeCenter,
    color = if (fx.scoreText != null) appTheme.accent else TextWhite,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 12.sp,
    modifier = Modifier
        .clip(RoundedCornerShape(8.dp))
        .background(appTheme.tileInner)
        .border(1.dp, appTheme.border, RoundedCornerShape(8.dp))
        .padding(horizontal = 8.dp, vertical = 4.dp)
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
private fun MatchesAndStandingsView(
    fallbackMatches: List<LiveMatchItem>,
    remoteConfig: RemoteConfigData,
    isArabic: Boolean
) {
    val context = LocalContext.current
    val appTheme = LocalAppTheme.current
    val scope = rememberCoroutineScope()
    var dayTick by remember { mutableIntStateOf(0) }
    val dayOptions = remember(dayTick) { buildBaghdadDays() }
    val todayKey = remember(dayTick) { currentBaghdadTodayKey() }

    var selectedMatchForDetails by remember { mutableStateOf<LiveMatchItem?>(null) }
    var selectedTeamForSchedule by remember { mutableStateOf<StandingRowItem?>(null) }
    var selectedPlayerQuery by remember { mutableStateOf<SelectedPlayerQuery?>(null) }
var manualSportsData by remember { mutableStateOf(ManualSportsData()) }

LaunchedEffect(Unit) {
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val fetched = fetchManualSportsData(MANUAL_SPORTS_URL)
        manualSportsData = fetched
    }
}
    val standingLeagues = remember(remoteConfig.extraLeagues, remoteConfig.customStandings, manualSportsData) {
    val merged = STANDING_LEAGUES.toMutableList()
    val existingCodes = merged.map { it.code.uppercase(Locale.ROOT) }.toMutableSet()

    remoteConfig.extraLeagues.forEach { ex ->
        val codeUpper = ex.code.uppercase(Locale.ROOT)
        if (!isExcludedCompetition(ex.name, codeUpper) && codeUpper !in existingCodes) {
            merged.add(LeagueOption(code = codeUpper, shortLabelAr = ex.shortLabel, shortLabelEn = ex.shortLabel))
            existingCodes.add(codeUpper)
        }
    }

    remoteConfig.customStandings.keys.forEach { rawKey ->
        val codeUpper = rawKey.trim().uppercase(Locale.ROOT)
        if (!isExcludedCompetition(codeUpper, codeUpper) && codeUpper !in existingCodes) {
            merged.add(LeagueOption(code = codeUpper, shortLabelAr = codeUpper, shortLabelEn = codeUpper))
            existingCodes.add(codeUpper)
        }
    }

    if (manualSportsData.showManualStandings) {
        manualSportsData.standings.keys.forEach { rawKey ->
            val trimmed = rawKey.trim()
            if (trimmed.isNotBlank()) {
                val normalizedCode = when (trimmed.lowercase(Locale.ROOT)) {
                    "iraqi_league", "iraq_league", "iraq" -> "IRQ"
                    "saudi_pro", "saudi_league", "saudi" -> "SAU"
                    else -> trimmed.uppercase(Locale.ROOT)
                }
                if (normalizedCode !in existingCodes) {
                    val label = if (normalizedCode == "IRQ") "الدوري العراقي" else trimmed
                    merged.add(
                        LeagueOption(
                            code = normalizedCode,
                            shortLabelAr = label,
                            shortLabelEn = label
                        )
                    )
                    existingCodes.add(normalizedCode)
                }
            }
        }
    }

    merged
}

    val scorerLeagues = remember(remoteConfig.extraLeagues) {
        val merged = SCORER_LEAGUES.toMutableList()
        val existingCodes = merged.map { it.code.uppercase(Locale.ROOT) }.toMutableSet()
        remoteConfig.extraLeagues.forEach { ex ->
            val codeUpper = ex.code.uppercase(Locale.ROOT)
            if (codeUpper != "IRQ" && !isExcludedCompetition(ex.name, codeUpper) && codeUpper !in existingCodes && codeUpper in REGIONAL_API_FOOTBALL_LEAGUE_IDS) {
                merged.add(LeagueOption(code = codeUpper, shortLabelAr = ex.shortLabel, shortLabelEn = ex.shortLabel))
                existingCodes.add(codeUpper)
            }
        }
        merged
    }

    val cachedInitialMatches = remember { loadMatchesCache(context) }

    var subMode by remember { mutableIntStateOf(0) }
    var showAssistsMode by remember { mutableStateOf(false) }

    var selectedDayKey by remember { mutableStateOf(todayKey) }
    var lastObservedTodayKey by remember { mutableStateOf(todayKey) }
    var matches by remember { mutableStateOf(cachedInitialMatches) }
    var isLoadingMatches by remember { mutableStateOf(cachedInitialMatches.isEmpty()) }
    var isRefreshing by remember { mutableStateOf(false) }

    var selectedStandingLeague by remember { mutableStateOf(STANDING_LEAGUES.first()) }
    var standingsRows by remember {
        mutableStateOf(loadStandingsCache(context, STANDING_LEAGUES.first().code))
    }
    var isLoadingStandings by remember { mutableStateOf(standingsRows.isEmpty()) }

    var selectedScorerLeague by remember { mutableStateOf(SCORER_LEAGUES.first()) }
    var scorersRows by remember {
        mutableStateOf(loadScorersCache(context, SCORER_LEAGUES.first().code))
    }
    var isLoadingScorers by remember { mutableStateOf(scorersRows.isEmpty()) }

    var assistersRows by remember {
        mutableStateOf(loadAssistsCache(context, SCORER_LEAGUES.first().code))
    }
    var isLoadingAssisters by remember { mutableStateOf(assistersRows.isEmpty()) }

    fun loadMatches(manual: Boolean = false) {
        scope.launch {
            if (manual) {
                isRefreshing = true
            } else if (matches.isEmpty()) {
                isLoadingMatches = true
            }
            val daysRange = buildBaghdadDays()
            val fromDate = daysRange.first().key
            val toDate = daysRange.last().key
            val fetched = fetchMatchesFiltered(
                dateFrom = fromDate,
                dateTo = toDate,
                teamOverrides = remoteConfig.teamOverrides,
                extraLeagues = remoteConfig.extraLeagues
            )
            if (fetched.isNotEmpty()) {
                matches = fetched
                saveMatchesCache(context, fetched)
            } else if (matches.isEmpty()) {
                matches = fallbackMatches
                    .filter { !isExcludedCompetition(it.league, it.leagueCode) }
                    .map { m ->
                        m.copy(
                            homeTeam = translateTeamName(m.homeTeamRaw ?: m.homeTeam, remoteConfig.teamOverrides, isArabic = true),
                            awayTeam = translateTeamName(m.awayTeamRaw ?: m.awayTeam, remoteConfig.teamOverrides, isArabic = true)
                        )
                    }
            }
            isLoadingMatches = false
            isRefreshing = false
        }
    }
val hasLiveMatches = remember(matches) {
    matches.any { it.status == MatchFeedStatus.LIVE || it.status == MatchFeedStatus.HALFTIME }
}

LaunchedEffect(selectedDayKey, hasLiveMatches) {
    loadMatches(manual = false)

    while (true) {
        val pollIntervalMs = if (hasLiveMatches) 12_000L else 60_000L
        delay(pollIntervalMs)
        loadMatches(manual = false)
    }
}
    fun loadStandings(code: String) {
        scope.launch {
            val cachedRows = loadStandingsCache(context, code)
            if (cachedRows.isNotEmpty()) {
                standingsRows = cachedRows
                isLoadingStandings = false
            } else {
                standingsRows = emptyList()
                isLoadingStandings = true
            }
            val fetched = fetchStandingsForLeague(
                leagueCode = code,
                teamOverrides = remoteConfig.teamOverrides,
                customStandings = remoteConfig.customStandings
            )
            if (fetched.isNotEmpty()) {
                standingsRows = fetched
                saveStandingsCache(context, code, fetched)
            }
            isLoadingStandings = false
        }
    }

    fun loadScorers(code: String) {
        scope.launch {
            val cachedRows = loadScorersCache(context, code)
            if (cachedRows.isNotEmpty()) {
                scorersRows = cachedRows
                isLoadingScorers = false
            } else {
                scorersRows = emptyList()
                isLoadingScorers = true
            }
            val fetched = fetchTopScorersForLeague(
                leagueCode = code,
                playerOverrides = remoteConfig.playerOverrides,
                teamOverrides = remoteConfig.teamOverrides
            )
            if (fetched.isNotEmpty()) {
                scorersRows = fetched
                saveScorersCache(context, code, fetched)
            }
            isLoadingScorers = false
        }
    }

    fun loadAssisters(code: String) {
        scope.launch {
            val cachedRows = loadAssistsCache(context, code)
            if (cachedRows.isNotEmpty()) {
                assistersRows = cachedRows
                isLoadingAssisters = false
            } else {
                assistersRows = emptyList()
                isLoadingAssisters = true
            }
            val fetched = fetchTopAssistersForLeague(
                leagueCode = code,
                playerOverrides = remoteConfig.playerOverrides,
                teamOverrides = remoteConfig.teamOverrides
            )
            if (fetched.isNotEmpty()) {
                assistersRows = fetched
                saveAssistsCache(context, code, fetched)
            }
            isLoadingAssisters = false
        }
    }

    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(subMode, selectedStandingLeague, remoteConfig) {
        while (true) {
            delay(45000)
            tick++
            val latestToday = currentBaghdadTodayKey()
            if (latestToday != lastObservedTodayKey) {
                lastObservedTodayKey = latestToday
                dayTick++
                selectedDayKey = latestToday
            }
            if (subMode == 0) {
                loadMatches(manual = false)
            } else if (subMode == 1) {
                loadStandings(selectedStandingLeague.code)
            }
        }
    }

    LaunchedEffect(remoteConfig) {
        loadMatches(manual = false)
        when (subMode) {
            1 -> loadStandings(selectedStandingLeague.code)
            2 -> {
                if (showAssistsMode) loadAssisters(selectedScorerLeague.code)
                else loadScorers(selectedScorerLeague.code)
            }
        }
    }

    LaunchedEffect(subMode, selectedStandingLeague) {
        if (subMode == 1) {
            loadStandings(selectedStandingLeague.code)
        }
    }

    LaunchedEffect(subMode, selectedScorerLeague, showAssistsMode) {
        if (subMode == 2) {
            if (showAssistsMode) loadAssisters(selectedScorerLeague.code)
            else loadScorers(selectedScorerLeague.code)
        }
    }

    val manualSportsDataState = remember { mutableStateOf(ManualSportsData()) }

LaunchedEffect(selectedDayKey, remoteConfig) {
    withContext(Dispatchers.IO) {
        manualSportsDataState.value = fetchManualSportsData(MANUAL_SPORTS_URL)
    }
}

val manualDayMatches = remember(manualSportsDataState.value.matches, selectedDayKey, isArabic) {
    manualSportsDataState.value.matches
        .filter { it.date.trim() == selectedDayKey.trim() }
        .map { m ->
            val st = m.status.trim().lowercase(Locale.ROOT)
            val isLiveMatch = st == "live" || st == "مباشر"
            val isFinishedMatch = st == "finished" || st == "انتهت"

            val feedStatus = when {
                isLiveMatch -> MatchFeedStatus.LIVE
                isFinishedMatch -> MatchFeedStatus.FINISHED
                else -> MatchFeedStatus.SCHEDULED
            }

            val minuteVal = when {
                isLiveMatch -> m.minute.trim().ifBlank { if (isArabic) "مباشر" else "LIVE" }
                isFinishedMatch -> if (isArabic) "انتهت" else "FT"
                else -> null
            }

            LiveMatchItem(
                id = if (m.id.isNotBlank()) m.id else "manual_${m.date}_${m.homeTeam}_${m.awayTeam}",
                utcIso = "${m.date}T${m.time.ifBlank { "00:00" }}:00Z",
                baghdadDate = m.date,
                timeText = m.time.ifBlank { if (isArabic) "لم تبدأ" else "NS" },
                homeTeam = m.homeTeam,
                awayTeam = m.awayTeam,
                homeTeamRaw = m.homeTeam,
                awayTeamRaw = m.awayTeam,
                homeCrestUrl = m.homeLogo.takeIf { it.isNotBlank() },
                awayCrestUrl = m.awayLogo.takeIf { it.isNotBlank() },
                league = m.league.ifBlank { if (isArabic) "مباريات متنوعة" else "Matches" },
                leagueCode = m.league.takeIf { it.isNotBlank() },
                leagueLogoUrl = m.homeLogo.takeIf { it.isNotBlank() },
                status = feedStatus,
                minute = minuteVal,
                homeScore = if (isLiveMatch || isFinishedMatch) m.homeScore else null,
                awayScore = if (isLiveMatch || isFinishedMatch) m.awayScore else null
            )
        }
}

val dayMatches = remember(matches, selectedDayKey, manualDayMatches) {
    val apiMatches = matches.filter {
        it.baghdadDate == selectedDayKey &&
            !isExcludedCompetition(it.league, it.leagueCode) &&
            !isExcludedCompetition(it.homeTeam) &&
            !isExcludedCompetition(it.awayTeam)
    }
    manualDayMatches + apiMatches
}

            val orderedEntries = remember(dayMatches, remoteConfig.extraLeagues, manualSportsData.extraLeagues) {
        val mergedExtraLeagues = buildList {
            val manualCodes = manualSportsData.extraLeagues.map { it.code.trim().uppercase(Locale.ROOT) }.toSet()
            remoteConfig.extraLeagues.forEach { ex ->
                if (ex.code.trim().uppercase(Locale.ROOT) !in manualCodes) {
                    add(ex)
                }
            }
            addAll(manualSportsData.extraLeagues)
        }
        groupMatchesByLeagueOrdered(dayMatches, mergedExtraLeagues)
    }

    val selectedDayInfo = dayOptions.find { it.key == selectedDayKey }
        ?: dayOptions.find { it.key == todayKey }
        ?: dayOptions.first()

    selectedMatchForDetails?.let { matchToOpen ->
        MatchDetailsDialog(
            match = matchToOpen,
            remoteConfig = remoteConfig,
            isArabic = isArabic,
            onSelectPlayer = { q -> selectedPlayerQuery = q },
            onDismiss = { selectedMatchForDetails = null }
        )
    }

    selectedTeamForSchedule?.let { teamRow ->
        TeamSeasonScheduleDialog(
            teamNameDisplay = teamRow.teamName,
            rawTeamName = teamRow.rawTeamName,
            knownTeamId = teamRow.teamId,
            leagueCode = selectedStandingLeague.code,
            remoteConfig = remoteConfig,
            isArabic = isArabic,
            onDismiss = { selectedTeamForSchedule = null }
        )
    }

    selectedPlayerQuery?.let { playerQ ->
        PlayerStatsDialog(
            query = playerQ,
            remoteConfig = remoteConfig,
            isArabic = isArabic,
            onDismiss = { selectedPlayerQuery = null }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(appTheme.panel)
                .border(1.dp, appTheme.border, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val subTabs = listOf(
                0 to (if (isArabic) "المباريات" else "Matches"),
                1 to (if (isArabic) "الترتيب" else "Standings"),
                2 to (if (isArabic) "الهدافون" else "Top Scorers")
            )
            subTabs.forEach { (mode, title) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (subMode == mode) appTheme.accent else Color.Transparent)
                        .clickable { subMode = mode }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        color = if (subMode == mode) Color.White else TextMuted,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (subMode) {
            0 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(appTheme.panel)
                        .border(1.dp, appTheme.border, RoundedCornerShape(16.dp))
                        .horizontalScroll(rememberScrollState())
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    dayOptions.forEach { day ->
                        val active = day.key == selectedDayKey
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) appTheme.accent else Color.Transparent)
                                .clickable { selectedDayKey = day.key }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (isArabic) day.dayTitleAr else day.dayTitleEn,
                                color = if (active) Color.White else TextMuted,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isArabic) day.dateLabelAr else day.dateLabelEn,
                                color = if (active) Color.White.copy(alpha = 0.85f) else TextMuted.copy(alpha = 0.7f),
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isArabic) "مباريات ${selectedDayInfo.dayTitleAr}" else "${selectedDayInfo.dayTitleEn} Matches",
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isArabic) "${dayMatches.size} مباراة" else "${dayMatches.size} matches",
                            color = appTheme.accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(appTheme.accent.copy(alpha = 0.16f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )

                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(appTheme.panel)
                                .border(1.dp, appTheme.border, RoundedCornerShape(8.dp))
                                .clickable { loadMatches(manual = true) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = if (isArabic) "تحديث" else "Refresh",
                                tint = appTheme.accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (isLoadingMatches || isRefreshing) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = appTheme.accent)
                    }
                } else if (orderedEntries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(appTheme.panel)
                            .border(1.dp, appTheme.border, RoundedCornerShape(16.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isArabic) "لا توجد مباريات لهذا اليوم ضمن البطولات المعتمدة" else "No matches scheduled for this day",
                            color = TextMuted,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                                            verticalArrangement = Arrangement.spacedBy(14.dp),
                                            contentPadding = PaddingValues(top = 6.dp, bottom = 92.dp)
                    ) {
                        items(
                            items = orderedEntries,
                            key = { entry ->
                                when (entry) {
                                    is MatchFeedListEntry.LeagueHeader -> "hdr_${entry.leagueKey}"
                                    is MatchFeedListEntry.MatchCard -> "m_${entry.match.id}"
                                }
                            }
                        ) { entry ->
                            when (entry) {
                                is MatchFeedListEntry.LeagueHeader -> {
                                    val hdrName = if (isArabic) entry.leagueNameAr else entry.leagueNameEn
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(appTheme.tile)
                                            .border(1.dp, appTheme.border, RoundedCornerShape(12.dp))
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            RemoteCrestBadge(
                                                crestUrl = entry.leagueLogoUrl,
                                                fallbackLabel = hdrName,
                                                modifier = Modifier.size(22.dp),
                                                leagueCode = entry.leagueCode
                                            )
                                            Text(
                                                text = hdrName,
                                                color = appTheme.accent,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.sp
                                            )
                                        }

                                        Text(
                                            text = "${entry.matchesCount}",
                                            color = TextWhite,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(appTheme.panel)
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                is MatchFeedListEntry.MatchCard -> {
                                    val match = entry.match
                                    val statusBadge = remember(match, tick, isArabic) {
                                        buildMatchStatusBadge(match, isArabic)
                                    }
                                    val isStartedOrFinished = match.status == MatchFeedStatus.LIVE ||
                                        match.status == MatchFeedStatus.HALFTIME ||
                                        match.status == MatchFeedStatus.FINISHED ||
                                        statusBadge.isLive ||
                                        statusBadge.label == "انتهت" ||
                                        statusBadge.label == "FT"

                                    val homeNum = match.homeScore ?: 0
                                    val awayNum = match.awayScore ?: 0
                                    val centerDisplay = if (isStartedOrFinished) {
                                        "$homeNum - $awayNum"
                                    } else {
                                        match.timeText
                                    }

                                    val homeLbl = translateTeamName(match.homeTeamRaw ?: match.homeTeam, remoteConfig.teamOverrides, isArabic)
                                    val awayLbl = translateTeamName(match.awayTeamRaw ?: match.awayTeam, remoteConfig.teamOverrides, isArabic)
                                    val leagueLbl = translateCompetitionName(match.league, match.leagueCode, remoteConfig.extraLeagues, isArabic)

                                    Column(
    modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(appTheme.panel)
        .border(1.dp, appTheme.border, RoundedCornerShape(12.dp))
        .clickable { selectedMatchForDetails = match }
        .padding(horizontal = 10.dp, vertical = 7.dp)
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = statusBadge.label,
            color = if (statusBadge.isLive) Color.White else appTheme.accent,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(
                    if (statusBadge.isLive) LiveRed else appTheme.accent.copy(alpha = 0.16f)
                )
                .padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
    Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    modifier = Modifier.weight(1f)
) {
    RemoteCrestBadge(
        crestUrl = match.homeCrestUrl,
        fallbackLabel = homeLbl,
        modifier = Modifier.size(24.dp)
    )
    Text(
        text = homeLbl,
        color = TextWhite,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

Text(
    text = centerDisplay,
    color = if (isStartedOrFinished) appTheme.accent else TextWhite,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 12.sp,
    modifier = Modifier
        .padding(horizontal = 6.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(appTheme.tile)
        .border(1.dp, appTheme.border, RoundedCornerShape(8.dp))
        .padding(horizontal = 8.dp, vertical = 3.dp)
)

Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    modifier = Modifier.weight(1f)
) {
    Text(
        text = awayLbl,
        color = TextWhite,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        textAlign = TextAlign.End,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f)
    )
    RemoteCrestBadge(
        crestUrl = match.awayCrestUrl,
        fallbackLabel = awayLbl,
        modifier = Modifier.size(24.dp)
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

            1 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    standingLeagues.forEach { league ->
                        val selected = league.code == selectedStandingLeague.code
                        val labelTxt = if (isArabic) league.shortLabelAr else league.shortLabelEn
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) appTheme.accent else appTheme.panel)
                                .border(1.dp, if (selected) appTheme.accent else appTheme.border, RoundedCornerShape(12.dp))
                                .clickable { selectedStandingLeague = league }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            RemoteCrestBadge(
    crestUrl = resolveLeagueLogoUrl(
        league.code,
        manualSportsData.extraLeagues + remoteConfig.extraLeagues
    ),
    fallbackLabel = labelTxt,
    modifier = Modifier.size(18.dp),
    leagueCode = league.code
)
                            Text(
                                text = labelTxt,
                                color = if (selected) Color.White else TextMuted,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                
val manualTeamsForLeague: List<ManualTeamStanding> = remember(manualSportsData, selectedStandingLeague.code) {
    if (!manualSportsData.showManualStandings) {
        emptyList()
    } else {
        val code = selectedStandingLeague.code.lowercase()
        when {
            code.contains("irq") || code.contains("iraq") ->
                manualSportsData.standings["iraqi_league"].orEmpty()
            code.contains("sau") || code.contains("saudi") || code.contains("spl") ->
                manualSportsData.standings["saudi_pro"].orEmpty()
            else ->
                manualSportsData.standings[selectedStandingLeague.code].orEmpty()
        }
    }
}
val manualFallbackRows: List<StandingRowItem> = remember(manualTeamsForLeague) {
    manualTeamsForLeague.map { m ->
        val parsedGd = m.gd.trim().toIntOrNull() ?: (m.gf - m.ga)
        StandingRowItem(
            position = m.rank,
            teamName = m.team,
            rawTeamName = m.team,
            crestUrl = m.logo.trim().ifBlank { null },
            played = m.played,
            won = m.won,
            draw = m.draw,
            lost = m.loss,
            goalsFor = m.gf,
            goalsAgainst = m.ga,
            goalDiff = parsedGd,
            points = m.points
        )
    }
}

val displayedStandingsRows: List<StandingRowItem> = remember(standingsRows, manualFallbackRows) {
    if (standingsRows.isNotEmpty()) standingsRows else manualFallbackRows
}
                Spacer(modifier = Modifier.height(10.dp))

                if (isLoadingStandings && displayedStandingsRows.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = appTheme.accent)
                    }
                } else if (displayedStandingsRows.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(appTheme.panel)
                            .border(1.dp, appTheme.border, RoundedCornerShape(16.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isArabic) "لا توجد بيانات ترتيب متاحة لهذه البطولة حالياً" else "No standings data available for this league",
                            color = TextMuted,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(appTheme.tile)
                            .border(1.dp, appTheme.border, RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("#", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(18.dp))
                        Text(if (isArabic) "الفريق" else "Team", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(if (isArabic) "لعب" else "P", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(24.dp), textAlign = TextAlign.Center)
                        Text(if (isArabic) "ف" else "W", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(20.dp), textAlign = TextAlign.Center)
                        Text(if (isArabic) "ت" else "D", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(20.dp), textAlign = TextAlign.Center)
                        Text(if (isArabic) "خ" else "L", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(20.dp), textAlign = TextAlign.Center)
                        Text(if (isArabic) "له" else "GF", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(24.dp), textAlign = TextAlign.Center)
                        Text(if (isArabic) "عليه" else "GA", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp), textAlign = TextAlign.Center)
                        Text(if (isArabic) "فارق" else "GD", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp), textAlign = TextAlign.Center)
                        Text(if (isArabic) "نقاط" else "PTS",color = appTheme.accent,fontSize = 10.sp,fontWeight = FontWeight.ExtraBold,modifier = Modifier.width(30.dp),textAlign = TextAlign.Center)

                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(bottom = 20.dp)
                    ) {
                        items(displayedStandingsRows, key = { "${it.position}_${it.teamName}" }) { row ->
                            val gdLabel = if (row.goalDiff > 0) "+${row.goalDiff}" else "${row.goalDiff}"
                            val gdColor = when {
                                row.goalDiff > 0 -> appTheme.accent
                                row.goalDiff < 0 -> LiveRed
                                else -> TextMuted
                            }
                            val teamLbl = translateTeamName(row.rawTeamName ?: row.teamName, remoteConfig.teamOverrides, isArabic)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(appTheme.panel)
                                    .border(1.dp, appTheme.border, RoundedCornerShape(12.dp))
                                    .clickable { selectedTeamForSchedule = row }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${row.position}",
                                    color = if (row.position <= 4) appTheme.accent else TextMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(18.dp)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    RemoteCrestBadge(
                                        crestUrl = row.crestUrl,
                                        fallbackLabel = teamLbl,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = teamLbl,
                                        color = TextWhite,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text("${row.played}", color = TextMuted, fontSize = 11.sp, modifier = Modifier.width(24.dp), textAlign = TextAlign.Center)
                                Text("${row.won}", color = TextMuted, fontSize = 11.sp, modifier = Modifier.width(20.dp), textAlign = TextAlign.Center)
                                Text("${row.draw}", color = TextMuted, fontSize = 11.sp, modifier = Modifier.width(20.dp), textAlign = TextAlign.Center)
                                Text("${row.lost}", color = TextMuted, fontSize = 11.sp, modifier = Modifier.width(20.dp), textAlign = TextAlign.Center)
                                Text("${row.goalsFor}", color = TextWhite, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(24.dp), textAlign = TextAlign.Center)
                                Text("${row.goalsAgainst}", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(28.dp), textAlign = TextAlign.Center)
                                Text(gdLabel, color = gdColor, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp), textAlign = TextAlign.Center)
                                Text(
                                    text = "${row.points}",
                                    color = appTheme.accent,
                                                fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.width(30.dp),
            textAlign = TextAlign.Center
        )
    }
}
}
if (manualSportsData.showManualStandings && manualTeamsForLeague.isNotEmpty()) {
    Spacer(modifier = Modifier.height(12.dp))
    Text(
        text = if (isArabic) "ترتيب محدث يدوياً" else "Manual Standings",
        color = appTheme.accent,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        modifier = Modifier.padding(bottom = 6.dp)
    )
    manualTeamsForLeague.forEach { team ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(appTheme.panel)
                .border(1.dp, appTheme.border, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${team.rank}. ${team.team}",
                color = TextWhite,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.weight(1.6f)
            )
            Text(text = "${team.played}", color = TextMuted, fontSize = 11.sp, modifier = Modifier.weight(0.5f))
            Text(text = "${team.won}", color = TextMuted, fontSize = 11.sp, modifier = Modifier.weight(0.5f))
            Text(text = "${team.draw}", color = TextMuted, fontSize = 11.sp, modifier = Modifier.weight(0.5f))
            Text(text = "${team.loss}", color = TextMuted, fontSize = 11.sp, modifier = Modifier.weight(0.5f))
            Text(text = team.gd, color = TextMuted, fontSize = 11.sp, modifier = Modifier.weight(0.6f))
            Text(
                text = "${team.points}",
                color = appTheme.accent,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                modifier = Modifier.weight(0.6f)
            )
        }
    }
}
}
}

else -> {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
                    scorerLeagues.forEach { league ->
                        val selected = league.code == selectedScorerLeague.code
                        val labelTxt = if (isArabic) league.shortLabelAr else league.shortLabelEn
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) appTheme.accent else appTheme.panel)
                                .border(1.dp, if (selected) appTheme.accent else appTheme.border, RoundedCornerShape(12.dp))
                                .clickable { selectedScorerLeague = league }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            RemoteCrestBadge(
                                crestUrl = resolveLeagueLogoUrl(league.code, remoteConfig.extraLeagues),
                                fallbackLabel = labelTxt,
                                modifier = Modifier.size(18.dp),
                                leagueCode = league.code
                            )
                            Text(
                                text = labelTxt,
                                color = if (selected) Color.White else TextMuted,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(appTheme.panel)
                        .border(1.dp, appTheme.border, RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (!showAssistsMode) appTheme.accent else Color.Transparent)
                            .clickable { showAssistsMode = false }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isArabic) "الهدافون" else "Top Scorers",
                            color = if (!showAssistsMode) Color.White else TextMuted,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (showAssistsMode) appTheme.accent else Color.Transparent)
                            .clickable { showAssistsMode = true }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isArabic) "الأسيست" else "Top Assists",
                            color = if (showAssistsMode) Color.White else TextMuted,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val activeList = if (showAssistsMode) assistersRows else scorersRows
                val activeLoading = if (showAssistsMode) isLoadingAssisters else isLoadingScorers

                if (activeLoading && activeList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = appTheme.accent)
                    }
                } else if (activeList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(appTheme.panel)
                            .border(1.dp, appTheme.border, RoundedCornerShape(16.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (showAssistsMode) {
                                if (isArabic) "لا توجد بيانات صناعة أهداف متاحة حالياً" else "No assists data available"
                            } else {
                                if (isArabic) "لا توجد بيانات هدافين متاحة حالياً" else "No top scorers data available"
                            },
                            color = TextMuted,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 20.dp)
                    ) {
                        items(activeList, key = { "${it.rank}_${it.playerName}_${it.teamName}" }) { scorer ->
                            val playerLbl = translatePlayerName(scorer.rawPlayerName ?: scorer.playerName, remoteConfig.playerOverrides, remoteConfig.teamOverrides, isArabic)
                            val teamLbl = translateTeamName(scorer.rawTeamName ?: scorer.teamName, remoteConfig.teamOverrides, isArabic)
                            val metricValue = if (showAssistsMode) scorer.assists else scorer.goals
                            val metricLabel = if (showAssistsMode) {
                                if (isArabic) "أسيست" else "AST"
                            } else {
                                if (isArabic) "أهداف" else "GLS"
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(appTheme.panel)
                                    .border(1.dp, appTheme.border, RoundedCornerShape(14.dp))
                                    .clickable {
                                        selectedPlayerQuery = SelectedPlayerQuery(
                                            playerId = scorer.playerId,
                                            rawPlayerName = scorer.rawPlayerName ?: scorer.playerName,
                                            rawTeamName = scorer.rawTeamName ?: scorer.teamName,
                                            leagueCode = selectedScorerLeague.code
                                        )
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "${scorer.rank}",
                                        color = if (scorer.rank <= 3) appTheme.accent else TextMuted,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.width(22.dp)
                                    )

                                    RemoteCrestBadge(
                                        crestUrl = scorer.teamCrestUrl,
                                        fallbackLabel = teamLbl,
                                        modifier = Modifier.size(22.dp)
                                    )

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = playerLbl,
                                            color = TextWhite,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = teamLbl,
                                            color = TextMuted,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(appTheme.tile)
                                        .border(1.dp, appTheme.border, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "$metricValue",
                                        color = appTheme.accent,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = metricLabel,
                                        color = TextMuted,
                                        fontSize = 10.sp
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

private data class MatchStatusBadge(val label: String, val isLive: Boolean)

private fun buildMatchStatusBadge(match: LiveMatchItem, isArabic: Boolean): MatchStatusBadge {
    if (match.status == MatchFeedStatus.FINISHED) {
        return MatchStatusBadge(if (isArabic) "انتهت" else "FT", isLive = false)
    }
    if (match.status == MatchFeedStatus.HALFTIME) {
        return MatchStatusBadge(if (isArabic) "بين الشوطين" else "HT", isLive = true)
    }

    val rawMinute = match.minute?.trim().orEmpty()
    if (rawMinute.isNotBlank() && rawMinute != "-" && rawMinute != "null") {
        val formattedMinute = if (rawMinute.endsWith("'") || rawMinute.endsWith("′") || rawMinute.contains("+")) {
            rawMinute
        } else {
            "$rawMinute'"
        }
        return MatchStatusBadge(formattedMinute, isLive = true)
    }

    val startInstant = try {
        Instant.parse(match.utcIso)
    } catch (_: Exception) {
        null
    }

    if (startInstant != null) {
        val nowInstant = Instant.now()
        val elapsedMinutes = java.time.Duration.between(startInstant, nowInstant).toMinutes()
        if (elapsedMinutes >= 0) {
            return when {
                elapsedMinutes <= 45 -> {
                    val m = elapsedMinutes.coerceAtLeast(1)
                    MatchStatusBadge("$m'", isLive = true)
                }
                elapsedMinutes in 46..60 -> {
                    MatchStatusBadge(if (isArabic) "بين الشوطين" else "HT", isLive = true)
                }
                else -> {
                    val m = (elapsedMinutes - 20).coerceAtLeast(46)
                    MatchStatusBadge("$m'", isLive = true)
                }
            }
        }
    }

    return MatchStatusBadge(if (isArabic) "لم يبدأ" else "NS", isLive = false)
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
    onBackToChannels: () -> Unit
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

    LaunchedEffect(exoPlayer) {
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
    
    data class ManualMatch(
    val id: String,
    val date: String,
    val time: String,
    val league: String,
    val status: String,
    val minute: String,
    val homeTeam: String,
    val homeLogo: String,
    val homeScore: Int,
    val awayTeam: String,
    val awayLogo: String,
    val awayScore: Int
)

data class ManualTeamStanding(
    val rank: Int,
    val team: String,
    val logo: String,
    val played: Int,
    val won: Int,
    val draw: Int,
    val loss: Int,
    val gf: Int,
    val ga: Int,
    val gd: String,
    val points: Int
)

data class ManualSportsData(
    val matches: List<ManualMatch> = emptyList(),
    val standings: Map<String, List<ManualTeamStanding>> = emptyMap(),
    val showManualStandings: Boolean = false,
    val extraLeagues: List<ExtraLeagueConfig> = emptyList()
)

fun fetchManualSportsData(rawUrl: String): ManualSportsData {
    val matchesList = mutableListOf<ManualMatch>()
    val standingsMap = mutableMapOf<String, List<ManualTeamStanding>>()
var showManualStandings = false
    val extraLeaguesList = mutableListOf<ExtraLeagueConfig>()
    try {
        val connection = (java.net.URL(rawUrl).openConnection() as java.net.HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Cache-Control", "no-cache")
        }

        if (connection.responseCode == java.net.HttpURLConnection.HTTP_OK) {
            val jsonText = connection.inputStream.bufferedReader().use { it.readText() }
            val root = org.json.JSONObject(jsonText)
 showManualStandings = root.optBoolean("show_manual_standings", false)
                val extraLeaguesArray = root.optJSONArray("extra_leagues")
                if (extraLeaguesArray != null) {
                    for (i in 0 until extraLeaguesArray.length()) {
                        val exObj = extraLeaguesArray.optJSONObject(i) ?: continue
                        val code = exObj.optString("code", "").trim()
                        val name = exObj.optString("name", "").trim()
                        val shortLabel = exObj.optString("shortLabel", name.ifBlank { code }).trim()
                        val logoUrl = exObj.optString("logoUrl", exObj.optString("logo_url", "")).trim().ifBlank { null }
                        val priority = exObj.optInt("priority", 50)
                        if (code.isNotBlank()) {
                            extraLeaguesList.add(
                                ExtraLeagueConfig(
                                    code = code,
                                    shortLabel = shortLabel,
                                    name = name.ifBlank { code },
                                    logoUrl = logoUrl,
                                    priority = priority
                                )
                            )
                        }
                    }
                }
            val matchesArray = root.optJSONArray("manual_matches")
            if (matchesArray != null) {
                for (i in 0 until matchesArray.length()) {
                    val item = matchesArray.optJSONObject(i) ?: continue
                    matchesList.add(
                        ManualMatch(
                            id = item.optString("id"),
                            date = item.optString("date"),
                            time = item.optString("time"),
                            league = item.optString("league"),
                            status = item.optString("status", "upcoming"),
                            minute = item.optString("minute"),
                            homeTeam = item.optString("home_team"),
                            homeLogo = item.optString("home_logo"),
                            homeScore = item.optInt("home_score", 0),
                            awayTeam = item.optString("away_team"),
                            awayLogo = item.optString("away_logo"),
                            awayScore = item.optInt("away_score", 0)
                        )
                    )
                }
            }

            val standingsObj = root.optJSONObject("manual_standings")
            if (standingsObj != null) {
                val keys = standingsObj.keys()
                while (keys.hasNext()) {
                    val leagueKey = keys.next()
                    val leagueObj = standingsObj.optJSONObject(leagueKey) ?: continue
                    val teamsArray = leagueObj.optJSONArray("teams") ?: continue
                    val teamList = mutableListOf<ManualTeamStanding>()

                    for (j in 0 until teamsArray.length()) {
                        val t = teamsArray.optJSONObject(j) ?: continue
                        teamList.add(
                            ManualTeamStanding(
                                rank = t.optInt("rank", j + 1),
                                team = t.optString("team"),
                                logo = t.optString("logo"),
                                played = t.optInt("played", 0),
                                won = t.optInt("won", 0),
                                draw = t.optInt("draw", 0),
                                loss = t.optInt("loss", 0),
                                gf = t.optInt("gf", 0),
                                ga = t.optInt("ga", 0),
                                gd = t.optString("gd", "0"),
                                points = t.optInt("points", 0)
                            )
                        )
                    }
                    standingsMap[leagueKey] = teamList.sortedBy { it.rank }
                }
            }
        }
        connection.disconnect()
    } catch (_: Exception) {
    }

        return ManualSportsData(matchesList, standingsMap, showManualStandings, extraLeaguesList)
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
