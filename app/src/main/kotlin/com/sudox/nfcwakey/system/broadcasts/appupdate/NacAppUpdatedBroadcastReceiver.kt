package com.sudox.nfcwakey.system.broadcasts.appupdate

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sudox.nfcwakey.db.NacAlarmDatabase
import com.sudox.nfcwakey.log.NacLog
import com.sudox.nfcwakey.shared.NacSharedPreferences
import com.sudox.nfcwakey.system.goAsync
import com.sudox.nfcwakey.system.scheduler.NacScheduler
import com.sudox.nfcwakey.widget.refreshAllWidgets

/**
 * After the app is updated, reapply the alarms.
 *
 * When the app is updated, any alarms that were set are lost. This will attempt to restore those
 * alarms.
 */
class NacAppUpdatedBroadcastReceiver
	: BroadcastReceiver()
{

	/**
	 * It is possible for another actor to send a spoofed intent with no
	 * action string or a different action string and cause undesired behavior.
	 * Ensure that the received Intent's action string matches the expected
	 * value before restoring alarms.
	 */
	override fun onReceive(context: Context, intent: Intent) = goAsync {

		// Intent action is incorrect
		if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED)
		{
			return@goAsync
		}

		// Move shared preferences to device protected storage
		NacSharedPreferences.moveToDeviceProtectedStorage(context)

		NacLog.i("App update broadcast received")

		// Get the database. Before opening it, a check will run to move the database
		// to device protected storage
		val db = NacAlarmDatabase.getInstance(context)
		val sharedPreferences = NacSharedPreferences(context)

		// Old gray default colors become the new ones
		sharedPreferences.removeGrayDefaultColors()

		// Get all the alarms
		val alarmDao = db.alarmDao()
		val allAlarms = alarmDao.getAllAlarms()

		// Reschedule all the alarms
		NacScheduler.updateAll(context, allAlarms)

		// Check if should fix any auto dismiss, auto snooze, or snooze duration values
		// that are set to 0 in alarms.
		if (!sharedPreferences.eventFixZeroAutoDismissAndSnooze)
		{
			sharedPreferences.runEventFixZeroAutoDismissAndSnooze(
				allAlarms,
				onAlarmChanged = { alarm ->

					// Update the database and reschedule the alarm
					alarmDao.update(alarm)
					NacScheduler.update(context, alarm)

				})
		}

		// Save the next alarm
		sharedPreferences.saveNextAlarm(allAlarms)

		// App already installed so do not show onboarding screen
		sharedPreferences.shouldShowOnboardingScreen = false

		// Refresh widgets
		refreshAllWidgets(context)

	}

}