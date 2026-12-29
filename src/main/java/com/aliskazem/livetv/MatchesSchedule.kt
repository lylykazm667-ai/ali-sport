package com.aliskazem.livetv

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL
import java.time.Instant
import java.util.Locale

private val FavoriteStarGold = Color(0xFFFFC107)
private const val PREFS_FAVORITES = "ali_sport_favorites_365"
private const val KEY_FAV_TEAMS = "fav_teams"
private const val KEY_FAV_LEAGUES = "fav_leagues"

@Composable
private fun FavoriteStarIcon(
    isFavorite: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Icon(
        imageVector = Icons.Default.Star,
        contentDescription = null,
        tint = if (isFavorite) FavoriteStarGold else TextMuted.copy(alpha = 0.35f),
        modifier = modifier.clickable(onClick = onClick)
    )
}

@Composable
private fun RemoteLineupImage(
    url: String,
    modifier: Modifier = Modifier
) {
    var bitmap by remember(url) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(url) { mutableStateOf(false) }

    LaunchedEffect(url) {
        failed = false
        bitmap = withContext(Dispatchers.IO) {
            try {
                URL(url).openStream().use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } catch (_: Exception) {
                null
            }
        }
        if (bitmap == null) failed = true
    }

    when {
        bitmap != null -> {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = modifier
            )
        }
        failed -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Text(
                    text = "تعذر تحميل صورة التشكيلة",
                    color = TextMuted,
                    fontSize = 12.sp
                )
            }
        }
        else -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = LocalAppTheme.current.accent)
            }
        }
    }
}

private object Favorites365Store {
    fun normalizeKey(value: String): String =
        value.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")

    fun loadTeams(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_FAVORITES, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_FAV_TEAMS, emptySet())
            ?.map(::normalizeKey)
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()
    }

    fun loadLeagues(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_FAVORITES, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_FAV_LEAGUES, emptySet())
            ?.map(::normalizeKey)
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()
    }

    fun toggleTeam(context: Context, names: List<String>): Set<String> {
        val current = loadTeams(context).toMutableSet()
        val keys = names.map(::normalizeKey).filter { it.isNotBlank() }
        val exists = keys.any { it in current }
        if (exists) {
            current.removeAll(keys.toSet())
        } else {
            keys.firstOrNull()?.let { current.add(it) }
        }
        context.getSharedPreferences(PREFS_FAVORITES, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_FAV_TEAMS, current)
            .apply()
        return current
    }

    fun toggleLeague(context: Context, keysInput: List<String>): Set<String> {
        val current = loadLeagues(context).toMutableSet()
        val keys = keysInput.map(::normalizeKey).filter { it.isNotBlank() }
        val exists = keys.any { it in current }
        if (exists) {
            current.removeAll(keys.toSet())
        } else {
            keys.firstOrNull()?.let { current.add(it) }
        }
        context.getSharedPreferences(PREFS_FAVORITES, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_FAV_LEAGUES, current)
            .apply()
        return current
    }
}

private fun normalizeLeagueFavKey(codeOrKey: String): String {
    val trimmed = codeOrKey.trim()
    return when (trimmed.lowercase(Locale.ROOT)) {
        "iraqi_league", "iraq_league", "iraq" -> "irq"
        "saudi_pro", "saudi_league", "saudi" -> "sau"
        else -> Favorites365Store.normalizeKey(trimmed)
    }
}

private fun isTeamFavorite(
    favTeams: Set<String>,
    remoteConfig: RemoteConfigData,
    vararg names: String?
): Boolean {
    if (favTeams.isEmpty()) return false
    val candidates = buildSet {
        names.filterNotNull().forEach { n ->
            if (n.isNotBlank()) {
                add(Favorites365Store.normalizeKey(n))
                add(Favorites365Store.normalizeKey(translateTeamName(n, remoteConfig.teamOverrides, true)))
                add(Favorites365Store.normalizeKey(translateTeamName(n, remoteConfig.teamOverrides, false)))
            }
        }
    }
    return candidates.any { it in favTeams }
}

private fun isLeagueFavorite(
    favLeagues: Set<String>,
    vararg keys: String?
): Boolean {
    if (favLeagues.isEmpty()) return false
    val candidates = keys.filterNotNull()
        .filter { it.isNotBlank() }
        .map(::normalizeLeagueFavKey)
    return candidates.any { it in favLeagues }
}

private fun buildStandingRowSafe(
    position: Int,
    teamName: String,
    rawTeamName: String,
    crestUrl: String?,
    played: Int,
    won: Int,
    draw: Int,
    lost: Int,
    goalsFor: Int,
    goalsAgainst: Int,
    goalDiff: Int,
    points: Int
): StandingRowItem? {
    return try {
        val ctor = StandingRowItem::class.java.constructors.maxByOrNull { it.parameterCount }
            ?: return null
        val args = ctor.parameters.map { p ->
            when (p.name?.lowercase(Locale.ROOT)) {
                "position", "pos", "rank" -> position
                "teamname", "team", "name" -> teamName
                "rawteamname" -> rawTeamName
                "teamid" -> null
                "cresturl", "crest", "logo" -> crestUrl
                "played", "mp" -> played
                "won", "win" -> won
                "draw", "drawn" -> draw
                "lost", "loss" -> lost
                "goalsfor", "gf" -> goalsFor
                "goalsagainst", "ga" -> goalsAgainst
                "goaldiff", "gd" -> goalDiff
                "points", "pts" -> points
                else -> when (p.type) {
                    Int::class.javaPrimitiveType, Int::class.java -> 0
                    Boolean::class.javaPrimitiveType, Boolean::class.java -> false
                    String::class.java -> ""
                    else -> null
                }
            }
        }.toTypedArray()
        @Suppress("UNCHECKED_CAST")
        ctor.newInstance(*args) as StandingRowItem
    } catch (_: Exception) {
        null
    }
}

private fun extractRemoteLineupMap(
    manualData: ManualSportsData,
    remoteConfig: RemoteConfigData
): Map<String, String> {
    val result = mutableMapOf<String, String>()
    fun putSafe(key: String?, url: String?) {
        val k = key?.trim().orEmpty()
        val u = url?.trim().orEmpty()
        if (k.isNotBlank() && u.startsWith("http", ignoreCase = true)) {
            result[Favorites365Store.normalizeKey(k)] = u
        }
    }

    manualData.matches.forEach { m ->
        val lineupUrl = readRemoteStringProp(m, "lineupImage", "lineupUrl", "formationImage", "lineup_image", "lineup_url")
        putSafe(m.id, lineupUrl)
        putSafe("${m.date}_${m.homeTeam}_${m.awayTeam}", lineupUrl)
        putSafe("${m.homeTeam}_${m.awayTeam}", lineupUrl)
    }

    readRemoteMapProp(manualData, "lineups", "lineupImages", "matchLineups").forEach { (k, v) -> putSafe(k, v) }
    readRemoteMapProp(remoteConfig, "lineups", "lineupImages", "matchLineups").forEach { (k, v) -> putSafe(k, v) }

    return result
}

