package com.doodlepair.app.data.export

import com.doodlepair.app.data.model.CanvasSnapshot
import com.doodlepair.app.data.model.WallpaperBackground

/** Saves the shared canvas as a picture the user keeps. */
interface DrawingExporter {

    /** True when saving first needs the storage permission (Android 9 and older). */
    val needsStoragePermission: Boolean

    suspend fun saveToGallery(snapshot: CanvasSnapshot, background: WallpaperBackground)
}
