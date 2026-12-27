package com.sudox.nfcwakey.wakey.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import android.text.format.DateFormat
import com.sudox.nfcwakey.wakey.core.Quality
import com.sudox.nfcwakey.wakey.core.SleepMath
import com.sudox.nfcwakey.wakey.core.SleepOption
import com.sudox.nfcwakey.wakey.core.WakeySettings
import com.sudox.nfcwakey.wakey.ui.theme.Digits
import com.sudox.nfcwakey.wakey.ui.theme.NightButton
import com.sudox.nfcwakey.wakey.ui.theme.NightGray
import com.sudox.nfcwakey.wakey.ui.theme.NightSky
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
fun ResultsScreen(
    mode: Mode,
    wakeTime: LocalTime?,
    now: ZonedDateTime,
    settings: WakeySettings,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    /** Adds a one-time NFC Wakey Alarm alarm. Replaces Wakey's system Clock hand-off. */
    onSetAlarm: (ZonedDateTime, String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val pattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm a"
    val fmt = remember(pattern) { DateTimeFormatter.ofPattern(pattern) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun setAlarm(at: ZonedDateTime, label: String) {
        onSetAlarm(at, label)
        scope.launch { snackbar.showSnackbar("Alarm set for ${at.format(fmt)}.") }
    }

    val target = wakeTime ?: LocalTime.of(7, 0)

    val options = remember(mode, target, now, settings) {
        when (mode) {
            Mode.WAKE_AT -> SleepMath.bedtimesFor(
                target,
                now,
                settings.cycleMinutes,
                settings.latencyMinutes,
                settings.sleepMinutes,
            )

            Mode.SLEEP_NOW -> SleepMath.wakeTimesFor(
                now,
                settings.cycleMinutes,
                settings.latencyMinutes,
                settings.sleepMinutes,
            )
        }
    }

    // All rings have the same number of parts. More than 6 only for a long favorite sleep time.
    val ringParts = options.maxOfOrNull { ceil(cyclesOf(it, settings.cycleMinutes)).toInt() }
        ?.coerceAtLeast(SleepMath.CYCLE_COUNTS.first()) ?: 1

    val title = when (mode) {
        Mode.WAKE_AT -> "Go to bed at"
        Mode.SLEEP_NOW -> "Wake up at"
    }
    val subtitle = when (mode) {
        Mode.WAKE_AT ->
            if (options.all { it.isPast }) {
                "Not enough time left before ${target.format(fmt)}."
            } else {
                "To wake at ${target.format(fmt)}"
            }

        Mode.SLEEP_NOW ->
            "Asleep by ${SleepMath.asleepBy(now, settings.latencyMinutes).format(fmt)}"
    }

    Scaffold(
        containerColor = Color.Transparent,
        modifier = Modifier.background(
            // Starts with the background, so that it blends in with the status bar.
            Brush.verticalGradient(
                0f to scheme.background,
                0.12f to NightSky,
                0.4f to scheme.background,
            ),
        ),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbar) },
    ) { inner ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = scheme.onBackground,
                    )
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                    )
                }
                // Only a wake-at search is worth saving. "Sleep now" is already one
                // tap from Home, so starring it would pin a duplicate of that card.
                if (mode == Mode.WAKE_AT) {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            if (isFavorite) Icons.Filled.Star else Icons.Outlined.Star,
                            contentDescription = if (isFavorite) {
                                "Remove from Home"
                            } else {
                                "Save to Home"
                            },
                            tint = if (isFavorite) scheme.primary else scheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // The rows below set a bedtime reminder. This sets the alarm that
            // actually wakes you -- otherwise you leave with a reminder to go to
            // bed and nothing to get up to.
            if (mode == Mode.WAKE_AT) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        setAlarm(SleepMath.nextOccurrence(target, now), "Wakey \u00b7 wake up")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                ) {
                    Text("Set alarm for ${target.format(fmt)}", style = MaterialTheme.typography.titleMedium)
                }
            }

            Spacer(Modifier.height(14.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(options, key = { it.cycles }) { option ->
                    OptionRow(
                        option = option,
                        cycles = cyclesOf(option, settings.cycleMinutes),
                        ringParts = ringParts,
                        timeText = option.at.format(fmt),
                        onClick = {
                            val label = when (mode) {
                                Mode.WAKE_AT -> "Wakey · bedtime"
                                Mode.SLEEP_NOW ->
                                    if (option.cycles == 0) {
                                        "Wakey · ${durationText(option)}"
                                    } else {
                                        "Wakey · ${option.cycles} cycles"
                                    }
                            }
                            setAlarm(option.at, label)
                        },
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            FilledTonalButton(
                onClick = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) { Text("Back", style = MaterialTheme.typography.titleMedium) }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** One option: a ring of sleep cycles, the time, and how long you sleep. */
@Composable
private fun OptionRow(
    option: SleepOption,
    cycles: Float,
    ringParts: Int,
    timeText: String,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val tierText = when {
        option.isPast -> "Passed"
        option.quality == Quality.IDEAL -> "Ideal"
        option.quality == Quality.OK -> "OK"
        else -> "Short"
    }

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp)
            .alpha(if (option.isPast) 0.6f else 1f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CycleRing(
            cycles = cycles,
            parts = ringParts,
            color = if (option.isBest) scheme.primary else NightGray,
        )
        Spacer(Modifier.size(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                timeText,
                style = MaterialTheme.typography.displayMedium,
                color = scheme.onBackground,
            )
            Text(
                durationText(option),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.size(8.dp))
        if (option.isFavorite) {
            Icon(
                Icons.Filled.Star,
                contentDescription = "Your sleep time",
                tint = scheme.primary,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(18.dp),
            )
        }
        Text(
            if (option.isBest) "$tierText, best" else tierText,
            style = MaterialTheme.typography.labelLarge,
            color = if (option.isBest) scheme.primary else scheme.onSurfaceVariant,
        )
    }
}

/** A ring with a part for each sleep cycle, and the number of cycles in it. */
@Composable
private fun CycleRing(cycles: Float, parts: Int, color: Color) {
    val whole = cycles.roundToInt()
    val number = if (abs(cycles - whole) < 0.05f) "$whole" else "%.1f".format(cycles)

    Box(
        Modifier
            .size(64.dp)
            .clearAndSetSemantics { contentDescription = "$number cycles" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 7.dp.toPx()
            val part = 360f / parts
            val gap = part * 0.2f
            for (i in 0 until parts) {
                val start = -90f + i * part + gap / 2
                fun arc(color: Color, filled: Float) = drawArc(
                    color = color,
                    startAngle = start,
                    sweepAngle = (part - gap) * filled,
                    useCenter = false,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(stroke),
                )
                arc(NightButton, 1f)
                arc(color, (cycles - i).coerceIn(0f, 1f))
            }
        }
        Text(
            number,
            // Has to fit in the ring, so it does not grow with the font size of the phone
            fontSize = with(LocalDensity.current) { (if (number.length < 3) 20.dp else 17.dp).toSp() },
            fontFamily = Digits,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

/** Sleep cycles of an option. Not a whole number for the user's own sleep time. */
private fun cyclesOf(option: SleepOption, cycleMinutes: Int): Float =
    option.sleepDuration.toMinutes() / cycleMinutes.toFloat()

/** Duration.toMinutesPart() is API 31; minSdk is 26, so split by hand. */
private fun durationText(option: SleepOption): String {
    val totalMinutes = option.sleepDuration.toMinutes()
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (minutes == 0L) "$hours h" else "$hours h $minutes"
}
