package com.doodlepair.app.testing

import com.doodlepair.app.data.export.DrawingExporter
import com.doodlepair.app.data.model.CanvasSnapshot
import com.doodlepair.app.data.model.WallpaperBackground

/** Records what would have been saved; set [error] to make saving fail. */
class FakeDrawingExporter(override val needsStoragePermission: Boolean = false) : DrawingExporter {

    data class Saved(val snapshot: CanvasSnapshot, val background: WallpaperBackground)

    val saved = mutableListOf<Saved>()
    var error: Exception? = null

    override suspend fun saveToGallery(snapshot: CanvasSnapshot, background: WallpaperBackground) {
        error?.let { throw it }
        saved += Saved(snapshot, background)
    }
}
