package com.doodlepair.app.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PointF
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import com.doodlepair.app.data.model.CanvasSnapshot
import com.doodlepair.app.data.model.NormalizedPoint
import com.doodlepair.app.data.model.PenStyle
import com.doodlepair.app.data.model.Stroke
import com.doodlepair.app.rendering.CanvasRenderer
import kotlin.math.hypot

/** Full-screen layer that shows the shared canvas and turns touches into pen, eraser and text actions. */
@SuppressLint("ViewConstructor") // Created only from code, never inflated from XML.
class DrawingView(context: Context) : View(context) {

    interface Listener {
        fun onStrokeProgress(points: List<NormalizedPoint>)
        fun onStrokeFinished(points: List<NormalizedPoint>)
        fun onErase(strokeIds: Set<String>, noteIds: Set<String>)
        fun onTextPlacement(position: NormalizedPoint)
        fun onFinishRequested()
    }

    var listener: Listener? = null

    var tool: DrawingTool = DrawingTool.Pen
        set(value) {
            field = value
            currentPoints.clear()
            eraserPosition = null
            invalidate()
        }

    var penColor: Int = PenStyle.defaultColor
        set(value) {
            field = value
            invalidate()
        }

    var penWidthRatio: Float = PenStyle.defaultWidth

    /** Finish gestures the user switched on in Settings. */
    var finishOnBack: Boolean = true
    var finishOnTwoFingerTap: Boolean = false