private fun readRemoteStringProp(target: Any, vararg names: String): String? {
    for (name in names) {
        try {
            val getter = target.javaClass.methods.firstOrNull {
                it.name.equals("get${name.replaceFirstChar { c -> c.uppercaseChar() }}", ignoreCase = true) &&
                    it.parameterCount == 0
            }
            val raw = getter?.invoke(target) ?: run {
                val f = target.javaClass.declaredFields.firstOrNull {
                    it.name.equals(name, ignoreCase = true) ||
                        it.name.replace("_", "").equals(name.replace("_", ""), ignoreCase = true)
                }
                f?.isAccessible = true
                f?.get(target)
            }
            val s = raw?.toString()?.trim()
            if (!s.isNullOrBlank() && s != "null") return s
        } catch (_: Exception) {
        }
    }
    return null
}

private fun readRemoteMapProp(target: Any, vararg names: String): Map<String, String> {
    for (name in names) {
        try {
            val getter = target.javaClass.methods.firstOrNull {
                it.name.equals("get${name.replaceFirstChar { c -> c.uppercaseChar() }}", ignoreCase = true) &&
                    it.parameterCount == 0
            }
            val raw = getter?.invoke(target) ?: run {
                val f = target.javaClass.declaredFields.firstOrNull { it.name.equals(name, ignoreCase = true) }
                f?.isAccessible = true
                f?.get(target)
            }
            if (raw is Map<*, *>) {
                return raw.entries.mapNotNull { (k, v) ->
                    val ks = k?.toString()?.trim().orEmpty()
                    val vs = v?.toString()?.trim().orEmpty()
                    if (ks.isNotBlank() && vs.isNotBlank()) ks to vs else null
                }.toMap()
            }
        } catch (_: Exception) {
        }
    }
    return emptyMap()
}

private fun resolveMatchLineupUrl(
    match: LiveMatchItem,
    lineupMap: Map<String, String>
): String? {
    if (lineupMap.isEmpty()) return null
    val candidates = listOfNotNull(
        match.id,
        "${match.baghdadDate}_${match.homeTeamRaw ?: match.homeTeam}_${match.awayTeamRaw ?: match.awayTeam}",
        "${match.homeTeamRaw ?: match.homeTeam}_${match.awayTeamRaw ?: match.awayTeam}",
        "${match.homeTeam}_${match.awayTeam}"
    ).map(Favorites365Store::normalizeKey)
    return candidates.firstNotNullOfOrNull { key -> lineupMap[key] }
}

private fun resolvePerMatchLeagueLabel(
    match: LiveMatchItem,
    fallbackLeagueCode: String,
    remoteConfig: RemoteConfigData,
    isArabic: Boolean
): String {
    val rawLeague = match.league.trim()
    val code = (match.leagueCode ?: fallbackLeagueCode).trim().uppercase(Locale.ROOT)
    if (rawLeague.isNotBlank() && !rawLeague.equals("null", ignoreCase = true)) {
        val lower = rawLeague.lowercase(Locale.ROOT)
        return when {
            lower == "pd" || lower == "laliga" || lower == "la liga" || lower.contains("primera") ->
                if (isArabic) "الدوري الإسباني" else "La Liga"
            lower == "cl" || lower == "champions league" || lower == "ucl" || lower.contains("champions") ->
                if (isArabic) "دوري أبطال أوروبا" else "Champions League"
            lower == "pl" || lower == "premier league" ->
                if (isArabic) "الدوري الإنجليزي الممتاز" else "Premier League"
            else -> rawLeague
        }
    }
    return when (code) {
        "PD" -> if (isArabic) "الدوري الإسباني" else "La Liga"
        "CL" -> if (isArabic) "دوري أبطال أوروبا" else "Champions League"
        "PL" -> if (isArabic) "الدوري الإنجليزي الممتاز" else "Premier League"
        "SA" -> if (isArabic) "الدوري الإيطالي" else "Serie A"
        "BL1" -> if (isArabic) "الدوري الألماني" else "Bundesliga"
        "FL1" -> if (isArabic) "الدوري الفرنسي" else "Ligue 1"
        else -> resolveLeagueLogoUrl(code, remoteConfig.extraLeagues)?.let { code } ?: code
    }
}

