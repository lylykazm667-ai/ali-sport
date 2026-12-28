package com.aliskazem.livetv

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

enum class DownloadStatus {
    QUEUED,
    RUNNING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class DownloadUiState(
    val id: String,
    val title: String,
    val progress: Int = 0,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val localUri: String? = null
)

object UnifiedDownloadHub {
    private const val CHANNEL_ID = "downloads_channel"
    private const val MIN_VALID_MEDIA_BYTES = 100_000L
    private const val HTTP_RANGE_NOT_SATISFIABLE = 416

    const val ACTION_TOGGLE_PAUSE = "com.aliskazem.livetv.ACTION_TOGGLE_PAUSE"
    const val ACTION_CANCEL = "com.aliskazem.livetv.ACTION_CANCEL"
    const val EXTRA_ITEM_ID = "extra_item_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_PROGRESS = "extra_progress"
    const val EXTRA_IS_PAUSED = "extra_is_paused"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val jobs = ConcurrentHashMap<String, Job>()
    private val pausedIds = ConcurrentHashMap.newKeySet<String>()
    private val cancelledIds = ConcurrentHashMap.newKeySet<String>()
    private val listListeners = ConcurrentHashMap<String, (List<DownloadedMediaItem>) -> Unit>()

    private val _states = MutableStateFlow(emptyMap<String, DownloadUiState>())
    val states = _states.asStateFlow()

    fun startOrResume(
        context: Context,
        item: DownloadedMediaItem,
        autoResume: Boolean = false,
        onListUpdated: ((List<DownloadedMediaItem>) -> Unit)? = null
    ) {
        val appCtx = context.applicationContext
        if (onListUpdated != null) {
            listListeners[item.id] = onListUpdated
        }

        val existingFile = resolveLocalFile(item.localUri)
            ?: targetFileFor(appCtx, item.id).takeIf { it.exists() }
        if (existingFile != null && isValidMediaFile(existingFile)) {
            val updatedList = syncCompletedItemInStore(appCtx, item, existingFile)
            updateState(
                id = item.id,
                title = item.title,
                progress = 100,
                status = DownloadStatus.COMPLETED,
                localUri = existingFile.absolutePath
            )
            notifyListUpdated(item.id, updatedList)
            return
        }

        if (jobs[item.id]?.isActive == true) return

        pausedIds.remove(item.id)
        cancelledIds.remove(item.id)
        ensureChannel(appCtx)

        val initialProgress = (_states.value[item.id]?.progress ?: 0).coerceIn(0, 99)
        startForegroundHubService(
            context = appCtx,
            itemId = item.id,
            title = item.title,
            progress = initialProgress,
            isPaused = false
        )

        updateState(
            id = item.id,
            title = item.title,
            progress = initialProgress,
            status = DownloadStatus.RUNNING,
            localUri = null
        )
        pushNotification(appCtx, item.id, item.title, progress = initialProgress, isPaused = false)

        val job = scope.launch {
            var completedFile: File? = null
            val ok = try {
                runEngine(
                    context = appCtx,
                    item = item,
                    shouldStop = { pausedIds.contains(item.id) || cancelledIds.contains(item.id) },
                    onProgress = { pct ->
                        if (!pausedIds.contains(item.id) && !cancelledIds.contains(item.id)) {
                            updateState(item.id, item.title, pct, DownloadStatus.RUNNING, null)
                            pushNotification(appCtx, item.id, item.title, progress = pct, isPaused = false)
                        }
                    },
                    onFileReady = { file -> completedFile = file }
                )
            } catch (ce: CancellationException) {
                if (cancelledIds.contains(item.id)) {
                    cleanupTempArtifacts(appCtx, item.id)
                }
                throw ce
            } finally {
                jobs.remove(item.id)
            }

            when {
                cancelledIds.contains(item.id) -> {
                    cleanupTempArtifacts(appCtx, item.id)
                    removeFromStates(item.id)
                    cancelNotification(appCtx, item.id)
                }

                pausedIds.contains(item.id) -> {
                    val curPct = _states.value[item.id]?.progress ?: 0
                    updateState(item.id, item.title, curPct, DownloadStatus.PAUSED, null)
                    pushNotification(appCtx, item.id, item.title, progress = curPct, isPaused = true)
                }

                ok -> {
                    val latestList = AppSettingsStore.loadDownloads(appCtx)
                    val savedItem = latestList.firstOrNull { it.id == item.id }
                    val validFile = resolveLocalFile(savedItem?.localUri)?.takeIf { isValidMediaFile(it) }
                        ?: completedFile?.takeIf { isValidMediaFile(it) }
                        ?: targetFileFor(appCtx, item.id).takeIf { isValidMediaFile(it) }

                    if (validFile != null) {
                        val updatedList = syncCompletedItemInStore(appCtx, savedItem ?: item, validFile)
                        cleanupHlsCacheDir(appCtx, item.id)
                        updateState(
                            id = item.id,
                            title = item.title,
                            progress = 100,
                            status = DownloadStatus.COMPLETED,
                            localUri = validFile.absolutePath
                        )
                        notifyListUpdated(item.id, updatedList)
                        showCompletedNotification(appCtx, item)
                    } else {
                        cleanupTargetFile(appCtx, item.id)
                        updateState(item.id, item.title, 0, DownloadStatus.FAILED, null)
                        pushNotification(appCtx, item.id, item.title, progress = 0, isPaused = true)
                    }
                }

                else -> {
                    val curPct = _states.value[item.id]?.progress ?: 0
                    updateState(item.id, item.title, curPct, DownloadStatus.FAILED, null)
                    pushNotification(appCtx, item.id, item.title, progress = curPct, isPaused = true)
                }
            }

            if (jobs.isEmpty() && !autoResume) {
                stopHubService(appCtx)
            }
        }

        jobs[item.id] = job
    }

