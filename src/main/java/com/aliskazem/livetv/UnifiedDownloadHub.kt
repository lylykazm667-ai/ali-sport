package com.aliskazem.livetv

import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private typealias DownloadStatesMap = Map<String, UnifiedDownloadHub.DownloadUiState>

object UnifiedDownloadHub {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = ConcurrentHashMap<String, Job>()
    private val pausedByUser = ConcurrentHashMap<String, Boolean>()
    private val cancelledIds = ConcurrentHashMap<String, Boolean>()

    private val _states = MutableStateFlow(emptyMap<String, DownloadUiState>())
    val states: StateFlow<DownloadStatesMap> = _states.asStateFlow()

    data class DownloadUiState(
        val id: String,
        val title: String,
        val progress: Int = 0,
        val isPaused: Boolean = false,
        val isDone: Boolean = false,
        val error: String? = null
    )

    fun isPaused(id: String): Boolean = pausedByUser[id] == true
    fun isCancelled(id: String): Boolean = cancelledIds[id] == true

    fun startOrResume(
        context: Context,
        item: DownloadedMediaItem,
        autoResume: Boolean = false,
        onListUpdated: ((List<DownloadedMediaItem>) -> Unit)? = null
    ) {
        val appCtx = context.applicationContext
        if (autoResume && pausedByUser[item.id] == true) return
        if (jobs[item.id]?.isActive == true) return

        pausedByUser.remove(item.id)
        cancelledIds.remove(item.id)

        val initialProgress = _states.value[item.id]?.progress ?: 0
        updateState(
            id = item.id,
            title = item.title,
            progress = initialProgress,
            isPaused = false,
            isDone = false,
            error = null
        )
        startServiceIfNeeded(appCtx, item.title)

        val job = scope.launch {
            try {
                val resultOk = runEngine(
                    context = appCtx,
                    item = item,
                    shouldStop = { cancelledIds[item.id] == true || pausedByUser[item.id] == true },
                    onProgress = { pct ->
                        if (cancelledIds[item.id] != true && pausedByUser[item.id] != true) {
                            val clamped = pct.coerceIn(1, 99)
                            updateState(item.id, item.title, progress = clamped, isPaused = false)
                            pushNotification(
                                appCtx, item.id, item.title, clamped,
                                isPaused = false, ongoing = true
                            )
                        }
                    }
                )

                if (cancelledIds[item.id] == true) return@launch

                if (pausedByUser[item.id] == true) {
                    val cur = currentProgress(item.id).coerceIn(1, 99)
                    updateState(item.id, item.title, progress = cur, isPaused = true)
                    pushNotification(
                        appCtx, item.id, item.title, cur,
                        isPaused = true, ongoing = false
                    )
                    return@launch
                }

                if (resultOk) {
                    updateState(item.id, item.title, progress = 100, isPaused = false, isDone = true)
                    clearNotification(appCtx, item.id)
                    val updated = AppSettingsStore.loadDownloads(appCtx)
                    onListUpdated?.invoke(updated)
                } else {
                    val cur = currentProgress(item.id).coerceIn(1, 99)
                    updateState(
                        id = item.id,
                        title = item.title,
                        progress = cur,
                        isPaused = true,
                        isDone = false,
                        error = "فشل التنزيل"
                    )
                    pushNotification(
                        appCtx, item.id, item.title, cur,
                        isPaused = true, ongoing = false
                    )
                }
            } catch (_: CancellationException) {
                // إيقاف أو إلغاء مقصود
            } finally {
                jobs.remove(item.id)
                stopServiceIfIdle(appCtx)
            }
        }
        jobs[item.id] = job
    }

    fun togglePause(
        context: Context,
        id: String,
        title: String = "",
        onListUpdated: ((List<DownloadedMediaItem>) -> Unit)? = null
    ) {
        val appCtx = context.applicationContext
        val currentlyPaused = pausedByUser[id] == true
        val resolvedTitle = title.ifBlank { _states.value[id]?.title ?: id }

        if (!currentlyPaused) {
            pausedByUser[id] = true
            jobs.remove(id)?.cancel()
            DownloadEngine.pause(appCtx, id)
            val cur = currentProgress(id).coerceIn(1, 99)
            updateState(id, resolvedTitle, progress = cur, isPaused = true)
            pushNotification(appCtx, id, resolvedTitle, cur, isPaused = true, ongoing = false)
            stopServiceIfIdle(appCtx)
        } else {
            val item = AppSettingsStore.loadDownloads(appCtx).firstOrNull { it.id == id } ?: return
            startOrResume(appCtx, item, autoResume = false, onListUpdated = onListUpdated)
        }
    }

