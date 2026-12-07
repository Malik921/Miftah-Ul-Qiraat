package com.miftahulqiraat.app.ui.memorization

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.view.doOnLayout
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** A short burst of falling confetti for celebrations. It never blocks touches. */
class ConfettiView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private class Piece(
        val startX: Float,
        val startY: Float,
        val width: Float,
        val height: Float,
        val speed: Float,
        val swayAmplitude: Float,
        val swayFrequency: Float,
        val phase: Float,
        val rotation: Float,
        val spin: Float,
        val color: Int,
        val round: Boolean
    )

    private val pieces = mutableListOf<Piece>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var progress = 0f
    private var animator: ValueAnimator? = null

    private val palette = intArrayOf(
        0xFFC6A15B.toInt(), 0xFF176B55.toInt(), 0xFFE9B949.toInt(), 0xFF8FAF9D.toInt(),
        0xFFE76F51.toInt(), 0xFF2A9D8F.toInt(), 0xFFF4A261.toInt()
    )

    private fun dp(value: Float) = value * resources.displayMetrics.density

    fun start() {
        stop()
        doOnLayout { launch() }
    }

    fun stop() {
        animator?.cancel()
        animator = null
        pieces.clear()
        progress = 0f
        invalidate()
    }

    private fun launch() {
        if (width == 0 || height == 0) return
        val w = width.toFloat()
        val h = height.toFloat()

        repeat(PIECE_COUNT) {
            pieces += Piece(
                startX = Random.nextFloat() * w,
                startY = -Random.nextFloat() * h * 0.6f,
                width = dp(6f + Random.nextFloat() * 8f),
                height = dp(4f + Random.nextFloat() * 6f),
                speed = 0.9f + Random.nextFloat() * 0.7f,
                swayAmplitude = dp(8f + Random.nextFloat() * 22f),
                swayFrequency = 1f + Random.nextFloat() * 2f,
                phase = Random.nextFloat() * (2f * PI).toFloat(),
                rotation = Random.nextFloat() * 360f,
                spin = (360f + Random.nextFloat() * 720f) * if (Random.nextBoolean()) 1f else -1f,
                color = palette[Random.nextInt(palette.size)],
                round = Random.nextFloat() < 0.25f
            )
        }

        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = DURATION_MS
            interpolator = LinearInterpolator()
            addUpdateListener {
                progress = it.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    pieces.clear()
                    invalidate()
                }
            })
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (pieces.isEmpty()) return

        val h = height.toFloat()
        for (piece in pieces) {
            val y = piece.startY + progress * h * 1.5f * piece.speed
            if (y > h + dp(20f)) continue
            val x = piece.startX +
                    sin(progress * piece.swayFrequency * 2f * PI.toFloat() + piece.phase) * piece.swayAmplitude

            paint.color = piece.color
            canvas.save()
            canvas.translate(x, y)
            canvas.rotate(piece.rotation + progress * piece.spin)
            if (piece.round) {
                canvas.drawCircle(0f, 0f, piece.height / 2f, paint)
            } else {
                canvas.drawRect(-piece.width / 2f, -piece.height / 2f, piece.width / 2f, piece.height / 2f, paint)
            }
            canvas.restore()
        }
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }

    companion object {
        private const val PIECE_COUNT = 80
        private const val DURATION_MS = 4200L
    }
}