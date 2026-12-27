package com.sudox.nfcwakey.alarm.activealarm

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.content.ContextCompat
import com.sudox.nfcwakey.R
import kotlin.math.PI
import kotlin.math.sin

/**
 * Sunrise behind a ringing alarm. The bottom of the view is the horizon.
 *
 * The sun rises while the user slides to dismiss, and sets while the user slides to snooze.
 */
class NacSunriseView @JvmOverloads constructor(
	context: Context,
	attrs: AttributeSet? = null
) : View(context, attrs)
{

	/**
	 * Pixels in a dp, smaller when there is little room.
	 */
	private var dp = resources.displayMetrics.density

	/**
	 * Paints.
	 */
	private val skyPaint = Paint(Paint.DITHER_FLAG)
	private val glowPaint = Paint(Paint.DITHER_FLAG)
	private val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
		color = ContextCompat.getColor(context, R.color.yellow)
	}
	private val nightPaint = Paint().apply {
		color = ContextCompat.getColor(context, R.color.black)
	}
	private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
		color = ARC_COLOR
		strokeCap = Paint.Cap.ROUND
		style = Paint.Style.STROKE
	}

	/**
	 * How far the user slid, from -1 (snooze) to 1 (dismiss).
	 */
	var slide = 0f
		set(value)
		{
			if (field != value)
			{
				field = value
				invalidate()
			}
		}

	/**
	 * Whether to show the NFC waves above the sun.
	 */
	var shouldShowWaves = false
		set(value)
		{
			field = value
			updateAnimator()
			invalidate()
		}

	/**
	 * Animator of the NFC waves, and its value.
	 */
	private var waveAnimator: ValueAnimator? = null
	private var wave = 0f

	/**
	 * Start or stop the animator of the NFC waves.
	 */
	private fun updateAnimator()
	{
		waveAnimator?.cancel()
		waveAnimator = null

		// The waves stand still when animations are off
		if (!shouldShowWaves || !isAttachedToWindow || !ValueAnimator.areAnimatorsEnabled())
		{
			return
		}

		waveAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
			duration = 1800
			interpolator = LinearInterpolator()
			repeatCount = ValueAnimator.INFINITE
			addUpdateListener {
				wave = it.animatedValue as Float
				invalidate()
			}
			start()
		}
	}

	/**
	 * Called when the view is attached.
	 */
	override fun onAttachedToWindow()
	{
		super.onAttachedToWindow()
		updateAnimator()
	}

	/**
	 * Called when the view is detached.
	 */
	override fun onDetachedFromWindow()
	{
		waveAnimator?.cancel()
		waveAnimator = null
		super.onDetachedFromWindow()
	}

	/**
	 * Called when the size changes.
	 */
	override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int)
	{
		super.onSizeChanged(w, h, oldw, oldh)

		val density = resources.displayMetrics.density
		val scale = (h / (FULL_HEIGHT * density)).coerceIn(MIN_SCALE, 1f)

		dp = density * scale
		skyPaint.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), SKY, STOPS, Shader.TileMode.CLAMP)
		glowPaint.shader = RadialGradient(0f, 0f, GLOW_RADIUS * dp,
			intArrayOf(0x73FFE3A6, 0x59FFE3A6, 0x00FFE3A6),
			floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
	}

	/**
	 * Draw the sunrise.
	 */
	override fun onDraw(canvas: Canvas)
	{
		super.onDraw(canvas)

		val w = width.toFloat()
		val h = height.toFloat()
		val snooze = (-slide).coerceIn(0f, 1f)
		val dismiss = slide.coerceIn(0f, 1f)
		val sunX = w / 2
		val sunY = h + (SUN_OFFSET + SNOOZE_DISTANCE * snooze - DISMISS_DISTANCE * dismiss) * dp

		canvas.save()

		// Nothing goes below the horizon
		canvas.clipRect(0f, 0f, w, h)

		// Sky. It goes dark on the way to a snooze
		canvas.drawRect(0f, 0f, w, h, skyPaint)

		if (snooze > 0f)
		{
			nightPaint.alpha = (255 * NIGHT_ALPHA * snooze).toInt()
			canvas.drawRect(0f, 0f, w, h, nightPaint)
		}

		// Sun
		canvas.save()
		canvas.translate(sunX, sunY)
		canvas.drawCircle(0f, 0f, GLOW_RADIUS * dp, glowPaint)
		canvas.drawCircle(0f, 0f, SUN_RADIUS * dp, sunPaint)

		// NFC waves
		if (shouldShowWaves)
		{
			arcPaint.strokeWidth = 7 * dp

			ARC_RADII.forEachIndexed { i, radius ->
				val r = radius * dp
				arcPaint.alpha = calcWaveAlpha(i)
				canvas.drawArc(-r, -r, r, r, 205f, 130f, false, arcPaint)
			}
		}

		canvas.restore()
		canvas.restore()
	}

	/**
	 * Calculate the alpha of a wave. The outer wave comes a little later.
	 */
	private fun calcWaveAlpha(index: Int): Int
	{
		if (waveAnimator == null)
		{
			return 255
		}

		val value = sin((wave - 0.14f * index) * 2 * PI).toFloat()

		return (255 * (0.65f + 0.35f * value)).toInt()
	}

	companion object
	{

		/**
		 * Height at which everything has its full size, and the smallest scale below it.
		 */
		private const val FULL_HEIGHT = 560f
		private const val MIN_SCALE = 0.5f

		/**
		 * Sizes in dp.
		 */
		private const val SUN_RADIUS = 70f
		private const val GLOW_RADIUS = 150f
		private const val SUN_OFFSET = -10f
		private const val DISMISS_DISTANCE = 120f
		private const val SNOOZE_DISTANCE = 100f
		private val ARC_RADII = floatArrayOf(86f, 108f)

		/**
		 * How dark the sky gets when the user slides all the way to snooze.
		 */
		private const val NIGHT_ALPHA = 0.7f

		/**
		 * Colors, the sky from top to bottom.
		 */
		private val ARC_COLOR = Color.rgb(255, 241, 214)
		private val STOPS = floatArrayOf(0f, 0.43f, 0.745f, 0.915f, 1f)
		private val SKY = intArrayOf(0xFF27346E.toInt(), 0xFF5C4F86.toInt(), 0xFFB4527A.toInt(), 0xFFF58A5B.toInt(), 0xFFFFC46B.toInt())

	}

}
