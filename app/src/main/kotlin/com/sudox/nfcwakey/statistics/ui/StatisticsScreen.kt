package com.sudox.nfcwakey.statistics.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudox.nfcwakey.R
import com.sudox.nfcwakey.statistics.NacStatisticsUiState
import com.sudox.nfcwakey.statistics.NacWakeTime
import com.sudox.nfcwakey.statistics.formatWakeTime
import com.sudox.nfcwakey.wakey.ui.theme.Digits
import com.sudox.nfcwakey.wakey.ui.theme.LocalReducedMotion
import com.sudox.nfcwakey.wakey.ui.theme.NightBase
import com.sudox.nfcwakey.wakey.ui.theme.NightSky
import com.sudox.nfcwakey.wakey.ui.theme.NightGray
import com.sudox.nfcwakey.wakey.ui.theme.NightSurfaceHigh
import com.sudox.nfcwakey.wakey.ui.theme.NightText
import com.sudox.nfcwakey.wakey.ui.theme.NightTextMuted
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle as DayStyle
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private const val PLAY_MS = 1400

/** Part of the entrance that starts at [delay] and takes [length], both from 0 to 1. Eased out. */
private fun ease(progress: Float, delay: Float, length: Float): Float {
    val x = 1f - ((progress - delay) / length).coerceIn(0f, 1f)
    return 1f - x * x * x
}

private val STREAK_HEIGHT = 236.dp

/**
 * Statistics tab.
 *
 * @param state Null until it is loaded.
 * @param accent Theme color of the app.
 * @param onCelebrated Called with the best streak when its confetti starts.
 */
@Composable
fun StatisticsScreen(
    state: NacStatisticsUiState?,
    accent: Color,
    onEmail: () -> Unit,
    onReset: () -> Unit,
    onCelebrated: (Int) -> Unit,
) {
    val reduced = LocalReducedMotion.current
    val progress = remember { Animatable(0f) }
    var plays by remember { mutableIntStateOf(0) }

    // Once when the numbers arrive, and again on every tap on the streak.
    LaunchedEffect(state != null, plays, reduced) {
        when {
            state == null -> Unit
            reduced -> progress.snapTo(1f)
            else -> {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(PLAY_MS, easing = LinearEasing))
            }
        }
    }

    // Remember what was celebrated for as long as this screen lives, so that a reload keeps it.
    var newBest by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(state) {
        if (state != null && state.isNewBest) {
            newBest = state.streak.best
            onCelebrated(newBest)
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(NightBase)
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            // The top is the background color, the same as the status bar above it.
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0f to NightBase,
                            0.45f to NightSky,
                            1f to NightBase,
                        ),
                    ),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
                    Header(onEmail, onReset)
                    if (state != null) {
                        Streak(state, isNewBest = newBest > 0 && newBest == state.streak.best, { progress.value }) { plays++ }
                    } else {
                        Spacer(Modifier.height(STREAK_HEIGHT))
                    }
                }
            }

            if (state != null) {
                val p = progress.value
                Column(
                    Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 32.dp),
                ) {
                    WakeTimes(state, accent, p)
                    Spacer(Modifier.height(32.dp))
                    Snoozes(state, p)
                    Spacer(Modifier.height(32.dp))
                    Alarms(state, accent, p)
                }
            }
        }

        if (newBest > 0) {
            Confetti(Modifier.fillMaxWidth().height(620.dp))
        }
    }
}

@Composable
private fun Header(onEmail: () -> Unit, onReset: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.title_setting_statistics),
            Modifier.weight(1f).semantics { heading() },
            color = NightText, fontSize = 24.sp, fontWeight = FontWeight.Medium,
        )
        IconButton(onClick = onEmail) {
            Icon(painterResource(R.drawable.share_32), stringResource(R.string.action_email), Modifier.size(24.dp), NightText)
        }
        IconButton(onClick = onReset) {
            Icon(painterResource(R.drawable.reset), stringResource(R.string.action_reset), Modifier.size(24.dp), NightText)
        }
    }
}