    fun togglePause(context: Context, itemId: String) {
        val appCtx = context.applicationContext
        val current: DownloadUiState = _states.value[itemId] ?: return
        val savedItem = AppSettingsStore.loadDownloads(appCtx).firstOrNull { it.id == itemId } ?: return

        when (current.status) {
            DownloadStatus.RUNNING, DownloadStatus.QUEUED -> {
                pausedIds.add(itemId)
                jobs[itemId]?.cancel()
                updateState(itemId, current.title, current.progress, DownloadStatus.PAUSED, null)
                pushNotification(appCtx, itemId, current.title, progress = current.progress, isPaused = true)
            }

            DownloadStatus.PAUSED, DownloadStatus.FAILED -> {
                startOrResume(appCtx, savedItem, autoResume = false)
            }

            else -> Unit
        }
    }

    fun cancel(context: Context, itemId: String) {
        val appCtx = context.applicationContext
        cancelledIds.add(itemId)
        pausedIds.remove(itemId)
        jobs.remove(itemId)?.cancel()

        cleanupTempArtifacts(appCtx, itemId)
        removeFromStates(itemId)
        cancelNotification(appCtx, itemId)

        val remaining = AppSettingsStore.loadDownloads(appCtx).filterNot { it.id == itemId }
        AppSettingsStore.saveDownloads(appCtx, remaining)
        notifyListUpdated(itemId, remaining)
        listListeners.remove(itemId)

        if (jobs.isEmpty()) {
            stopHubService(appCtx)
        }
    }

    fun deleteDownload(context: Context, id: String, localUri: String?) {
        val appCtx = context.applicationContext
        cancel(appCtx, id)
        cleanupTargetFile(appCtx, id)
        resolveLocalFile(localUri)?.let { file ->
            runCatching { if (file.exists()) file.delete() }
        }
    }

    private fun syncCompletedItemInStore(
        context: Context,
        item: DownloadedMediaItem,
        validFile: File
    ): List<DownloadedMediaItem> {
        val current = AppSettingsStore.loadDownloads(context)
        val base = current.firstOrNull { it.id == item.id } ?: item
        val updatedEntry = base.copy(
            localUri = validFile.absolutePath,
            downloadId = -1L
        )
        val newList = listOf(updatedEntry) + current.filterNot { it.id == item.id }
        if (
            base.localUri != validFile.absolutePath ||
            base.downloadId != -1L ||
            current.none { it.id == item.id }
        ) {
            AppSettingsStore.saveDownloads(context, newList)
        }
        return newList
    }

