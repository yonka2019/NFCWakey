package com.sudox.nfcwakey.alarm.activealarm

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.sudox.nfcwakey.R
import com.sudox.nfcwakey.alarm.db.NacAlarm
import com.sudox.nfcwakey.shared.NacSharedPreferences

/**
 * Show how an alarm screen looks, without an alarm. Dismiss, snooze, and back close it.
 */
class NacAlarmPreviewActivity
	: AppCompatActivity()
{

	/**
	 * Layout handler.
	 */
	private lateinit var layoutHandler: NacActiveAlarmLayoutHandler

	/**
	 * Activity is created.
	 */
	override fun onCreate(savedInstanceState: Bundle?)
	{
		// Super
		super.onCreate(savedInstanceState)

		// Setup
		enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
		setContentView(R.layout.act_alarm)

		// Example alarm. It is never saved, and needs no scan so that the dismiss button shows
		val alarm = NacAlarm.build(NacSharedPreferences(this)).apply {
			name = name.ifEmpty { getString(R.string.word_alarm) }
			shouldUseNfc = false
			shouldUseQr = false
			shouldEasySnooze = false
		}

		val listener = object : NacActiveAlarmLayoutHandler.OnAlarmActionListener
		{
			override fun onSnooze(alarm: NacAlarm) = finish()
			override fun onDismiss(alarm: NacAlarm) = finish()
			override fun onScanQr() = finish()
		}

		layoutHandler = NacActiveAlarmLayoutHandler(this, alarm, listener, false,
			NacAlarmScreen.from(intent.getIntExtra(EXTRA_SCREEN, 0)))
		layoutHandler.setupStreak(this, EXAMPLE_STREAK)
	}

	/**
	 * Activity is resumed.
	 */
	override fun onResume()
	{
		// Super
		super.onResume()

		layoutHandler.setup(this)
		layoutHandler.start(this)
	}

	/**
	 * Activity is paused.
	 */
	override fun onPause()
	{
		// Super
		super.onPause()

		layoutHandler.stop(this)
	}

	companion object
	{

		/**
		 * Name of the index of the screen.
		 */
		private const val EXTRA_SCREEN = "screen"

		/**
		 * Streak to show.
		 */
		private const val EXAMPLE_STREAK = 3

		/**
		 * Show the screen with an index.
		 */
		fun start(context: Context, screenIndex: Int)
		{
			context.startActivity(Intent(context, NacAlarmPreviewActivity::class.java)
				.putExtra(EXTRA_SCREEN, screenIndex))
		}

	}

}
