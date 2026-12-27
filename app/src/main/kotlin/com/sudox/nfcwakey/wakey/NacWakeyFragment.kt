package com.sudox.nfcwakey.wakey

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.sudox.nfcwakey.alarm.NacAlarmViewModel
import com.sudox.nfcwakey.alarm.db.NacAlarm
import com.sudox.nfcwakey.log.NacLog
import com.sudox.nfcwakey.shared.NacSharedPreferences
import com.sudox.nfcwakey.statistics.NacAlarmStatisticViewModel
import com.sudox.nfcwakey.system.NacCalendar
import com.sudox.nfcwakey.system.scheduler.NacScheduler
import com.sudox.nfcwakey.wakey.core.SettingsStore
import com.sudox.nfcwakey.wakey.ui.WakeyApp
import dagger.hilt.android.AndroidEntryPoint
import java.time.ZonedDateTime

/**
 * Sleep tab: hosts Wakey, the sleep-cycle calculator, as is.
 *
 * Only change from Wakey: tapping a result adds a one-time NFC Wakey Alarm alarm
 * instead of handing off to the system Clock app.
 */
@AndroidEntryPoint
class NacWakeyFragment
	: Fragment()
{

	/**
	 * Alarm view model. Activity scoped, so an insert survives a quick tab switch.
	 */
	private val alarmViewModel: NacAlarmViewModel by activityViewModels()

	/**
	 * Statistic view model.
	 */
	private val statisticViewModel: NacAlarmStatisticViewModel by activityViewModels()

	/**
	 * Create the view.
	 */
	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View
	{
		val store = SettingsStore(requireContext().applicationContext)

		return ComposeView(requireContext()).apply {
			setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
			setContent { WakeyApp(store, onSetAlarm = ::addAlarm) }
		}
	}

	/**
	 * Add a one-time alarm at the next occurrence of the time. Every other option
	 * comes from the default alarm settings.
	 */
	private fun addAlarm(at: ZonedDateTime, label: String)
	{
		// Application context: the insert callback can run after this view is gone
		val context = requireContext().applicationContext
		val alarm = NacAlarm.build(NacSharedPreferences(context))
			.apply {
				hour = at.hour
				minute = at.minute
				name = label
				days = NacCalendar.Day.NONE
				shouldRepeat = false
				date = ""
			}

		NacLog.i("Wakey adding alarm at ${at.toLocalTime()} | $label")

		alarmViewModel.insert(alarm) {
			statisticViewModel.insertCreated()
			NacScheduler.update(context, alarm)
		}
	}

}
