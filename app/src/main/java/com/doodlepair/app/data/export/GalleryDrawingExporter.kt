package com.doodlepair.app.data.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.doodlepair.app.data.model.CanvasSnapshot
import com.doodlepair.app.data.model.WallpaperBackground
import com.doodlepair.app.rendering.BackgroundRenderer
import com.doodlepair.app.rendering.CanvasRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.OutputStream

/** Renders the canvas at screen size, the way it looks on the wallpaper, and saves it as a PNG. */
class GalleryDrawingExporter(private val context: Context) : DrawingExporter {

    override val needsStoragePermission: Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q

    override suspend fun saveToGallery(snapshot: CanvasSnapshot, background: WallpaperBackground) =
        withContext(Dispatchers.IO) {
            val bitmap = render(snapshot, background)
            try {
                val fileName = "Doodle_${System.currentTimeMillis()}.png"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) saveWithMediaStore(bitmap, fileName) else saveToPictures(bitmap, fileName)
            } finally {
                bitmap.recycle()
            }
        }

    private fun render(snapshot: CanvasSnapshot, background: WallpaperBackground): Bitmap {
        val metrics = context.resources.displayMetrics
        val bitmap = Bitmap.createBitmap(metrics.widthPixels, metrics.heightPixels, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val width = bitmap.width.toFloat()
        val height = bitmap.height.toFloat()
        BackgroundRenderer(metrics.density).draw(canvas, width, height, background)
        // The partner's half-drawn line isn't part of the saved picture.
        CanvasRenderer().draw(canvas, snapshot.copy(liveStrokes = emptyList()), width, height)
        return bitmap
    }

    private fun saveWithMediaStore(bitmap: Bitmap, fileName: String) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, PNG_MIME_TYPE)
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$ALBUM")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("Could not create a gallery entry")
        try {
            resolver.openOutputStream(uri)?.use { writePng(bitmap, it) } ?: throw IOException("Could not open $uri")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } catch (e: IOException) {
            // Don't leave a broken, half-written picture in the gallery.
            resolver.delete(uri, null, null)
            throw e
        }
    }

    @Suppress("DEPRECATION") // The only way to reach the shared Pictures folder before Android 10.
    private fun saveToPictures(bitmap: Bitmap, fileName: String) {
        val album = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), ALBUM)
        if (!album.exists() && !album.mkdirs()) throw IOException("Could not create $album")
        val file = File(album, fileName)
        file.outputStream().use { writePng(bitmap, it) }
        MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(PNG_MIME_TYPE), null)
    }

    private fun writePng(bitmap: Bitmap, output: OutputStream) {
        if (!bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, output)) throw IOException("Could not encode PNG")
    }

    private companion object {
        const val ALBUM = "Doodle Pair"
        const val PNG_MIME_TYPE = "image/png"
        const val PNG_QUALITY = 100
    }
}
