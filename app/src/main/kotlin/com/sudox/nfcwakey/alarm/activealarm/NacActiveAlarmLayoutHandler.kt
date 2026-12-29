package com.sudox.nfcwakey.alarm.activealarm

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Rect
import android.graphics.RectF
import android.text.format.DateFormat
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import com.google.android.material.button.MaterialButton
import com.sudox.nfcwakey.R
import com.sudox.nfcwakey.alarm.db.NacAlarm
import com.sudox.nfcwakey.nfc.NacNfc
import com.sudox.nfcwakey.qr.needsQr
import com.sudox.nfcwakey.shared.NacSharedPreferences
import com.sudox.nfcwakey.system.NacCalendar
import com.sudox.nfcwakey.system.createTimeTickReceiver
import com.sudox.nfcwakey.system.getDeviceProtectedStorageContext
import com.sudox.nfcwakey.system.media.directQueryMediaMetadata
import com.sudox.nfcwakey.system.media.getMediaArtist
import com.sudox.nfcwakey.system.media.getMediaTitle
import com.sudox.nfcwakey.system.media.isLocalMediaPath
import com.sudox.nfcwakey.system.registerMyReceiver
import com.sudox.nfcwakey.system.unregisterMyReceiver
import com.sudox.nfcwakey.view.setupThemeColor
import java.util.Calendar
import kotlin.math.abs

/**
 * Layout handler for an active alarm.
 *
 * All screens have the same views. Only their place and the picture behind them change.
 *
 * @param activity Activity.
 * @param alarm Alarm.
 * @param onAlarmActionListener Listener for an alarm action.
 * @param isCameraBroken Whether the camera does not work, so the QR code cannot be scanned.
 * @param screen Which screen to show.
 */
