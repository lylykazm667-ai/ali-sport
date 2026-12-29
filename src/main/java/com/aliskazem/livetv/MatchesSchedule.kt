package com.aliskazem.livetv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.Locale

private val Card365Bg = Color(0xFF14181F)
private val Card365HeaderBg = Color(0xFF1A1F28)
private val Card365Divider = Color(0xFF262D3A)
private val Pill365Bg = Color(0xFF1E2430)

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

private fun normalizeRemoteLeagueCode(rawKey: String): String {
    val trimmed = rawKey.trim()
    return when (trimmed.lowercase(Locale.ROOT)) {
        "iraqi_league", "iraq_league", "iraq" -> "IRQ"
        "saudi_pro", "saudi_league", "saudi" -> "SAU"
        else -> trimmed.uppercase(Locale.ROOT)
    }
}

private fun readAnyInt(obj: Any, vararg names: String): Int? {
    for (name in names) {
        try {
            val getter = obj.javaClass.methods.firstOrNull {
                it.name.equals("get${name.replaceFirstChar { c -> c.uppercaseChar() }}", ignoreCase = true) &&
                    it.parameterCount == 0
            }
            val valObj = getter?.invoke(obj) ?: run {
                val field = obj.javaClass.declaredFields.firstOrNull { it.name.equals(name, ignoreCase = true) }
                field?.isAccessible = true
                field?.get(obj)
            }
            when (valObj) {
                is Int -> return valObj
                is Number -> return valObj.toInt()
                is String -> valObj.toIntOrNull()?.let { return it }
            }
        } catch (_: Exception) {
        }
    }
    return null
}

private fun readAnyString(obj: Any, vararg names: String): String? {
    for (name in names) {
        try {
            val getter = obj.javaClass.methods.firstOrNull {
                it.name.equals("get${name.replaceFirstChar { c -> c.uppercaseChar() }}", ignoreCase = true) &&
                    it.parameterCount == 0
            }
            val valObj = getter?.invoke(obj) ?: run {
                val field = obj.javaClass.declaredFields.firstOrNull { it.name.equals(name, ignoreCase = true) }
                field?.isAccessible = true
                field?.get(obj)
            }
            val str = valObj?.toString()?.trim()
            if (!str.isNullOrBlank() && str != "null") return str
        } catch (_: Exception) {
        }
    }
    return null
}

