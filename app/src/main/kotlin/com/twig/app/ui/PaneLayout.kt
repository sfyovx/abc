package com.twig.app.ui

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import com.twig.app.R

/** Main browser layout: one fixed navigation rail on the left and one resource tree. */
class PaneLayout @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    ViewGroup(context, attrs) {

    @Suppress("UNUSED_PARAMETER")
    fun showPane(index: Int, animate: Boolean) {
        // Kept for callers and saved-state compatibility; the main browser has one pane.
        scrollTo(0, 0)
    }

    fun finishTransition() = scrollTo(0, 0)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(width, height)
        val rail = findViewById<View>(R.id.strip_left)
        val railWidth = rail.layoutParams.width.coerceAtLeast(0).coerceAtMost(width)
        val contentWidth = width - railWidth
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            val childWidth = when {
                child.visibility == GONE -> 0
                child.id == R.id.pane_a -> contentWidth
                child.id == R.id.pane_b -> 0
                else -> railWidth
            }
            child.measure(
                MeasureSpec.makeMeasureSpec(childWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY),
            )
        }
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val content = findViewById<View>(R.id.pane_a)
        val secondPane = findViewById<View>(R.id.pane_b)
        val rail = findViewById<View>(R.id.strip_left)
        val middle = findViewById<View>(R.id.strip_mid)
        val right = findViewById<View>(R.id.strip_right)
        fun place(view: View, x: Int) = view.layout(x, 0, x + view.measuredWidth, height)
        place(rail, 0)
        place(content, rail.measuredWidth)
        place(secondPane, rail.measuredWidth + content.measuredWidth)
        place(middle, 0)
        place(right, 0)
        scrollTo(0, 0)
    }

    override fun onDetachedFromWindow() {
        finishTransition()
        super.onDetachedFromWindow()
    }

    override fun generateDefaultLayoutParams() = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
    override fun generateLayoutParams(attrs: AttributeSet) = LayoutParams(context, attrs)
}
