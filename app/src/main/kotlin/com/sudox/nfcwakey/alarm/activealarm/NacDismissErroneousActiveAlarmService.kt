package com.sudox.nfcwakey.alarm.activealarm

import android.content.Context
import android.content.Intent
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.util.UnstableApi
import com.sudox.nfcwakey.alarm.NacAlarmRepository
import com.sudox.nfcwakey.alarm.db.NacAlarm
import com.sudox.nfcwakey.system.NacLifecycleService
import com.sudox.nfcwakey.system.addAlarm
import com.sudox.nfcwakey.system.getAlarm
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Dismiss an erroneously active alarm.
 *
 * I am not sure how this happens, but an alarm remains active when it should not, so the app
 * (previously) attempted to start the alarm activity. Normally, this would be fine if the
 * service was running, but in this case, the service would not be running.
 *
 * Now, a check is run to ensure the service is running, and if a connection is not made, then
 * this service is started to dismiss the alarm.
 */
@AndroidEntryPoint
class NacDismissErroneousActiveAlarmService
	: NacLifecycleService()
{

	/**
	 * Alarm repository.
	 */
	@Inject
	lateinit var alarmRepository: NacAlarmRepository

	/**
	 * Called when the service is started.
	 */
	@UnstableApi
	override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int
	{
		// Super
		super.onStartCommand(intent, flags, startId)

		// Attempt to get the alarm from the intent
		val alarm = intent?.getAlarm()

		lifecycleScope.launch {

			// Dismiss the active alarm
			if (alarm != null)
			{
				alarm.dismiss()
				alarmRepository.update(alarm)
			}

			// Stop the service
			super.stopSelf()

		}

		return START_NOT_STICKY
	}

	companion object
	{

		/**
		 * Start the foreground service.
		 */
		fun startService(context: Context, alarm: NacAlarm?)
		{
			val intent = Intent(Intent.ACTION_DEFAULT, null, context, NacDismissErroneousActiveAlarmService::class.java)
				.addAlarm(alarm)

			context.startService(intent)
		}

	}

}