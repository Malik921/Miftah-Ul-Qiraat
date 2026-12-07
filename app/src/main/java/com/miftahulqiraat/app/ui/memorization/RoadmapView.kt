package com.miftahulqiraat.app.ui.memorization

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.miftahulqiraat.app.R
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class NodeStatus { LOCKED, AVAILABLE, PASSED }

/** One stop on the map. */
data class RoadmapNode(
    val surahNumber: Int,
    val order: Int,
    val arabicName: String,
    val subtitle: String,
    val status: NodeStatus,
    val stars: Int
)

/**
 * A winding road of stops for the memorization journey: locked stops, the current stop with a
 * pulsing ring, and finished stops with a check mark and stars.
 */
class RoadmapView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var onNodeClick: ((RoadmapNode) -> Unit)? = null

    private var nodes: List<RoadmapNode> = emptyList()
    private var pulse = 0f

    private fun dp(value: Float) = value * resources.displayMetrics.density
    private fun sp(value: Float) =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, resources.displayMetrics)
    private fun color(res: Int) = ContextCompat.getColor(context, res)

    private val rowHeight = dp(150f)
    private val nodeRadius = dp(36f)
    private val topPadding = dp(24f)
    private val bottomPadding = dp(48f)
    private val sidePadding = dp(64f)
    private val xFractions = floatArrayOf(0.5f, 0.85f, 0.5f, 0.15f)

    private val roadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = dp(22f)
        color = color(R.color.emerald_light)
    }
    private val donePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = dp(8f)
        color = color(R.color.emerald)
    }
    private val todoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = dp(4f)
        color = color(R.color.sage)
        pathEffect = DashPathEffect(floatArrayOf(dp(10f), dp(12f)), 0f)
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val numberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = sp(24f)
        typeface = ResourcesCompat.getFont(context, R.font.amiri_bold)
    }
    private val arabicPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = sp(22f)
        typeface = ResourcesCompat.getFont(context, R.font.amiri_bold)
    }
    private val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = sp(13f)
        typeface = ResourcesCompat.getFont(context, R.font.inter_semibold)
    }

    private val starPath = Path()
    private val lockRect = RectF()

    private val pulseAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1500L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            pulse = it.animatedValue as Float
            invalidate()
        }
    }

    fun submit(newNodes: List<RoadmapNode>) {
        nodes = newNodes
        requestLayout()
        invalidate()
        updateAnimation()
    }

    /** The height of the learner's current stop, so the screen can scroll to it. */
    fun focusY(): Int {
        if (nodes.isEmpty()) return 0
        val index = nodes.indexOfFirst { it.status == NodeStatus.AVAILABLE }
            .takeIf { it >= 0 } ?: nodes.indexOfLast { it.status == NodeStatus.PASSED }.coerceAtLeast(0)
        return centerY(index).toInt()
    }

    private fun updateAnimation() {
        val needsPulse = isAttachedToWindow && nodes.any { it.status == NodeStatus.AVAILABLE }
        if (needsPulse) {
            if (!pulseAnimator.isStarted) pulseAnimator.start()
        } else {
            pulseAnimator.cancel()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        updateAnimation()
    }

    override fun onDetachedFromWindow() {
        pulseAnimator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = (topPadding + rowHeight * nodes.size + bottomPadding).toInt()
        setMeasuredDimension(width, resolveSize(height, heightMeasureSpec))
    }

    private val isRtl: Boolean get() = layoutDirection == LAYOUT_DIRECTION_RTL

    private fun centerX(index: Int): Float {
        val usable = width - 2 * sidePadding
        val x = sidePadding + xFractions[index % xFractions.size] * usable
        return if (isRtl) width - x else x
    }

    private fun centerY(index: Int): Float = topPadding + dp(18f) + nodeRadius + rowHeight * index

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (nodes.isEmpty()) return
        drawRoad(canvas)
        nodes.forEachIndexed { index, node -> drawNode(canvas, index, node) }
    }

    private fun drawRoad(canvas: Canvas) {
        val path = Path()
        for (i in 0 until nodes.size - 1) {
            val x1 = centerX(i)
            val y1 = centerY(i)
            val x2 = centerX(i + 1)
            val y2 = centerY(i + 1)

            path.reset()
            path.moveTo(x1, y1)
            path.cubicTo(x1, y1 + rowHeight * 0.55f, x2, y2 - rowHeight * 0.55f, x2, y2)

            canvas.drawPath(path, roadPaint)
            canvas.drawPath(path, if (nodes[i].status == NodeStatus.PASSED) donePaint else todoPaint)
        }
    }

    private fun drawNode(canvas: Canvas, index: Int, node: RoadmapNode) {
        val cx = centerX(index)
        val cy = centerY(index)
        val r = nodeRadius

        when (node.status) {
            NodeStatus.PASSED -> {
                fillPaint.color = color(R.color.emerald)
                canvas.drawCircle(cx, cy, r, fillPaint)
                ringPaint.color = color(R.color.gold)
                ringPaint.strokeWidth = dp(4f)
                canvas.drawCircle(cx, cy, r + dp(2f), ringPaint)
                drawCheck(canvas, cx, cy)
                drawStars(canvas, cx, cy - r - dp(18f), node.stars)
            }
            NodeStatus.AVAILABLE -> {
                // A soft ring that grows and fades, so the child sees where to tap next
                ringPaint.color = color(R.color.gold)
                ringPaint.alpha = ((1f - pulse) * 160).toInt()
                ringPaint.strokeWidth = dp(5f)
                canvas.drawCircle(cx, cy, r + dp(4f) + pulse * dp(16f), ringPaint)

                fillPaint.color = color(R.color.gold)
                canvas.drawCircle(cx, cy, r, fillPaint)
                ringPaint.color = color(R.color.white)
                ringPaint.strokeWidth = dp(3f)
                canvas.drawCircle(cx, cy, r - dp(6f), ringPaint)

                numberPaint.color = color(R.color.white)
                canvas.drawText(
                    node.order.toString(),
                    cx,
                    cy - (numberPaint.descent() + numberPaint.ascent()) / 2f,
                    numberPaint
                )
            }
            NodeStatus.LOCKED -> {
                fillPaint.color = color(R.color.card_stroke)
                canvas.drawCircle(cx, cy, r, fillPaint)
                drawLock(canvas, cx, cy)
            }
        }

        // Names under the stop
        val locked = node.status == NodeStatus.LOCKED
        arabicPaint.color = color(if (locked) R.color.muted_grey else R.color.emerald)
        subtitlePaint.color = color(if (locked) R.color.muted_grey else R.color.charcoal)
        canvas.drawText(node.arabicName, cx, cy + r + dp(30f), arabicPaint)
        canvas.drawText(node.subtitle, cx, cy + r + dp(50f), subtitlePaint)
    }

    private fun drawCheck(canvas: Canvas, cx: Float, cy: Float) {
        val r = nodeRadius
        iconPaint.color = color(R.color.white)
        iconPaint.strokeWidth = dp(5f)
        val path = Path().apply {
            moveTo(cx - r * 0.32f, cy)
            lineTo(cx - r * 0.08f, cy + r * 0.26f)
            lineTo(cx + r * 0.36f, cy - r * 0.24f)
        }
        canvas.drawPath(path, iconPaint)
    }

    private fun drawLock(canvas: Canvas, cx: Float, cy: Float) {
        val r = nodeRadius
        fillPaint.color = color(R.color.muted_grey)
        lockRect.set(cx - r * 0.3f, cy - r * 0.02f, cx + r * 0.3f, cy + r * 0.38f)
        canvas.drawRoundRect(lockRect, dp(4f), dp(4f), fillPaint)

        iconPaint.color = color(R.color.muted_grey)
        iconPaint.strokeWidth = dp(4f)
        lockRect.set(cx - r * 0.2f, cy - r * 0.42f, cx + r * 0.2f, cy + r * 0.1f)
        canvas.drawArc(lockRect, 180f, 180f, false, iconPaint)
    }

    private fun drawStars(canvas: Canvas, cx: Float, cy: Float, earned: Int) {
        val spacing = dp(22f)
        for (k in 0 until 3) {
            val x = cx + (k - 1) * spacing
            val y = cy - if (k == 1) dp(4f) else 0f
            starPath.reset()
            addStar(starPath, x, y, dp(10f), dp(4.4f))
            fillPaint.color = color(if (k < earned) R.color.gold else R.color.card_stroke)
            canvas.drawPath(starPath, fillPaint)
        }
    }

    private fun addStar(path: Path, cx: Float, cy: Float, outer: Float, inner: Float) {
        for (i in 0 until 10) {
            val radius = if (i % 2 == 0) outer else inner
            val angle = Math.PI / 5 * i - Math.PI / 2
            val x = cx + (radius * cos(angle)).toFloat()
            val y = cy + (radius * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }

    private fun nodeAt(x: Float, y: Float): RoadmapNode? {
        nodes.forEachIndexed { index, node ->
            val dx = x - centerX(index)
            val dy = y - centerY(index)
            val onCircle = hypot(dx, dy) <= nodeRadius + dp(10f)
            val onLabel = abs(dx) <= dp(60f) && dy > nodeRadius && dy < nodeRadius + dp(56f)
            if (onCircle || onLabel) return node
        }
        return null
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> return nodeAt(event.x, event.y) != null
            MotionEvent.ACTION_UP -> {
                val node = nodeAt(event.x, event.y)
                if (node != null) {
                    performClick()
                    onNodeClick?.invoke(node)
                    return true
                }
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}