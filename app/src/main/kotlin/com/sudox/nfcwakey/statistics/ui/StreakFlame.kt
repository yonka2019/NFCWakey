package com.sudox.nfcwakey.statistics.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import com.sudox.nfcwakey.wakey.ui.theme.LocalReducedMotion
import com.sudox.nfcwakey.wakey.ui.theme.NightOutline
import com.sudox.nfcwakey.wakey.ui.theme.NightSurfaceHigh
import com.sudox.nfcwakey.wakey.ui.theme.NightTextMuted
import com.sudox.nfcwakey.wakey.ui.theme.Sunrise
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal val Ember = Color(0xFFF2704F)
internal val Cream = Color(0xFFFFEBC2)

private const val TAU = 2f * PI.toFloat()

/** One clock for everything. Every count per loop is whole, so the wrap is seamless. */
private const val LOOP_MS = 60_000

/** The flame is drawn in a 120 x 150 box and sways around the middle of its base. */
private const val BOX_WIDTH = 120f
private const val BOX_HEIGHT = 150f
private val Base = Offset(60f, 146f)

private class Layer(data: String, val color: Color, val unlit: Color, val cycles: Int, val phase: Float) {
    val path = PathParser().parsePathString(data).toPath()
}

private val Layers = listOf(
    Layer(
        "M60 4C66 34 102 52 102 94C102 124 84 146 60 146C36 146 18 124 18 94C18 72 32 62 38 44C44 56 48 60 52 60C56 44 52 22 60 4Z",
        Ember, NightSurfaceHigh, cycles = 27, phase = 0f,
    ),
    Layer(
        "M60 50C66 68 86 78 86 104C86 126 74 140 60 140C46 140 34 126 34 104C34 90 44 84 48 74C52 80 56 80 57 76C59 68 57 60 60 50Z",
        Sunrise, NightOutline, cycles = 37, phase = 1.3f,
    ),
    Layer(
        "M60 92C64 100 73 106 73 119C73 131 67 137 60 137C53 137 47 131 47 119C47 108 56 104 60 92Z",
        Cream, Color(0xFF4A4A4E), cycles = 50, phase = 2.6f,
    ),
)

private class Spark(val x: Float, val y: Float, val radius: Float, val color: Color, val cycles: Int, val phase: Float)

private val Sparks = listOf(
    Spark(34f, 64f, 2.4f, Sunrise, 29, 0f),
    Spark(86f, 54f, 2f, Ember, 33, 0.3f),
    Spark(62f, 30f, 2f, Cream, 26, 0.55f),
    Spark(98f, 82f, 2.4f, Sunrise, 30, 0.75f),
    Spark(24f, 92f, 2f, Ember, 25, 0.45f),
)

/**
 * The streak as a flame. It grows until 7 in a row, and it is out at 0.
 *
 * @param entrance How far the entrance animation is, from 0 to 1. Read while drawing.
 */
@Composable
fun StreakFlame(streak: Int, entrance: () -> Float, modifier: Modifier = Modifier) {
    val isLit = streak > 0
    val still = LocalReducedMotion.current || !isLit
    val clock: State<Float>? = if (still) {
        null
    } else {
        rememberInfiniteTransition(label = "flame").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(LOOP_MS, easing = LinearEasing), RepeatMode.Restart),
            label = "flameClock",
        )
    }

    Canvas(modifier) {
        val t = clock?.value ?: 0f
        val fit = minOf(size.width / BOX_WIDTH, size.height / BOX_HEIGHT)
        val grown = 0.72f + 0.04f * minOf(streak, 7)

        withTransform({
            translate((size.width - BOX_WIDTH * fit) / 2f, size.height - BOX_HEIGHT * fit)
            scale(fit, fit, Offset.Zero)
            scale(grown, grown, Base)
        }) {
            for ((index, layer) in Layers.withIndex()) {
                // The layers light up one after the other, each a little past its size and back.
                val pop = overshoot(((entrance() - index * 0.08f) / 0.4f).coerceIn(0f, 1f))
                val wave = if (still) 0f else sin(TAU * layer.cycles * t + layer.phase)
                val sway = if (still) 0f else cos(TAU * (layer.cycles - 9) * t + layer.phase)

                withTransform({
                    rotate(1.8f * sway, Base)
                    scale(pop * (1f - 0.035f * wave), pop * (1f + 0.05f * wave), Base)
                }) {
                    drawPath(layer.path, if (isLit) layer.color else layer.unlit)
                }
            }

            if (!still && entrance() > 0.4f) drawSparks(t)
        }
    }
}

private fun DrawScope.drawSparks(t: Float) {
    for (spark in Sparks) {
        val life = (spark.cycles * t + spark.phase) % 1f
        val alpha = if (life < 0.25f) life / 0.25f else (1f - life) / 0.75f
        val drift = 4f * sin(TAU * life + spark.phase * TAU)
        drawCircle(
            spark.color.copy(alpha = alpha),
            radius = spark.radius,
            center = Offset(spark.x + drift, spark.y + 20f - 90f * life),
        )
    }
}

/** 0 to 1 that goes a little over 1 before it settles. */
private fun overshoot(x: Float): Float {
    val y = x - 1f
    return 1f + 2.2f * y * y * y + 1.2f * y * y
}

private class Piece(random: Random) {
    val angle = -PI.toFloat() / 2f + (random.nextFloat() - 0.5f) * 2.2f
    val speed = 0.55f + random.nextFloat() * 0.75f
    val spin = (random.nextFloat() - 0.5f) * 1440f
    val width = 5f + random.nextFloat() * 5f
    val height = 8f + random.nextFloat() * 6f
    val sway = random.nextFloat() * TAU
    val color = listOf(Sunrise, Ember, Cream, NightTextMuted).random(random)
}

/** One burst of confetti out of the flame, for a new best. Nothing when animations are off. */
@Composable
fun Confetti(modifier: Modifier = Modifier) {
    if (LocalReducedMotion.current) return

    val pieces = remember { Random(7).let { r -> List(70) { Piece(r) } } }
    val time = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        time.animateTo(1f, tween(2600, delayMillis = 500, easing = LinearEasing))
    }

    Canvas(modifier) {
        val t = time.value
        if (t <= 0f || t >= 1f) return@Canvas

        val origin = Offset(size.width * 0.24f, size.height * 0.24f)
        val reach = size.width * 0.9f
        val px = density
        for (piece in pieces) {
            // Fast out, slowed by the air, then pulled down.
            val out = piece.speed * reach * (1f - (1f - t) * (1f - t) * (1f - t))
            val x = origin.x + cos(piece.angle) * out + 10f * px * sin(piece.sway + 9f * t)
            val y = origin.y + sin(piece.angle) * out + size.height * 1.1f * t * t
            withTransform({
                rotate(piece.spin * t, Offset(x, y))
                scale(1f, cos(piece.sway + 14f * t), Offset(x, y))
            }) {
                drawRect(
                    piece.color.copy(alpha = ((1f - t) / 0.25f).coerceAtMost(1f)),
                    topLeft = Offset(x - piece.width * px / 2f, y - piece.height * px / 2f),
                    size = Size(piece.width * px, piece.height * px),
                )
            }
        }
    }
}
