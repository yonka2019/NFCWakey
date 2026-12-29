package com.sudox.nfcwakey.alarm.options.nfc

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.sudox.nfcwakey.R
import com.sudox.nfcwakey.nfc.db.NacNfcTag
import com.sudox.nfcwakey.view.calcAlpha
import com.sudox.nfcwakey.view.dialog.NacBottomSheetDialogFragment
import com.sudox.nfcwakey.view.quickToast
import com.sudox.nfcwakey.view.setupInputLayoutColor

/**
 * Dialog to rename an NFC tag.
 */
class NacRenameNfcTagDialog
	: NacBottomSheetDialogFragment()
{

	/**
	 * Listener for when a user wants to rename an NFC tag.
	 */
	fun interface OnRenameNfcTagListener
	{
		fun onRename(name: String)
	}

	/**
	 * List of NFC tags.
	 */
	var allNfcTags: List<NacNfcTag> = ArrayList()
		set(value)
		{
			field = value
			usedNames = value.map { it.name }
		}

	/**
	 * Names that cannot be used.
	 */
	var usedNames: List<String> = emptyList()

	/**
	 * Texts, so that this dialog can name other things too.
	 */
	var titleId: Int = R.string.title_rename_nfc_tag
	var messageId: Int = R.string.message_rename_nfc_tag

	/**
	 * Listener for when the NFC tag is saved.
	 */
	var onRenameNfcTagListener: OnRenameNfcTagListener? = null

	/**
	 * Called when the dialog view is created.
	 */
	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?)
		: View?
	{
		return inflater.inflate(R.layout.dlg_rename_nfc_tag, container, false)
	}

	/**
	 * Set whether the done button can be used. Spaces only are not a name.
	 */
	private fun setDoneUsability(doneButton: MaterialButton, name: CharSequence?)
	{
		doneButton.isEnabled = !name.isNullOrBlank()
		doneButton.alpha = calcAlpha(doneButton.isEnabled)
	}

	/**
	 * Called when the dialog view is created.
	 */
	override fun onViewCreated(view: View, savedInstanceState: Bundle?)
	{
		// Super
		super.onViewCreated(view, savedInstanceState)

		// Get the context
		val context = requireContext()

		// Get the views
		val inputLayout: TextInputLayout = view.findViewById(R.id.nfc_tag_input_layout)
		val editText: TextInputEditText = view.findViewById(R.id.nfc_tag_name)
		val doneButton: MaterialButton = view.findViewById(R.id.done_nfc_tag)
		val cancelButton: MaterialButton = view.findViewById(R.id.cancel_nfc_tag)

		// Setup the texts
		view.findViewById<TextView>(R.id.rename_title).setText(titleId)
		view.findViewById<TextView>(R.id.rename_message).setText(messageId)

		// Setup the input layout
		inputLayout.setupInputLayoutColor(context, sharedPreferences)

		// The done button can only be used when there is a name
		editText.doAfterTextChanged {
			setDoneUsability(doneButton, it)
		}

		// Setup the done button
		setupPrimaryButton(doneButton, listener = {

			// Get the name
			val name = editText.text.toString().trim()

			// Check if the NFC tag name already exists
			if (name in usedNames)
			{
				// Show an error toast
				quickToast(requireContext(), R.string.error_message_nfc_name_exists)
				return@setupPrimaryButton
			}

			// Call the listener
			onRenameNfcTagListener?.onRename(name)

			// Dismiss the dialog
			dismiss()

		})

		// There is no name yet
		setDoneUsability(doneButton, editText.text)

		// Setup the cancel button
		setupSecondaryButton(cancelButton)
	}

	companion object
	{

		/**
		 * Tag for the class.
		 */
		const val TAG = "NacRenameNfcTagDialog"

	}

}