package com.sudox.nfcwakey.alarm.sky

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import com.google.android.material.appbar.AppBarLayout
import com.sudox.nfcwakey.R
import kotlin.math.abs

/**
 * Night sky above the alarm list. It fades to black.
 *
 * When it is inside an AppBarLayout and gets scrolled away, the time fades out and the
 * message moves to the part that stays visible.
 */
class NacSkyView @JvmOverloads constructor(
	context: Context,
	attrs: AttributeSet? = null
	// Constructor
) : FrameLayout(context, attrs),
	// Interface
	AppBarLayout.OnOffsetChangedListener
{

	/**
	 * Pixels in a dp.
	 */
	private val dp = resources.displayMetrics.density

	/**
	 * Background color of the app.
	 */
	private val baseColor = ContextCompat.getColor(context, R.color.black)

	/**
	 * Paints.
	 */
	private val skyPaint = Paint(Paint.DITHER_FLAG)
	private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
	private val coverPaint = Paint().apply { color = baseColor }

	/**
	 * Views inside the sky.
	 */
	private var timeView: View? = null
	private var messageView: View? = null

	/**
	 * How far the sky is scrolled away, from 0 to 1.
	 */
	private var collapsed = 0f

	/**
	 * Constructor.
	 */
	init
	{
		setWillNotDraw(false)
	}

	/**
	 * Called when all the children are inflated.
	 */
	override fun onFinishInflate()
	{
		super.onFinishInflate()

		timeView = findViewById(R.id.tv_next_time)
		messageView = findViewById(R.id.tv_next_alarm)
	}

	/**
	 * Called when the view is attached.
	 */
	override fun onAttachedToWindow()
	{
		super.onAttachedToWindow()
		(parent as? AppBarLayout)?.addOnOffsetChangedListener(this)
	}

	/**
	 * Called when the view is detached.
	 */
	override fun onDetachedFromWindow()
	{
		(parent as? AppBarLayout)?.removeOnOffsetChangedListener(this)
		super.onDetachedFromWindow()
	}

	/**
	 * Called when the size changes.
	 */
	override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int)
	{
		super.onSizeChanged(w, h, oldw, oldh)

		val nightColor = ContextCompat.getColor(context, R.color.sky_night)

		skyPaint.shader = LinearGradient(0f, 0f, 0f, h.toFloat(),
			intArrayOf(baseColor, nightColor, baseColor), null, Shader.TileMode.CLAMP)
	}

	/**
	 * Called when the children are placed.
	 */
	override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int)
	{
		super.onLayout(changed, left, top, right, bottom)
		moveViews()
	}

	/**
	 * Called when the sky is scrolled.
	 */
	override fun onOffsetChanged(appBarLayout: AppBarLayout, verticalOffset: Int)
	{
		val range = appBarLayout.totalScrollRange
		val value = if (range > 0) abs(verticalOffset) / range.toFloat() else 0f

		if (value != collapsed)
		{
			collapsed = value
			moveViews()
			invalidate()
		}
	}

	/**
	 * Fade the time and move the message to the part that stays visible.
	 */
	private fun moveViews()
	{
		timeView?.alpha = (1f - 1.8f * collapsed).coerceAtLeast(0f)

		messageView?.let {
			val target = height - minimumHeight + (minimumHeight - it.height) / 2f
			it.translationY = (target - it.top) * collapsed
		}
	}

	/**
	 * Draw the sky.
	 */
	override fun onDraw(canvas: Canvas)
	{
		super.onDraw(canvas)

		val w = width.toFloat()
		val h = height.toFloat()

		// Sky
		canvas.drawRect(0f, 0f, w, h, skyPaint)

		// Stars
		for (i in STARS.indices step 4)
		{
			starPaint.alpha = (255 * STARS[i + 3]).toInt()
			canvas.drawCircle(STARS[i] * w, STARS[i + 1] * dp, STARS[i + 2] * dp, starPaint)
		}

		// Cover everything when scrolled away
		if (collapsed > 0f)
		{
			coverPaint.alpha = (255 * collapsed).toInt()
			canvas.drawRect(0f, 0f, w, h, coverPaint)
		}
	}

	companion object
	{

		/**
		 * Stars: x as a part of the width, y in dp, radius in dp, alpha.
		 */
		private val STARS = floatArrayOf(
			0.444f, 41f, 1.7f, 0.35f, 0.115f, 23f, 0.8f, 0.7f,
			0.785f, 17f, 1f, 0.35f, 0.133f, 4f, 1.7f, 0.35f,
			0.336f, 26f, 1.7f, 0.35f, 0.762f, 34f, 1f, 0.35f,
			0.777f, 42f, 1.7f, 0.35f, 0.310f, 14f, 1f, 0.7f,
			0.569f, 39f, 0.8f, 0.7f, 0.754f, 21f, 1f, 0.35f,
			0.782f, 39f, 1f, 0.7f, 0.146f, 33f, 0.8f, 0.35f,
			0.831f, 25f, 1.7f, 0.9f, 0.431f, 12f, 1.7f, 0.7f,
			0.413f, 36f, 1f, 0.5f, 0.126f, 40f, 1.3f, 0.9f,
			0.469f, 39f, 1.7f, 0.7f, 0.818f, 21f, 0.8f, 0.9f,
			0.236f, 6f, 1.3f, 0.5f, 0.662f, 40f, 0.8f, 0.35f,
			0.751f, 39f, 1.3f, 0.7f, 0.931f, 99f, 1.7f, 0.9f,
			0.110f, 28f, 0.8f, 0.7f, 0.641f, 31f, 0.8f, 0.35f,
			0.979f, 189f, 1.3f, 0.9f, 0.392f, 36f, 1.7f, 0.7f
		)

	}

}