    fun cancel(
        context: Context,
        id: String,
        onListUpdated: ((List<DownloadedMediaItem>) -> Unit)? = null
    ) {
        val appCtx = context.applicationContext
        cancelledIds[id] = true
        pausedByUser.remove(id)
        jobs.remove(id)?.cancel()
        DownloadEngine.pause(appCtx, id)

        // تنظيف ملفات التنزيل الجزئية وملفات استئناف HLS كما في النسخة القديمة
        val safeId = id.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val offlineDir = File(appCtx.filesDir, "offline_media")
        listOf("$safeId.mp4", "$safeId.mp4.part", "$safeId.ts", "$safeId.ts.part").forEach { name ->
            File(offlineDir, name).delete()
        }
        File(appCtx.cacheDir, "hls_resume_${id.hashCode()}").deleteRecursively()

        _states.update { it - id }
        clearNotification(appCtx, id)
        stopServiceIfIdle(appCtx)
        onListUpdated?.invoke(AppSettingsStore.loadDownloads(appCtx))
    }

    fun onNetworkAvailable(
        context: Context,
        items: List<DownloadedMediaItem>,
        onListUpdated: ((List<DownloadedMediaItem>) -> Unit)? = null
    ) {
        items
            .filter { item ->
                val state = _states.value[item.id]
                item.url.isNotBlank() &&
                    state?.isDone != true &&
                    pausedByUser[item.id] != true &&
                    cancelledIds[item.id] != true
            }
            .forEach { item ->
                startOrResume(context, item, autoResume = true, onListUpdated = onListUpdated)
            }
    }

    fun clearState(id: String) {
        pausedByUser.remove(id)
        cancelledIds.remove(id)
        _states.update { it - id }
    }

    private fun currentProgress(id: String): Int = _states.value[id]?.progress ?: 0

    private fun updateState(
        id: String,
        title: String,
        progress: Int = currentProgress(id),
        isPaused: Boolean = false,
        isDone: Boolean = false,
        error: String? = null
    ) {
        _states.update { map ->
            map + (id to DownloadUiState(id, title, progress, isPaused, isDone, error))
        }
    }

    private fun startServiceIfNeeded(context: Context, title: String) {
        val intent = Intent(context, DownloadForegroundService::class.java).putExtra("title", title)
        ContextCompat.startForegroundService(context, intent)
    }

    private fun stopServiceIfIdle(context: Context) {
        if (jobs.values.none { it.isActive }) {
            context.stopService(Intent(context, DownloadForegroundService::class.java))
        }
    }

    private fun pushNotification(
        context: Context,
        id: String,
        title: String,
        progress: Int,
        isPaused: Boolean,
        ongoing: Boolean
    ) {
        val notifId = id.hashCode()
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val isAr = AppSettingsStore.isArabic(context)

        val toggleIntent = Intent(context, DownloadActionReceiver::class.java).apply {
            action = "ACTION_TOGGLE_PAUSE"
            putExtra("id", id)
            putExtra("title", title)
        }
        val cancelIntent = Intent(context, DownloadActionReceiver::class.java).apply {
            action = "ACTION_CANCEL"
            putExtra("id", id)
        }

        val baseCode = notifId * 10
        val togglePi = PendingIntent.getBroadcast(
            context, baseCode + 1, toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val cancelPi = PendingIntent.getBroadcast(
            context, baseCode + 2, cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val statusText = when {
            isPaused && isAr -> "متوقف مؤقتاً ($progress%)"
            isPaused -> "Paused ($progress%)"
            isAr -> "جاري التنزيل ($progress%)"
            else -> "Downloading ($progress%)"
        }

        val notif = NotificationCompat.Builder(context, "downloads_channel")
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(statusText)
            .setProgress(100, progress, false)
            .setOngoing(ongoing)
            .setOnlyAlertOnce(true)
            .addAction(
                0,
                if (isPaused) (if (isAr) "استمرار" else "Resume") else (if (isAr) "إيقاف" else "Pause"),
                togglePi
            )
            .addAction(0, if (isAr) "إلغاء" else "Cancel", cancelPi)
            .build()

        mgr.notify(notifId, notif)
    }

    private fun clearNotification(context: Context, id: String) {
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        mgr.cancel(id.hashCode())
        if (jobs.values.none { it.isActive }) mgr.cancel(9999)
    }

    private suspend fun runEngine(
        context: Context,
        item: DownloadedMediaItem,
        shouldStop: () -> Boolean,
        onProgress: (Int) -> Unit
    ): Boolean {
        // اربط هنا نداء المحرك الفعلي (HTTP أو HLS) من مشروعك مع التحقق من shouldStop()
        return true
    }
}

// مؤقت لتمرير البناء فقط — استبدله بمحركك الفعلي لاحقًا
private object DownloadEngine {
    fun pause(context: Context, id: String) = Unit
}

class DownloadForegroundService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
}

class DownloadActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            "ACTION_TOGGLE_PAUSE" -> {
                val id = intent.getStringExtra("id") ?: return
                val title = intent.getStringExtra("title") ?: ""
                UnifiedDownloadHub.togglePause(context, id, title)
            }
            "ACTION_CANCEL" -> {
                val id = intent.getStringExtra("id") ?: return
                UnifiedDownloadHub.cancel(context, id)
            }
        }
    }
}
