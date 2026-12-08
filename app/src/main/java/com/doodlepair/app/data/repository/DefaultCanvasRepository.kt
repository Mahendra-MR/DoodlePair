package com.doodlepair.app.data.repository

import com.doodlepair.app.data.model.CanvasSnapshot
import com.doodlepair.app.data.model.NormalizedPoint
import com.doodlepair.app.data.model.Stroke
import com.doodlepair.app.data.model.TextNote
import com.doodlepair.app.crash.CrashReporter
import com.doodlepair.app.data.remote.AuthDataSource
import com.doodlepair.app.data.remote.CanvasDataSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.retryWhen

class DefaultCanvasRepository(
    private val authDataSource: AuthDataSource,
    private val canvasDataSource: CanvasDataSource,
    private val pairingRepository: PairingRepository,
    private val crashReporter: CrashReporter,
) : CanvasRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeCanvas(): Flow<CanvasSnapshot> =
        pairingRepository.pairCode.flatMapLatest { code ->
            if (code == null) flowOf(CanvasSnapshot.EMPTY) else observePairCanvas(code)
        }

    override suspend fun addStroke(color: Int, widthRatio: Float, points: List<NormalizedPoint>) {
        val code = currentPairCode() ?: return
        val userId = authDataSource.requireUserId()
        canvasDataSource.addStroke(code, Stroke(id = "", userId, color, widthRatio, points))
    }

    override suspend fun updateLiveStroke(color: Int, widthRatio: Float, points: List<NormalizedPoint>) {
        val code = currentPairCode() ?: return
        val userId = authDataSource.requireUserId()
        canvasDataSource.setLiveStroke(code, Stroke(id = userId, userId, color, widthRatio, points))
    }

    override suspend fun clearLiveStroke() {
        val code = currentPairCode() ?: return
        canvasDataSource.clearLiveStroke(code, authDataSource.requireUserId())
    }

    override suspend fun addTextNote(text: String, color: Int, position: NormalizedPoint) {
        val code = currentPairCode() ?: return
        val note = TextNote(
            id = "",
            authorId = authDataSource.requireUserId(),
            color = color,
            text = text.trim().take(TextNote.MAX_LENGTH),
            position = position,
            sizeRatio = TextNote.DEFAULT_SIZE_RATIO,
        )
        canvasDataSource.addNote(code, note)
    }

    override suspend fun eraseItems(strokeIds: Set<String>, noteIds: Set<String>) {
        val code = currentPairCode() ?: return
        canvasDataSource.removeItems(code, strokeIds, noteIds)
    }

    override suspend fun undoLastItem(): Boolean {
        val code = currentPairCode() ?: return false
        val ids = canvasDataSource.getItemIdsByAuthor(code, authDataSource.requireUserId())
        // Push keys start with a timestamp, so the largest key is the newest item of either kind.
        val newestStroke = ids.strokeIds.maxOrNull()
        val newestNote = ids.noteIds.maxOrNull()
        when {
            newestStroke != null && (newestNote == null || newestStroke > newestNote) ->
                canvasDataSource.removeItems(code, listOf(newestStroke), emptyList())
            newestNote != null -> canvasDataSource.removeItems(code, emptyList(), listOf(newestNote))
            else -> return false
        }
        return true
    }

    override suspend fun clearCanvas() {
        val code = currentPairCode() ?: return
        canvasDataSource.clearCanvas(code)
    }

    private suspend fun currentPairCode(): String? = pairingRepository.pairCode.first()

    private fun observePairCanvas(code: String): Flow<CanvasSnapshot> = flow {
        // Database rules only let signed-in members read, so sign in before listening.
        val userId = authDataSource.requireUserId()
        val canvas = combine(
            canvasDataSource.observeStrokes(code),
            canvasDataSource.observeNotes(code),
            canvasDataSource.observeLiveStrokes(code),
        ) { strokes, notes, live ->
            // Your own line is already drawn locally, without network delay.
            CanvasSnapshot(strokes, notes, live.filter { it.authorId != userId })
        }
        emitAll(canvas)
    }.retryWhen { cause, attempt ->
        // Usually just a lost connection, so leave a breadcrumb rather than an error report.
        crashReporter.log("Canvas listener failed, retrying: ${cause.message}")
        delay(retryDelayMillis(attempt))
        true
    }

    private fun retryDelayMillis(attempt: Long): Long =
        minOf(BASE_RETRY_DELAY_MS * (attempt + 1), MAX_RETRY_DELAY_MS)

    private companion object {
        const val BASE_RETRY_DELAY_MS = 2_000L
        const val MAX_RETRY_DELAY_MS = 30_000L
    }
}