// جلب جدول الموسم الكامل للفريق عبر انعكاس آمن لأي دالة موجودة في المشروع (مثل fetchTeamSeasonSchedule)
private suspend fun fetchFullTeamSeasonMatchesSafe(
    teamName: String,
    knownTeamId: Int?,
    leagueCode: String,
    teamOverrides: Map<String, String>
): List<LiveMatchItem> = withContext(Dispatchers.IO) {
    val candidates = listOf(
        "fetchTeamSeasonMatches",
        "fetchTeamSeasonSchedule",
        "fetchTeamMatchesForSeason",
        "fetchTeamFixtures"
    )
    for (fnName in candidates) {
        try {
            val cls = Class.forName("com.aliskazem.livetv.MatchesScheduleKt")
            val method = cls.declaredMethods.firstOrNull { it.name == fnName } ?: continue
            val rawResult = when (method.parameterCount) {
                4 -> method.invoke(null, teamName, knownTeamId, leagueCode, teamOverrides)
                3 -> method.invoke(null, knownTeamId ?: teamName, leagueCode, teamOverrides)
                2 -> method.invoke(null, teamName, leagueCode)
                else -> null
            }
            if (rawResult is List<*>) {
                val parsed = rawResult.mapNotNull { item ->
                    when (item) {
                        is LiveMatchItem -> item
                        null -> null
                        else -> {
                            val home = readRemoteStringProp(item, "homeTeam", "homeName", "opponent") ?: teamName
                            val away = readRemoteStringProp(item, "awayTeam", "awayName") ?: ""
                            val date = readRemoteStringProp(item, "baghdadDate", "date", "utcDate") ?: ""
                            val time = readRemoteStringProp(item, "timeText", "time") ?: ""
                            val league = readRemoteStringProp(item, "league", "competitionName", "competition") ?: leagueCode
                            val leagueCodeVal = readRemoteStringProp(item, "leagueCode", "competitionCode") ?: leagueCode
                            val homeScore = readRemoteStringProp(item, "homeScore")?.toIntOrNull()
                            val awayScore = readRemoteStringProp(item, "awayScore")?.toIntOrNull()
                            val statusStr = readRemoteStringProp(item, "status")?.lowercase(Locale.ROOT).orEmpty()
                            val status = when {
                                statusStr.contains("finish") || statusStr.contains("ft") -> MatchFeedStatus.FINISHED
                                statusStr.contains("live") || statusStr.contains("in_play") -> MatchFeedStatus.LIVE
                                else -> MatchFeedStatus.SCHEDULED
                            }
                            LiveMatchItem(
                                id = readRemoteStringProp(item, "id") ?: "season_${date}_${home}_${away}",
                                utcIso = readRemoteStringProp(item, "utcIso") ?: "${date}T00:00:00Z",
                                baghdadDate = date.take(10),
                                timeText = time,
                                homeTeam = home,
                                awayTeam = away,
                                homeTeamRaw = home,
                                awayTeamRaw = away,
                                homeCrestUrl = readRemoteStringProp(item, "homeCrestUrl", "homeLogo"),
                                awayCrestUrl = readRemoteStringProp(item, "awayCrestUrl", "awayLogo"),
                                league = league,
                                leagueCode = leagueCodeVal,
                                leagueLogoUrl = readRemoteStringProp(item, "leagueLogoUrl"),
                                status = status,
                                minute = readRemoteStringProp(item, "minute"),
                                homeScore = homeScore,
                                awayScore = awayScore
                            )
                        }
                    }
                }
                if (parsed.isNotEmpty()) return@withContext parsed
            }
        } catch (_: Exception) {
        }
    }
    emptyList()
}

internal data class MatchStatusBadge(val label: String, val isLive: Boolean)

