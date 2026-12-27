package com.sudox.nfcwakey.alarm.activealarm

import android.content.Context
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.Guideline
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import com.sudox.nfcwakey.R
import com.sudox.nfcwakey.alarm.db.NacAlarm
import com.sudox.nfcwakey.nfc.NacNfc
import com.sudox.nfcwakey.shared.NacSharedPreferences

/**
 * Layout handler for an active alarm.
 *
 * @param activity Activity.
 * @param alarm Alarm.
 * @param onAlarmActionListener Listener for an alarm action.
 */
abstract class NacActiveAlarmLayoutHandler(
	activity: AppCompatActivity,
	val alarm: NacAlarm?,
	val onAlarmActionListener: OnAlarmActionListener
)
{

	/**
	 * Listener for an alarm action, such as snooze or dismiss.
	 */
	interface OnAlarmActionListener
	{
		fun onSnooze(alarm: NacAlarm)
		fun onDismiss(alarm: NacAlarm)
	}

	/**
	 * Shared preferences.
	 */
	val sharedPreferences: NacSharedPreferences = NacSharedPreferences(activity)

	/**
	 * Whether the alarm should use NFC or not.
	 */
	val shouldUseNfc: Boolean = NacNfc.exists(activity) && (alarm != null) && alarm.shouldUseNfc && sharedPreferences.shouldShowNfcButton

	/**
	 * Parent view.
	 */
	protected val parent: View = activity.findViewById(R.id.act_alarm)

	/**
	 * Sunrise behind the alarm.
	 */
	protected val sunriseView: NacSunriseView = activity.findViewById(R.id.sunrise)

	/**
	 * Message with the streak.
	 */
	private val streakTextView: TextView = activity.findViewById(R.id.streak_message)

	/**
	 * Constructor.
	 */
	init
	{
		// The sunrise goes behind the system bars, but everything else does not
		val guideTop: Guideline = activity.findViewById(R.id.guide_top)
		val guideBottom: Guideline = activity.findViewById(R.id.guide_bottom)

		ViewCompat.setOnApplyWindowInsetsListener(parent) { _, windowInsets ->
			val insets = windowInsets.getInsets(
				WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())

			guideTop.setGuidelineBegin(insets.top)
			guideBottom.setGuidelineEnd(insets.bottom)
			windowInsets
		}
	}

	/**
	 * Run any setup steps.
	 */
	open fun setup(context: Context) {}

	/**
	 * Setup the message with how many alarms in a row were dismissed without a snooze.
	 */
	fun setupStreak(context: Context, streak: Int)
	{
		streakTextView.text = context.getString(R.string.message_streak, streak)
		streakTextView.isVisible = (streak > 0)
	}

	/**
	 * Setup an NFC tag, if necessary.
	 */
	open fun setupNfcTag(
		context: Context,
		names: String?,
		isDeviceLocked: Boolean) {}

	/**
	 * Start the layout and run any setup that needs to run.
	 */
	abstract fun start(context: Context)

	/**
	 * Stop the layout handler.
	 */
	abstract fun stop(context: Context)

}