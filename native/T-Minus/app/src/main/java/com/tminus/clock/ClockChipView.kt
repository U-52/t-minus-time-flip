package com.tminus.clock

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View

/** The window itself remains transparent; only this small chip is painted. */
internal class ClockChipView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = resources.getFont(R.font.oxanium)
        textSize = 11f * resources.displayMetrics.scaledDensity
    }
    private val density = resources.displayMetrics.density
    private var value = ""
    private var widths = emptyList<Float>()
    fun show(text: String) {
        if (text == value) return
        value = text
        widths = text.map { paint.measureText(it.toString()) * cellScale(it) }
        contentDescription = text
        requestLayout(); invalidate()
    }
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(kotlin.math.ceil(widths.sum() + 16f * density).toInt(), (22f * density).toInt())
    }
    override fun onDraw(canvas: Canvas) {
        paint.color = context.getColor(R.color.chip_fill)
        canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), 6f * density, 6f * density, paint)
        val baseline = height / 2f - (paint.fontMetrics.ascent + paint.fontMetrics.descent) / 2f
        var x = (width - widths.sum()) / 2f
        value.forEachIndexed { i, c ->
            val cell = widths[i]
            paint.color = context.getColor(when {
                i < 2 -> if (value.startsWith("T-")) R.color.chip_amber else R.color.chip_cyan
                i == value.lastIndex -> R.color.chip_tenths
                else -> R.color.chip_text
            })
            canvas.drawText(c.toString(), x + (cell - paint.measureText(c.toString())) / 2f, baseline, paint)
            x += cell
        }
    }
}