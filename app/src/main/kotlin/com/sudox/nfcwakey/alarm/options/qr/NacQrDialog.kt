package com.sudox.nfcwakey.alarm.options.qr

import android.os.Bundle
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.checkbox.MaterialCheckBox
import com.sudox.nfcwakey.R
import com.sudox.nfcwakey.alarm.db.NacAlarm
import com.sudox.nfcwakey.alarm.options.NacGenericAlarmOptionsDialog
import com.sudox.nfcwakey.alarm.options.nfc.NacRenameNfcTagDialog
import com.sudox.nfcwakey.qr.NacQrCodeViewModel
import com.sudox.nfcwakey.qr.NacQrScanDialog
import com.sudox.nfcwakey.qr.NacQrShowDialog
import com.sudox.nfcwakey.qr.db.NacQrCode
import com.sudox.nfcwakey.qr.newQrValue
import com.sudox.nfcwakey.qr.normalizeQrValue
import com.sudox.nfcwakey.qr.qrCodeKeyList
import com.sudox.nfcwakey.qr.qrKey
import com.sudox.nfcwakey.qr.setQrCodes
import com.sudox.nfcwakey.view.quickToast
import com.sudox.nfcwakey.view.setupCheckBoxColor
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Choose which codes can dismiss an alarm, scan new ones and create QR codes.
 */
@AndroidEntryPoint
class NacQrDialog
	: NacGenericAlarmOptionsDialog()
{

	/**
	 * Layout resource ID.
	 */
	override val layoutId = R.layout.dlg_qr

	/**
	 * Saved codes view model.
	 */
	private val qrCodeViewModel: NacQrCodeViewModel by viewModels()

	/**
	 * Saved codes.
	 */
	private var codes: List<NacQrCode> = emptyList()

	/**
	 * Content of the chosen codes.
	 */
	private val chosen: MutableSet<String> = mutableSetOf()

	/**
	 * Close when the system brings it back, since the page does not wait for it anymore and
	 * nothing would be saved.
	 */
	override fun onCreate(savedInstanceState: Bundle?)
	{
		// Super
		super.onCreate(savedInstanceState)

		if (savedInstanceState != null)
		{
			dismissAllowingStateLoss()
		}
	}

	/**
	 * Update the alarm with selected options.
	 */
	override fun onOkClicked(alarm: NacAlarm)
	{
		alarm.setQrCodes(chosen)
	}

	/**
	 * Setup all alarm options.
	 */
	override fun setupAlarmOptions(alarm: NacAlarm)
	{
		viewLifecycleOwner.lifecycleScope.launch {
			codes = qrCodeViewModel.getAll()
			chosen += codes.map { it.value }.filter { qrKey(it) in alarm.qrCodeKeyList }
			showCodes()
		}
	}

	/**
	 * Setup the scan and create buttons.
	 */
	override fun setupExtraButtons(alarm: NacAlarm)
	{
		val scanButton: MaterialButton = requireView().findViewById(R.id.qr_scan_button)
		val createButton: MaterialButton = requireView().findViewById(R.id.qr_create_button)

		scanButton.setOnClickListener { scan() }
		createButton.setOnClickListener {
			askForName { name -> save(NacQrCode(name = name, value = newQrValue()), shouldShow = true) }
		}
	}

	/**
	 * Scan a code.
	 */
	private fun scan()
	{
		val dialog = NacQrScanDialog()

		dialog.onQrScanListener = object : NacQrScanDialog.OnQrScanListener
		{
			override fun onQrScanned(value: String): String?
			{
				val normalized = normalizeQrValue(value)

				// Already saved
				if (codes.any { it.value == normalized })
				{
					chosen += normalized
					showCodes()
				}
				else
				{
					askForName { name -> save(NacQrCode(name = name, value = normalized)) }
				}

				return null
			}

			override fun onCameraBroken()
			{
				context?.let { quickToast(it, R.string.message_qr_camera_broken) }
			}
		}

		dialog.show(childFragmentManager, NacQrScanDialog.TAG)
	}

	/**
	 * Ask for the name of a new code.
	 */
	private fun askForName(onName: (String) -> Unit)
	{
		val dialog = NacRenameNfcTagDialog()

		dialog.titleId = R.string.title_name_qr
		dialog.messageId = R.string.message_name_qr
		dialog.usedNames = codes.map { it.name }
		dialog.onRenameNfcTagListener = NacRenameNfcTagDialog.OnRenameNfcTagListener { onName(it) }
		dialog.show(childFragmentManager, NacRenameNfcTagDialog.TAG)
	}

	/**
	 * Save a new code and choose it.
	 */
	private fun save(code: NacQrCode, shouldShow: Boolean = false)
	{
		viewLifecycleOwner.lifecycleScope.launch {
			qrCodeViewModel.insert(code)
			codes = qrCodeViewModel.getAll()
			chosen += code.value
			showCodes()

			if (shouldShow)
			{
				NacQrShowDialog.show(childFragmentManager, code)
			}
		}
	}

	/**
	 * Show a checkbox for each saved code.
	 */
	private fun showCodes()
	{
		val container: LinearLayout = requireView().findViewById(R.id.qr_code_container)

		container.removeAllViews()

		for (code in codes)
		{
			val checkBox = MaterialCheckBox(requireContext())

			checkBox.text = code.name
			checkBox.textSize = 16f
			checkBox.setTextColor(requireContext().getColor(R.color.white))
			checkBox.setupCheckBoxColor(sharedPreferences)
			checkBox.isChecked = code.value in chosen
			checkBox.setOnCheckedChangeListener { _, isChecked ->
				if (isChecked) chosen += code.value else chosen -= code.value
			}

			container.addView(checkBox, ViewGroup.LayoutParams.MATCH_PARENT,
				resources.getDimensionPixelSize(R.dimen.touch))
		}
	}

}
