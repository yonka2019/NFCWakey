package com.sudox.nfcwakey.alarm.options.alarmscreen

import android.widget.RadioButton
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.children
import com.google.android.material.button.MaterialButton
import com.sudox.nfcwakey.R
import com.sudox.nfcwakey.alarm.activealarm.NacAlarmPreviewActivity
import com.sudox.nfcwakey.alarm.activealarm.NacAlarmSceneView
import com.sudox.nfcwakey.alarm.activealarm.NacAlarmScreen
import com.sudox.nfcwakey.alarm.db.NacAlarm
import com.sudox.nfcwakey.alarm.options.NacRadioButtonPromptDialog

/**
 * Dialog for selecting the look of the alarm screen.
 */
class NacAlarmScreenDialog
	: NacRadioButtonPromptDialog()
{

	/**
	 * Layout resource ID.
	 */
	override val layoutId: Int = R.layout.dlg_alarm_screen

	/**
	 * Title string resource ID.
	 */
	override val titleId: Int = R.string.title_alarm_screen

	/**
	 * Description string resource ID.
	 */
	override val descriptionId: Int = R.string.description_alarm_screen

	/**
	 * String array containing the text of each radio button.
	 */
	override val array: Array<String> by lazy {
		NacAlarmScreen.entries.map { getString(it.titleId) }.toTypedArray()
	}

	/**
	 * Called with the index of the screen that was selected.
	 */
	var onAlarmScreenSelected: ((Int) -> Unit)? = null

	/**
	 * Called when the Ok button is clicked.
	 */
	override fun onOkClicked(alarm: NacAlarm)
	{
		super.onOkClicked(alarm)
		onAlarmScreenSelected?.invoke(currentlySelectedIndex)
	}

	/**
	 * Setup all alarm options, with a small picture of each screen.
	 */
	override fun setupAlarmOptions(alarm: NacAlarm)
	{
		super.setupAlarmOptions(alarm)

		val w = resources.getDimensionPixelSize(R.dimen.alarm_screen_picture_width)
		val h = resources.getDimensionPixelSize(R.dimen.alarm_screen_picture_height)
		val margin = resources.getDimensionPixelSize(R.dimen.nudge)
		val scene = NacAlarmSceneView(requireContext())

		scene.ringColor = sharedPreferences.themeColor

		radioGroup.children.filterIsInstance<RadioButton>().forEachIndexed { i, button ->
			scene.screen = NacAlarmScreen.from(i)
			button.setPaddingRelative(button.paddingStart, margin, button.paddingEnd, margin)
			button.setCompoundDrawablesRelativeWithIntrinsicBounds(
				null, null, scene.toBitmap(w, h).toDrawable(resources), null)
		}
	}

	/**
	 * Setup the button to see the selected screen in full size.
	 */
	override fun setupExtraButtons(alarm: NacAlarm)
	{
		val previewButton: MaterialButton = dialog!!.findViewById(R.id.preview_button)

		setupSecondaryButton(previewButton, listener = {
			val selected = radioGroup.children.indexOfFirst { it.id == radioGroup.checkedRadioButtonId }
			NacAlarmPreviewActivity.start(requireContext(), selected)
		})
	}

	companion object
	{

		/**
		 * Tag for the class.
		 */
		const val TAG = "NacAlarmScreenDialog"

	}

}