internal fun buildMatchStatusBadge(match: LiveMatchItem, isArabic: Boolean): MatchStatusBadge {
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
private fun TeamSeasonScheduleDialogWithLineup(
    teamNameDisplay: String,
    rawTeamName: String?,
    knownTeamId: Int?,
    leagueCode: String,
    allMatches: List<LiveMatchItem>,
    lineupMap: Map<String, String>,
    remoteConfig: RemoteConfigData,
    isArabic: Boolean,
    onDismiss: () -> Unit
) {
    val appTheme = LocalAppTheme.current
    var previewLineupMatch by remember { mutableStateOf<LiveMatchItem?>(null) }
    var fetchedSeasonMatches by remember(teamNameDisplay, rawTeamName, leagueCode) {
        mutableStateOf<List<LiveMatchItem>>(emptyList())
    }
    var isLoadingSeason by remember(teamNameDisplay, rawTeamName, leagueCode) {
        mutableStateOf(true)
    }

    LaunchedEffect(teamNameDisplay, rawTeamName, knownTeamId, leagueCode) {
        isLoadingSeason = true
        fetchedSeasonMatches = fetchFullTeamSeasonMatchesSafe(
            teamName = rawTeamName ?: teamNameDisplay,
            knownTeamId = knownTeamId,
            leagueCode = leagueCode,
            teamOverrides = remoteConfig.teamOverrides
        )
        isLoadingSeason = false
    }

    val teamMatches = remember(allMatches, fetchedSeasonMatches, teamNameDisplay, rawTeamName, remoteConfig) {
        val targetKeys = buildSet {
            listOfNotNull(teamNameDisplay, rawTeamName).forEach { n ->
                if (n.isNotBlank()) {
                    add(Favorites365Store.normalizeKey(n))
                    add(Favorites365Store.normalizeKey(translateTeamName(n, remoteConfig.teamOverrides, true)))
                    add(Favorites365Store.normalizeKey(translateTeamName(n, remoteConfig.teamOverrides, false)))
                }
            }
        }
        val filteredLocal = allMatches.filter { m ->
            val hKeys = setOfNotNull(
                m.homeTeamRaw?.let(Favorites365Store::normalizeKey),
                Favorites365Store.normalizeKey(m.homeTeam)
            )
            val aKeys = setOfNotNull(
                m.awayTeamRaw?.let(Favorites365Store::normalizeKey),
                Favorites365Store.normalizeKey(m.awayTeam)
            )
            hKeys.any { it in targetKeys } || aKeys.any { it in targetKeys }
        }
        val merged = (fetchedSeasonMatches + filteredLocal)
            .distinctBy { "${it.baghdadDate}_${Favorites365Store.normalizeKey(it.homeTeam)}_${Favorites365Store.normalizeKey(it.awayTeam)}" }
            .sortedBy { it.baghdadDate }
        merged
    }

    previewLineupMatch?.let { m ->
        val url = resolveMatchLineupUrl(m, lineupMap)
        Dialog(
            onDismissRequest = { previewLineupMatch = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(appTheme.panel)
                    .border(1.dp, appTheme.border, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isArabic) "تشكيلة المباراة" else "Match Lineup",
                        color = TextWhite,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(appTheme.tile)
                            .clickable { previewLineupMatch = null },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = TextWhite, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (url != null) {
                    RemoteLineupImage(
                        url = url,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 240.dp, max = 460.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(appTheme.tile)
                    )
                } else {
                    Text(
                        text = if (isArabic) "لا توجد صورة تشكيلة مضافة عن بُعد لهذه المباراة" else "No remote lineup image for this match",
                        color = TextMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.84f)
                .clip(RoundedCornerShape(20.dp))
                .background(appTheme.panel)
                .border(1.dp, appTheme.border, RoundedCornerShape(20.dp))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = translateTeamName(rawTeamName ?: teamNameDisplay, remoteConfig.teamOverrides, isArabic),
                        color = TextWhite,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp
                    )
                    Text(
                        text = if (isArabic) "جدول مباريات الموسم" else "Season Schedule",
                        color = appTheme.accent,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(appTheme.tile)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = TextWhite, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (isLoadingSeason && teamMatches.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = appTheme.accent)
                }
            } else if (teamMatches.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isArabic) "لا توجد مباريات متاحة لهذا الفريق حالياً" else "No matches available",
                        color = TextMuted,
                        fontSize = 13.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(teamMatches, key = { it.id }) { m ->
                        val homeLbl = translateTeamName(m.homeTeamRaw ?: m.homeTeam, remoteConfig.teamOverrides, isArabic)
                        val awayLbl = translateTeamName(m.awayTeamRaw ?: m.awayTeam, remoteConfig.teamOverrides, isArabic)
                        val isHomeTeam = Favorites365Store.normalizeKey(homeLbl) == Favorites365Store.normalizeKey(teamNameDisplay) ||
                            (rawTeamName != null && m.homeTeamRaw?.equals(rawTeamName, ignoreCase = true) == true)
                        val opponentLbl = if (isHomeTeam) awayLbl else homeLbl
                        val opponentCrest = if (isHomeTeam) m.awayCrestUrl else m.homeCrestUrl
                        val matchLeagueLabel = resolvePerMatchLeagueLabel(m, leagueCode, remoteConfig, isArabic)
                        val lineupUrl = resolveMatchLineupUrl(m, lineupMap)
                        val scoreOrTime = if (m.homeScore != null && m.awayScore != null) {
                            "${m.homeScore} - ${m.awayScore}"
                        } else {
                            m.timeText
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(appTheme.tile)
                                .border(1.dp, appTheme.border, RoundedCornerShape(14.dp))
                                .clickable { previewLineupMatch = m }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (isArabic) "ضد $opponentLbl" else "vs $opponentLbl",
                                        color = TextWhite,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    RemoteCrestBadge(
                                        crestUrl = opponentCrest,
                                        fallbackLabel = opponentLbl,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "${m.baghdadDate} • $matchLeagueLabel",
                                    color = TextMuted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (lineupUrl != null) {
                                    Text(
                                        text = if (isArabic) "تشكيلة الفريقين متاحة (اضغط للعرض)" else "Lineup available",
                                        color = appTheme.accent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Text(
                                text = scoreOrTime,
                                color = appTheme.accent,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(appTheme.panel)
                                    .border(1.dp, appTheme.border, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MatchesAndStandingsView(
    fallbackMatches: List<LiveMatchItem>,
    remoteConfig: RemoteConfigData,
    isArabic: Boolean
) {
    val context = LocalContext.current
    val appTheme = LocalAppTheme.current
    val scope = rememberCoroutineScope()

    var favTeams by remember { mutableStateOf(Favorites365Store.loadTeams(context)) }
    var favLeagues by remember { mutableStateOf(Favorites365Store.loadLeagues(context)) }
    var favoritesOnlyFilter by remember { mutableStateOf(false) }

    var dayTick by remember { mutableIntStateOf(0) }
    val dayOptions = remember(dayTick) { buildBaghdadDays() }
    val todayKey = remember(dayTick) { currentBaghdadTodayKey() }

    var selectedMatchForDetails by remember { mutableStateOf<LiveMatchItem?>(null) }
    var selectedTeamForSchedule by remember { mutableStateOf<StandingRowItem?>(null) }
    var selectedPlayerQuery by remember { mutableStateOf<SelectedPlayerQuery?>(null) }
    var manualSportsData by remember { mutableStateOf(ManualSportsData()) }

    fun toggleTeamFav(vararg names: String?) {
        favTeams = Favorites365Store.toggleTeam(context, names.filterNotNull().filter { it.isNotBlank() })
    }

    fun toggleLeagueFav(vararg keys: String?) {
        favLeagues = Favorites365Store.toggleLeague(context, keys.filterNotNull().filter { it.isNotBlank() })
    }

    suspend fun refreshManualSports() {
        val fetched = withContext(Dispatchers.IO) {
            runCatching { fetchManualSportsData(MANUAL_SPORTS_URL) }.getOrDefault(ManualSportsData())
        }
        manualSportsData = fetched
    }

    LaunchedEffect(Unit) {
        refreshManualSports()
    }

    val remoteLineupMap = remember(manualSportsData, remoteConfig) {
        extractRemoteLineupMap(manualSportsData, remoteConfig)
    }

    val standingLeagues = remember(remoteConfig.extraLeagues, remoteConfig.customStandings, manualSportsData, favLeagues) {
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
                        merged.add(LeagueOption(code = normalizedCode, shortLabelAr = label, shortLabelEn = label))
                        existingCodes.add(normalizedCode)
                    }
                }
            }
        }

        merged.sortedByDescending { lg ->
            if (isLeagueFavorite(favLeagues, lg.code, lg.shortLabelAr, lg.shortLabelEn)) 1 else 0
        }
    }

    val scorerLeagues = remember(remoteConfig.extraLeagues, favLeagues) {
        val merged = SCORER_LEAGUES.toMutableList()
        val existingCodes = merged.map { it.code.uppercase(Locale.ROOT) }.toMutableSet()
        remoteConfig.extraLeagues.forEach { ex ->
            val codeUpper = ex.code.uppercase(Locale.ROOT)
            if (codeUpper != "IRQ" && !isExcludedCompetition(ex.name, codeUpper) && codeUpper !in existingCodes && codeUpper in REGIONAL_API_FOOTBALL_LEAGUE_IDS) {
                merged.add(LeagueOption(code = codeUpper, shortLabelAr = ex.shortLabel, shortLabelEn = ex.shortLabel))
                existingCodes.add(codeUpper)
            }
        }
        merged.sortedByDescending { lg ->
            if (isLeagueFavorite(favLeagues, lg.code, lg.shortLabelAr, lg.shortLabelEn)) 1 else 0
        }
    }

    val cachedInitialMatches = remember { runCatching { loadMatchesCache(context) }.getOrDefault(emptyList()) }

    var subMode by remember { mutableIntStateOf(0) }
    var showAssistsMode by remember { mutableStateOf(false) }

    var selectedDayKey by remember { mutableStateOf(todayKey) }
    var lastObservedTodayKey by remember { mutableStateOf(todayKey) }
    var matches by remember { mutableStateOf(cachedInitialMatches) }
    var isLoadingMatches by remember { mutableStateOf(cachedInitialMatches.isEmpty()) }
    var isRefreshing by remember { mutableStateOf(false) }

    var selectedStandingLeague by remember { mutableStateOf(STANDING_LEAGUES.first()) }
    var standingsRows by remember {
        mutableStateOf(runCatching { loadStandingsCache(context, STANDING_LEAGUES.first().code) }.getOrDefault(emptyList()))
    }
    var isLoadingStandings by remember { mutableStateOf(standingsRows.isEmpty()) }

    var selectedScorerLeague by remember { mutableStateOf(SCORER_LEAGUES.first()) }
    var scorersRows by remember {
        mutableStateOf(runCatching { loadScorersCache(context, SCORER_LEAGUES.first().code) }.getOrDefault(emptyList()))
    }
    var isLoadingScorers by remember { mutableStateOf(scorersRows.isEmpty()) }

    var assistersRows by remember {
        mutableStateOf(runCatching { loadAssistsCache(context, SCORER_LEAGUES.first().code) }.getOrDefault(emptyList()))
    }
    var isLoadingAssisters by remember { mutableStateOf(assistersRows.isEmpty()) }

    fun loadMatches(manual: Boolean = false) {
        scope.launch {
            if (manual) {
                isRefreshing = true
                refreshManualSports()
            } else if (matches.isEmpty()) {
                isLoadingMatches = true
            }
            val daysRange = buildBaghdadDays()
            val fromDate = daysRange.first().key
            val toDate = daysRange.last().key
            val fetched = runCatching {
                fetchMatchesFiltered(
                    dateFrom = fromDate,
                    dateTo = toDate,
                    teamOverrides = remoteConfig.teamOverrides,
                    extraLeagues = remoteConfig.extraLeagues
                )
            }.getOrDefault(emptyList())
            if (fetched.isNotEmpty()) {
                matches = fetched
                runCatching { saveMatchesCache(context, fetched) }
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
            delay(if (hasLiveMatches) 12_000L else 60_000L)
            loadMatches(manual = false)
        }
    }

    fun loadStandings(code: String) {
        scope.launch {
            val cachedRows = runCatching { loadStandingsCache(context, code) }.getOrDefault(emptyList())
            if (cachedRows.isNotEmpty()) {
                standingsRows = cachedRows
                isLoadingStandings = false
            } else {
                standingsRows = emptyList()
                isLoadingStandings = true
            }
            val fetched = runCatching {
                fetchStandingsForLeague(
                    leagueCode = code,
                    teamOverrides = remoteConfig.teamOverrides,
                    customStandings = remoteConfig.customStandings
                )
            }.getOrDefault(emptyList())
            if (fetched.isNotEmpty()) {
                standingsRows = fetched
                runCatching { saveStandingsCache(context, code, fetched) }
            }
            isLoadingStandings = false
        }
    }

    fun loadScorers(code: String) {
        scope.launch {
            val cachedRows = runCatching { loadScorersCache(context, code) }.getOrDefault(emptyList())
            if (cachedRows.isNotEmpty()) {
                scorersRows = cachedRows
                isLoadingScorers = false
            } else {
                scorersRows = emptyList()
                isLoadingScorers = true
            }
            val fetched = runCatching {
                fetchTopScorersForLeague(
                    leagueCode = code,
                    playerOverrides = remoteConfig.playerOverrides,
                    teamOverrides = remoteConfig.teamOverrides
                )
            }.getOrDefault(emptyList())
            if (fetched.isNotEmpty()) {
                scorersRows = fetched
                runCatching { saveScorersCache(context, code, fetched) }
            }
            isLoadingScorers = false
        }
    }

    fun loadAssisters(code: String) {
        scope.launch {
            val cachedRows = runCatching { loadAssistsCache(context, code) }.getOrDefault(emptyList())
            if (cachedRows.isNotEmpty()) {
                assistersRows = cachedRows
                isLoadingAssisters = false
            } else {
                assistersRows = emptyList()
                isLoadingAssisters = true
            }
            val fetched = runCatching {
                fetchTopAssistersForLeague(
                    leagueCode = code,
                    playerOverrides = remoteConfig.playerOverrides,
                    teamOverrides = remoteConfig.teamOverrides
                )
            }.getOrDefault(emptyList())
            if (fetched.isNotEmpty()) {
                assistersRows = fetched
                runCatching { saveAssistsCache(context, code, fetched) }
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
            if (subMode == 0) loadMatches(manual = false)
            else if (subMode == 1) loadStandings(selectedStandingLeague.code)
        }
    }

    LaunchedEffect(remoteConfig) {
        loadMatches(manual = false)
        when (subMode) {
            1 -> loadStandings(selectedStandingLeague.code)
            2 -> if (showAssistsMode) loadAssisters(selectedScorerLeague.code) else loadScorers(selectedScorerLeague.code)
        }
    }

    LaunchedEffect(subMode, selectedStandingLeague) {
        if (subMode == 1) loadStandings(selectedStandingLeague.code)
    }

    LaunchedEffect(subMode, selectedScorerLeague, showAssistsMode) {
        if (subMode == 2) {
            if (showAssistsMode) loadAssisters(selectedScorerLeague.code) else loadScorers(selectedScorerLeague.code)
        }
    }

    LaunchedEffect(selectedDayKey, remoteConfig) {
        refreshManualSports()
    }

    val manualAllMatches = remember(manualSportsData.matches, isArabic) {
        manualSportsData.matches.map { m ->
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

    val manualDayMatches = remember(manualAllMatches, selectedDayKey) {
        manualAllMatches.filter { it.baghdadDate.trim() == selectedDayKey.trim() }
    }

    val dayMatches = remember(matches, selectedDayKey, manualDayMatches, favoritesOnlyFilter, favTeams, favLeagues, remoteConfig) {
        val apiMatches = matches.filter {
            it.baghdadDate == selectedDayKey &&
                !isExcludedCompetition(it.league, it.leagueCode) &&
                !isExcludedCompetition(it.homeTeam) &&
                !isExcludedCompetition(it.awayTeam)
        }
        val combined = manualDayMatches + apiMatches
        if (!favoritesOnlyFilter) {
            combined
        } else {
            combined.filter { m ->
                isTeamFavorite(favTeams, remoteConfig, m.homeTeamRaw, m.homeTeam, m.awayTeamRaw, m.awayTeam) ||
                    isLeagueFavorite(favLeagues, m.leagueCode, m.league)
            }
        }
    }

    val orderedEntries = remember(dayMatches, remoteConfig.extraLeagues, manualSportsData.extraLeagues, favTeams, favLeagues, remoteConfig) {
        val mergedExtraLeagues = buildList {
            val manualCodes = manualSportsData.extraLeagues.map { it.code.trim().uppercase(Locale.ROOT) }.toSet()
            remoteConfig.extraLeagues.forEach { ex ->
                if (ex.code.trim().uppercase(Locale.ROOT) !in manualCodes) add(ex)
            }
            addAll(manualSportsData.extraLeagues)
        }
        val baseEntries = groupMatchesByLeagueOrdered(dayMatches, mergedExtraLeagues)

        val blocks = mutableListOf<Pair<MatchFeedListEntry.LeagueHeader, List<LiveMatchItem>>>()
        var currentHeader: MatchFeedListEntry.LeagueHeader? = null
        val currentMatches = mutableListOf<LiveMatchItem>()

        baseEntries.forEach { entry ->
            when (entry) {
                is MatchFeedListEntry.LeagueHeader -> {
                    currentHeader?.let { blocks.add(it.copy(matchesCount = currentMatches.size) to currentMatches.toList()) }
                    currentHeader = entry
                    currentMatches.clear()
                }
                is MatchFeedListEntry.MatchCard -> currentMatches.add(entry.match)
            }
        }
        currentHeader?.let { blocks.add(it.copy(matchesCount = currentMatches.size) to currentMatches.toList()) }

        val sortedBlocks = blocks
            .map { (hdr, list) ->
                val sortedMatches = list.sortedByDescending { m ->
                    if (isTeamFavorite(favTeams, remoteConfig, m.homeTeamRaw, m.homeTeam, m.awayTeamRaw, m.awayTeam)) 1 else 0
                }
                hdr to sortedMatches
            }
            .sortedByDescending { (hdr, list) ->
                val hasFavTeam = list.any { m ->
                    isTeamFavorite(favTeams, remoteConfig, m.homeTeamRaw, m.homeTeam, m.awayTeamRaw, m.awayTeam)
                }
                val isFavLg = isLeagueFavorite(favLeagues, hdr.leagueCode, hdr.leagueKey, hdr.leagueNameAr, hdr.leagueNameEn)
                when {
                    hasFavTeam -> 2
                    isFavLg -> 1
                    else -> 0
                }
            }

        buildList {
            sortedBlocks.forEach { (hdr, list) ->
                add(
                    MatchFeedListEntry.LeagueHeader(
                        leagueKey = hdr.leagueKey,
                        leagueNameAr = hdr.leagueNameAr,
                        leagueNameEn = hdr.leagueNameEn,
                        leagueCode = hdr.leagueCode,
                        leagueLogoUrl = hdr.leagueLogoUrl,
                        matchesCount = list.size
                    )
                )
                list.forEach { add(MatchFeedListEntry.MatchCard(it)) }
            }
        }
    }

    val selectedDayInfo = dayOptions.find { it.key == selectedDayKey }
        ?: dayOptions.find { it.key == todayKey }
        ?: dayOptions.first()

    selectedMatchForDetails?.let { matchToOpen ->
        val lineupUrl = resolveMatchLineupUrl(matchToOpen, remoteLineupMap)
        if (lineupUrl != null) {
            Dialog(
                onDismissRequest = { selectedMatchForDetails = null },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.94f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(appTheme.panel)
                        .border(1.dp, appTheme.border, RoundedCornerShape(18.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${matchToOpen.homeTeam} × ${matchToOpen.awayTeam}",
                            color = TextWhite,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(appTheme.tile)
                                .clickable { selectedMatchForDetails = null },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = TextWhite, modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    RemoteLineupImage(
                        url = lineupUrl,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 240.dp, max = 460.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(appTheme.tile)
                    )
                }
            }
        } else {
            MatchDetailsDialog(
                match = matchToOpen,
                remoteConfig = remoteConfig,
                isArabic = isArabic,
                onSelectPlayer = { q -> selectedPlayerQuery = q },
                onDismiss = { selectedMatchForDetails = null }
            )
        }
    }

    selectedTeamForSchedule?.let { teamRow ->
        TeamSeasonScheduleDialogWithLineup(
            teamNameDisplay = teamRow.teamName,
            rawTeamName = teamRow.rawTeamName,
            knownTeamId = teamRow.teamId,
            leagueCode = selectedStandingLeague.code,
            allMatches = manualAllMatches + matches,
            lineupMap = remoteLineupMap,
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (favoritesOnlyFilter) FavoriteStarGold.copy(alpha = 0.22f) else appTheme.panel)
                                .border(
                                    1.dp,
                                    if (favoritesOnlyFilter) FavoriteStarGold else appTheme.border,
                                    RoundedCornerShape(20.dp)
                                )
                                .clickable { favoritesOnlyFilter = !favoritesOnlyFilter }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FavoriteStarIcon(
                                    isFavorite = favoritesOnlyFilter,
                                    modifier = Modifier.size(14.dp),
                                    onClick = { favoritesOnlyFilter = !favoritesOnlyFilter }
                                )
                                Text(
                                    text = if (isArabic) "مفضلتي" else "Favs",
                                    color = if (favoritesOnlyFilter) FavoriteStarGold else TextMuted,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp
                                )
                            }
                        }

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
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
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
                            text = if (favoritesOnlyFilter) {
                                if (isArabic) "لا توجد مباريات لفرقك أو بطولاتك المفضلة اليوم" else "No favorite matches for this day"
                            } else {
                                if (isArabic) "لا توجد مباريات لهذا اليوم ضمن البطولات المعتمدة" else "No matches scheduled for this day"
                            },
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
                                    val favLeague = isLeagueFavorite(favLeagues, entry.leagueCode, entry.leagueKey, entry.leagueNameAr, entry.leagueNameEn)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(appTheme.tile)
                                            .border(1.dp, if (favLeague) FavoriteStarGold.copy(alpha = 0.6f) else appTheme.border, RoundedCornerShape(12.dp))
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            FavoriteStarIcon(
                                                isFavorite = favLeague,
                                                modifier = Modifier.size(19.dp),
                                                onClick = { toggleLeagueFav(entry.leagueCode, entry.leagueKey, entry.leagueNameAr, entry.leagueNameEn) }
                                            )
                                            RemoteCrestBadge(crestUrl = entry.leagueLogoUrl, fallbackLabel = hdrName, modifier = Modifier.size(22.dp), leagueCode = entry.leagueCode)
                                            Text(text = hdrName, color = appTheme.accent, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Text(
                                            text = "${entry.matchesCount}",
                                            color = TextWhite,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(appTheme.panel).padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                is MatchFeedListEntry.MatchCard -> {
                                    val match = entry.match
                                    val statusBadge = remember(match, tick, isArabic) { buildMatchStatusBadge(match, isArabic) }
                                    val isStartedOrFinished = match.status == MatchFeedStatus.LIVE ||
                                        match.status == MatchFeedStatus.HALFTIME ||
                                        match.status == MatchFeedStatus.FINISHED ||
                                        statusBadge.isLive ||
                                        statusBadge.label == "انتهت" ||
                                        statusBadge.label == "FT"
                                    val centerDisplay = if (isStartedOrFinished) "${match.homeScore ?: 0} - ${match.awayScore ?: 0}" else match.timeText
                                    val homeLbl = translateTeamName(match.homeTeamRaw ?: match.homeTeam, remoteConfig.teamOverrides, isArabic)
                                    val awayLbl = translateTeamName(match.awayTeamRaw ?: match.awayTeam, remoteConfig.teamOverrides, isArabic)
                                    val homeFav = isTeamFavorite(favTeams, remoteConfig, match.homeTeamRaw, match.homeTeam, homeLbl)
                                    val awayFav = isTeamFavorite(favTeams, remoteConfig, match.awayTeamRaw, match.awayTeam, awayLbl)
                                    val hasLineup = resolveMatchLineupUrl(match, remoteLineupMap) != null

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(appTheme.panel)
                                            .border(1.dp, if (homeFav || awayFav) FavoriteStarGold.copy(alpha = 0.5f) else appTheme.border, RoundedCornerShape(12.dp))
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
                                                    .background(if (statusBadge.isLive) LiveRed else appTheme.accent.copy(alpha = 0.16f))
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                            if (hasLineup) {
                                                Text(
                                                    text = if (isArabic) "التشكيلة" else "Lineup",
                                                    color = appTheme.accent,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f)) {
                                                FavoriteStarIcon(isFavorite = homeFav, modifier = Modifier.size(15.dp), onClick = { toggleTeamFav(match.homeTeamRaw, match.homeTeam, homeLbl) })
                                                RemoteCrestBadge(crestUrl = match.homeCrestUrl, fallbackLabel = homeLbl, modifier = Modifier.size(24.dp))
                                                Text(text = homeLbl, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            Text(
                                                text = centerDisplay,
                                                color = if (isStartedOrFinished) appTheme.accent else TextWhite,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp,
                                                modifier = Modifier.padding(horizontal = 6.dp).clip(RoundedCornerShape(8.dp)).background(appTheme.tile).border(1.dp, appTheme.border, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f)) {
                                                Text(text = awayLbl, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.End, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                                RemoteCrestBadge(crestUrl = match.awayCrestUrl, fallbackLabel = awayLbl, modifier = Modifier.size(24.dp))
                                                FavoriteStarIcon(isFavorite = awayFav, modifier = Modifier.size(15.dp), onClick = { toggleTeamFav(match.awayTeamRaw, match.awayTeam, awayLbl) })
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
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isCurrentLeagueFav = isLeagueFavorite(favLeagues, selectedStandingLeague.code, selectedStandingLeague.shortLabelAr, selectedStandingLeague.shortLabelEn)
                        Box(
                            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(appTheme.panel).border(1.dp, if (isCurrentLeagueFav) FavoriteStarGold else appTheme.border, RoundedCornerShape(10.dp)).clickable { toggleLeagueFav(selectedStandingLeague.code, selectedStandingLeague.shortLabelAr, selectedStandingLeague.shortLabelEn) },
                            contentAlignment = Alignment.Center
                        ) {
                            FavoriteStarIcon(isFavorite = isCurrentLeagueFav, modifier = Modifier.size(18.dp), onClick = { toggleLeagueFav(selectedStandingLeague.code, selectedStandingLeague.shortLabelAr, selectedStandingLeague.shortLabelEn) })
                        }

                        standingLeagues.forEach { league ->
                            val selected = league.code == selectedStandingLeague.code
                            val labelTxt = if (isArabic) league.shortLabelAr else league.shortLabelEn
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(if (selected) appTheme.accent else appTheme.panel).border(1.dp, if (selected) appTheme.accent else appTheme.border, RoundedCornerShape(12.dp)).clickable { selectedStandingLeague = league }.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                RemoteCrestBadge(crestUrl = resolveLeagueLogoUrl(league.code, manualSportsData.extraLeagues + remoteConfig.extraLeagues), fallbackLabel = labelTxt, modifier = Modifier.size(18.dp), leagueCode = league.code)
                                Text(text = labelTxt, color = if (selected) Color.White else TextMuted, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(appTheme.panel).border(1.dp, appTheme.border, RoundedCornerShape(10.dp)).clickable {
                            scope.launch { refreshManualSports(); loadStandings(selectedStandingLeague.code) }
                        },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = appTheme.accent, modifier = Modifier.size(17.dp))
                    }
                }

                val manualTeamsForLeague: List<ManualTeamStanding> = remember(manualSportsData, selectedStandingLeague.code) {
                    if (!manualSportsData.showManualStandings) emptyList()
                    else {
                        val code = selectedStandingLeague.code.lowercase(Locale.ROOT)
                        when {
                            code.contains("irq") || code.contains("iraq") -> manualSportsData.standings["iraqi_league"].orEmpty()
                            code.contains("sau") || code.contains("saudi") || code.contains("spl") -> manualSportsData.standings["saudi_pro"].orEmpty()
                            else -> manualSportsData.standings[selectedStandingLeague.code].orEmpty()
                        }
                    }
                }

                val manualFallbackRows: List<StandingRowItem> = remember(manualTeamsForLeague) {
                    manualTeamsForLeague.mapNotNull { m ->
                        val parsedGd = m.gd.trim().toIntOrNull() ?: (m.gf - m.ga)
                        buildStandingRowSafe(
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

                val displayedStandingsRows = if (standingsRows.isNotEmpty()) standingsRows else manualFallbackRows
                Spacer(modifier = Modifier.height(10.dp))

                if (isLoadingStandings && displayedStandingsRows.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = appTheme.accent)
                    }
                } else if (displayedStandingsRows.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(appTheme.panel).border(1.dp, appTheme.border, RoundedCornerShape(16.dp)).padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(text = if (isArabic) "لا توجد بيانات ترتيب متاحة لهذه البطولة حالياً" else "No standings data available", color = TextMuted, fontSize = 13.sp)
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(appTheme.tile).border(1.dp, appTheme.border, RoundedCornerShape(12.dp)).padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("#", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(18.dp))
                        Text(if (isArabic) "الفريق" else "Team", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(if (isArabic) "لعب" else "P", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(24.dp), textAlign = TextAlign.Center)
                        Text(if (isArabic) "ف" else "W", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(20.dp), textAlign = TextAlign.Center)
                        Text(if (isArabic) "ت" else "D", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(20.dp), textAlign = TextAlign.Center)
                        Text(if (isArabic) "خ" else "L", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(20.dp), textAlign = TextAlign.Center)
                        Text(if (isArabic) "له" else "GF", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(24.dp), textAlign = TextAlign.Center)
                        Text(if (isArabic) "عليه" else "GA", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp), textAlign = TextAlign.Center)
                        Text(if (isArabic) "فارق" else "GD", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp), textAlign = TextAlign.Center)
                        Text(if (isArabic) "نقاط" else "PTS", color = appTheme.accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(30.dp), textAlign = TextAlign.Center)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                        items(displayedStandingsRows, key = { "${it.position}_${it.teamName}" }) { row ->
                            val gdLabel = if (row.goalDiff > 0) "+${row.goalDiff}" else "${row.goalDiff}"
                            val gdColor = when {
                                row.goalDiff > 0 -> appTheme.accent
                                row.goalDiff < 0 -> LiveRed
                                else -> TextMuted
                            }
                            val teamLbl = translateTeamName(row.rawTeamName ?: row.teamName, remoteConfig.teamOverrides, isArabic)
                            val teamFav = isTeamFavorite(favTeams, remoteConfig, row.rawTeamName, row.teamName, teamLbl)
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(appTheme.panel).border(1.dp, if (teamFav) FavoriteStarGold.copy(alpha = 0.55f) else appTheme.border, RoundedCornerShape(12.dp)).clickable { selectedTeamForSchedule = row }.padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${row.position}", color = if (row.position <= 4) appTheme.accent else TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(18.dp))
                                FavoriteStarIcon(isFavorite = teamFav, modifier = Modifier.size(15.dp), onClick = { toggleTeamFav(row.rawTeamName, row.teamName, teamLbl) })
                                Spacer(modifier = Modifier.width(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f)) {
                                    RemoteCrestBadge(crestUrl = row.crestUrl, fallbackLabel = teamLbl, modifier = Modifier.size(18.dp))
                                    Text(text = teamLbl, color = TextWhite, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text("${row.played}", color = TextMuted, fontSize = 11.sp, modifier = Modifier.width(24.dp), textAlign = TextAlign.Center)
                                Text("${row.won}", color = TextMuted, fontSize = 11.sp, modifier = Modifier.width(20.dp), textAlign = TextAlign.Center)
                                Text("${row.draw}", color = TextMuted, fontSize = 11.sp, modifier = Modifier.width(20.dp), textAlign = TextAlign.Center)
                                Text("${row.lost}", color = TextMuted, fontSize = 11.sp, modifier = Modifier.width(20.dp), textAlign = TextAlign.Center)
                                Text("${row.goalsFor}", color = TextWhite, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(24.dp), textAlign = TextAlign.Center)
                                Text("${row.goalsAgainst}", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(28.dp), textAlign = TextAlign.Center)
                                Text(gdLabel, color = gdColor, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp), textAlign = TextAlign.Center)
                                Text("${row.points}", color = appTheme.accent, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(30.dp), textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }

            else -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        scorerLeagues.forEach { league ->
                            val selected = league.code == selectedScorerLeague.code
                            val labelTxt = if (isArabic) league.shortLabelAr else league.shortLabelEn
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(if (selected) appTheme.accent else appTheme.panel).border(1.dp, if (selected) appTheme.accent else appTheme.border, RoundedCornerShape(12.dp)).clickable { selectedScorerLeague = league }.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                RemoteCrestBadge(crestUrl = resolveLeagueLogoUrl(league.code, remoteConfig.extraLeagues), fallbackLabel = labelTxt, modifier = Modifier.size(18.dp), leagueCode = league.code)
                                Text(text = labelTxt, color = if (selected) Color.White else TextMuted, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                    Box(
                        modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(appTheme.panel).border(1.dp, appTheme.border, RoundedCornerShape(10.dp)).clickable {
                            if (showAssistsMode) loadAssisters(selectedScorerLeague.code) else loadScorers(selectedScorerLeague.code)
                        },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = appTheme.accent, modifier = Modifier.size(17.dp))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(appTheme.panel).border(1.dp, appTheme.border, RoundedCornerShape(12.dp)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(9.dp)).background(if (!showAssistsMode) appTheme.accent else Color.Transparent).clickable { showAssistsMode = false }.padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                        Text(if (isArabic) "الهدافون" else "Top Scorers", color = if (!showAssistsMode) Color.White else TextMuted, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(9.dp)).background(if (showAssistsMode) appTheme.accent else Color.Transparent).clickable { showAssistsMode = true }.padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                        Text(if (isArabic) "الأسيست" else "Top Assists", color = if (showAssistsMode) Color.White else TextMuted, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val activeList = if (showAssistsMode) assistersRows else scorersRows
                val activeLoading = if (showAssistsMode) isLoadingAssisters else isLoadingScorers

                if (activeLoading && activeList.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = appTheme.accent)
                    }
                } else if (activeList.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(appTheme.panel).border(1.dp, appTheme.border, RoundedCornerShape(16.dp)).padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(text = if (showAssistsMode) (if (isArabic) "لا توجد بيانات صناعة أهداف متاحة حالياً" else "No assists data available") else (if (isArabic) "لا توجد بيانات هدافين متاحة حالياً" else "No top scorers data available"), color = TextMuted, fontSize = 13.sp)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                        items(activeList, key = { "${it.rank}_${it.playerName}_${it.teamName}" }) { scorer ->
                            val playerLbl = translatePlayerName(scorer.rawPlayerName ?: scorer.playerName, remoteConfig.playerOverrides, remoteConfig.teamOverrides, isArabic)
                            val teamLbl = translateTeamName(scorer.rawTeamName ?: scorer.teamName, remoteConfig.teamOverrides, isArabic)
                            val metricValue = if (showAssistsMode) scorer.assists else scorer.goals
                            val metricLabel = if (showAssistsMode) (if (isArabic) "أسيست" else "AST") else (if (isArabic) "أهداف" else "GLS")

                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(appTheme.panel).border(1.dp, appTheme.border, RoundedCornerShape(14.dp)).clickable {
                                    selectedPlayerQuery = SelectedPlayerQuery(scorer.playerId, scorer.rawPlayerName ?: scorer.playerName, scorer.rawTeamName ?: scorer.teamName, selectedScorerLeague.code)
                                }.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                    Text("${scorer.rank}", color = if (scorer.rank <= 3) appTheme.accent else TextMuted, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, modifier = Modifier.width(22.dp))
                                    RemoteCrestBadge(crestUrl = scorer.teamCrestUrl, fallbackLabel = teamLbl, modifier = Modifier.size(22.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = playerLbl, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(text = teamLbl, color = TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(appTheme.tile).border(1.dp, appTheme.border, RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 5.dp)) {
                                    Text("$metricValue", color = appTheme.accent, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                    Text(metricLabel, color = TextMuted, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
