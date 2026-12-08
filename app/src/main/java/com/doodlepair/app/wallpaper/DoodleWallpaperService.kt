package com.doodlepair.app.wallpaper

import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import com.doodlepair.app.appContainer
import com.doodlepair.app.data.model.CanvasSnapshot
import com.doodlepair.app.rendering.CanvasRenderer
import com.doodlepair.app.rendering.DotGridBackground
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
        private val background = DotGridBackground(resources.displayMetrics.density)

        private var snapshot = CanvasSnapshot.EMPTY
        private var surfaceWidth = 0
        private var surfaceHeight = 0
        private var isSurfaceReady = false

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            observeCanvasWhileVisible()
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

        private fun drawFrame() {
            if (!isSurfaceReady || surfaceWidth == 0 || surfaceHeight == 0) return
            val canvas = surfaceHolder.lockCanvas() ?: return
            try {
                val width = surfaceWidth.toFloat()
                val height = surfaceHeight.toFloat()
                background.draw(canvas, width, height)
                renderer.draw(canvas, snapshot, width, height)
            } finally {
                surfaceHolder.unlockCanvasAndPost(canvas)
            }
        }
    }
}