@Composable
private fun Streak(state: NacStatisticsUiState, isNewBest: Boolean, progress: () -> Float, onReplay: () -> Unit) {
    val streak = state.streak
    val description = stringResource(R.string.cd_streak, streak.current, streak.best)

    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .heightIn(min = STREAK_HEIGHT)
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClickLabel = stringResource(R.string.cd_replay), onClick = onReplay)
            .clearAndSetSemantics { contentDescription = description }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StreakFlame(streak.current, progress, Modifier.size(116.dp, 162.dp))
        Column(Modifier.padding(start = 20.dp).weight(1f)) {
            val shown = (streak.current * ease(progress(), 0f, 0.6f)).roundToInt()
            BigNumber(shown.toString(), if (streak.current < 100) 124.dp else 84.dp)
            Text(
                stringResource(R.string.label_streak),
                Modifier.padding(top = 16.dp),
                color = NightText, fontSize = 18.sp, fontWeight = FontWeight.Medium,
            )
            Text(
                if (isNewBest) stringResource(R.string.label_new_best_streak) else stringResource(R.string.label_best_streak, streak.best),
                color = if (isNewBest) Cream else NightTextMuted, fontSize = 16.sp,
            )
        }
    }
}

/** A number as big as a picture, so it does not grow with the font size of the phone. */
@Composable
private fun BigNumber(text: String, size: Dp) {
    val fontSize = with(LocalDensity.current) { size.toSp() }
    Text(
        text,
        // The font has a lot of room above and below its digits. Take only the height of a digit.
        Modifier.layout { measurable, constraints ->
            val number = measurable.measure(constraints)
            val height = (size.toPx() * 0.72f).roundToInt()
            layout(number.width, height) { number.place(-(size.toPx() * 0.05f).roundToInt(), height - number[FirstBaseline]) }
        },
        color = NightText, fontFamily = Digits, fontWeight = FontWeight.Light,
        fontSize = fontSize, letterSpacing = fontSize * -0.03f,
        style = TextStyle(fontFeatureSettings = "tnum"),
        maxLines = 1, softWrap = false,
    )
}

@Composable
private fun Title(text: String) {
    Text(
        text, Modifier.semantics { heading() },
        color = NightText, fontSize = 18.sp, fontWeight = FontWeight.Medium,
    )
}

private val LabelStyle = TextStyle(fontSize = 14.sp, lineHeight = 18.sp)
private val RingSize = 128.dp

/** A number, an optional unit, and its label below. */
@Composable
private fun Number(value: String, label: String, modifier: Modifier = Modifier, unit: String = "") {
    Column(modifier.semantics(mergeDescendants = true) {}) {
        Text(
            buildAnnotatedString {
                append(value)
                if (unit.isNotEmpty()) {
                    withStyle(SpanStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 16.sp, letterSpacing = 0.sp)) {
                        append(" $unit")
                    }
                }
            },
            color = NightText, fontFamily = Digits, fontWeight = FontWeight.Light,
            fontSize = 34.sp, lineHeight = 38.sp, letterSpacing = (-0.6).sp,
            maxLines = 1, softWrap = false,
        )
        Text(label, color = NightTextMuted, style = LabelStyle)
    }
}

/** A time to get up that counts up: 45 s, 19 min or 1:05 h. */
@Composable
private fun WakeTimeNumber(seconds: Long?, part: Float, label: String, modifier: Modifier) {
    val shown = ((seconds ?: 0) * part).roundToLong()
    when {
        seconds == null -> Number("-", label, modifier)
        seconds < 60 -> Number("$shown", label, modifier, stringResource(R.string.unit_seconds))
        seconds < 3600 -> Number("${shown / 60}", label, modifier, stringResource(R.string.unit_minutes))
        else -> Number(formatHours(shown), label, modifier, stringResource(R.string.unit_hours))
    }
}

private fun formatHours(seconds: Long) = "${seconds / 3600}:${(seconds / 60 % 60).toString().padStart(2, '0')}"

