package com.sudox.nfcwakey.wakey.core

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** How many wake times can be starred at once. */
const val MAX_FAVORITES = 8

data class WakeySettings(
    val cycleMinutes: Int,
    val latencyMinutes: Int,
    /** Preferred sleep length; shown starred among the results. */
    val sleepMinutes: Int,
    /** Starred wake times, oldest first. Only a wake-at search can be saved. */
    val favorites: List<LocalTime>,
) {
    companion object {
        val DEFAULT = WakeySettings(
            cycleMinutes = SleepMath.DEFAULT_CYCLE_MINUTES,
            latencyMinutes = SleepMath.DEFAULT_LATENCY_MINUTES,
            sleepMinutes = SleepMath.DEFAULT_SLEEP_MINUTES,
            favorites = emptyList(),
        )
    }
}

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "wakey",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/** Type of the Sleep settings in the CSV file of an export. Older versions skip it. */
private const val CSV_TYPE = "Sleep"

/** Name and value of each Sleep setting in the lines of an export. */
internal fun parseSleepCsv(lines: List<String>): Map<String, String> = lines
    .map { it.split(",", limit = 3) }
    .filter { it.size == 3 && it[1] == CSV_TYPE }
    .associate { it[0] to it[2] }

class SettingsStore(private val context: Context) {

    private object Keys {
        val CYCLE = intPreferencesKey("cycle_minutes")
        val LATENCY = intPreferencesKey("latency_minutes")
        val SLEEP = intPreferencesKey("sleep_minutes")
        val FAVORITES = stringPreferencesKey("favorites")
    }

    val settings: Flow<WakeySettings> = context.dataStore.data.map { prefs ->
        WakeySettings(
            cycleMinutes = (prefs[Keys.CYCLE] ?: SleepMath.DEFAULT_CYCLE_MINUTES)
                .coerceIn(SleepMath.MIN_CYCLE_MINUTES, SleepMath.MAX_CYCLE_MINUTES),
            latencyMinutes = (prefs[Keys.LATENCY] ?: SleepMath.DEFAULT_LATENCY_MINUTES)
                .coerceIn(SleepMath.MIN_LATENCY_MINUTES, SleepMath.MAX_LATENCY_MINUTES),
            sleepMinutes = (prefs[Keys.SLEEP] ?: SleepMath.DEFAULT_SLEEP_MINUTES)
                .coerceIn(SleepMath.MIN_SLEEP_MINUTES, SleepMath.MAX_SLEEP_MINUTES),
            favorites = prefs[Keys.FAVORITES]
                ?.split("|")
                ?.mapNotNull { raw -> raw.toIntOrNull()?.takeIf { it in 0 until 86_400 } }
                ?.map { LocalTime.ofSecondOfDay(it.toLong()) }
                ?.distinct()
                ?.take(MAX_FAVORITES)
                .orEmpty(),
        )
    }
        .catch { cause ->
            if (cause is CorruptionException || cause is java.io.IOException) {
                emit(WakeySettings.DEFAULT)
            } else {
                throw cause
            }
        }

    /** Settings that were changed, as lines for the CSV file of an export. */
    suspend fun toCsv(): List<String> {
        val prefs = try {
            context.dataStore.data.first()
        } catch (_: java.io.IOException) {
            return emptyList()
        }
        return listOf(Keys.CYCLE, Keys.LATENCY, Keys.SLEEP, Keys.FAVORITES)
            .mapNotNull { key -> prefs[key]?.let { "${key.name},$CSV_TYPE,$it" } }
    }

    /** Reads the lines of [toCsv] and skips all others. Returns how many were read. */
    suspend fun importCsv(lines: List<String>): Int {
        val values = parseSleepCsv(lines)
        values["cycle_minutes"]?.toIntOrNull()?.let { setCycleMinutes(it) }
        values["latency_minutes"]?.toIntOrNull()?.let { setLatencyMinutes(it) }
        values["sleep_minutes"]?.toIntOrNull()?.let { setSleepMinutes(it) }
        val favorites = values["favorites"].orEmpty().split("|")
            .mapNotNull { raw -> raw.toIntOrNull()?.takeIf { it in 0 until 86_400 } }
            .distinct()
            .take(MAX_FAVORITES)
        if (favorites.isNotEmpty()) {
            context.dataStore.edit { it[Keys.FAVORITES] = favorites.joinToString("|") }
        }
        return values.size
    }

    suspend fun setCycleMinutes(value: Int) {
        val clamped = value.coerceIn(SleepMath.MIN_CYCLE_MINUTES, SleepMath.MAX_CYCLE_MINUTES)
        context.dataStore.edit { it[Keys.CYCLE] = clamped }
    }

    suspend fun setLatencyMinutes(value: Int) {
        val clamped = value.coerceIn(SleepMath.MIN_LATENCY_MINUTES, SleepMath.MAX_LATENCY_MINUTES)
        context.dataStore.edit { it[Keys.LATENCY] = clamped }
    }

    suspend fun setSleepMinutes(value: Int) {
        val clamped = value.coerceIn(SleepMath.MIN_SLEEP_MINUTES, SleepMath.MAX_SLEEP_MINUTES)
        context.dataStore.edit { it[Keys.SLEEP] = clamped }
    }

    /** Adds the wake time if it is not saved, removes it if it is. Oldest drops at the cap. */
    suspend fun toggleFavorite(wakeTime: LocalTime) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITES]
                ?.split("|")
                ?.mapNotNull { it.toIntOrNull() }
                ?.map { LocalTime.ofSecondOfDay(it.toLong()) }
                .orEmpty()
            val next = if (wakeTime in current) {
                current - wakeTime
            } else {
                (current + wakeTime).takeLast(MAX_FAVORITES)
            }
            if (next.isEmpty()) {
                prefs.remove(Keys.FAVORITES)
            } else {
                prefs[Keys.FAVORITES] = next.joinToString("|") { it.toSecondOfDay().toString() }
            }
        }
    }
}
