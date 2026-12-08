package com.doodlepair.app.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.doodlepair.app.R
import com.doodlepair.app.data.model.PenStyle

/** The pill of tools shown at the bottom of the screen while drawing. */
@SuppressLint("ViewConstructor") // Created only from code, never inflated from XML.
class DrawingToolbar(context: Context, private val listener: Listener) : LinearLayout(context) {

    interface Listener {
        fun onToolSelected(tool: DrawingTool)
        fun onUndo()
        fun onPenWidthToggled()
        fun onDone()
    }

    private val density = resources.displayMetrics.density

    private val toolButtons: Map<DrawingTool, ImageButton> = mapOf(
        DrawingTool.Pen to toolButton(R.drawable.ic_pen, R.string.tool_pen) { selectTool(DrawingTool.Pen) },
        DrawingTool.Eraser to toolButton(R.drawable.ic_eraser, R.string.tool_eraser) { selectTool(DrawingTool.Eraser) },
        DrawingTool.Text to toolButton(R.drawable.ic_text, R.string.tool_text) { selectTool(DrawingTool.Text) },
    )
    private val undoButton = toolButton(R.drawable.ic_undo, R.string.tool_undo) { listener.onUndo() }
    private val widthButton = toolButton(null, R.string.tool_width) { listener.onPenWidthToggled() }
    private val doneButton = toolButton(R.drawable.ic_check, R.string.overlay_finish_button_description) {
        listener.onDone()
    }

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setBackgroundResource(R.drawable.bg_toolbar)
        val padding = dp(6)
        setPadding(padding, padding, padding, padding)
        toolButtons.values.forEach { addView(it) }
        addView(divider())
        addView(widthButton)
        addView(undoButton)
        addView(doneButton)
        setSelectedTool(DrawingTool.Pen)
    }

    fun setSelectedTool(tool: DrawingTool) {
        toolButtons.forEach { (buttonTool, button) ->
            val isSelected = buttonTool == tool
            button.isSelected = isSelected
            button.background = if (isSelected) context.getDrawable(R.drawable.bg_tool_selected) else null
        }
    }

    fun setPenColor(color: Int) {
        toolButtons.getValue(DrawingTool.Pen).imageTintList = ColorStateList.valueOf(color)
        doneButton.imageTintList = ColorStateList.valueOf(color)
    }

    /** Shows the current width as a dot whose size matches thin, medium or bold. */
    fun setPenWidth(width: Float) {
        val index = PenStyle.widths.indexOf(width).coerceAtLeast(0)
        val size = dp(WIDTH_DOT_SIZES_DP[index])
        widthButton.setImageDrawable(
            GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(CHALK)
                setSize(size, size)
            },
        )
    }

    private fun selectTool(tool: DrawingTool) {
        setSelectedTool(tool)
        listener.onToolSelected(tool)
    }

    private fun toolButton(
        @DrawableRes iconRes: Int?,
        @StringRes descriptionRes: Int,
        onClick: () -> Unit,
    ): ImageButton = ImageButton(context).apply {
        layoutParams = LinearLayout.LayoutParams(dp(BUTTON_SIZE_DP), dp(BUTTON_SIZE_DP))
        if (iconRes != null) setImageResource(iconRes)
        imageTintList = ColorStateList.valueOf(CHALK)
        background = null
        scaleType = ImageView.ScaleType.CENTER
        contentDescription = context.getString(descriptionRes)
        setOnClickListener { onClick() }
    }

    private fun divider(): View = View(context).apply {
        layoutParams = LinearLayout.LayoutParams(dp(1), dp(24)).apply {
            marginStart = dp(4)
            marginEnd = dp(4)
        }
        setBackgroundColor(DIVIDER_COLOR)
    }

    private fun dp(value: Int): Int = (value * density).toInt()

    private companion object {
        const val BUTTON_SIZE_DP = 48
        val WIDTH_DOT_SIZES_DP = listOf(6, 10, 16)
        const val CHALK = 0xFFF4EFE6.toInt()
        const val DIVIDER_COLOR = 0x40F4EFE6
    }
}
