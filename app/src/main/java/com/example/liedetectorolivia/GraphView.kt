package com.example.liedetectorolivia

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import kotlin.math.sin
import kotlin.random.Random

class GraphView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint().apply {
        color = ContextCompat.getColor(context, R.color.graph_line)
        strokeWidth = 3f
        style = Paint.Style.STROKE
        isAntiAlias = true
    }

    private val backgroundPaint = Paint().apply {
        color = ContextCompat.getColor(context, R.color.graph_background)
        style = Paint.Style.FILL
    }

    private val gridPaint = Paint().apply {
        color = ContextCompat.getColor(context, R.color.graph_grid)
        strokeWidth = 1f
        style = Paint.Style.STROKE
        isAntiAlias = true
    }

    private val path = Path()
    private val dataPoints = mutableListOf<Float>()
    private var animationOffset = 0f
    private var isAnimating = false

    private val maxPoints = 100
    private val amplitude = 40f
    private val baseY = 0.5f // Middle of the view

    init {
        // Initialize with some baseline data
        for (i in 0 until maxPoints) {
            dataPoints.add(0f)
        }
    }

    fun startAnimation() {
        isAnimating = true
        invalidate()
    }

    fun stopAnimation() {
        isAnimating = false
        // Gradually return to baseline
        for (i in dataPoints.indices) {
            dataPoints[i] = dataPoints[i] * 0.9f
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val width = width.toFloat()
        val height = height.toFloat()

        // Draw background
        canvas.drawRect(0f, 0f, width, height, backgroundPaint)

        // Draw grid
        val gridSpacing = 50f
        // Vertical lines
        var x = 0f
        while (x < width) {
            canvas.drawLine(x, 0f, x, height, gridPaint)
            x += gridSpacing
        }
        // Horizontal lines
        var y = 0f
        while (y < height) {
            canvas.drawLine(0f, y, width, y, gridPaint)
            y += gridSpacing
        }

        // Update animation
        if (isAnimating) {
            animationOffset += 0.1f

            // Add new data point with some randomness to simulate polygraph
            val newValue = (sin(animationOffset.toDouble()) * amplitude).toFloat() +
                    Random.nextFloat() * 20 - 10
            dataPoints.add(newValue)

            if (dataPoints.size > maxPoints) {
                dataPoints.removeAt(0)
            }
        }

        // Draw the waveform
        path.reset()
        val pointSpacing = width / maxPoints

        dataPoints.forEachIndexed { index, value ->
            val x = index * pointSpacing
            val y = height * baseY + value

            if (index == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
        }

        canvas.drawPath(path, paint)

        // Continue animation
        if (isAnimating) {
            postInvalidateDelayed(16) // ~60 FPS
        }
    }
}