class NacActiveAlarmLayoutHandler(
	activity: AppCompatActivity,
	private val alarm: NacAlarm?,
	private val onAlarmActionListener: OnAlarmActionListener,
	isCameraBroken: Boolean,
	private val screen: NacAlarmScreen = NacAlarmScreen.from(NacSharedPreferences(activity).alarmScreen)
)
{

	/**
	 * Listener for an alarm action, such as snooze or dismiss.
	 */
	interface OnAlarmActionListener
	{
		fun onSnooze(alarm: NacAlarm)
		fun onDismiss(alarm: NacAlarm)
		fun onScanQr()
	}

	/**
	 * Shared preferences.
	 */
	private val sharedPreferences = NacSharedPreferences(activity)

	/**
	 * Whether the alarm should use NFC or not.
	 */
	private val shouldUseNfc: Boolean = NacNfc.exists(activity) && (alarm != null) && alarm.shouldUseNfc && sharedPreferences.shouldShowNfcButton

	/**
	 * Whether the alarm should show the button to scan a QR code or not.
	 */
	private val shouldUseQr: Boolean = (alarm?.needsQr(activity) == true) && !isCameraBroken

	/**
	 * Whether something has to be scanned, so the dismiss button is not shown.
	 *
	 * A broken camera always brings back the dismiss button, also when NFC is on.
	 */
	private val needsScan: Boolean = shouldUseQr
		|| (shouldUseNfc && !(isCameraBroken && (alarm?.needsQr(activity) == true)))

	/**
	 * Whether the buttons are next to the texts, instead of below.
	 */
	private val isLandscape = activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

	/**
	 * Views.
	 */
	private val parent: ViewGroup = activity.findViewById(R.id.act_alarm)
	private val sceneView: NacAlarmSceneView = activity.findViewById(R.id.scene)
	private val columnsView: LinearLayout = activity.findViewById(R.id.columns)
	private val infoView: LinearLayout = activity.findViewById(R.id.info)
	private val headerView: LinearLayout = activity.findViewById(R.id.header)
	private val dateTextView: TextView = activity.findViewById(R.id.current_date)
	private val clockView: LinearLayout = activity.findViewById(R.id.clock)
	private val timeRow: View = activity.findViewById(R.id.time_row)
	private val timeTextView: TextView = activity.findViewById(R.id.current_time)
	private val meridianTextView: TextView = activity.findViewById(R.id.current_meridian)
	private val nameTextView: TextView = activity.findViewById(R.id.alarm_name)
	private val artView: View = activity.findViewById(R.id.art)
	private val footerView: LinearLayout = activity.findViewById(R.id.footer)
	private val streakTextView: TextView = activity.findViewById(R.id.streak_message)
	private val actionsView: LinearLayout = activity.findViewById(R.id.actions)
	private val sheetHeaderView: LinearLayout = activity.findViewById(R.id.sheet_header)
	private val scanNfcView: View = activity.findViewById(R.id.scan_nfc_view)
	private val nfcNameTextView: TextView = activity.findViewById(R.id.scan_nfc_text)
	private val scanQrButton: MaterialButton = activity.findViewById(R.id.scan_qr)
	private val dismissView: NacDismissView = activity.findViewById(R.id.dismiss)
	private val snoozeButton: MaterialButton = activity.findViewById(R.id.snooze)
	private val musicTextView: TextView = activity.findViewById(R.id.music)
	private val songWarningTextView: TextView = activity.findViewById(R.id.song_warning)

	/**
	 * Receiver for the time tick intent. This is called when the time increments every
	 * minute.
	 */
	private val timeTickReceiver = createTimeTickReceiver { context, _ -> setupCurrentDateAndTime(context) }

	/**
	 * Listener for changes to the media that is playing.
	 */
	private val onSharedPreferenceChangedListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
		if ((key == activity.getString(R.string.key_media_current_playing_alarm))
			|| (key == activity.getString(R.string.key_media_is_selected_for_alarm_not_available)))
		{
			setupMusicInformation(activity)
		}
	}

	/**
	 * Constructor.
	 */
	init
	{
		setupScreen(activity)
		setupInsets(activity)

		// The picture goes around the texts
		infoView.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> setupScene() }

		// Scan
		scanNfcView.isVisible = shouldUseNfc
		scanQrButton.isVisible = shouldUseQr
		scanQrButton.setupThemeColor(sharedPreferences)
		scanQrButton.iconTint = scanQrButton.textColors
		scanQrButton.setOnClickListener { onAlarmActionListener.onScanQr() }

		// Dismiss
		dismissView.isVisible = !needsScan
		dismissView.isSlide = screen.isSlide
		dismissView.color = sharedPreferences.themeColor
		dismissView.onProgressListener = { sceneView.progress = it }
		dismissView.setOnClickListener { alarm?.let { onAlarmActionListener.onDismiss(it) } }

		// Snooze
		snoozeButton.backgroundTintList = ColorStateList.valueOf(screen.snoozeColor)
		snoozeButton.setOnClickListener { alarm?.let { onAlarmActionListener.onSnooze(it) } }

		// Easy snooze, by a touch anywhere
		if (alarm?.shouldEasySnooze == true)
		{
			parent.setOnClickListener { onAlarmActionListener.onSnooze(alarm) }
		}
	}

	/**
	 * Move the views to where they are on the screen.
	 */
	private fun setupScreen(context: Context)
	{
		sceneView.screen = screen
		sceneView.ringColor = sharedPreferences.themeColor

		// Texts
		val gravity = if (screen.isStart) Gravity.START else Gravity.CENTER_HORIZONTAL

		if (isLandscape)
		{
			columnsView.orientation = LinearLayout.HORIZONTAL
			infoView.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
			actionsView.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
			actionsView.gravity = Gravity.CENTER_VERTICAL

			// The buttons are always on the right, also when texts are right to left
			columnsView.layoutDirection = View.LAYOUT_DIRECTION_LTR
			infoView.layoutDirection = context.resources.configuration.layoutDirection
			actionsView.layoutDirection = context.resources.configuration.layoutDirection
		}

		infoView.gravity = gravity
		clockView.gravity = gravity

		if (!screen.hasStreakBackground)
		{
			streakTextView.background = null
			streakTextView.setPadding(0, 0, 0, 0)
		}

		when (screen)
		{
			// Name and streak above the buttons
			NacAlarmScreen.SUNRISE   ->
			{
				actionsView.setBackgroundResource(R.drawable.alarm_sheet)
				move(nameTextView, sheetHeaderView, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
				move(streakTextView, sheetHeaderView)
				nameTextView.gravity = Gravity.START
			}

			// Time in the rings
			NacAlarmScreen.RINGS     ->
			{
				fill(clockView)
				clockView.gravity = Gravity.CENTER
			}

			// Date next to the streak
			NacAlarmScreen.MOON      ->
			{
				infoView.gravity = Gravity.START or Gravity.CENTER_VERTICAL
				move(dateTextView, footerView, index = 0)
			}
			NacAlarmScreen.MOUNTAINS -> move(dateTextView, footerView, index = 0)

			// Name next to the date, and room for the wave
			NacAlarmScreen.WAVE      ->
			{
				fill(artView)
				move(nameTextView, headerView)
				nameTextView.setTextSize(TypedValue.COMPLEX_UNIT_PX, context.resources.getDimension(R.dimen.tsz_medium))
			}
			NacAlarmScreen.AURORA    -> infoView.gravity = Gravity.CENTER
		}

		// Space between the date and the text next to it
		if (dateTextView.parent == footerView)
		{
			dateTextView.updateLayoutParams<ViewGroup.MarginLayoutParams> {
				marginEnd = context.resources.getDimensionPixelSize(R.dimen.small)
			}
		}
	}

	/**
	 * Move a view to another place.
	 */
	private fun move(
		view: View,
		to: LinearLayout,
		params: LinearLayout.LayoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT),
		index: Int = -1)
	{
		(view.parent as ViewGroup).removeView(view)
		to.addView(view, index, params)
	}

	/**
	 * Give a view all of the height that is left.
	 */
	private fun fill(view: View)
	{
		view.updateLayoutParams<LinearLayout.LayoutParams> {
			height = 0
			weight = 1f
		}
	}

	/**
	 * Keep everything but the picture away from the system bars.
	 */
	private fun setupInsets(context: Context)
	{
		val side = context.resources.getDimensionPixelSize(R.dimen.large)
		val top = context.resources.getDimensionPixelSize(R.dimen.ringing_top)

		ViewCompat.setOnApplyWindowInsetsListener(parent) { _, windowInsets ->
			val insets = windowInsets.getInsets(
				WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())

			infoView.updatePadding(
				left = insets.left + side,
				top = insets.top + top,
				right = if (isLandscape) side else insets.right + side,
				bottom = if (isLandscape) insets.bottom + top else top)
			actionsView.updatePadding(
				left = if (isLandscape) side else insets.left + side,
				top = if (isLandscape) insets.top + top else side,
				right = insets.right + side,
				bottom = insets.bottom + side)
			windowInsets
		}
	}

	/**
	 * Tell the picture where the texts are.
	 */
	private fun setupScene()
	{
		val area = Rect(0, infoView.paddingTop, infoView.width, infoView.height)
		val art = Rect()
		val view = if (screen == NacAlarmScreen.WAVE) artView else clockView

		view.getHitRect(art)
		art.left = 0
		art.right = infoView.width
		parent.offsetDescendantRectToMyCoords(infoView, area)
		parent.offsetDescendantRectToMyCoords(infoView, art)
		sceneView.setAreas(RectF(area), RectF(art))

		// The texts have to fit in the rings
		if (screen == NacAlarmScreen.RINGS)
		{
			val size = 0.5f * NacAlarmSceneView.innerRingRadius(RectF(area), RectF(art))

			if ((size > 0f) && (abs(size - timeTextView.textSize) > 1f))
			{
				timeTextView.post {
					timeTextView.setTextSize(TypedValue.COMPLEX_UNIT_PX, size)
					nameTextView.maxWidth = (3.2f * size).toInt()
				}
			}
		}
	}

	/**
	 * Run any setup steps.
	 */
	fun setup(context: Context)
	{
		setupCurrentDateAndTime(context)
		setupAlarmName()
		setupSnoozeText(context)
		setupMusicInformation(context)
	}

	/**
	 * Setup the alarm name.
	 */
	private fun setupAlarmName()
	{
		val name = alarm?.nameNormalized.orEmpty()
		val isNextToDate = (nameTextView.parent == headerView) && dateTextView.isVisible

		// The sheet needs the view for its width
		nameTextView.text = if (!sharedPreferences.shouldShowAlarmName) ""
			else if (isNextToDate && name.isNotEmpty()) " · $name"
			else name
		nameTextView.isVisible = nameTextView.text.isNotEmpty() || (nameTextView.parent == sheetHeaderView)
		nameTextView.isSelected = true
		setupSheetHeader()
	}

	/**
	 * Setup the part above the buttons. It is hidden when there is nothing to show.
	 */
	private fun setupSheetHeader()
	{
		sheetHeaderView.isVisible = (nameTextView.parent == sheetHeaderView)
			&& (nameTextView.text.isNotEmpty() || streakTextView.isVisible)
	}

	/**
	 * Setup the current date and time.
	 */
	private fun setupCurrentDateAndTime(context: Context)
	{
		val cal = Calendar.getInstance()
		val hour = cal[Calendar.HOUR_OF_DAY]
		val is24Hour = DateFormat.is24HourFormat(context)

		// Visibility
		dateTextView.isVisible = sharedPreferences.shouldShowCurrentDateAndTime
		timeRow.isVisible = sharedPreferences.shouldShowCurrentDateAndTime
		meridianTextView.isVisible = !is24Hour

		// Text
		dateTextView.text = NacCalendar.getDate(cal)
		timeTextView.text = NacCalendar.getClockTime(context, hour, cal[Calendar.MINUTE])
		meridianTextView.text = NacCalendar.getMeridian(context, hour)

		// The time is smaller when there is an AM/PM next to it. In the rings, their size
		// matters
		if (screen != NacAlarmScreen.RINGS)
		{
			val sizeId = if (is24Hour) R.dimen.tsz_ringing_time else R.dimen.tsz_ringing_time_12_hour

			timeTextView.setTextSize(TypedValue.COMPLEX_UNIT_PX, context.resources.getDimension(sizeId))
		}
	}

	/**
	 * Setup the text of the snooze button, with the number of snoozes that are left.
	 */
	private fun setupSnoozeText(context: Context)
	{
		val text = context.getString(R.string.action_alarm_snooze)

		// Unlimited snoozes
		if ((alarm == null) || (alarm.maxSnooze < 0))
		{
			snoozeButton.text = text
			return
		}

		val numLeft = alarm.maxSnooze - alarm.snoozeCount
		val left = context.resources.getQuantityString(R.plurals.number_of_snoozes_left, numLeft, numLeft)

		snoozeButton.text = context.getString(R.string.action_snooze_left, text, left)
	}

	/**
	 * Setup the music information.
	 */
	private fun setupMusicInformation(context: Context)
	{
		val mediaPath = sharedPreferences.currentPlayingAlarmMedia

		songWarningTextView.isVisible = sharedPreferences.isSelectedMediaForAlarmNotAvailable
		musicTextView.isVisible = sharedPreferences.shouldShowMusicInfo && mediaPath.isNotEmpty()

		if (!musicTextView.isVisible)
		{
			return
		}

		// Media needs to be queried directly, instead of through the MediaStore, when it is
		// in the files of the app
		val mediaUri = mediaPath.toUri()
		val (artist, title) = if (mediaUri.isLocalMediaPath(getDeviceProtectedStorageContext(context)))
		{
			mediaUri.directQueryMediaMetadata()
		}
		else
		{
			Pair(mediaUri.getMediaArtist(context), mediaUri.getMediaTitle(context))
		}

		musicTextView.text = listOf(title, artist).filter { it.isNotEmpty() }.joinToString(" · ")
		musicTextView.isSelected = true
	}

	/**
	 * Setup the message with how many alarms in a row were dismissed without a snooze.
	 */
	fun setupStreak(context: Context, streak: Int)
	{
		streakTextView.text = context.getString(R.string.message_streak, streak)
		streakTextView.isVisible = (streak > 0)
		setupSheetHeader()
	}

	/**
	 * Setup an NFC tag. This is only called if NFC is enabled for an alarm.
	 */
	fun setupNfcTag(context: Context, names: String?, isDeviceLocked: Boolean)
	{
		// Something the user has to do before NFC works
		val warningId = when
		{
			isDeviceLocked             -> R.string.message_nfc_screen_locked
			!NacNfc.isEnabled(context) -> R.string.message_nfc_enable_on_device_request
			else                       -> null
		}

		nfcNameTextView.text = warningId?.let { context.getString(it) } ?: names.orEmpty()
		nfcNameTextView.isVisible = nfcNameTextView.text.isNotEmpty()
		nfcNameTextView.setTextColor(
			ContextCompat.getColor(context, if (warningId != null) R.color.yellow else R.color.white))
	}

	/**
	 * Start the layout and run any setup that needs to run.
	 */
	fun start(context: Context)
	{
		registerMyReceiver(context, timeTickReceiver, IntentFilter(Intent.ACTION_TIME_TICK))
		sharedPreferences.instance.registerOnSharedPreferenceChangeListener(onSharedPreferenceChangedListener)
	}

	/**
	 * Stop the layout handler.
	 */
	fun stop(context: Context)
	{
		unregisterMyReceiver(context, timeTickReceiver)
		sharedPreferences.instance.unregisterOnSharedPreferenceChangeListener(onSharedPreferenceChangedListener)
	}

}
