package com.sudox.nfcwakey.system.broadcasts.shutdown

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sudox.nfcwakey.alarm.NacAlarmRepository
import com.sudox.nfcwakey.log.NacLog
import com.sudox.nfcwakey.system.scheduler.NacScheduler
import com.sudox.nfcwakey.system.goAsync
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Remove any active alarms on shutdown or reboot.
 *
 * Note: This needs to be registered in NacMainActivity because:
 *
 *       "As of Build.VERSION_CODES#P this broadcast is only sent to receivers
 *        registered through Context.registerReceiver."
 */
@AndroidEntryPoint
class NacShutdownBroadcastReceiver
	: BroadcastReceiver()
{

	/**
	 * Alarm repository.
	 */
	@Inject
	lateinit var alarmRepository: NacAlarmRepository

	/**
	 * It is possible for another actor to send a spoofed intent with no
	 * action string or a different action string and cause undesired behavior.
	 * Ensure that the received Intent's action string matches the expected
	 * value before restoring alarms.
	 */
	override fun onReceive(context: Context, intent: Intent) = goAsync {

		// Intent action is incorrect
		if ((intent.action != Intent.ACTION_SHUTDOWN)
			&& (intent.action != Intent.ACTION_REBOOT))
		{
			return@goAsync
		}

		NacLog.i("Shutdown/reboot broadcast received. Dismissing and disabling all alarms")

		// Get the active alarms from the repository
		val alarms = alarmRepository.getActiveAlarms()

		// Iterate over each active alarm
		for (a in alarms)
		{
			// Dismiss the alarm
			a.dismiss()

			// Update the repo now that the alarm is no longer active
			alarmRepository.update(a)

			// Cancel the alarm
			NacScheduler.cancel(context, a)
		}

	}

}
