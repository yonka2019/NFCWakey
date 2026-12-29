package com.sudox.nfcwakey.alarm.activealarm

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.SystemClock
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.withClip
import androidx.core.graphics.withSave
import com.sudox.nfcwakey.R
import com.sudox.nfcwakey.view.calcContrastColor

/**
 * Button to dismiss an alarm: hold it for a second, or slide it to the other side. A short
 * touch does nothing.
 *
 * The click listener is called when it is done. A screen reader clicks it directly.
 */
class NacDismissView @JvmOverloads constructor(
	context: Context,
	attrs: AttributeSet? = null
) : View(context, attrs)
{

	/**
	 * Whether to slide, instead of hold.
	 */
	var isSlide = false
		set(value)
		{
			field = value
			invalidate()
		}

	/**
	 * Color of the button.
	 */
	var color = Color.WHITE
		set(value)
		{
			field = value
			invalidate()
		}

	/**
	 * Called when the progress changes, from 0 to 1.
	 */
	var onProgressListener: ((Float) -> Unit)? = null

	/**
	 * Progress from 0 to 1.
	 */
	private var progress = 0f
		set(value)
		{
			field = value
			onProgressListener?.invoke(value)
			invalidate()
		}

	/**
	 * Touch.
	 */
	private var isTouched = false
	private var startTime = 0L
	private var startX = 0f
	private var backAnimator: ValueAnimator? = null

	/**
	 * Paints.
	 */
	private val dp = resources.displayMetrics.density
	private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
	private val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
		style = Paint.Style.STROKE
		strokeCap = Paint.Cap.ROUND
		strokeJoin = Paint.Join.ROUND
		strokeWidth = 2.5f * dp
	}
	private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
		textAlign = Paint.Align.CENTER
		typeface = ResourcesCompat.getFont(context, R.font.text_medium)
		fontVariationSettings = "'wght' 500"
	}
	private val path = Path()

	/**
	 * Size of the round part to slide, and how far it can go.
	 */
	private val knob: Float
		get() = height - 2 * KNOB_MARGIN * dp
	private val travel: Float
		get() = width - 2 * KNOB_MARGIN * dp - knob

	/**
	 * Whether the start is on the right.
	 */
	private val isRtl: Boolean
		get() = layoutDirection == LAYOUT_DIRECTION_RTL

	/**
	 * Progress of the hold. It does not use an animator, because that would end right away
	 * when the animations of the phone are off.
	 */
	private val holdRunnable = object : Runnable
	{
		override fun run()
		{
			if (!isTouched)
			{
				return
			}

			progress = ((SystemClock.uptimeMillis() - startTime) / HOLD_MILLIS).coerceAtMost(1f)

			if (progress >= 1f) finish() else postOnAnimation(this)
		}
	}

	/**
	 * Constructor.
	 */
	init
	{
		isClickable = true
		isFocusable = true
	}

	/**
	 * Handle a touch.
	 */
	override fun onTouchEvent(event: MotionEvent): Boolean
	{
		// Distance from the start
		val x = if (isRtl) width - event.x else event.x

		when (event.actionMasked)
		{
			MotionEvent.ACTION_DOWN ->
			{
				// A slide has to start at the round part
				if (isSlide && (x > knob + 3 * KNOB_MARGIN * dp))
				{
					return true
				}

				backAnimator?.cancel()
				parent?.requestDisallowInterceptTouchEvent(true)
				isTouched = true
				startTime = SystemClock.uptimeMillis()
				startX = x
				progress = 0f

				if (!isSlide) postOnAnimation(holdRunnable)
			}

			MotionEvent.ACTION_MOVE ->
			{
				if (isTouched && isSlide)
				{
					progress = ((x - startX) / travel).coerceIn(0f, 1f)

					if (progress >= 1f) finish()
				}
				// Finger left the button
				else if (isTouched && !isInside(event))
				{
					goBack()
				}
			}

			MotionEvent.ACTION_UP ->
			{
				if (isTouched && isSlide && (progress >= SLIDE_DONE)) finish() else goBack()
			}

			MotionEvent.ACTION_CANCEL -> goBack()
		}

		return true
	}

	/**
	 * Check if a touch is on the button, or almost.
	 */
	private fun isInside(event: MotionEvent): Boolean
	{
		val slop = TOUCH_SLOP * dp

		return (event.x >= -slop) && (event.x <= width + slop) && (event.y >= -slop) && (event.y <= height + slop)
	}

	/**
	 * Dismiss. This is called only once for each touch.
	 */
	private fun finish()
	{
		isTouched = false
		progress = 1f
		performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
		performClick()
	}

	/**
	 * Go back to the start.
	 */
	private fun goBack()
	{
		if (!isTouched)
		{
			return
		}

		isTouched = false
		backAnimator = ValueAnimator.ofFloat(progress, 0f).apply {
			duration = 200
			addUpdateListener { progress = it.animatedValue as Float }
			start()
		}
	}

	/**
	 * Called when the view is detached.
	 */
	override fun onDetachedFromWindow()
	{
		isTouched = false
		backAnimator?.cancel()
		super.onDetachedFromWindow()
	}

	/**
	 * Draw the button.
	 */
	override fun onDraw(canvas: Canvas)
	{
		super.onDraw(canvas)

		if (isSlide) drawSlide(canvas) else drawHold(canvas)
	}

	/**
	 * Draw the button to hold. It fills up from the start.
	 */
	private fun drawHold(canvas: Canvas)
	{
		val w = width.toFloat()
		val h = height.toFloat()
		val textColor = calcContrastColor(color)
		val fillColor = if (ColorUtils.calculateLuminance(textColor) < 0.5) Color.WHITE else Color.BLACK

		path.rewind()
		path.addRoundRect(0f, 0f, w, h, h / 2, h / 2, Path.Direction.CW)
		paint.color = color
		canvas.drawPath(path, paint)

		if (progress > 0f)
		{
			paint.color = ColorUtils.blendARGB(color, fillColor, 0.45f)
			canvas.withClip(path) {
				if (isRtl) drawRect(w * (1 - progress), 0f, w, h, paint) else drawRect(0f, 0f, w * progress, h, paint)
			}
		}

		drawText(canvas, R.string.action_hold_to_dismiss, textColor, w / 2, w - h)
	}

	/**
	 * Draw the button to slide.
	 */
	private fun drawSlide(canvas: Canvas)
	{
		val w = width.toFloat()
		val h = height.toFloat()
		val margin = KNOB_MARGIN * dp
		val x = margin + travel * progress + knob / 2
		val center = (w + knob) / 2

		paint.color = TRACK_COLOR
		canvas.drawRoundRect(0f, 0f, w, h, h / 2, h / 2, paint)

		// The text fades while the user slides
		val textColor = ColorUtils.setAlphaComponent(Color.WHITE, (220 * (1 - progress)).toInt())
		drawText(canvas, R.string.description_slide_to_dismiss, textColor, if (isRtl) w - center else center, w - 2 * knob)

		canvas.withSave {
			if (isRtl) scale(-1f, 1f, w / 2, h / 2)

			paint.color = color
			drawCircle(x, h / 2, knob / 2, paint)

			// Arrow
			val s = 5 * dp
			path.rewind()
			path.moveTo(x - s / 2, h / 2 - s)
			path.lineTo(x + s / 2, h / 2)
			path.lineTo(x - s / 2, h / 2 + s)
			arrowPaint.color = calcContrastColor(color)
			drawPath(path, arrowPaint)
		}
	}

	/**
	 * Draw a text in the middle of the height. A long text gets smaller.
	 */
	private fun drawText(canvas: Canvas, textId: Int, textColor: Int, x: Float, room: Float)
	{
		val text = context.getString(textId)

		textPaint.color = textColor
		textPaint.textSize = resources.getDimension(R.dimen.tsz_medium)

		val w = textPaint.measureText(text)

		if (w > room)
		{
			textPaint.textSize *= room / w
		}

		canvas.drawText(text, x, height / 2f - (textPaint.ascent() + textPaint.descent()) / 2, textPaint)
	}

	companion object
	{

		/**
		 * How long to hold the button.
		 */
		private const val HOLD_MILLIS = 1000f

		/**
		 * How far to slide before letting go.
		 */
		private const val SLIDE_DONE = 0.85f

		/**
		 * Sizes in dp.
		 */
		private const val KNOB_MARGIN = 6f
		private const val TOUCH_SLOP = 24f

		/**
		 * Color of the track.
		 */
		private const val TRACK_COLOR = 0x2EFFFFFF

	}

}
