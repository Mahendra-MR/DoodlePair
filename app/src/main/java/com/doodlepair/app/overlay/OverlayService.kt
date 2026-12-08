package com.doodlepair.app.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.doodlepair.app.R
import com.doodlepair.app.analytics.AnalyticsEvent
import com.doodlepair.app.analytics.DrawSource
import com.doodlepair.app.appContainer
import com.doodlepair.app.data.model.NormalizedPoint
import com.doodlepair.app.data.model.PenStyle
import com.doodlepair.app.data.model.ShortcutOption
import com.doodlepair.app.data.model.ShortcutSettings
import com.doodlepair.app.shortcut.DrawShortcutActivity
import com.doodlepair.app.ui.MainActivity
import com.doodlepair.app.ui.textnote.TextNoteActivity
import com.doodlepair.app.util.runSuspendCatching
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** Keeps the floating pen on screen and turns drawing actions into canvas changes. */
class OverlayService : LifecycleService(), OverlayWindowController.Listener {

    private val canvasRepository by lazy { appContainer.canvasRepository }
    private val userPreferencesRepository by lazy { appContainer.userPreferencesRepository }
    private val analytics by lazy { appContainer.analytics }
    private val crashReporter by lazy { appContainer.crashReporter }

    private lateinit var windowController: OverlayWindowController
    private var canvasJob: Job? = null
    private var penColor = PenStyle.defaultColor
    private var penWidth = PenStyle.defaultWidth
    private var sessionStrokeCount = 0
    private var shortcutSettings = ShortcutSettings()

    /** The stroke being drawn right now, or null between strokes; streamed to the partner. */
    private val liveStroke = MutableStateFlow<List<NormalizedPoint>?>(null)