private fun manualStandingToRowItem(row: ManualTeamStanding, index: Int): StandingRowItem {
    val pos = (readAnyInt(row, "position", "pos", "rank") ?: 0).let { if (it > 0) it else index + 1 }
    val teamName = readAnyString(row, "teamName", "team", "name") ?: "Team ${index + 1}"
    val rawTeamName = readAnyString(row, "rawTeamName", "teamName", "team", "name") ?: teamName
    val crest = readAnyString(row, "crestUrl", "crest", "logo", "teamLogo")
    val played = readAnyInt(row, "played", "mp", "matchesPlayed") ?: 0
    val won = readAnyInt(row, "won", "win", "wins") ?: 0
    val drawVal = readAnyInt(row, "draw", "drawn", "draws") ?: 0
    val lostVal = readAnyInt(row, "lost", "loss", "losses") ?: 0
    val gf = readAnyInt(row, "goalsFor", "gf", "forGoals")
    val ga = readAnyInt(row, "goalsAgainst", "ga", "againstGoals")
    val gd = readAnyInt(row, "goalDiff", "gd", "goalDifference")
        ?: if (gf != null && ga != null) gf - ga else 0
    val points = readAnyInt(row, "points", "pts") ?: (won * 3 + drawVal)

    val ctor = StandingRowItem::class.java.constructors.maxByOrNull { it.parameterCount }
    if (ctor != null) {
        val params = ctor.parameters
        val args = params.map { p ->
            when (p.name?.lowercase(Locale.ROOT)) {
                "position", "pos", "rank" -> pos
                "teamname", "team", "name" -> teamName
                "rawteamname" -> rawTeamName
                "teamid" -> null
                "cresturl", "crest", "logo" -> crest
                "played", "mp" -> played
                "won", "win" -> won
                "draw", "drawn" -> drawVal
                "lost", "loss" -> lostVal
                "goaldiff", "gd" -> gd
                "points", "pts" -> points
                else -> when (p.type) {
                    Int::class.javaPrimitiveType, Int::class.java -> 0
                    Boolean::class.javaPrimitiveType, Boolean::class.java -> false
                    String::class.java -> ""
                    else -> null
                }
            }
        }.toTypedArray()
        return ctor.newInstance(*args) as StandingRowItem
    }

    throw IllegalStateException("StandingRowItem constructor not found")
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
    var dayTick by remember { mutableIntStateOf(0) }
    val dayOptions = remember(dayTick) { buildBaghdadDays() }
    val todayKey = remember(dayTick) { currentBaghdadTodayKey() }

    var selectedMatchForDetails by remember { mutableStateOf<LiveMatchItem?>(null) }
    var selectedTeamForSchedule by remember { mutableStateOf<StandingRowItem?>(null) }
    var selectedPlayerQuery by remember { mutableStateOf<SelectedPlayerQuery?>(null) }
    var manualSportsData by remember { mutableStateOf(ManualSportsData()) }
    var liveOnlyFilter by remember { mutableStateOf(false) }

    suspend fun refreshManualSportsRemote() {
        val fetchedManual = withContext(Dispatchers.IO) {
            fetchManualSportsData(MANUAL_SPORTS_URL)
        }
        if (
            fetchedManual.matches.isNotEmpty() ||
            fetchedManual.standings.isNotEmpty() ||
            fetchedManual.extraLeagues.isNotEmpty()
        ) {
            manualSportsData = fetchedManual
        }
    }

    LaunchedEffect(Unit) {
        refreshManualSportsRemote()
    }

    val standingLeagues = remember(remoteConfig.extraLeagues, remoteConfig.customStandings, manualSportsData) {
        val merged = STANDING_LEAGUES.toMutableList()
        val existingCodes = merged.map { it.code.uppercase(Locale.ROOT) }.toMutableSet()

        remoteConfig.extraLeagues.forEach { ex ->
            val codeUpper = normalizeRemoteLeagueCode(ex.code)
            if (codeUpper.isNotBlank() && codeUpper !in existingCodes) {
                merged.add(LeagueOption(code = codeUpper, shortLabelAr = ex.shortLabel, shortLabelEn = ex.shortLabel))
                existingCodes.add(codeUpper)
            }
        }

        remoteConfig.customStandings.keys.forEach { rawKey ->
            val codeUpper = normalizeRemoteLeagueCode(rawKey)
            if (codeUpper.isNotBlank() && codeUpper !in existingCodes) {
                merged.add(LeagueOption(code = codeUpper, shortLabelAr = codeUpper, shortLabelEn = codeUpper))
                existingCodes.add(codeUpper)
            }
        }

        manualSportsData.standings.keys.forEach { rawKey ->
            val trimmed = rawKey.trim()
            if (trimmed.isNotBlank()) {
                val normalizedCode = normalizeRemoteLeagueCode(trimmed)
                if (normalizedCode !in existingCodes) {
                    val label = if (normalizedCode == "IRQ") "الدوري العراقي" else trimmed
                    merged.add(LeagueOption(code = normalizedCode, shortLabelAr = label, shortLabelEn = label))
                    existingCodes.add(normalizedCode)
                }
            }
        }
        merged
    }

    val scorerLeagues = remember(remoteConfig.extraLeagues, manualSportsData.extraLeagues) {
        val merged = SCORER_LEAGUES.toMutableList()
        val existingCodes = merged.map { it.code.uppercase(Locale.ROOT) }.toMutableSet()
        (remoteConfig.extraLeagues + manualSportsData.extraLeagues).forEach { ex ->
            val codeUpper = normalizeRemoteLeagueCode(ex.code)
            if (codeUpper.isNotBlank() && codeUpper !in existingCodes) {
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
    var standingsRows by remember { mutableStateOf(loadStandingsCache(context, STANDING_LEAGUES.first().code)) }
    var isLoadingStandings by remember { mutableStateOf(standingsRows.isEmpty()) }

    var selectedScorerLeague by remember { mutableStateOf(SCORER_LEAGUES.first()) }
    var scorersRows by remember { mutableStateOf(loadScorersCache(context, SCORER_LEAGUES.first().code)) }
    var isLoadingScorers by remember { mutableStateOf(scorersRows.isEmpty()) }

    var assistersRows by remember { mutableStateOf(loadAssistsCache(context, SCORER_LEAGUES.first().code)) }
    var isLoadingAssisters by remember { mutableStateOf(assistersRows.isEmpty()) }

    fun buildManualStandingsFallback(code: String): List<StandingRowItem> {
        val target = normalizeRemoteLeagueCode(code)
        val matchedEntry = manualSportsData.standings.entries.firstOrNull { (k, _) ->
            normalizeRemoteLeagueCode(k) == target
        } ?: return emptyList()

        return matchedEntry.value.mapIndexed { idx, row ->
            manualStandingToRowItem(row, idx)
        }
    }

    fun loadMatches(manual: Boolean = false) {
        scope.launch {
            if (manual) isRefreshing = true else if (matches.isEmpty()) isLoadingMatches = true
            if (manual) refreshManualSportsRemote()

            val daysRange = buildBaghdadDays()
            val mergedExtra = (remoteConfig.extraLeagues + manualSportsData.extraLeagues)
                .distinctBy { it.code.trim().uppercase(Locale.ROOT) }

            val fetched = fetchMatchesFiltered(
                dateFrom = daysRange.first().key,
                dateTo = daysRange.last().key,
                teamOverrides = remoteConfig.teamOverrides,
                extraLeagues = mergedExtra
            )
            if (fetched.isNotEmpty()) {
                matches = fetched
                saveMatchesCache(context, fetched)
            } else if (matches.isEmpty()) {
                matches = fallbackMatches.map { m ->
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
            val cachedRows = loadStandingsCache(context, code)
            val remoteManualRows = buildManualStandingsFallback(code)
            if (cachedRows.isNotEmpty()) {
                standingsRows = cachedRows
                isLoadingStandings = false
            } else if (remoteManualRows.isNotEmpty()) {
                standingsRows = remoteManualRows
                isLoadingStandings = false
            } else {
                standingsRows = emptyList()
                isLoadingStandings = true
            }

            val fetched = fetchStandingsForLeague(code, remoteConfig.teamOverrides, remoteConfig.customStandings)
            if (fetched.isNotEmpty()) {
                standingsRows = fetched
                saveStandingsCache(context, code, fetched)
            } else if (remoteManualRows.isNotEmpty()) {
                standingsRows = remoteManualRows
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
            val fetched = fetchTopScorersForLeague(code, remoteConfig.playerOverrides, remoteConfig.teamOverrides)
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
            val fetched = fetchTopAssistersForLeague(code, remoteConfig.playerOverrides, remoteConfig.teamOverrides)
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
            refreshManualSportsRemote()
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

    LaunchedEffect(subMode, selectedStandingLeague, manualSportsData) {
        if (subMode == 1) loadStandings(selectedStandingLeague.code)
    }

    LaunchedEffect(subMode, selectedScorerLeague, showAssistsMode) {
        if (subMode == 2) {
            if (showAssistsMode) loadAssisters(selectedScorerLeague.code) else loadScorers(selectedScorerLeague.code)
        }
    }

    LaunchedEffect(selectedDayKey, remoteConfig) {
        refreshManualSportsRemote()
    }

    val manualDayMatches = remember(manualSportsData.matches, selectedDayKey, isArabic) {
        manualSportsData.matches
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
                val leagueCodeNorm = when {
                    m.league.contains("العراقي") || m.league.contains("Iraq", true) -> "IRQ"
                    else -> m.league.takeIf { it.isNotBlank() }
                }
                val leagueLogo = if (leagueCodeNorm == "IRQ") {
                    resolveLeagueLogoUrl("IRQ", manualSportsData.extraLeagues + remoteConfig.extraLeagues)
                        ?: m.homeLogo.takeIf { it.isNotBlank() }
                } else {
                    m.homeLogo.takeIf { it.isNotBlank() }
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
                    leagueCode = leagueCodeNorm,
                    leagueLogoUrl = leagueLogo,
                    status = feedStatus,
                    minute = minuteVal,
                    homeScore = if (isLiveMatch || isFinishedMatch) m.homeScore else null,
                    awayScore = if (isLiveMatch || isFinishedMatch) m.awayScore else null
                )
            }
    }

    val dayMatches = remember(matches, selectedDayKey, manualDayMatches, liveOnlyFilter) {
        val apiMatches = matches.filter { it.baghdadDate == selectedDayKey }
        val combined = manualDayMatches + apiMatches
        if (liveOnlyFilter) {
            combined.filter { it.status == MatchFeedStatus.LIVE || it.status == MatchFeedStatus.HALFTIME }
        } else {
            combined
        }
    }

    val mergedExtraLeagues = remember(remoteConfig.extraLeagues, manualSportsData.extraLeagues) {
        buildList {
            val manualCodes = manualSportsData.extraLeagues.map { it.code.trim().uppercase(Locale.ROOT) }.toSet()
            remoteConfig.extraLeagues.forEach { ex ->
                if (ex.code.trim().uppercase(Locale.ROOT) !in manualCodes) add(ex)
            }
            addAll(manualSportsData.extraLeagues)
        }
    }

    val groupedLeagueBlocks = remember(dayMatches, mergedExtraLeagues, isArabic) {
        val entries = groupMatchesByLeagueOrdered(dayMatches, mergedExtraLeagues)
        val blocks = mutableListOf<Pair<MatchFeedListEntry.LeagueHeader, List<LiveMatchItem>>>()
        var currentHeader: MatchFeedListEntry.LeagueHeader? = null
        val currentMatches = mutableListOf<LiveMatchItem>()

        entries.forEach { entry ->
            when (entry) {
                is MatchFeedListEntry.LeagueHeader -> {
                    currentHeader?.let { blocks.add(it to currentMatches.toList()) }
                    currentHeader = entry
                    currentMatches.clear()
                }
                is MatchFeedListEntry.MatchCard -> currentMatches.add(entry.match)
            }
        }
        currentHeader?.let { blocks.add(it to currentMatches.toList()) }
        blocks
    }

    val liveBlocks = remember(groupedLeagueBlocks) {
        groupedLeagueBlocks.mapNotNull { (hdr, list) ->
            val liveList = list.filter { it.status == MatchFeedStatus.LIVE || it.status == MatchFeedStatus.HALFTIME }
            if (liveList.isNotEmpty()) hdr to liveList else null
        }
    }

    val upcomingOrOtherBlocks = remember(groupedLeagueBlocks) {
        groupedLeagueBlocks.mapNotNull { (hdr, list) ->
            val otherList = list.filter { it.status != MatchFeedStatus.LIVE && it.status != MatchFeedStatus.HALFTIME }
            if (otherList.isNotEmpty()) hdr to otherList else null
        }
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
                .background(Card365HeaderBg)
                .border(1.dp, Card365Divider, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val subTabs = listOf(
                0 to (if (isArabic) "نتائجي" else "Matches"),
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

        Spacer(modifier = Modifier.height(8.dp))

        when (subMode) {
            0 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dayOptions.forEach { day ->
                        val active = day.key == selectedDayKey
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) appTheme.accent else Card365Bg)
                                .border(1.dp, if (active) appTheme.accent else Card365Divider, RoundedCornerShape(10.dp))
                                .clickable { selectedDayKey = day.key }
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (isArabic) day.dayTitleAr else day.dayTitleEn,
                                color = if (active) Color.White else TextMuted,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                            Text(
                                text = if (isArabic) day.dateLabelAr else day.dateLabelEn,
                                color = if (active) Color.White.copy(alpha = 0.9f) else TextMuted.copy(alpha = 0.7f),
                                fontSize = 9.5.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isArabic) "Live" else "Live",
                            color = TextWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Switch(
                            checked = liveOnlyFilter,
                            onCheckedChange = { liveOnlyFilter = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = LiveRed,
                                uncheckedThumbColor = TextMuted,
                                uncheckedTrackColor = Pill365Bg
                            )
                        )
                    }

                    Text(
                        text = if (isArabic) {
                            "${selectedDayInfo.dayTitleAr} (${dayMatches.size} مباريات)"
                        } else {
                            "${selectedDayInfo.dayTitleEn} (${dayMatches.size} matches)"
                        },
                        color = TextMuted,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )

                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Card365Bg)
                            .border(1.dp, Card365Divider, RoundedCornerShape(8.dp))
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

                Spacer(modifier = Modifier.height(8.dp))

                if (isLoadingMatches || isRefreshing) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = appTheme.accent)
                    }
                } else if (groupedLeagueBlocks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Card365Bg)
                            .border(1.dp, Card365Divider, RoundedCornerShape(14.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (liveOnlyFilter) {
                                if (isArabic) "لا توجد مباريات مباشرة حالياً" else "No live matches right now"
                            } else {
                                if (isArabic) "لا توجد مباريات لهذا اليوم" else "No matches scheduled for this day"
                            },
                            color = TextMuted,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp)
                    ) {
                        if (liveBlocks.isNotEmpty()) {
                            item(key = "sec_live") {
                                SectionPill365(
                                    title = if (isArabic) "جميع البطولات - مباشر" else "Live Matches",
                                    pillColor = LiveRed
                                )
                            }
                            items(
                                items = liveBlocks,
                                key = { (hdr, _) -> "live_${hdr.leagueKey}" }
                            ) { (hdr, list) ->
                                LeagueBlock365(
                                    header = hdr,
                                    matches = list,
                                    remoteConfig = remoteConfig,
                                    tick = tick,
                                    isArabic = isArabic,
                                    isLiveSection = true,
                                    onSelectMatch = { selectedMatchForDetails = it }
                                )
                            }
                        }

                        if (!liveOnlyFilter && upcomingOrOtherBlocks.isNotEmpty()) {
                            item(key = "sec_upcoming") {
                                SectionPill365(
                                    title = if (isArabic) "قريباً - جميع البطولات" else "Upcoming Matches",
                                    pillColor = Pill365Bg
                                )
                            }
                            items(
                                items = upcomingOrOtherBlocks,
                                key = { (hdr, _) -> "up_${hdr.leagueKey}" }
                            ) { (hdr, list) ->
                                LeagueBlock365(
                                    header = hdr,
                                    matches = list,
                                    remoteConfig = remoteConfig,
                                    tick = tick,
                                    isArabic = isArabic,
                                    isLiveSection = false,
                                    onSelectMatch = { selectedMatchForDetails = it }
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                StandingsTabContent365(
                    standingLeagues = standingLeagues,
                    selectedStandingLeague = selectedStandingLeague,
                    onSelectLeague = { selectedStandingLeague = it },
                    manualSportsData = manualSportsData,
                    remoteConfig = remoteConfig,
                    standingsRows = standingsRows,
                    isLoadingStandings = isLoadingStandings,
                    isArabic = isArabic,
                    onSelectTeam = { selectedTeamForSchedule = it }
                )
            }

            else -> {
                ScorersTabContent365(
                    scorerLeagues = scorerLeagues,
                    selectedScorerLeague = selectedScorerLeague,
                    onSelectLeague = { selectedScorerLeague = it },
                    showAssistsMode = showAssistsMode,
                    onToggleAssists = { showAssistsMode = it },
                    remoteConfig = remoteConfig,
                    scorersRows = scorersRows,
                    assistersRows = assistersRows,
                    isLoadingScorers = isLoadingScorers,
                    isLoadingAssisters = isLoadingAssisters,
                    isArabic = isArabic,
                    onSelectPlayer = { selectedPlayerQuery = it }
                )
            }
        }
    }
}

@Composable
private fun SectionPill365(title: String, pillColor: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = TextWhite,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(pillColor)
                .padding(horizontal = 14.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun LeagueBlock365(
    header: MatchFeedListEntry.LeagueHeader,
    matches: List<LiveMatchItem>,
    remoteConfig: RemoteConfigData,
    tick: Int,
    isArabic: Boolean,
    isLiveSection: Boolean,
    onSelectMatch: (LiveMatchItem) -> Unit
) {
    val hdrName = if (isArabic) header.leagueNameAr else header.leagueNameEn

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Card365Bg)
            .border(1.dp, Card365Divider, RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Card365HeaderBg)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = hdrName,
                color = TextWhite,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                modifier = Modifier.weight(1f)
            )
            RemoteCrestBadge(
                crestUrl = header.leagueLogoUrl,
                fallbackLabel = hdrName,
                modifier = Modifier.size(22.dp),
                leagueCode = header.leagueCode
            )
        }

        matches.forEachIndexed { idx, match ->
            if (idx > 0) {
                HorizontalDivider(color = Card365Divider, thickness = 1.dp)
            }
            MatchRow365(
                match = match,
                remoteConfig = remoteConfig,
                tick = tick,
                isArabic = isArabic,
                isLiveSection = isLiveSection,
                onClick = { onSelectMatch(match) }
            )
        }
    }
}

@Composable
private fun MatchRow365(
    match: LiveMatchItem,
    remoteConfig: RemoteConfigData,
    tick: Int,
    isArabic: Boolean,
    isLiveSection: Boolean,
    onClick: () -> Unit
) {
    val statusBadge = remember(match, tick, isArabic) { buildMatchStatusBadge(match, isArabic) }
    val isLive = match.status == MatchFeedStatus.LIVE || match.status == MatchFeedStatus.HALFTIME || statusBadge.isLive
    val isFinished = match.status == MatchFeedStatus.FINISHED || statusBadge.label == "انتهت" || statusBadge.label == "FT"
    val showScore = isLive || isFinished

    val homeLbl = translateTeamName(match.homeTeamRaw ?: match.homeTeam, remoteConfig.teamOverrides, isArabic)
    val awayLbl = translateTeamName(match.awayTeamRaw ?: match.awayTeam, remoteConfig.teamOverrides, isArabic)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = if (isLiveSection) 14.dp else 11.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isLive) {
            Text(
                text = statusBadge.label,
                color = LiveRed,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                RemoteCrestBadge(
                    crestUrl = match.homeCrestUrl,
                    fallbackLabel = homeLbl,
                    modifier = Modifier.size(if (isLiveSection) 42.dp else 30.dp)
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = homeLbl,
                    color = TextWhite,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (isLiveSection) 13.sp else 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }

            Column(
                modifier = Modifier.padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (showScore) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "${match.homeScore ?: 0} - ${match.awayScore ?: 0}",
                            color = TextWhite,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (isLiveSection) 22.sp else 16.sp
                        )
                        if (isLive) {
                            Box(
                                modifier = Modifier
                                    .size(width = 8.dp, height = 12.dp)
                                    .clip(RoundedCornerShape(1.5.dp))
                                    .background(LiveRed)
                            )
                        }
                    }
                    if (!isLive && isFinished) {
                        Text(
                            text = statusBadge.label,
                            color = TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Text(
                        text = match.timeText,
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                RemoteCrestBadge(
                    crestUrl = match.awayCrestUrl,
                    fallbackLabel = awayLbl,
                    modifier = Modifier.size(if (isLiveSection) 42.dp else 30.dp)
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = awayLbl,
                    color = TextWhite,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (isLiveSection) 13.sp else 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun StandingsTabContent365(
    standingLeagues: List<LeagueOption>,
    selectedStandingLeague: LeagueOption,
    onSelectLeague: (LeagueOption) -> Unit,
    manualSportsData: ManualSportsData,
    remoteConfig: RemoteConfigData,
    standingsRows: List<StandingRowItem>,
    isLoadingStandings: Boolean,
    isArabic: Boolean,
    onSelectTeam: (StandingRowItem) -> Unit
) {
    val appTheme = LocalAppTheme.current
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
                    .background(if (selected) appTheme.accent else Card365Bg)
                    .border(1.dp, if (selected) appTheme.accent else Card365Divider, RoundedCornerShape(12.dp))
                    .clickable { onSelectLeague(league) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                RemoteCrestBadge(
                    crestUrl = resolveLeagueLogoUrl(league.code, manualSportsData.extraLeagues + remoteConfig.extraLeagues),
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
    Spacer(modifier = Modifier.height(10.dp))
    if (isLoadingStandings && standingsRows.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = appTheme.accent)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(standingsRows, key = { "${it.position}_${it.teamName}" }) { row ->
                val teamLbl = translateTeamName(row.rawTeamName ?: row.teamName, remoteConfig.teamOverrides, isArabic)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Card365Bg)
                        .border(1.dp, Card365Divider, RoundedCornerShape(12.dp))
                        .clickable { onSelectTeam(row) }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${row.position}", color = appTheme.accent, fontWeight = FontWeight.Bold, modifier = Modifier.width(24.dp))
                    RemoteCrestBadge(crestUrl = row.crestUrl, fallbackLabel = teamLbl, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(teamLbl, color = TextWhite, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text("${row.played}", color = TextMuted, fontSize = 11.sp, modifier = Modifier.width(26.dp), textAlign = TextAlign.Center)
                    Text("${row.goalDiff}", color = TextMuted, fontSize = 11.sp, modifier = Modifier.width(30.dp), textAlign = TextAlign.Center)
                    Text("${row.points}", color = appTheme.accent, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, modifier = Modifier.width(32.dp), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun ScorersTabContent365(
    scorerLeagues: List<LeagueOption>,
    selectedScorerLeague: LeagueOption,
    onSelectLeague: (LeagueOption) -> Unit,
    showAssistsMode: Boolean,
    onToggleAssists: (Boolean) -> Unit,
    remoteConfig: RemoteConfigData,
    scorersRows: List<ScorerRowItem>,
    assistersRows: List<ScorerRowItem>,
    isLoadingScorers: Boolean,
    isLoadingAssisters: Boolean,
    isArabic: Boolean,
    onSelectPlayer: (SelectedPlayerQuery) -> Unit
) {
    val appTheme = LocalAppTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        scorerLeagues.forEach { league ->
            val selected = league.code == selectedScorerLeague.code
            val labelTxt = if (isArabic) league.shortLabelAr else league.shortLabelEn
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) appTheme.accent else Card365Bg)
                    .border(1.dp, if (selected) appTheme.accent else Card365Divider, RoundedCornerShape(12.dp))
                    .clickable { onSelectLeague(league) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(labelTxt, color = if (selected) Color.White else TextMuted, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Card365Bg)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                .background(if (!showAssistsMode) appTheme.accent else Color.Transparent)
                .clickable { onToggleAssists(false) }.padding(vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) { Text(if (isArabic) "الهدافون" else "Top Scorers", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        Box(
            modifier = Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                .background(if (showAssistsMode) appTheme.accent else Color.Transparent)
                .clickable { onToggleAssists(true) }.padding(vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) { Text(if (isArabic) "الأسيست" else "Top Assists", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
    }
    Spacer(modifier = Modifier.height(8.dp))
    val activeList = if (showAssistsMode) assistersRows else scorersRows
    val activeLoading = if (showAssistsMode) isLoadingAssisters else isLoadingScorers
    if (activeLoading && activeList.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = appTheme.accent) }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(activeList, key = { "${it.rank}_${it.playerName}_${it.teamName}" }) { scorer ->
                val playerLbl = translatePlayerName(scorer.rawPlayerName ?: scorer.playerName, remoteConfig.playerOverrides, remoteConfig.teamOverrides, isArabic)
                val teamLbl = translateTeamName(scorer.rawTeamName ?: scorer.teamName, remoteConfig.teamOverrides, isArabic)
                val metricValue = if (showAssistsMode) scorer.assists else scorer.goals
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Card365Bg).border(1.dp, Card365Divider, RoundedCornerShape(12.dp))
                        .clickable { onSelectPlayer(SelectedPlayerQuery(scorer.playerId, scorer.rawPlayerName ?: scorer.playerName, scorer.rawTeamName ?: scorer.teamName, selectedScorerLeague.code)) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Text("${scorer.rank}", color = appTheme.accent, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(22.dp))
                        RemoteCrestBadge(crestUrl = scorer.teamCrestUrl, fallbackLabel = teamLbl, modifier = Modifier.size(22.dp))
                        Column {
                            Text(playerLbl, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(teamLbl, color = TextMuted, fontSize = 11.sp)
                        }
                    }
                    Text("$metricValue", color = appTheme.accent, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
            }
        }
    }
}