    private suspend fun runEngine(
        context: Context,
        item: DownloadedMediaItem,
        shouldStop: () -> Boolean,
        onProgress: (Int) -> Unit,
        onFileReady: (File) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        val trimmedUrl = item.url.trim()
        if (
            trimmedUrl.isBlank() ||
            (!trimmedUrl.startsWith("http://", ignoreCase = true) &&
                !trimmedUrl.startsWith("https://", ignoreCase = true))
        ) {
            return@withContext false
        }

        val dir = File(context.filesDir, "offline_media").apply { mkdirs() }
        if (!dir.exists()) return@withContext false

        val targetFile = targetFileFor(context, item.id)
        val partFile = partFileFor(context, item.id)

        val savedOk = if (isHlsPlaylistUrl(trimmedUrl)) {
            downloadHlsResumable(
                context = context,
                id = item.id,
                url = trimmedUrl,
                targetFile = targetFile,
                partFile = partFile,
                shouldStop = shouldStop,
                onProgress = onProgress
            )
        } else {
            downloadDirectResumable(
                url = trimmedUrl,
                targetFile = targetFile,
                partFile = partFile,
                shouldStop = shouldStop,
                onProgress = onProgress
            )
        }

        if (!savedOk || shouldStop() || !isValidMediaFile(targetFile)) {
            if (cancelledIds.contains(item.id)) {
                cleanupTempArtifacts(context, item.id)
            }
            return@withContext false
        }

        onFileReady(targetFile)
        syncCompletedItemInStore(context, item, targetFile)
        true
    }

    private suspend fun downloadDirectResumable(
        url: String,
        targetFile: File,
        partFile: File,
        shouldStop: () -> Boolean,
        onProgress: (Int) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        val existingBytes = if (partFile.exists()) partFile.length() else 0L
        var conn: HttpURLConnection? = null

        try {
            conn = openConnection(url, existingBytes)
            var code = conn.responseCode
            if (code == HTTP_RANGE_NOT_SATISFIABLE && existingBytes > 0L) {
                partFile.delete()
                conn.disconnect()
                conn = openConnection(url, 0L)
                code = conn.responseCode
            }

            if (code !in 200..299) return@withContext false

            val contentType = conn.contentType?.lowercase().orEmpty()
            if (
                contentType.contains("text/html") ||
                contentType.contains("application/xhtml") ||
                contentType.contains("application/json") ||
                contentType.contains("mpegurl")
            ) {
                return@withContext false
            }

            val append = (code == HttpURLConnection.HTTP_PARTIAL && existingBytes > 0L)
            val effectiveExisting = if (append) existingBytes else 0L
            val contentLen = conn.contentLengthLong.takeIf { it > 0L } ?: -1L
            val totalBytes = if (contentLen > 0L) effectiveExisting + contentLen else -1L

            var downloaded = effectiveExisting
            var lastPct = if (totalBytes > 0L) {
                ((downloaded * 100L) / totalBytes).toInt().coerceIn(1, 99)
            } else {
                1
            }
            onProgress(lastPct)

            conn.inputStream.use { input ->
                FileOutputStream(partFile, append).use { out ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        if (shouldStop()) return@withContext false
                        val read = input.read(buffer)
                        if (read == -1) break
                        out.write(buffer, 0, read)
                        downloaded += read

                        val pct = if (totalBytes > 0L) {
                            ((downloaded * 100L) / totalBytes).toInt().coerceIn(1, 99)
                        } else {
                            (lastPct + 2).coerceIn(1, 95)
                        }
                        if (pct != lastPct) {
                            lastPct = pct
                            onProgress(pct)
                        }
                    }
                    out.flush()
                }
            }

            if (shouldStop()) return@withContext false
            if (!isValidMediaFile(partFile)) {
                partFile.delete()
                return@withContext false
            }

            val stagingFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
            if (stagingFile.exists()) stagingFile.delete()
            if (!partFile.renameTo(stagingFile)) {
                partFile.copyTo(stagingFile, overwrite = true)
                partFile.delete()
            }
            if (!isValidMediaFile(stagingFile)) {
                stagingFile.delete()
                return@withContext false
            }

            if (targetFile.exists()) targetFile.delete()
            if (!stagingFile.renameTo(targetFile) || !isValidMediaFile(targetFile)) {
                stagingFile.delete()
                targetFile.delete()
                return@withContext false
            }
            true
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            false
        } finally {
            conn?.disconnect()
        }
    }

    private fun isHlsPlaylistUrl(url: String): Boolean =
        url.substringBefore('?').endsWith(".m3u8", ignoreCase = true)

