package com.ios.statusoverlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import kotlin.math.sin

class StatusOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {
    private val density = resources.displayMetrics.density
    private val widthPx = dp(190f)
    private val heightPx = dp(50f)
    private var batteryPercent = 0
    private var signalLevel = 0
    private var isWifi = false
    private var hasNetwork = false
    private var isCharging = false

    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(27, 35, 48)
    }
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val batteryFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val batteryOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = dp(1.7f)
    }
    private val percentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = dp(10f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    private val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private val batteryClipPath = Path()
    private val backgroundRect = RectF()
    private val batteryRect = RectF()
    private val batteryInnerRect = RectF()
    private val boltPath = Path()

    init {
        contentDescription = context.getString(R.string.overlay_description)
    }

    fun setStatus(battery: Int, signal: Int, wifi: Boolean, networkAvailable: Boolean, charging: Boolean) {
        batteryPercent = battery.coerceIn(0, 100)
        signalLevel = signal.coerceIn(0, 4)
        isWifi = wifi
        hasNetwork = networkAvailable
        isCharging = charging
        contentDescription = context.getString(
            R.string.overlay_description,
            batteryPercent,
            when {
                !hasNetwork -> context.getString(R.string.network_unavailable)
                isWifi -> context.getString(R.string.wifi)
                else -> context.getString(R.string.cellular_4g)
            }
        )
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(
            resolveSize(widthPx.toInt(), widthMeasureSpec),
            resolveSize(heightPx.toInt(), heightMeasureSpec)
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        backgroundRect.set(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawRoundRect(backgroundRect, height / 2f, height / 2f, backgroundPaint)

        drawCellularSignal(canvas)
        drawNetwork(canvas)
        drawBattery(canvas)

        if (isCharging) postInvalidateDelayed(50)
    }

    private fun drawCellularSignal(canvas: Canvas) {
        val left = dp(15f)
        val baseline = dp(37f)
        val barWidth = dp(3.5f)
        val gap = dp(2.5f)
        val maxHeight = dp(18f)

        for (index in 0 until 4) {
            val barHeight = maxHeight * (index + 1) / 4f
            iconPaint.style = Paint.Style.FILL
            iconPaint.color = if (index < signalLevel) Color.WHITE else 0x66FFFFFF
            canvas.drawRoundRect(
                left + index * (barWidth + gap),
                baseline - barHeight,
                left + index * (barWidth + gap) + barWidth,
                baseline,
                dp(1.2f),
                dp(1.2f),
                iconPaint
            )
        }
    }

    private fun drawNetwork(canvas: Canvas) {
        if (!hasNetwork) {
            iconPaint.color = 0x99FFFFFF.toInt()
            iconPaint.textSize = dp(11f)
            iconPaint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText("--", dp(57f), dp(31f), iconPaint)
            return
        }

        if (!isWifi) {
            iconPaint.color = Color.WHITE
            iconPaint.textSize = dp(12f)
            iconPaint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText("4G", dp(53f), dp(31f), iconPaint)
            return
        }

        val centerX = dp(63f)
        val centerY = dp(28f)
        iconPaint.color = Color.WHITE
        iconPaint.style = Paint.Style.STROKE
        iconPaint.strokeWidth = dp(2f)
        for (radius in floatArrayOf(5f, 10f, 15f)) {
            val r = dp(radius)
            val arc = RectF(centerX - r, centerY - r, centerX + r, centerY + r)
            canvas.drawArc(arc, 225f, 90f, false, iconPaint)
        }
        iconPaint.style = Paint.Style.FILL
        canvas.drawCircle(centerX, centerY + dp(2f), dp(1.8f), iconPaint)
    }

    private fun drawBattery(canvas: Canvas) {
        val left = dp(111f)
        val top = dp(11f)
        val bodyWidth = dp(62f)
        val bodyHeight = dp(28f)
        batteryRect.set(left, top, left + bodyWidth, top + bodyHeight)
        batteryInnerRect.set(
            left + dp(2.5f),
            top + dp(2.5f),
            left + bodyWidth - dp(2.5f),
            top + bodyHeight - dp(2.5f)
        )

        val cap = RectF(
            left + bodyWidth,
            top + dp(8f),
            left + bodyWidth + dp(4f),
            top + dp(20f)
        )
        iconPaint.style = Paint.Style.FILL
        iconPaint.color = 0x99FFFFFF.toInt()
        canvas.drawRoundRect(batteryInnerRect, dp(3f), dp(3f), iconPaint)

        val fillRight = batteryInnerRect.left + batteryInnerRect.width() * batteryPercent / 100f
        if (fillRight > batteryInnerRect.left) {
            val fill = RectF(
                batteryInnerRect.left,
                batteryInnerRect.top,
                fillRight,
                batteryInnerRect.bottom
            )
            batteryFillPaint.shader = if (isCharging) chargingShader(fill) else null
            batteryFillPaint.color = if (isCharging) Color.WHITE else when {
                batteryPercent <= 15 -> Color.rgb(255, 87, 87)
                else -> Color.rgb(49, 211, 131)
            }
            canvas.save()
            batteryClipPath.reset()
            batteryClipPath.addRoundRect(
                batteryInnerRect,
                dp(3f),
                dp(3f),
                Path.Direction.CW
            )
            canvas.clipPath(batteryClipPath)
            canvas.drawRect(fill, batteryFillPaint)
            canvas.restore()
            batteryFillPaint.shader = null
        }

        iconPaint.color = Color.WHITE
        canvas.drawRoundRect(batteryRect, dp(5f), dp(5f), batteryOutlinePaint)
        canvas.drawRoundRect(cap, dp(2f), dp(2f), iconPaint)

        val percentText = "$batteryPercent%"
        percentPaint.color = if (isCharging) Color.rgb(20, 67, 55) else Color.WHITE
        canvas.drawText(
            percentText,
            left + dp(21f),
            top + dp(18.5f),
            percentPaint
        )

        if (isCharging) drawLightning(canvas, left + dp(45f), top + dp(14f))
    }

    private fun chargingShader(fill: RectF): Shader {
        val phase = (SystemClock.uptimeMillis() % 1100L) / 1100f
        val shift = fill.width() * phase
        val shader = LinearGradient(
            fill.left - shift,
            0f,
            fill.right + dp(24f) - shift,
            0f,
            intArrayOf(Color.rgb(28, 198, 112), Color.rgb(106, 255, 178), Color.rgb(30, 190, 218)),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        return shader
    }

    private fun drawLightning(canvas: Canvas, centerX: Float, centerY: Float) {
        val pulse = (sin(SystemClock.uptimeMillis() / 170.0) + 1.0) / 2.0
        boltPaint.color = Color.rgb(
            (255 - 30 * pulse).toInt(),
            (255 - 5 * pulse).toInt(),
            (255 - 130 * pulse).toInt()
        )
        boltPath.reset()
        boltPath.moveTo(centerX + dp(1f), centerY - dp(8f))
        boltPath.lineTo(centerX - dp(5f), centerY + dp(1f))
        boltPath.lineTo(centerX - dp(1f), centerY + dp(1f))
        boltPath.lineTo(centerX - dp(3f), centerY + dp(8f))
        boltPath.lineTo(centerX + dp(5f), centerY - dp(2f))
        boltPath.lineTo(centerX + dp(1f), centerY - dp(2f))
        boltPath.close()
        canvas.drawPath(boltPath, boltPaint)
    }

    private fun dp(value: Float): Float = value * density
}
