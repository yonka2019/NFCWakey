package com.sudox.nfcwakey.settings.nfc

import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.sudox.nfcwakey.R
import com.sudox.nfcwakey.nfc.NacNfc
import com.sudox.nfcwakey.nfc.NacNfcReaderMode
import com.sudox.nfcwakey.nfc.NacNfcTagViewModel
import com.sudox.nfcwakey.view.dialog.NacBottomSheetDialogFragment
import com.sudox.nfcwakey.view.quickToast
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Scan a new NFC tag. The parent fragment gets its ID.
 */
@AndroidEntryPoint
class NacAddNfcTagDialog
	: NacBottomSheetDialogFragment(),
	NfcAdapter.ReaderCallback
{

	/**
	 * Listener for a new NFC tag. The parent fragment implements it, so that it still
	 * works after a rotation.
	 */
	fun interface OnNewNfcTagListener
	{
		fun onNewNfcTag(nfcId: String)
	}

	/**
	 * NFC tag view model.
	 */
	private val nfcTagViewModel: NacNfcTagViewModel by viewModels()

	/**
	 * Called when the dialog view is created.
	 */
	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?)
		: View?
	{
		return inflater.inflate(R.layout.dlg_add_nfc_tag, container, false)
	}

	/**
	 * Called when the dialog view is created.
	 */
	override fun onViewCreated(view: View, savedInstanceState: Bundle?)
	{
		// Super
		super.onViewCreated(view, savedInstanceState)

		// Setup the cancel button
		val cancelButton: MaterialButton = view.findViewById(R.id.cancel_nfc_tag)
		setupSecondaryButton(cancelButton)
	}

	/**
	 * Fragment is resumed. This is after the main activity set its own reader mode, which
	 * it does each time it resumes.
	 */
	override fun onResume()
	{
		// Super
		super.onResume()

		if (!NacNfc.isEnabled(activity))
		{
			return
		}

		// Take over the reader mode from the main activity
		NacNfc.disableReaderMode(requireActivity())
		NacNfc.enableReaderMode(requireActivity(), this)
		NacNfcReaderMode.update(true)
	}

	/**
	 * Fragment is paused.
	 */
	override fun onPause()
	{
		// Super
		super.onPause()

		if (!NacNfc.isEnabled(activity))
		{
			return
		}

		// Give the reader mode back to the main activity
		NacNfc.disableReaderMode(requireActivity())
		NacNfcReaderMode.update(false)
	}

	/**
	 * NFC tag is discovered. This is not called on the main thread.
	 */
	override fun onTagDiscovered(tag: Tag?)
	{
		val nfcId = NacNfc.parseId(tag)

		activity?.runOnUiThread { onNfcIdScanned(nfcId) }
	}

	/**
	 * NFC ID is scanned.
	 */
	private fun onNfcIdScanned(nfcId: String?)
	{
		// Closed in the meantime
		if (!isAdded)
		{
			return
		}

		// Unable to parse the NFC ID
		if (nfcId.isNullOrEmpty())
		{
			quickToast(requireContext(), R.string.error_message_unable_to_parse_nfc_id)
			return
		}

		lifecycleScope.launch {

			val savedTag = nfcTagViewModel.findNfcTag(nfcId)

			// Closed by an earlier scan, or not on screen anymore
			if (!isAdded || isRemoving || isStateSaved)
			{
				return@launch
			}

			// Keep scanning when the tag is already saved
			if (savedTag != null)
			{
				quickToast(requireContext(), getString(R.string.message_nfc_tag_already_saved, savedTag.text))
				return@launch
			}

			val listener = parentFragment as? OnNewNfcTagListener

			dismissNow()
			listener?.onNewNfcTag(nfcId)

		}
	}

	companion object
	{

		/**
		 * Tag for the class.
		 */
		const val TAG = "NacAddNfcTagDialog"

	}

}
