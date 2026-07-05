package com.example.smartdrivingassistant.ui

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.smartdrivingassistant.R

class SpeedometerView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var speed = 0f
    private val maxSpeed = 180f
    
    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 40f
        strokeCap = Paint.Cap.ROUND
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        color = Color.WHITE
    }

    fun setSpeed(newSpeed: Float) {
        speed = newSpeed.coerceIn(0f, maxSpeed)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val centerX = width / 2f
        val centerY = height / 2f
        val radius = Math.min(width, height) / 2f - 40f

        // Draw background arc
        arcPaint.color = Color.parseColor("#333333")
        val rectF = RectF(centerX - radius, centerY - radius, centerX + radius, centerY + radius)
        canvas.drawArc(rectF, 135f, 270f, false, arcPaint)

        // Draw progress arc with gradient
        val sweepAngle = (speed / maxSpeed) * 270f
        val gradient = SweepGradient(centerX, centerY, 
            intArrayOf(Color.GREEN, Color.YELLOW, Color.RED, Color.RED),
            floatArrayOf(0f, 0.5f, 0.75f, 1f)
        )
        val matrix = Matrix()
        matrix.postRotate(135f, centerX, centerY)
        gradient.setLocalMatrix(matrix)
        
        arcPaint.shader = gradient
        canvas.drawArc(rectF, 135f, sweepAngle, false, arcPaint)
        arcPaint.shader = null

        // Draw speed value
        textPaint.textSize = 120f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("${speed.toInt()}", centerX, centerY + 20f, textPaint)
        
        // Draw unit
        textPaint.textSize = 40f
        textPaint.typeface = Typeface.DEFAULT
        textPaint.color = Color.parseColor("#BBBBBB")
        canvas.drawText("KM/H", centerX, centerY + 80f, textPaint)
    }
}