@Composable
private fun WakeTimes(state: NacStatisticsUiState, accent: Color, p: Float) {
    Title(stringResource(R.string.title_time_to_get_up))
    Text(stringResource(R.string.description_time_to_get_up), color = NightTextMuted, fontSize = 14.sp)

    // Nothing to show yet
    if (state.lastWakeTime == null) {
        Text(
            stringResource(R.string.message_no_wake_times),
            Modifier.padding(top = 16.dp), color = NightText, fontSize = 16.sp,
        )
        return
    }

    val part = ease(p, 0.15f, 0.6f)
    Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WakeTimeNumber(state.lastWakeTime, part, stringResource(R.string.label_last), Modifier.weight(1f))
        WakeTimeNumber(state.averageWakeTime, part, stringResource(R.string.label_week_average), Modifier.weight(1f))
        WakeTimeNumber(state.longestWakeTime, part, stringResource(R.string.label_longest), Modifier.weight(1f))
    }

    WakeTimeBars(state.wakeTimePerDay, accent, p)

    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        Legend(NightGray, stringResource(R.string.label_snoozing))
        Legend(accent, stringResource(R.string.label_ringing))
    }
}

@Composable
private fun Legend(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(12.dp).background(color, RoundedCornerShape(4.dp)))
        Text(text, color = NightTextMuted, fontSize = 13.sp)
    }
}

/** The last 7 days, today on the right. Ringing below, snoozing on top of it. */
@Composable
private fun WakeTimeBars(days: List<NacWakeTime>, accent: Color, p: Float) {
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val resources = LocalResources.current
    val today = LocalDate.now()
    val longest = days.maxOf { it.totalSeconds }.coerceAtLeast(60)

    Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        days.forEachIndexed { index, day ->
            val date = today.minusDays((days.size - 1 - index).toLong()).dayOfWeek
            val hasData = day.time > 0
            val part = ease(p, 0.15f + index * 0.06f, 0.4f)
            val description = if (hasData) {
                stringResource(
                    R.string.cd_wake_time_day,
                    date.getDisplayName(DayStyle.FULL, locale),
                    resources.formatWakeTime(day.totalSeconds),
                    resources.formatWakeTime(day.snoozeSeconds),
                )
            } else {
                ""
            }

            Column(
                Modifier.weight(1f).clearAndSetSemantics { if (hasData) contentDescription = description },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Bar(day, longest, accent, part)
                Text(
                    date.getDisplayName(DayStyle.SHORT, locale),
                    Modifier.padding(top = 6.dp),
                    color = if (index == days.size - 1) NightText else NightTextMuted,
                    fontSize = 13.sp, maxLines = 1, softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun Bar(day: NacWakeTime, longest: Long, accent: Color, part: Float) {
    val measurer = rememberTextMeasurer()
    val shown = (day.totalSeconds * part).roundToLong()
    val label = when {
        day.time == 0L -> ""
        day.totalSeconds < 60 -> "<1"
        day.totalSeconds < 3600 -> "${shown / 60}"
        else -> formatHours(shown)
    }
    val text = measurer.measure(
        label, TextStyle(color = NightText, fontFamily = FontFamily.Default, fontSize = 14.sp), maxLines = 1, softWrap = false,
    )

    Canvas(Modifier.fillMaxWidth().height(128.dp)) {
        val width = minOf(size.width, 30.dp.toPx())
        val left = (size.width - width) / 2f
        val gap = 2.dp.toPx()
        // Room for the number above the highest bar
        val full = size.height - text.size.height - 8.dp.toPx() - gap
        val smallest = 6.dp.toPx()

        fun bar(color: Color, bottom: Float, height: Float) = drawRoundRect(
            color, Offset(left, bottom - height), Size(width, height),
            CornerRadius(minOf(8.dp.toPx(), height / 2f)),
        )

        // A day without an alarm
        if (day.time == 0L) {
            bar(NightSurfaceHigh, size.height, 4.dp.toPx())
            return@Canvas
        }

        val ring = maxOf(smallest, (full - smallest) * day.ringSeconds / longest) * part
        val snooze = if (day.snoozeSeconds > 0) maxOf(smallest, (full - smallest) * day.snoozeSeconds / longest) * part else 0f
        var top = size.height - ring
        bar(accent, size.height, ring)
        if (snooze > 0f) {
            bar(NightGray, top - gap, snooze)
            top -= gap + snooze
        }
        drawText(text, topLeft = Offset((size.width - text.size.width) / 2f, top - text.size.height - 4.dp.toPx()), alpha = part)
    }
}

@Composable
private fun Snoozes(state: NacStatisticsUiState, p: Float) {
    val part = ease(p, 0.25f, 0.6f)
    Title(stringResource(R.string.title_snoozes))
    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Number(count(state.snoozesToday.toLong(), part), stringResource(R.string.label_today), Modifier.weight(1f))
        Number(count(state.snoozesLastWeek.toLong(), part), stringResource(R.string.label_last_week), Modifier.weight(1f))
        Number(count(state.snoozes, part), stringResource(R.string.label_all_minutes, state.snoozeMinutes), Modifier.weight(1f))
    }
}

private fun count(value: Long, part: Float) = (value * part).roundToLong().toString()

@Composable
private fun Alarms(state: NacStatisticsUiState, accent: Color, p: Float) {
    val part = ease(p, 0.4f, 0.6f)
    Title(stringResource(R.string.word_alarms))
    val dismissed = label(R.string.label_dismissed_statistic)
    val missed = label(R.string.label_missed_statistic)
    val created = label(R.string.label_created_statistic)
    val deleted = label(R.string.label_deleted_statistic)
    val numbers: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Number(count(state.dismissed, part), dismissed, Modifier.weight(1f))
                Number(count(state.missed, part), missed, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Number(count(state.created, part), created, Modifier.weight(1f))
                Number(count(state.deleted, part), deleted, Modifier.weight(1f))
            }
        }
    }

    // Large text or a long language: the numbers go under the ring, so no word breaks
    val measurer = rememberTextMeasurer()
    val widest = with(LocalDensity.current) {
        listOf(dismissed, missed, created, deleted).flatMap { it.split(' ') }
            .maxOf { measurer.measure(it, LabelStyle).size.width }.toDp()
    }
    BoxWithConstraints(Modifier.padding(top = 12.dp)) {
        if (widest * 2 + 12.dp + 22.dp + RingSize <= maxWidth) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                NfcRing(state, accent, part)
                numbers(Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                NfcRing(state, accent, part)
                numbers(Modifier.fillMaxWidth())
            }
        }
    }

    val now = pluralStringResource(R.plurals.message_current_alarms, state.currentAlarms, state.currentAlarms)
    val since = if (state.startedOn > 0) {
        val date = Instant.ofEpochMilli(state.startedOn).atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG))
        " " + stringResource(R.string.message_counting_since, date)
    } else {
        ""
    }
    Text(now + since, Modifier.padding(top = 16.dp), color = NightTextMuted, fontSize = 14.sp)
}

