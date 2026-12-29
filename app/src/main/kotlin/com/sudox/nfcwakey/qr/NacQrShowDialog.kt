package com.sudox.nfcwakey.qr

import android.graphics.drawable.BitmapDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.FragmentManager
import com.sudox.nfcwakey.R
import com.sudox.nfcwakey.qr.db.NacQrCode
import com.sudox.nfcwakey.view.dialog.NacBottomSheetDialogFragment

/**
 * Show a QR code that the app made, to print or share it.
 */
class NacQrShowDialog
	: NacBottomSheetDialogFragment()
{

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View?
	{
		return inflater.inflate(R.layout.dlg_qr_show, container, false)
	}

	override fun onViewCreated(view: View, savedInstanceState: Bundle?)
	{
		// Super
		super.onViewCreated(view, savedInstanceState)

		val code = NacQrCode(
			name = requireArguments().getString(ARG_NAME).orEmpty(),
			value = requireArguments().getString(ARG_VALUE).orEmpty())

		// No filter, so that the edges stay sharp
		val picture = BitmapDrawable(resources, createQrBitmap(code.value))
		picture.isFilterBitmap = false

		view.findViewById<TextView>(R.id.qr_name).text = code.name
		view.findViewById<ImageView>(R.id.qr_image).setImageDrawable(picture)

		setupPrimaryButton(view.findViewById(R.id.qr_print)) { printQr(requireActivity(), code) }
		setupSecondaryButton(view.findViewById(R.id.qr_share)) { shareQr(requireContext(), code) }
		setupSecondaryButton(view.findViewById(R.id.qr_done))
	}

	companion object
	{

		private const val ARG_NAME = "name"
		private const val ARG_VALUE = "value"

		fun show(manager: FragmentManager, code: NacQrCode)
		{
			val dialog = NacQrShowDialog()

			dialog.arguments = Bundle().apply {
				putString(ARG_NAME, code.name)
				putString(ARG_VALUE, code.value)
			}
			dialog.show(manager, "NacQrShowDialog")
		}

	}

}
