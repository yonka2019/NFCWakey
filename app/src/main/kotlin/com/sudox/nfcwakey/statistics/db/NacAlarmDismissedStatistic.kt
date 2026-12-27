package com.sudox.nfcwakey.statistics.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import com.sudox.nfcwakey.alarm.db.NacAlarm
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Statistics for when an alarm is dismissed.
 */
@Entity(
	tableName = "alarm_dismissed_statistic",
	inheritSuperIndices = true,
)
class NacAlarmDismissedStatistic
	: NacAlarmStatistic
{

	/**
	 * Whether the alarm used NFC to dismiss or not.
	 */
	@ColumnInfo(name = "used_nfc")
	var usedNfc = false

	/**
	 * Time from the alarm time until the dismiss, snoozes included. Null for rows from
	 * before this was saved. [Units: sec]
	 */
	@ColumnInfo(name = "time_to_dismiss")
	var timeToDismiss: Long? = null

	/**
	 * Constructor.
	 */
	constructor() : super()

	/**
	 * Constructor.
	 */
	constructor(alarm: NacAlarm?) : super(alarm)

	/**
	 * Constructor.
	 */
	constructor(alarm: NacAlarm?, usedNfc: Boolean, timeToDismiss: Long?) : this(alarm)
	{
		this.usedNfc = usedNfc
		this.timeToDismiss = timeToDismiss
	}

	/**
	 * Check if two stats are equal, except for the ID.
	 */
	fun equalsExceptId(stat: NacAlarmDismissedStatistic): Boolean
	{
		return super.equalsExceptId(stat)
			&& (usedNfc == stat.usedNfc)
	}

	/**
	 * Convert the data to a csv format so that it can be used to write to an
	 * output file.
	 */
	override fun toCsvFormat(): String
	{
		val csv = super.toCsvFormat()

		return "${csv},${usedNfc},${timeToDismiss ?: ""}"
	}

}

/**
 * Hilt module to provide an instance of a dismissed statistic.
 */
@InstallIn(SingletonComponent::class)
@Module
class NacAlarmDismissedStatisticModule
{

	/**
	 * Provide an instance of a dismissed statistic.
	 */
	@Provides
	fun provideDismissedStatistic() : NacAlarmDismissedStatistic
	{
		return NacAlarmDismissedStatistic()
	}

}