/** These labels are also file names, so they are lower case and already translated. */
@Composable
private fun label(id: Int): String =
    stringResource(id).replaceFirstChar { it.titlecase(Locale.getDefault()) }

/** How many of the dismissed alarms were dismissed with NFC. */
@Composable
private fun NfcRing(state: NacStatisticsUiState, accent: Color, part: Float) {
    val share = if (state.dismissed > 0) state.dismissedWithNfc.toFloat() / state.dismissed else 0f
    val description = stringResource(R.string.cd_nfc_ring, state.dismissedWithNfc, state.dismissed)

    Box(
        Modifier.size(RingSize).clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            ring(NightSurfaceHigh, 1f)
            if (share * part > 0f) ring(accent, share * part)
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BigNumber(count(state.dismissedWithNfc, part), 32.dp)
            Text(stringResource(R.string.label_with_nfc), color = NightTextMuted, fontSize = 13.sp, lineHeight = 16.sp)
        }
    }
}

private fun DrawScope.ring(color: Color, share: Float) {
    val width = 14.dp.toPx()
    drawArc(
        color, startAngle = -90f, sweepAngle = 360f * share, useCenter = false,
        topLeft = Offset(width / 2f, width / 2f), size = Size(size.width - width, size.height - width),
        style = Stroke(width, cap = StrokeCap.Round),
    )
}
