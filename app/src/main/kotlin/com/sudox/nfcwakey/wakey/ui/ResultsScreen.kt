package com.sudox.nfcwakey.wakey.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import android.text.format.DateFormat
import com.sudox.nfcwakey.wakey.core.Quality
import com.sudox.nfcwakey.wakey.core.SleepMath
import com.sudox.nfcwakey.wakey.core.SleepOption
import com.sudox.nfcwakey.wakey.core.WakeySettings
import com.sudox.nfcwakey.wakey.ui.theme.NightSky
import com.sudox.nfcwakey.wakey.ui.theme.SleepBar
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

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

    val maxSleep = options.maxOfOrNull { it.sleepDuration.toMinutes() } ?: 1L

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
                        maxSleep = maxSleep,
                        cycleMinutes = settings.cycleMinutes,
                        // Every bedtime leads to the same wake-up time, and the
                        // other way around, so the bars line up on that side.
                        alignment = if (mode == Mode.WAKE_AT) Alignment.End else Alignment.Start,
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

/** One option: the time, how long you sleep, and a bar for each sleep cycle. */
@Composable
private fun OptionRow(
    option: SleepOption,
    maxSleep: Long,
    cycleMinutes: Int,
    alignment: Alignment.Horizontal,
    timeText: String,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val durationText = durationText(option)
    val tierText = when {
        option.isPast -> "Passed"
        option.quality == Quality.IDEAL -> "Ideal"
        option.quality == Quality.OK -> "OK"
        else -> "Short"
    }
    val accent = if (option.isBest) scheme.primary else scheme.onSurfaceVariant

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp)
            .alpha(if (option.isPast) 0.6f else 1f),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                timeText,
                style = MaterialTheme.typography.displayMedium,
                color = scheme.onBackground,
                modifier = Modifier.alignByBaseline(),
            )
            Spacer(Modifier.size(12.dp))
            Text(
                if (option.cycles == 0) durationText else "$durationText, ${option.cycles} cycles",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .alignByBaseline(),
            )
            Row(Modifier.alignByBaseline(), verticalAlignment = Alignment.CenterVertically) {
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
                    color = accent,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        SleepBars(
            minutes = option.sleepDuration.toMinutes(),
            cycleMinutes = cycleMinutes,
            color = if (option.isBest) scheme.primary else SleepBar,
            modifier = Modifier
                .align(alignment)
                .fillMaxWidth(option.sleepDuration.toMinutes() / maxSleep.toFloat())
                .height(14.dp),
        )
    }
}

/** A pill for each sleep cycle. The last one is shorter when a cycle is cut off. */
@Composable
private fun SleepBars(minutes: Long, cycleMinutes: Int, color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val gap = 3.dp.toPx()
        val cycle = size.width * cycleMinutes / minutes.coerceAtLeast(1)
        var x = 0f
        while (x < size.width - 1f) {
            val w = (minOf(cycle, size.width - x) - gap).coerceAtLeast(1f)
            drawRoundRect(color, Offset(x, 0f), Size(w, size.height), CornerRadius(size.height / 2))
            x += cycle
        }
    }
}

/** Duration.toMinutesPart() is API 31; minSdk is 26, so split by hand. */
private fun durationText(option: SleepOption): String {
    val totalMinutes = option.sleepDuration.toMinutes()
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (minutes == 0L) "$hours h" else "$hours h $minutes"
}
