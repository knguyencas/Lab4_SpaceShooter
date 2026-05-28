package com.example.lab4
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF
import android.graphics.Color
import android.graphics.Paint
import kotlin.random.Random

class Opponent(var x: Float, var y: Float, var speedY: Float, private val bitmap: Bitmap, var speedX: Float =0f, var isBoss: Boolean = false) {
    val width: Float = bitmap.width.toFloat()
    val height: Float = bitmap.height.toFloat()
    private val rect: RectF = RectF(x, y, x + width, y + height)

    val maxHealth: Int = if (isBoss) 30 else Random.nextInt(1, 4)
    var health: Int = maxHealth

    private val healthBgPaint = Paint().apply {
        color = Color.RED
    }

    private val healthPaint = Paint().apply {
        color = Color.GREEN
    }

    fun update(screenWidth: Int) {
        x += speedX
        y += speedY
        if (x <= 0 || x + width >= screenWidth) {
            speedX *= -1
        }
        rect.set(x, y, x + width, y + height)
    }

    fun draw(canvas: Canvas) {
        canvas.drawBitmap(bitmap, null, rect, null)
        val healthRatio = health.toFloat() / maxHealth.toFloat()
        val barHeight = if (isBoss) 22f else 10f
        val barOffset = if (isBoss) 30f else 15f
        canvas.drawRect(
            x,
            y - barOffset,
            x + width,
            y - barOffset + barHeight,
            healthBgPaint
        )
        canvas.drawRect(
            x,
            y - barOffset,
            x + width * healthRatio,
            y - barOffset + barHeight,
            healthPaint
        )
    }

    fun isOffScreen(height: Int): Boolean {
        return y > height
    }

    fun getRect(): RectF {
        return rect
    }
}



