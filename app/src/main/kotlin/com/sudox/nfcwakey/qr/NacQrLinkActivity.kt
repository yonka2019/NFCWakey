package com.sudox.nfcwakey.qr

import android.os.Bundle
import androidx.annotation.OptIn
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.util.UnstableApi
import com.sudox.nfcwakey.R
import com.sudox.nfcwakey.alarm.NacAlarmRepository
import com.sudox.nfcwakey.alarm.activealarm.NacActiveAlarmService
import com.sudox.nfcwakey.log.NacLog
import com.sudox.nfcwakey.view.quickToast
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Opened when a QR code of the app is scanned with the camera app of the phone. Has no
 * screen of its own.
 */
@AndroidEntryPoint
class NacQrLinkActivity
	: AppCompatActivity()
{

	@Inject
	lateinit var alarmRepository: NacAlarmRepository

	@OptIn(UnstableApi::class)
	override fun onCreate(savedInstanceState: Bundle?)
	{
		// Super
		super.onCreate(savedInstanceState)

		val link = intent.dataString.orEmpty()

		lifecycleScope.launch {
			// Several alarms can ring. The one on the screen has the shortest time so far
			val activeAlarms = alarmRepository.getActiveAlarms().sortedBy { it.timeActive }
			val alarm = activeAlarms.firstOrNull { it.matchesQr(link) }
			val messageId = when
			{
				activeAlarms.isEmpty() -> R.string.message_qr_no_alarm
				alarm == null -> R.string.message_qr_wrong
				else -> null
			}

			NacLog.i("QR link opened. numActive=${activeAlarms.size} | matches=${messageId == null}")

			if (messageId != null)
			{
				quickToast(this@NacQrLinkActivity, messageId)
			}
			else
			{
				NacActiveAlarmService.dismissAlarmService(this@NacQrLinkActivity, alarm)
			}

			finish()
		}
	}

}
