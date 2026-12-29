package com.sudox.nfcwakey.alarm.activealarm

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import com.sudox.nfcwakey.R
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Picture behind a ringing alarm.
 *
 * The sizes are from a design of 300 x 650, and scaled to the view.
 */
class NacAlarmSceneView @JvmOverloads constructor(
	context: Context,
	attrs: AttributeSet? = null
) : View(context, attrs)
{

	/**
	 * Which picture to draw.
	 */
	var screen = NacAlarmScreen.SUNRISE
		set(value)
		{
			field = value
			updateAnimator()
			invalidate()
		}

	/**
	 * Color of the rings.
	 */
	var ringColor = ContextCompat.getColor(context, R.color.accent)

	/**
	 * How far the user is with the dismiss, from 0 to 1.
	 */
	var progress = 0f
		set(value)
		{
			field = value
			invalidate()
		}

	/**
	 * Area above or next to the buttons, and the part of it for the picture or the time.
	 */
	private val area = RectF()
	private val art = RectF()

	/**
	 * Paints.
	 */
	private val skyPaint = Paint(Paint.DITHER_FLAG)
	private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
	private val glowPaint = Paint(Paint.DITHER_FLAG)
	private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
		style = Paint.Style.STROKE
		strokeCap = Paint.Cap.ROUND
		strokeJoin = Paint.Join.ROUND
	}
	private val path = Path()
	private val cutPath = Path()

	/**
	 * Animator of the picture, and its value from 0 to 1.
	 */
	private var animator: ValueAnimator? = null
	private var time = 0f

	/**
	 * Set where the texts are, so that the picture goes around them.
	 */
	fun setAreas(newArea: RectF, newArt: RectF)
	{
		if ((area != newArea) || (art != newArt))
		{
			area.set(newArea)
			art.set(newArt)
			setupShaders()
			invalidate()
		}
	}

	/**
	 * Start or stop the animator.
	 */
	private fun updateAnimator()
	{
		animator?.cancel()
		animator = null

		val millis = when (screen)
		{
			NacAlarmScreen.RINGS  -> 2400L
			NacAlarmScreen.WAVE   -> 4000L
			NacAlarmScreen.AURORA -> 12000L
			else                  -> return
		}

		// The picture stands still when animations are off
		if (!isAttachedToWindow || !ValueAnimator.areAnimatorsEnabled())
		{
			return
		}

		animator = ValueAnimator.ofFloat(0f, 1f).apply {
			duration = millis
			interpolator = LinearInterpolator()
			repeatCount = ValueAnimator.INFINITE
			addUpdateListener {
				time = it.animatedValue as Float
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
		animator?.cancel()
		animator = null
		super.onDetachedFromWindow()
	}

	/**
	 * Called when the size changes.
	 */
	override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int)
	{
		super.onSizeChanged(w, h, oldw, oldh)
		setupShaders()
	}

	/**
	 * Setup the colors of the sky.
	 */
	private fun setupShaders()
	{
		val w = width.toFloat()
		val h = height.toFloat()

		if ((w <= 0f) || (h <= 0f))
		{
			return
		}

		skyPaint.shader = when (screen)
		{
			NacAlarmScreen.SUNRISE   -> sky(h, SUNRISE_COLORS, SUNRISE_STOPS)
			NacAlarmScreen.RINGS     -> RadialGradient(art.centerX(), art.centerY(), hypot(w / 2, 0.6f * h),
				RINGS_COLORS, RINGS_STOPS, Shader.TileMode.CLAMP)
			NacAlarmScreen.MOON      -> sky(h, MOON_COLORS, MOON_STOPS)
			NacAlarmScreen.WAVE      -> sky(h, WAVE_COLORS, MOON_STOPS)
			NacAlarmScreen.MOUNTAINS -> sky(h, MOUNTAINS_COLORS, MOUNTAINS_STOPS)
			NacAlarmScreen.AURORA    -> null
		}
	}

	/**
	 * Sky from top to bottom.
	 */
	private fun sky(h: Float, colors: IntArray, stops: FloatArray) =
		LinearGradient(0f, 0f, 0f, h, colors, stops, Shader.TileMode.CLAMP)

	/**
	 * Draw the picture.
	 */
	override fun onDraw(canvas: Canvas)
	{
		super.onDraw(canvas)

		if (screen == NacAlarmScreen.AURORA)
		{
			canvas.drawColor(AURORA_BACKGROUND)
		}
		else
		{
			canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), skyPaint)
		}

		when (screen)
		{
			NacAlarmScreen.SUNRISE   -> drawSunrise(canvas)
			NacAlarmScreen.RINGS     -> drawRings(canvas)
			NacAlarmScreen.MOON      -> drawMoon(canvas)
			NacAlarmScreen.WAVE      -> drawWave(canvas)
			NacAlarmScreen.MOUNTAINS -> drawMountains(canvas)
			NacAlarmScreen.AURORA    -> drawAurora(canvas)
		}
	}

	/**
	 * Draw a sun with a glow around it.
	 */
	private fun drawSun(canvas: Canvas, x: Float, y: Float, radius: Float)
	{
		drawGlow(canvas, x, y, 1.9f * radius, SUN_COLOR, 0.65f)
		fillPaint.color = SUN_COLOR
		canvas.drawCircle(x, y, radius, fillPaint)
	}

	/**
	 * Draw a round light that fades to its edge.
	 */
	private fun drawGlow(canvas: Canvas, x: Float, y: Float, radius: Float, color: Int, alpha: Float)
	{
		if (radius <= 0f)
		{
			return
		}

		glowPaint.shader = RadialGradient(x, y, radius,
			intArrayOf(withAlpha(color, alpha), withAlpha(color, 0.55f * alpha), withAlpha(color, 0f)),
			GLOW_STOPS, Shader.TileMode.CLAMP)
		canvas.drawCircle(x, y, radius, glowPaint)
	}

	/**
	 * Sun that rises from behind the buttons while the user holds dismiss.
	 */
	private fun drawSunrise(canvas: Canvas)
	{
		val radius = min(0.267f * area.width(), 0.7f * (area.bottom - art.bottom)).coerceAtLeast(0f)

		drawSun(canvas, area.centerX(), area.bottom - (0.22f + 0.35f * progress) * radius, radius)
	}

	/**
	 * Rings around the time.
	 */
	private fun drawRings(canvas: Canvas)
	{
		val radius = ringRadius(area, art)

		linePaint.strokeWidth = 0.014f * radius

		RING_SIZES.forEachIndexed { i, size ->
			val pulse = if (animator == null) 0f else sin(2 * PI * (time + 0.15 * i)).toFloat()
			val alpha = 0.18f + 0.2f * i + 0.12f * pulse + 0.4f * progress

			linePaint.color = withAlpha(ringColor, alpha.coerceIn(0f, 1f))
			canvas.drawCircle(art.centerX(), art.centerY(), size * radius, linePaint)
		}
	}

	/**
	 * Moon, stars and hills.
	 */
	private fun drawMoon(canvas: Canvas)
	{
		val sx = width / 300f
		val sy = height / 650f

		// Stars
		STARS.forEach { (x, y, alpha) ->
			fillPaint.color = withAlpha(STAR_COLOR, alpha)
			canvas.drawCircle(x * width, 0.62f * y * height, 1.1f * min(sx, sy), fillPaint)
		}

		// Moon, between the top and the time
		val room = art.top - area.top
		val radius = min(0.123f * area.width(), 0.42f * room)

		if (radius > 0f)
		{
			val x = area.right - 1.95f * radius
			val y = area.top + room / 2

			path.rewind()
			path.addCircle(x, y, radius, Path.Direction.CW)
			cutPath.rewind()
			cutPath.addCircle(x - 0.5f * radius, y - 0.2f * radius, radius, Path.Direction.CW)
			path.op(cutPath, Path.Op.DIFFERENCE)
			fillPaint.color = SUN_COLOR
			canvas.drawPath(path, fillPaint)
		}

		// Hills
		canvas.save()
		canvas.translate(0f, height - 250f * sy)
		canvas.scale(sx, sy)
		drawHill(canvas, 0xFF10132C.toInt(), 90f, floatArrayOf(60f, 30f, 140f, 80f, 220f, 130f, 300f, 50f))
		drawHill(canvas, 0xFF0A0C1E.toInt(), 140f, floatArrayOf(90f, 80f, 180f, 130f, 270f, 180f, 300f, 110f))
		canvas.restore()
	}

	/**
	 * Draw a hill of two curves.
	 */
	private fun drawHill(canvas: Canvas, color: Int, start: Float, p: FloatArray)
	{
		path.rewind()
		path.moveTo(0f, start)
		path.quadTo(p[0], p[1], p[2], p[3])
		path.quadTo(p[4], p[5], p[6], p[7])
		path.lineTo(300f, 251f)
		path.lineTo(0f, 251f)
		path.close()
		fillPaint.color = color
		canvas.drawPath(path, fillPaint)
	}

	/**
	 * Wave of the app icon. It gets higher while the user slides.
	 */
	private fun drawWave(canvas: Canvas)
	{
		val u = area.width() / 300f
		val height = min(55f * u, 0.4f * art.height())

		if (height <= 0f)
		{
			return
		}

		drawSine(canvas, (0.5f + 0.1f * progress) * height, 5f * u, withAlpha(WAVE_COLOR, 0.25f))
		drawSine(canvas, (0.8f + 0.2f * progress) * height, 9f * u, WAVE_COLOR)
	}

	/**
	 * Draw a line in the shape of a sine.
	 */
	private fun drawSine(canvas: Canvas, amplitude: Float, stroke: Float, color: Int)
	{
		val length = 0.483f * area.width()
		val step = length / 40
		var x = area.left - length

		path.rewind()

		while (x <= area.right + length)
		{
			val y = art.centerY() - amplitude * sin(2 * PI * (x / length - time)).toFloat()

			if (path.isEmpty) path.moveTo(x, y) else path.lineTo(x, y)
			x += step
		}

		linePaint.strokeWidth = stroke
		linePaint.color = color

		// Fade out before the buttons, when they are next to the wave
		if (area.right < width)
		{
			linePaint.shader = LinearGradient(area.right - length, 0f, area.right, 0f,
				color, withAlpha(color, 0f), Shader.TileMode.CLAMP)
		}

		canvas.drawPath(path, linePaint)
		linePaint.shader = null
	}

	/**
	 * Sunrise behind mountains.
	 */
	private fun drawMountains(canvas: Canvas)
	{
		val sx = width / 300f
		val sy = height / 650f

		drawSun(canvas, area.left + 0.71f * area.width(), (299f - 45f * progress) * sy, 37f * min(sx, sy))

		canvas.save()
		canvas.translate(0f, height - 370f * sy)
		canvas.scale(sx, sy)

		MOUNTAINS.forEach { (color, points) ->
			path.rewind()
			path.moveTo(0f, 371f)

			for (i in points.indices step 2)
			{
				path.lineTo(points[i], points[i + 1])
			}

			path.lineTo(300f, 371f)
			path.close()
			fillPaint.color = color
			canvas.drawPath(path, fillPaint)
		}

		canvas.restore()
	}

	/**
	 * Slow colored lights.
	 */
	private fun drawAurora(canvas: Canvas)
	{
		val sx = width / 300f
		val sy = height / 650f
		val u = sqrt(sx * sy)
		val move = 16f * sin(2 * PI * time).toFloat()

		drawGlow(canvas, (70f + move) * sx, 170f * sy, 215f * u, 0xFF54AD90.toInt(), 0.75f)
		drawGlow(canvas, (250f - move) * sx, (220f + move) * sy, 205f * u, 0xFF4DA0FF.toInt(), 0.6f)
		drawGlow(canvas, (130f + move) * sx, (335f - move) * sy, 185f * u, 0xFF7A4BD0.toInt(), 0.6f)
	}

	/**
	 * Draw a small picture of a screen.
	 */
	fun toBitmap(w: Int, h: Int): Bitmap
	{
		val newArea = RectF(0f, 0.08f * h, w.toFloat(), 0.62f * h)
		val newArt = when (screen)
		{
			NacAlarmScreen.RINGS, NacAlarmScreen.WAVE -> newArea
			NacAlarmScreen.MOON                       -> RectF(0f, 0.36f * h, w.toFloat(), 0.5f * h)
			else                                      -> RectF(0f, 0.12f * h, w.toFloat(), 0.26f * h)
		}

		layout(0, 0, w, h)
		setAreas(newArea, newArt)

		return createBitmap(w, h).also { draw(Canvas(it)) }
	}

	companion object
	{

		/**
		 * Colors.
		 */
		private const val SUN_COLOR = 0xFFFFE1A4.toInt()
		private const val STAR_COLOR = 0xFFFFFFFF.toInt()
		private const val WAVE_COLOR = 0xFFFFB84D.toInt()
		private const val AURORA_BACKGROUND = 0xFF05080F.toInt()

		private val SUNRISE_COLORS = intArrayOf(0xFF27356F.toInt(), 0xFF6A4F8A.toInt(), 0xFFC2557A.toInt(), 0xFFF58B5A.toInt(), 0xFFFFC36A.toInt())
		private val SUNRISE_STOPS = floatArrayOf(0f, 0.3f, 0.55f, 0.72f, 1f)
		private val RINGS_COLORS = intArrayOf(0xFF1C2C66.toInt(), 0xFF0B0D1C.toInt(), 0xFF000000.toInt())
		private val RINGS_STOPS = floatArrayOf(0f, 0.6f, 1f)
		private val MOON_COLORS = intArrayOf(0xFF070A1A.toInt(), 0xFF141A3C.toInt(), 0xFF2A2350.toInt())
		private val MOON_STOPS = floatArrayOf(0f, 0.6f, 1f)
		private val WAVE_COLORS = intArrayOf(0xFF22275A.toInt(), 0xFF3A2A5C.toInt(), 0xFF150F26.toInt())
		private val MOUNTAINS_COLORS = intArrayOf(0xFF20305F.toInt(), 0xFF7C5A94.toInt(), 0xFFEE8A6A.toInt(), 0xFFFFC98A.toInt())
		private val MOUNTAINS_STOPS = floatArrayOf(0f, 0.38f, 0.6f, 1f)
		private val GLOW_STOPS = floatArrayOf(0f, 0.5f, 1f)

		/**
		 * Mountains from the back to the front.
		 */
		private val MOUNTAINS = listOf(
			0xFF6B4A80.toInt() to floatArrayOf(0f, 110f, 60f, 50f, 104f, 92f, 168f, 20f, 236f, 96f, 300f, 58f),
			0xFF3D3163.toInt() to floatArrayOf(0f, 180f, 70f, 116f, 132f, 168f, 206f, 104f, 300f, 176f),
			0xFF151430.toInt() to floatArrayOf(0f, 236f, 90f, 182f, 180f, 226f, 300f, 176f))

		/**
		 * Stars: x, y and alpha. The same ones each time.
		 */
		private val STARS = Random(7).let { r ->
			List(46) { Triple(r.nextFloat(), r.nextFloat(), 0.25f + 0.6f * r.nextFloat()) }
		}

		/**
		 * Sizes of the rings, from the outer one to the inner one.
		 */
		private val RING_SIZES = floatArrayOf(1f, 0.85f, 0.7f)

		/**
		 * Radius of the outer ring.
		 */
		private fun ringRadius(area: RectF, art: RectF): Float =
			min(0.483f * area.width(), 0.49f * art.height()).coerceAtLeast(0f)

		/**
		 * Radius inside the inner ring, for the time.
		 */
		fun innerRingRadius(area: RectF, art: RectF): Float = RING_SIZES.last() * ringRadius(area, art)

		/**
		 * Set the alpha of a color, from 0 to 1.
		 */
		private fun withAlpha(color: Int, alpha: Float): Int =
			(color and 0xFFFFFF) or ((255 * alpha).toInt() shl 24)

	}

}