    private suspend fun downloadHlsResumable(
        context: Context,
        id: String,
        url: String,
        targetFile: File,
        partFile: File,
        shouldStop: () -> Boolean,
        onProgress: (Int) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val rootPlaylist = fetchText(url) ?: return@withContext false
            val baseUri = URL(url)

            val variantUrl = if (rootPlaylist.contains("#EXT-X-STREAM-INF")) {
                var bestBandwidth = -1L
                var bestUri: String? = null
                val lines = rootPlaylist.lines()
                for (i in lines.indices) {
                    val line = lines[i].trim()
                    if (line.startsWith("#EXT-X-STREAM-INF")) {
                        val bw = Regex("""BANDWIDTH=(\d+)""").find(line)
                            ?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
                        val next = lines.getOrNull(i + 1)?.trim().orEmpty()
                        if (next.isNotEmpty() && !next.startsWith("#") && bw >= bestBandwidth) {
                            bestBandwidth = bw
                            bestUri = next
                        }
                    }
                }
                bestUri?.let { URL(baseUri, it).toString() } ?: return@withContext false
            } else {
                url
            }

            val mediaPlaylist = if (variantUrl == url) {
                rootPlaylist
            } else {
                fetchText(variantUrl) ?: return@withContext false
            }

            if (mediaPlaylist.contains("#EXT-X-KEY") && !mediaPlaylist.contains("METHOD=NONE")) {
                return@withContext false
            }

            val mediaBase = URL(variantUrl)
            val initSegmentUrl = Regex("""#EXT-X-MAP:[^>]*URI="([^"]+)"""")
                .find(mediaPlaylist)
                ?.groupValues?.getOrNull(1)
                ?.let { URL(mediaBase, it).toString() }

            val segments = buildList {
                if (initSegmentUrl != null) add(initSegmentUrl)
                mediaPlaylist.lines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() && !it.startsWith("#") }
                    .mapTo(this) { URL(mediaBase, it).toString() }
            }

            if (segments.isEmpty()) return@withContext false

            val cacheDir = hlsCacheDirFor(context, id).apply { mkdirs() }
            val segmentFiles = segments.mapIndexed { index, _ ->
                File(cacheDir, "seg_${index.toString().padStart(5, '0')}.bin")
            }

            var completedCount = segmentFiles.count { it.exists() && it.length() > 0L }
            onProgress(((completedCount * 95L) / segments.size).toInt().coerceIn(1, 95))

            segments.forEachIndexed { index, segUrl ->
                if (shouldStop()) return@withContext false
                val segFile = segmentFiles[index]
                if (segFile.exists() && segFile.length() > 0L) {
                    return@forEachIndexed
                }

                val tmpSeg = File(cacheDir, "${segFile.name}.tmp")
                var conn: HttpURLConnection? = null
                try {
                    conn = openConnection(segUrl, 0L)
                    if (conn.responseCode !in 200..299) return@withContext false
                    conn.inputStream.use { input ->
                        FileOutputStream(tmpSeg, false).use { out ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                if (shouldStop()) return@withContext false
                                val read = input.read(buffer)
                                if (read == -1) break
                                out.write(buffer, 0, read)
                            }
                            out.flush()
                        }
                    }
                    if (!tmpSeg.exists() || tmpSeg.length() == 0L) return@withContext false
                    if (segFile.exists()) segFile.delete()
                    if (!tmpSeg.renameTo(segFile)) return@withContext false
                } finally {
                    tmpSeg.delete()
                    conn?.disconnect()
                }

                completedCount++
                val pct = ((completedCount * 95L) / segments.size).toInt().coerceIn(1, 95)
                onProgress(pct)
            }

            if (shouldStop()) return@withContext false
            if (partFile.exists()) partFile.delete()

