package com.doodlepair.app.overlay

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ImageView
import com.doodlepair.app.R
import com.doodlepair.app.data.model.CanvasSnapshot
import com.doodlepair.app.data.model.NormalizedPoint

/**
 * Manages the overlay windows: the floating pen button while idle, and the drawing layer
 * plus its toolbar while drawing.
 */
class OverlayWindowController(
    private val context: Context,
    private val listener: Listener,
) : DrawingView.Listener, DrawingToolbar.Listener {

    interface Listener {
        fun onDrawingModeChanged(isDrawing: Boolean)
        fun onStrokeProgress(points: List<NormalizedPoint>)
        fun onStrokeFinished(points: List<NormalizedPoint>)
        fun onErase(strokeIds: Set<String>, noteIds: Set<String>)
        fun onTextRequested(position: NormalizedPoint)
        fun onUndo()
        fun onPenWidthToggled()
    }

    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val penButtonParams = createPenButtonParams()
    private val penButton = createPenButton()
    private val drawingView = DrawingView(context).also { it.listener = this }
    private val toolbar = DrawingToolbar(context, this)

    private var isPenButtonShown = false
    private var isDrawing = false

    fun showPenButton() {
        if (isPenButtonShown) return
        windowManager.addView(penButton, penButtonParams)
        isPenButtonShown = true
    }

    fun setSnapshot(snapshot: CanvasSnapshot) {
        drawingView.setSnapshot(snapshot)
    }

    fun setPenColor(color: Int) {
        drawingView.penColor = color
        toolbar.setPenColor(color)
        penButton.imageTintList = ColorStateList.valueOf(color)
    }

    fun setPenWidth(width: Float) {
        drawingView.penWidthRatio = width
        toolbar.setPenWidth(width)
    }

    fun release() {
        if (isDrawing) {
            removeView(drawingView)
            removeView(toolbar)
        }
        if (isPenButtonShown) removeView(penButton)
        isDrawing = false
        isPenButtonShown = false
    }

    // DrawingView.Listener

    override fun onStrokeProgress(points: List<NormalizedPoint>) = listener.onStrokeProgress(points)

    override fun onStrokeFinished(points: List<NormalizedPoint>) = listener.onStrokeFinished(points)

    override fun onErase(strokeIds: Set<String>, noteIds: Set<String>) = listener.onErase(strokeIds, noteIds)

    override fun onTextPlacement(position: NormalizedPoint) {
        // The keyboard can't reach an overlay window, so typing happens in an activity below it.
        stopDrawing()
        listener.onTextRequested(position)
    }

    // DrawingToolbar.Listener

    override fun onToolSelected(tool: DrawingTool) {
        drawingView.tool = tool
    }

    override fun onUndo() = listener.onUndo()

    override fun onPenWidthToggled() = listener.onPenWidthToggled()

    override fun onDone() = stopDrawing()

    private fun startDrawing() {
        if (isDrawing) return
        removeView(penButton)
        isPenButtonShown = false
        drawingView.tool = DrawingTool.Pen
        toolbar.setSelectedTool(DrawingTool.Pen)
        windowManager.addView(drawingView, createDrawingParams())
        windowManager.addView(toolbar, createToolbarParams())
        isDrawing = true
        listener.onDrawingModeChanged(isDrawing = true)
    }

    private fun stopDrawing() {
        if (!isDrawing) return
        removeView(drawingView)
        removeView(toolbar)
        isDrawing = false
        showPenButton()
        listener.onDrawingModeChanged(isDrawing = false)
    }

    private fun removeView(view: View) {
        if (view.isAttachedToWindow) windowManager.removeViewImmediate(view)
    }

    private fun createPenButton(): ImageView {
        val padding = dpToPx(PEN_BUTTON_PADDING_DP)
        return ImageView(context).apply {
            setImageResource(R.drawable.ic_pen)
            setBackgroundResource(R.drawable.bg_pen_button)
            setPadding(padding, padding, padding, padding)
            contentDescription = context.getString(R.string.overlay_pen_button_description)
            setOnClickListener { startDrawing() }
            setOnTouchListener(DraggableTouchListener(windowManager, penButtonParams))
        }
    }

    private fun createPenButtonParams(): WindowManager.LayoutParams {
        val size = dpToPx(PEN_BUTTON_SIZE_DP)
        return WindowManager.LayoutParams(
            size,
            size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dpToPx(PEN_BUTTON_START_X_DP)
            y = dpToPx(PEN_BUTTON_START_Y_DP)
        }
    }

    private fun createDrawingParams() = WindowManager.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
    )

    private fun createToolbarParams() = WindowManager.LayoutParams(
        ViewGroup.LayoutParams.WRAP_CONTENT,
        ViewGroup.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        y = dpToPx(TOOLBAR_BOTTOM_MARGIN_DP)
    }

    private fun dpToPx(dp: Int): Int = (dp * context.resources.displayMetrics.density).toInt()

    private companion object {
        const val PEN_BUTTON_SIZE_DP = 56
        const val PEN_BUTTON_PADDING_DP = 14
        const val PEN_BUTTON_START_X_DP = 16
        const val PEN_BUTTON_START_Y_DP = 200
        const val TOOLBAR_BOTTOM_MARGIN_DP = 48
    }
}