    private val renderer = CanvasRenderer()
    private val density = resources.displayMetrics.density
    private val touchTolerancePx = density * TOUCH_TOLERANCE_DP
    private val eraserRadiusPx = density * ERASER_RADIUS_DP
    private val tapSlopPx = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val eraserPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = density * 1.5f
        color = ERASER_OUTLINE_COLOR
    }

    private var snapshot = CanvasSnapshot.EMPTY
    private val currentPoints = mutableListOf<NormalizedPoint>()
    private var lastTouch = PointF()
    private var downTouch = PointF()
    private var eraserPosition: PointF? = null
    private var twoFingerTapStart: Long? = null

    /** Items erased here but not yet gone from the server; hidden so erasing feels instant. */
    private val hiddenIds = mutableSetOf<String>()
    private val erasedStrokeIds = mutableSetOf<String>()
    private val erasedNoteIds = mutableSetOf<String>()

    init {
        setBackgroundColor(DRAWING_MODE_DIM_COLOR)
        // Focus lets the layer receive the Back gesture, which finishes drawing.
        isFocusableInTouchMode = true
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK && finishOnBack) {
            if (event.action == KeyEvent.ACTION_UP) listener?.onFinishRequested()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    fun setSnapshot(snapshot: CanvasSnapshot) {
        this.snapshot = snapshot
        val presentIds = snapshot.strokes.map { it.id } + snapshot.notes.map { it.id }
        hiddenIds.retainAll(presentIds.toSet())
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val viewWidth = width.toFloat()
        val viewHeight = height.toFloat()
        renderer.draw(canvas, snapshot, viewWidth, viewHeight, hiddenIds)
        renderer.strokeRenderer.drawStroke(canvas, currentPoints, penColor, penWidthRatio, viewWidth, viewHeight)
        eraserPosition?.let { canvas.drawCircle(it.x, it.y, eraserRadiusPx, eraserPaint) }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (finishOnTwoFingerTap && handleTwoFingerTap(event)) return true
        val handled = when (tool) {
            DrawingTool.Pen -> handlePenTouch(event)
            DrawingTool.Eraser -> handleEraserTouch(event)
            DrawingTool.Text -> handleTextTouch(event)
        }
        if (handled) invalidate()
        return handled
    }

    override fun performClick(): Boolean = super.performClick()

    /**
     * A quick tap with two fingers finishes drawing. Once a second finger lands, the gesture is
     * no longer a stroke, so the half-drawn line is dropped.
     */
    private fun handleTwoFingerTap(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> twoFingerTapStart = null
            MotionEvent.ACTION_POINTER_DOWN -> if (event.pointerCount == 2) {
                twoFingerTapStart = event.eventTime
                currentPoints.clear()
                eraserPosition = null
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val start = twoFingerTapStart ?: return false
                twoFingerTapStart = null
                val isQuickTap = event.eventTime - start <= TWO_FINGER_TAP_TIMEOUT_MS
                if (event.actionMasked == MotionEvent.ACTION_UP && isQuickTap) listener?.onFinishRequested()
                // Swallow the lift-off so the pen doesn't turn it into a dot.
                return true
            }
        }
        // While two fingers are down, moves and lifts belong to this gesture, not to the tools.
        return twoFingerTapStart != null
    }

    private fun handlePenTouch(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                currentPoints.clear()
                addPoint(event.x, event.y)
            }
            MotionEvent.ACTION_MOVE -> if (extendStroke(event.x, event.y)) {
                listener?.onStrokeProgress(currentPoints.toList())
            }
            MotionEvent.ACTION_UP -> {
                extendStroke(event.x, event.y)
                if (currentPoints.isNotEmpty()) listener?.onStrokeFinished(currentPoints.toList())
                currentPoints.clear()
                performClick()
            }
            MotionEvent.ACTION_CANCEL -> currentPoints.clear()
            else -> return false
        }
        return true
    }

    private fun handleEraserTouch(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                eraserPosition = PointF(event.x, event.y)
                eraseAt(event.x, event.y)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                eraserPosition = null
                if (erasedStrokeIds.isNotEmpty() || erasedNoteIds.isNotEmpty()) {
                    listener?.onErase(erasedStrokeIds.toSet(), erasedNoteIds.toSet())
                }
                erasedStrokeIds.clear()
                erasedNoteIds.clear()
                if (event.actionMasked == MotionEvent.ACTION_UP) performClick()
            }
            else -> return false
        }
        return true
    }

    private fun handleTextTouch(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> downTouch = PointF(event.x, event.y)
            MotionEvent.ACTION_UP -> {
                // Only a tap places text; a drag is probably a mistake, so it does nothing.
                if (hypot(event.x - downTouch.x, event.y - downTouch.y) < tapSlopPx) {
                    listener?.onTextPlacement(normalize(event.x, event.y))
                }
                performClick()
            }
            MotionEvent.ACTION_MOVE, MotionEvent.ACTION_CANCEL -> Unit
            else -> return false
        }
        return true
    }

    private fun eraseAt(x: Float, y: Float) {
        val viewWidth = width.toFloat()
        val viewHeight = height.toFloat()
        snapshot.strokes
            .filter { it.id !in hiddenIds && it.isNear(x, y, viewWidth, viewHeight) }
            .forEach {
                hiddenIds += it.id
                erasedStrokeIds += it.id
            }
        snapshot.notes
            .filter { it.id !in hiddenIds }
            .filter { note ->
                val bounds = renderer.noteBounds(note, viewWidth, viewHeight)
                bounds.inset(-eraserRadiusPx, -eraserRadiusPx)
                bounds.contains(x, y)
            }
            .forEach {
                hiddenIds += it.id
                erasedNoteIds += it.id
            }
    }

    private fun Stroke.isNear(x: Float, y: Float, viewWidth: Float, viewHeight: Float): Boolean {
        val reach = eraserRadiusPx + widthRatio * viewWidth / 2f
        return points.any { hypot(it.x * viewWidth - x, it.y * viewHeight - y) <= reach }
    }

    /** Adds a point when the finger has moved far enough; returns whether it did. */
    private fun extendStroke(x: Float, y: Float): Boolean {
        // Skipping tiny movements keeps strokes small without visibly changing their shape.
        if (hypot(x - lastTouch.x, y - lastTouch.y) < touchTolerancePx) return false
        addPoint(x, y)
        return true
    }

    private fun addPoint(x: Float, y: Float) {
        if (width == 0 || height == 0) return
        lastTouch = PointF(x, y)
        currentPoints += normalize(x, y)
    }

    private fun normalize(x: Float, y: Float) = NormalizedPoint(
        x = (x / width).coerceIn(0f, 1f),
        y = (y / height).coerceIn(0f, 1f),
    )

    private companion object {
        const val TOUCH_TOLERANCE_DP = 2f
        const val TWO_FINGER_TAP_TIMEOUT_MS = 400L
        const val ERASER_RADIUS_DP = 16f
        const val DRAWING_MODE_DIM_COLOR = 0x33000000
        const val ERASER_OUTLINE_COLOR = 0xCCF4EFE6.toInt()
    }
}
