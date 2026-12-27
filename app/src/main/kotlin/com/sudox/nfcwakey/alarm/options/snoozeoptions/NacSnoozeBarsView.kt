package com.sudox.nfcwakey.alarm.options.snoozeoptions

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import android.view.animation.PathInterpolator
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import com.sudox.nfcwakey.R
import com.sudox.nfcwakey.alarm.db.MIN_DECREASED_SNOOZE

/**
 * Bars that show how long each snooze is, first to last.
 */
class NacSnoozeBarsView @JvmOverloads constructor(
	context: Context,
	attrs: AttributeSet? = null
) : View(context, attrs)
{

	/**
	 * Pixels in a dp.
	 */
	private val dp = resources.displayMetrics.density

	/**
	 * Paints.
	 */
	private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
	private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
		color = ContextCompat.getColor(context, R.color.white)
		textAlign = Paint.Align.CENTER
		textSize = resources.getDimension(R.dimen.tsz_normal)
		typeface = ResourcesCompat.getFont(context, R.font.plex_sans)
		fontVariationSettings = "'wght' 300"
	}

	/**
	 * Color of the first bar, the shorter bars, and the bars that cannot get any shorter.
	 */
	private var firstColor = ContextCompat.getColor(context, R.color.accent)
	private var nextColor = firstColor
	private val lastColor = ContextCompat.getColor(context, R.color.gray_bar)

	/**
	 * Length of each snooze. [Units: sec]
	 */
	private var lengths: List<Int> = emptyList()

	/**
	 * Height of each bar on the screen, from 0 to 1.
	 */
	private var shown = FloatArray(0)

	/**
	 * Animator for when the lengths change.
	 */
	private var animator: ValueAnimator? = null

	/**
	 * Set the color of the first bar.
	 */
	fun setThemeColor(color: Int)
	{
		firstColor = color
		nextColor = ColorUtils.blendARGB(color, ContextCompat.getColor(context, R.color.black), 0.25f)
		invalidate()
	}

	/**
	 * Set the length of each snooze. The bars move to their new height.
	 */
	fun setLengths(newLengths: List<Int>)
	{
		if (newLengths == lengths)
		{
			return
		}

		val first = newLengths.firstOrNull()?.coerceAtLeast(1) ?: 1
		val from = FloatArray(newLengths.size) { shown.getOrElse(it) { 0f } }
		val to = FloatArray(newLengths.size) { newLengths[it] / first.toFloat() }

		lengths = newLengths
		contentDescription = newLengths.joinToString { formatLength(it) }
		shown = from

		animator?.cancel()
		animator = ValueAnimator.ofFloat(0f, 1f).apply {
			duration = 350
			interpolator = PathInterpolator(0.2f, 0.9f, 0.3f, 1f)
			addUpdateListener { animation ->
				val value = animation.animatedValue as Float
				shown = FloatArray(to.size) { from[it] + (to[it] - from[it]) * value }
				invalidate()
			}
			start()
		}
	}

	/**
	 * Called when the view is detached.
	 */
	override fun onDetachedFromWindow()
	{
		animator?.end()
		super.onDetachedFromWindow()
	}

	/**
	 * Draw the bars.
	 */
	override fun onDraw(canvas: Canvas)
	{
		super.onDraw(canvas)

		if (lengths.isEmpty())
		{
			return
		}

		val gap = 8 * dp
		val radius = 12 * dp
		val barWidth = (width - gap * (lengths.size - 1)) / lengths.size
		val textHeight = textPaint.fontMetrics.let { it.descent - it.ascent }
		val maxHeight = height - textHeight - 4 * dp

		lengths.forEachIndexed { i, length ->

			val x = i * (barWidth + gap)
			val barHeight = (shown[i] * maxHeight).coerceAtLeast(8 * dp)
			val top = height - barHeight
			val r = minOf(radius, barHeight / 2, barWidth / 2)

			barPaint.color = when
			{
				i == 0 -> firstColor
				length <= MIN_DECREASED_SNOOZE -> lastColor
				else -> nextColor
			}

			canvas.drawRoundRect(x, top, x + barWidth, height.toFloat(), r, r, barPaint)
			canvas.drawText(formatLength(length), x + barWidth / 2, top - 4 * dp - textPaint.fontMetrics.descent, textPaint)

		}
	}

	/**
	 * Format a length, such as "7" for seven minutes or "7:30".
	 */
	private fun formatLength(seconds: Int): String
	{
		val sec = seconds % 60

		return if (sec == 0) "${seconds / 60}" else "%d:%02d".format(seconds / 60, sec)
	}

}