            FileOutputStream(partFile, false).use { out ->
                val buffer = ByteArray(16 * 1024)
                segmentFiles.forEach { segFile ->
                    if (shouldStop()) return@withContext false
                    FileInputStream(segFile).use { input ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            out.write(buffer, 0, read)
                        }
                    }
                }
                out.flush()
            }

            onProgress(99)

            if (!isValidMediaFile(partFile)) {
                partFile.delete()
                return@withContext false
            }

            val stagingFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
            if (stagingFile.exists()) stagingFile.delete()
            if (!partFile.renameTo(stagingFile)) {
                partFile.copyTo(stagingFile, overwrite = true)
                partFile.delete()
            }
            if (!isValidMediaFile(stagingFile)) {
                stagingFile.delete()
                return@withContext false
            }

            if (targetFile.exists()) targetFile.delete()
            if (!stagingFile.renameTo(targetFile) || !isValidMediaFile(targetFile)) {
                stagingFile.delete()
                targetFile.delete()
                return@withContext false
            }
            true
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            false
        }
    }

    private fun openConnection(url: String, rangeStart: Long): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Mozilla/5.0")
            if (rangeStart > 0L) {
                setRequestProperty("Range", "bytes=$rangeStart-")
            }
        }

    private fun fetchText(targetUrl: String): String? {
        val conn = openConnection(targetUrl, 0L)
        return try {
            if (conn.responseCode !in 200..299) null
            else conn.inputStream.bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    internal fun isValidMediaFile(file: File): Boolean {
        if (!file.exists() || !file.isFile || file.length() < MIN_VALID_MEDIA_BYTES) return false
        return runCatching {
            FileInputStream(file).use { input ->
                val header = ByteArray(64)
                val read = input.read(header)
                if (read <= 0) return@use false
                val textPrefix = String(header, 0, read, Charsets.UTF_8).trimStart()
                !textPrefix.startsWith("<!DOCTYPE", ignoreCase = true) &&
                    !textPrefix.startsWith("<html", ignoreCase = true) &&
                    !textPrefix.startsWith("#EXTM3U") &&
                    !textPrefix.startsWith("{") &&
                    !textPrefix.startsWith("[")
            }
        }.getOrDefault(false)
    }

    private fun resolveLocalFile(uriOrPath: String?): File? {
        if (uriOrPath.isNullOrBlank()) return null
        return runCatching {
            val path = when {
                uriOrPath.startsWith("file://", ignoreCase = true) -> Uri.parse(uriOrPath).path
                !uriOrPath.contains("://") -> uriOrPath
                else -> null
            }
            path?.let(::File)
        }.getOrNull()
    }

    private fun safeId(id: String): String = id.replace(Regex("[^A-Za-z0-9_-]"), "_")

    private fun targetFileFor(context: Context, id: String): File =
        File(File(context.filesDir, "offline_media"), "${safeId(id)}.mp4")

    private fun partFileFor(context: Context, id: String): File =
        File(File(context.filesDir, "offline_media"), "${safeId(id)}.mp4.part")

    private fun hlsCacheDirFor(context: Context, id: String): File =
        File(File(context.filesDir, "offline_media"), "${safeId(id)}_hls")

    private fun cleanupHlsCacheDir(context: Context, id: String) {
        val dir = hlsCacheDirFor(context, id)
        if (dir.exists()) dir.deleteRecursively()
    }

    private fun cleanupTempArtifacts(context: Context, id: String) {
        val part = partFileFor(context, id)
        if (part.exists()) part.delete()
        val tmp = File(targetFileFor(context, id).parentFile, "${targetFileFor(context, id).name}.tmp")
        if (tmp.exists()) tmp.delete()
        cleanupHlsCacheDir(context, id)
    }

    private fun cleanupTargetFile(context: Context, id: String) {
        val target = targetFileFor(context, id)
        if (target.exists()) target.delete()
    }

    private fun updateState(
        id: String,
        title: String,
        progress: Int,
        status: DownloadStatus,
        localUri: String?
    ) {
        val next = _states.value.toMutableMap()
        next[id] = DownloadUiState(id, title, progress, status, localUri)
        _states.value = next
    }

    private fun removeFromStates(id: String) {
        val next = _states.value.toMutableMap()
        next.remove(id)
        _states.value = next
    }

    private fun notifyListUpdated(id: String, list: List<DownloadedMediaItem>) {
        listListeners[id]?.let { cb ->
            mainScope.launch { cb(list) }
        }
    }

    internal fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                val isAr = AppSettingsStore.isArabic(context)
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    if (isAr) "تنزيلات الوسائط" else "Media Downloads",
                    NotificationManager.IMPORTANCE_LOW
                )
                mgr.createNotificationChannel(channel)
            }
        }
    }

    private fun canPostNotifications(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun startForegroundHubService(
        context: Context,
        itemId: String,
        title: String,
        progress: Int,
        isPaused: Boolean
    ) {
        val intent = Intent(context, DownloadForegroundService::class.java).apply {
            putExtra(EXTRA_ITEM_ID, itemId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_PROGRESS, progress)
            putExtra(EXTRA_IS_PAUSED, isPaused)
        }
        ContextCompat.startForegroundService(context, intent)
    }

    private fun stopHubService(context: Context) {
        context.stopService(Intent(context, DownloadForegroundService::class.java))
    }

    internal fun notifIdFor(id: String): Int = 10_000 + (id.hashCode() and 0x7FFF)

    internal fun buildProgressNotification(
        context: Context,
        itemId: String,
        title: String,
        progress: Int,
        isPaused: Boolean
    ): Notification {
        ensureChannel(context)
        val isAr = AppSettingsStore.isArabic(context)
        val notifId = notifIdFor(itemId)
        val baseCode = notifId * 10

        val toggleIntent = Intent(context, DownloadActionReceiver::class.java).apply {
            action = ACTION_TOGGLE_PAUSE
            putExtra(EXTRA_ITEM_ID, itemId)
        }
        val togglePending = PendingIntent.getBroadcast(
            context,
            baseCode + 1,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = Intent(context, DownloadActionReceiver::class.java).apply {
            action = ACTION_CANCEL
            putExtra(EXTRA_ITEM_ID, itemId)
        }
        val cancelPending = PendingIntent.getBroadcast(
            context,
            baseCode + 2,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val statusText = if (isPaused) {
            if (isAr) "متوقف مؤقتاً ($progress%)" else "Paused ($progress%)"
        } else {
            if (isAr) "جاري التنزيل ($progress%)" else "Downloading ($progress%)"
        }

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.img_1793667103213)
            .setContentTitle(title)
            .setContentText(statusText)
            .setProgress(100, progress, progress <= 0 && !isPaused)
            .setOngoing(!isPaused)
            .setOnlyAlertOnce(true)
            .addAction(
                0,
                if (isPaused) (if (isAr) "استئناف" else "Resume") else (if (isAr) "إيقاف" else "Pause"),
                togglePending
            )
            .addAction(0, if (isAr) "إلغاء" else "Cancel", cancelPending)
            .build()
    }

    private fun pushNotification(
        context: Context,
        itemId: String,
        title: String,
        progress: Int,
        isPaused: Boolean
    ) {
        if (!canPostNotifications(context)) return
        val notif = buildProgressNotification(
            context = context,
            itemId = itemId,
            title = title,
            progress = progress,
            isPaused = isPaused
        )
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        mgr.notify(notifIdFor(itemId), notif)
    }

    private fun showCompletedNotification(context: Context, item: DownloadedMediaItem) {
        if (!canPostNotifications(context)) return
        ensureChannel(context)
        val isAr = AppSettingsStore.isArabic(context)
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.img_1793667103213)
            .setContentTitle(item.title)
            .setContentText(if (isAr) "اكتمل التنزيل" else "Download complete")
            .setProgress(0, 0, false)
            .setOngoing(false)
            .setAutoCancel(true)
            .build()

        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        mgr.notify(notifIdFor(item.id), notif)
    }

    private fun cancelNotification(context: Context, id: String) {
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        mgr.cancel(notifIdFor(id))
    }
}

