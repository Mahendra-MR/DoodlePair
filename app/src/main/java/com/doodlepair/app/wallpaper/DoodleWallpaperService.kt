package com.doodlepair.app.wallpaper

import android.app.WallpaperManager
import android.os.Bundle
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.ViewConfiguration
import android.view.SurfaceHolder
import com.doodlepair.app.analytics.DrawSource
import com.doodlepair.app.appContainer
import com.doodlepair.app.data.model.CanvasSnapshot
import com.doodlepair.app.data.model.FadeOption
import com.doodlepair.app.data.model.ShortcutOption
import com.doodlepair.app.data.model.WallpaperBackground
import com.doodlepair.app.rendering.CanvasRenderer
import com.doodlepair.app.shortcut.DrawShortcutActivity
import com.doodlepair.app.rendering.BackgroundRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

/** Live wallpaper that shows the shared canvas on the home and lock screens. */
class DoodleWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = DoodleEngine()

    private inner class DoodleEngine : Engine() {

        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        private val isVisible = MutableStateFlow(false)
        private val renderer = CanvasRenderer()
        private val background = BackgroundRenderer(resources.displayMetrics.density)
        private var backgroundStyle = WallpaperBackground.default
        private var fadeOption = FadeOption.default

        private var snapshot = CanvasSnapshot.EMPTY
        private var isDoubleTapEnabled = ShortcutOption.DoubleTapHome.enabledByDefault
        private val doubleTapDetector = DoubleTapDetector(
            timeoutMillis = ViewConfiguration.getDoubleTapTimeout().toLong(),
            slopPx = ViewConfiguration.get(this@DoodleWallpaperService).scaledDoubleTapSlop.toFloat(),
        )
        private var surfaceWidth = 0
        private var surfaceHeight = 0
        private var isSurfaceReady = false

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            observeCanvasWhileVisible()
            observeDoubleTapSetting()
            observeLookSettings()
        }

        override fun onVisibilityChanged(visible: Boolean) {
            isVisible.value = visible
            if (visible) drawFrame()
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            surfaceWidth = width
            surfaceHeight = height
            isSurfaceReady = true
            drawFrame()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            isSurfaceReady = false
            super.onSurfaceDestroyed(holder)
        }

        /** The launcher reports taps on empty home screen space; a double tap opens drawing. */
        override fun onCommand(
            action: String?,
            x: Int,
            y: Int,
            z: Int,
            extras: Bundle?,
            resultRequested: Boolean,
        ): Bundle? {
            val isDoubleTap = action == WallpaperManager.COMMAND_TAP && !isPreview && isDoubleTapEnabled &&
                doubleTapDetector.onTap(x.toFloat(), y.toFloat(), SystemClock.uptimeMillis())
            if (isDoubleTap) {
                startActivity(DrawShortcutActivity.newIntent(this@DoodleWallpaperService, DrawSource.HomeScreenDoubleTap))
            }
            return super.onCommand(action, x, y, z, extras, resultRequested)
        }

        override fun onDestroy() {
            scope.cancel()
            super.onDestroy()
        }

        // Listening only while visible saves battery; Firebase's cache makes resuming fast.
        @OptIn(ExperimentalCoroutinesApi::class)
        private fun observeCanvasWhileVisible() {
            val canvasRepository = applicationContext.appContainer.canvasRepository
            isVisible
                .flatMapLatest { visible ->
                    if (visible) canvasRepository.observeCanvas() else emptyFlow()
                }
                .onEach { latest ->
                    snapshot = latest
                    drawFrame()
                }
                .launchIn(scope)
        }

        private fun observeLookSettings() {
            val preferences = applicationContext.appContainer.userPreferencesRepository
            preferences.wallpaperBackground
                .onEach {
                    backgroundStyle = it
                    drawFrame()
                }
                .launchIn(scope)
            preferences.fadeOption
                .onEach {
                    fadeOption = it
                    drawFrame()
                }
                .launchIn(scope)
        }

        private fun observeDoubleTapSetting() {
            applicationContext.appContainer.userPreferencesRepository.shortcutSettings
                .onEach { isDoubleTapEnabled = it.isEnabled(ShortcutOption.DoubleTapHome) }
                .launchIn(scope)
        }

        private fun drawFrame() {
            if (!isSurfaceReady || surfaceWidth == 0 || surfaceHeight == 0) return
            val canvas = surfaceHolder.lockCanvas() ?: return
            try {
                val width = surfaceWidth.toFloat()
                val height = surfaceHeight.toFloat()
                background.draw(canvas, width, height, backgroundStyle)
                // Fading is re-evaluated on every frame, so each time the wallpaper is shown.
                renderer.draw(canvas, snapshot, width, height, fadeLifetimeMillis = fadeOption.lifetimeMillis)
            } finally {
                surfaceHolder.unlockCanvasAndPost(canvas)
            }
        }
    }
}