    override fun onCreate() {
        super.onCreate()
        // Android requires startForeground soon after startForegroundService, even if we stop.
        startInForeground()
        _isRunning.value = true

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        windowController = OverlayWindowController(this, this)
        observePenStyle()
        observeShortcutSettings()
        streamLiveStroke()
        analytics.log(AnalyticsEvent.FloatingPenStarted)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_STOP -> stopSelf()
            ACTION_TOGGLE -> toggleDrawing(DrawSource.fromValue(intent.getStringExtra(EXTRA_SOURCE)))
        }
        return START_STICKY
    }

    override fun onDestroy() {
        if (::windowController.isInitialized) {
            windowController.release()
            analytics.log(AnalyticsEvent.FloatingPenStopped)
        }
        _isRunning.value = false
        _isDrawing.value = false
        super.onDestroy()
    }

    override fun onDrawingModeChanged(isDrawing: Boolean) {
        _isDrawing.value = isDrawing
        updateNotification(isDrawing)
        canvasJob?.cancel()
        canvasJob = if (isDrawing) observeCanvas() else null
        if (isDrawing) {
            sessionStrokeCount = 0
        } else {
            liveStroke.value = null
            analytics.log(AnalyticsEvent.DrawingSessionEnded(sessionStrokeCount))
        }
    }

    override fun onPenButtonTapped() {
        analytics.log(AnalyticsEvent.DrawingOpened(DrawSource.PenButton))
    }

    override fun onStrokeProgress(points: List<NormalizedPoint>) {
        liveStroke.value = points
    }

    override fun onStrokeFinished(points: List<NormalizedPoint>) {
        liveStroke.value = null
        val color = penColor
        val width = penWidth
        sessionStrokeCount++
        launchCatching("send stroke", onFailure = { analytics.log(AnalyticsEvent.StrokeSendFailed) }) {
            canvasRepository.addStroke(color, width, points)
        }
    }

    override fun onErase(strokeIds: Set<String>, noteIds: Set<String>) {
        analytics.log(AnalyticsEvent.ItemsErased(strokeIds.size + noteIds.size))
        launchCatching("erase") { canvasRepository.eraseItems(strokeIds, noteIds) }
    }

    override fun onUndo() {
        launchCatching("undo") {
            val undone = canvasRepository.undoLastItem()
            analytics.log(AnalyticsEvent.UndoUsed(undone))
        }
    }

    override fun onTextRequested(position: NormalizedPoint) {
        startActivity(TextNoteActivity.newIntent(this, position))
    }

    override fun onPenWidthToggled() {
        val nextWidth = PenStyle.nextWidth(penWidth)
        analytics.log(AnalyticsEvent.PenWidthSelected(PenStyle.widths.indexOf(nextWidth)))
        lifecycleScope.launch { userPreferencesRepository.savePenWidth(nextWidth) }
    }

    // Only listen while drawing, so the overlay shows what is already on the canvas.
    private fun observeCanvas(): Job = lifecycleScope.launch {
        canvasRepository.observeCanvas().collect { windowController.setSnapshot(it) }
    }

    /**
     * Sends the in-progress stroke at most every [LIVE_UPDATE_INTERVAL_MS]. A StateFlow keeps only
     * the newest value, so a slow network skips stale frames, and the last state (null) clears it.
     */
    private fun streamLiveStroke() {
        lifecycleScope.launch {
            liveStroke.drop(1).collect { points ->
                runSuspendCatching {
                    if (points == null) {
                        canvasRepository.clearLiveStroke()
                    } else {
                        canvasRepository.updateLiveStroke(penColor, penWidth, points)
                    }
                }.onFailure { crashReporter.recordNonFatal(it, "Could not update live stroke") }
                delay(LIVE_UPDATE_INTERVAL_MS)
            }
        }
    }

    /** Shortcuts toggle: the same tap that opens drawing also finishes it. */
    private fun toggleDrawing(source: DrawSource) {
        // onCreate stops the service without the overlay permission, so there may be no windows.
        if (!::windowController.isInitialized) return
        if (windowController.isDrawingOpen) {
            windowController.closeDrawing()
        } else {
            analytics.log(AnalyticsEvent.DrawingOpened(source))
            windowController.openDrawing()
        }
    }

    private fun updateNotification(isDrawing: Boolean) {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification(isDrawing))
    }

    private fun observeShortcutSettings() {
        lifecycleScope.launch {
            userPreferencesRepository.shortcutSettings.collect { settings ->
                shortcutSettings = settings
                windowController.setPenButtonEnabled(settings.isEnabled(ShortcutOption.FloatingPen))
                windowController.setFinishGestures(
                    onBack = settings.isEnabled(ShortcutOption.BackToFinish),
                    onTwoFingerTap = settings.isEnabled(ShortcutOption.TwoFingerTapToFinish),
                )
                updateNotification(windowController.isDrawingOpen)
            }
        }
    }

    private fun observePenStyle() {
        lifecycleScope.launch {
            userPreferencesRepository.penColor.collect { color ->
                penColor = color
                windowController.setPenColor(color)
            }
        }
        lifecycleScope.launch {
            userPreferencesRepository.penWidth.collect { width ->
                penWidth = width
                windowController.setPenWidth(width)
            }
        }
    }

    private fun launchCatching(
        actionName: String,
        onFailure: () -> Unit = {},
        block: suspend () -> Unit,
    ) {
        lifecycleScope.launch {
            runSuspendCatching { block() }.onFailure {
                crashReporter.recordNonFatal(it, "Could not $actionName")
                onFailure()
            }
        }
    }

    private fun startInForeground() {
        createNotificationChannel()
        val notification = buildNotification(isDrawing = false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.overlay_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(isDrawing: Boolean): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            this,
            0,
            Intent(this, OverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val drawIntent = PendingIntent.getActivity(
            this,
            DRAW_REQUEST_CODE,
            DrawShortcutActivity.newIntent(this, DrawSource.Notification),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_pen)
            .setContentTitle(getString(R.string.overlay_notification_title))
            .setContentText(getString(R.string.overlay_notification_text))
            .setContentIntent(openAppIntent)
            .setOngoing(true)
        if (shortcutSettings.isEnabled(ShortcutOption.NotificationButton)) {
            val label = if (isDrawing) R.string.overlay_notification_finish else R.string.overlay_notification_draw
            builder.addAction(0, getString(label), drawIntent)
        }
        return builder.addAction(0, getString(R.string.overlay_notification_stop), stopIntent).build()
    }

    companion object {
        private const val CHANNEL_ID = "floating_pen"
        private const val NOTIFICATION_ID = 1
        private const val ACTION_STOP = "com.doodlepair.app.action.STOP_OVERLAY"
        private const val ACTION_TOGGLE = "com.doodlepair.app.action.TOGGLE_DRAWING"
        private const val EXTRA_SOURCE = "source"
        private const val DRAW_REQUEST_CODE = 1
        private const val LIVE_UPDATE_INTERVAL_MS = 100L

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val _isDrawing = MutableStateFlow(false)
        val isDrawing: StateFlow<Boolean> = _isDrawing.asStateFlow()

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, OverlayService::class.java))
        }

        /** Opens the drawing layer, or finishes it if open; starts the service first if needed. */
        fun toggleDrawing(context: Context, source: DrawSource) {
            val intent = Intent(context, OverlayService::class.java)
                .setAction(ACTION_TOGGLE)
                .putExtra(EXTRA_SOURCE, source.value)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, OverlayService::class.java))
        }
    }
}