class DownloadForegroundService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val itemId = intent?.getStringExtra(UnifiedDownloadHub.EXTRA_ITEM_ID).orEmpty()
        val title = intent?.getStringExtra(UnifiedDownloadHub.EXTRA_TITLE).orEmpty().ifBlank { "Downloads" }
        val progress = intent?.getIntExtra(UnifiedDownloadHub.EXTRA_PROGRESS, 0) ?: 0
        val isPaused = intent?.getBooleanExtra(UnifiedDownloadHub.EXTRA_IS_PAUSED, false) ?: false

        val notifId = if (itemId.isNotBlank()) UnifiedDownloadHub.notifIdFor(itemId) else 10_000
        val notif = UnifiedDownloadHub.buildProgressNotification(
            context = this,
            itemId = itemId.ifBlank { "default" },
            title = title,
            progress = progress,
            isPaused = isPaused
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(notifId, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(notifId, notif)
        }
        return START_NOT_STICKY
    }
}

class DownloadActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(UnifiedDownloadHub.EXTRA_ITEM_ID).orEmpty()
        if (id.isBlank()) return
        when (intent.action) {
            UnifiedDownloadHub.ACTION_TOGGLE_PAUSE -> UnifiedDownloadHub.togglePause(context, id)
            UnifiedDownloadHub.ACTION_CANCEL -> UnifiedDownloadHub.cancel(context, id)
        }
    }
}
