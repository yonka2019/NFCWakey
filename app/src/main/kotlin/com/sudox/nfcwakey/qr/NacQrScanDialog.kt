package com.sudox.nfcwakey.qr

import android.Manifest
import android.app.AppOpsManager
import android.app.KeyguardManager
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.provider.Settings
import android.util.Size
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.fragment.app.DialogFragment
import com.google.android.material.button.MaterialButton
import com.sudox.nfcwakey.R
import com.sudox.nfcwakey.log.NacLog
import com.sudox.nfcwakey.view.performHapticFeedback
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Full screen camera that scans a code. Also works on top of the alarm on a locked phone.
 */
class NacQrScanDialog
	: DialogFragment()
{

	/**
	 * Listener for the scanner.
	 */
	interface OnQrScanListener
	{

		/**
		 * A code was scanned.
		 *
		 * @return Null to close the scanner, or a text to show and keep scanning.
		 */
		fun onQrScanned(value: String): String?

		/**
		 * The camera does not work. This is NOT called when the user or the phone turned
		 * the camera off.
		 */
		fun onCameraBroken()

	}

	/**
	 * Listener. Lost when the system recreates the dialog, which then closes.
	 */
	var onQrScanListener: OnQrScanListener? = null

	private lateinit var previewView: PreviewView
	private lateinit var frameView: View
	private lateinit var messageView: TextView
	private lateinit var actionButton: MaterialButton
	private lateinit var torchButton: MaterialButton

	private val handler = Handler(Looper.getMainLooper())
	private var executor: ExecutorService? = null
	private var cameraProvider: ProcessCameraProvider? = null
	private var camera: Camera? = null
	private var verdict = CameraVerdict.OK
	private var oldOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED

	/** Text of the last read, only used by the thread that reads the pictures. */
	private var lastRead: String? = null

	/** Whether the camera sent a picture. */
	@Volatile
	private var hasPicture = false

	/** Whether a code is being handled, so that it is not handled twice. */
	@Volatile
	private var isPaused = false

	private val brokenRunnable = Runnable {
		if (!hasPicture && (verdict == CameraVerdict.OK))
		{
			onBroken("no picture after $NO_PICTURE_TIMEOUT ms")
		}
	}

	private val requestPermission =
		registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->

			// Android does not ask again after it was denied twice. Granted is handled in
			// onResume()
			if (!isGranted && !shouldShowRequestPermissionRationale(Manifest.permission.CAMERA))
			{
				openSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
					Uri.fromParts("package", requireContext().packageName, null))
			}
		}

	override fun onCreate(savedInstanceState: Bundle?)
	{
		// Super
		super.onCreate(savedInstanceState)

		setStyle(STYLE_NO_TITLE, R.style.AppTheme_QrScan)

		if (onQrScanListener == null)
		{
			dismissAllowingStateLoss()
		}
	}

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?
	): View?
	{
		return inflater.inflate(R.layout.dlg_qr_scan, container, false)
	}

	override fun onViewCreated(view: View, savedInstanceState: Bundle?)
	{
		// Super
		super.onViewCreated(view, savedInstanceState)

		previewView = view.findViewById(R.id.qr_preview)
		frameView = view.findViewById(R.id.qr_frame)
		messageView = view.findViewById(R.id.qr_message)
		actionButton = view.findViewById(R.id.qr_action)
		torchButton = view.findViewById(R.id.qr_torch)

		// Keep the buttons away from the system bars
		val controls: View = view.findViewById(R.id.qr_controls)

		ViewCompat.setOnApplyWindowInsetsListener(controls) { v, windowInsets ->
			val insets = windowInsets.getInsets(
				WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())

			v.updatePadding(insets.left, insets.top, insets.right, insets.bottom)
			windowInsets
		}

		view.findViewById<View>(R.id.qr_close).setOnClickListener { dismiss() }
		torchButton.setOnClickListener {
			camera?.cameraControl?.enableTorch(torchButton.isChecked)
		}
	}

	override fun onStart()
	{
		// Super
		super.onStart()

		// The phone is tilted when it is pointed at a code, and a rotation closes this page
		oldOrientation = requireActivity().requestedOrientation
		requireActivity().requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LOCKED
	}

	override fun onStop()
	{
		// Super
		super.onStop()

		requireActivity().requestedOrientation = oldOrientation
	}

	override fun onResume()
	{
		// Super
		super.onResume()

		// Also when coming back from the settings of the phone
		if (hasPermission())
		{
			// Do not start it when it is off. CameraX tries again and again, and Android asks
			// to turn the camera on each time, on top of this page
			if (isCameraOff())
			{
				showCameraOff()
			}
			else
			{
				startCamera()
			}
		}
		else
		{
			showProblem(R.string.message_qr_camera_not_allowed, R.string.action_allow_camera) {
				askForPermission()
			}
		}
	}

	override fun onPause()
	{
		// Super
		super.onPause()

		stopCamera()
	}

	override fun onDestroyView()
	{
		// Super
		super.onDestroyView()

		handler.removeCallbacksAndMessages(null)
	}

	private fun hasPermission(): Boolean
	{
		return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) ==
			PackageManager.PERMISSION_GRANTED
	}

	/**
	 * Check if the camera is turned off for all apps, with the switch of the phone.
	 */
	@Suppress("DEPRECATION")
	private fun isCameraOff(): Boolean
	{
		val appOpsManager = requireContext().getSystemService(AppOpsManager::class.java)

		return hasPermission() && (appOpsManager.checkOpNoThrow(AppOpsManager.OPSTR_CAMERA,
			Process.myUid(), requireContext().packageName) == AppOpsManager.MODE_IGNORED)
	}

	/**
	 * Ask for the permission. Android cannot ask on top of a locked phone.
	 */
	private fun askForPermission()
	{
		val keyguardManager = requireContext().getSystemService(KeyguardManager::class.java)

		if (!keyguardManager.isKeyguardLocked)
		{
			requestPermission.launch(Manifest.permission.CAMERA)
			return
		}

		keyguardManager.requestDismissKeyguard(requireActivity(),
			object : KeyguardManager.KeyguardDismissCallback()
			{
				override fun onDismissSucceeded()
				{
					if (isAdded)
					{
						requestPermission.launch(Manifest.permission.CAMERA)
					}
				}
			})
	}

	private fun openSettings(action: String, data: Uri? = null)
	{
		try
		{
			startActivity(Intent(action, data))
		}
		catch (e: android.content.ActivityNotFoundException)
		{
			NacLog.e("Unable to open settings $action", throwable = e)
		}
	}

	private fun startCamera()
	{
		hasPicture = false
		isPaused = false
		verdict = CameraVerdict.OK
		lastRead = null
		showScanning()

		handler.postDelayed(brokenRunnable, NO_PICTURE_TIMEOUT)

		val future = try
		{
			ProcessCameraProvider.getInstance(requireContext())
		}
		catch (e: IllegalStateException)
		{
			NacLog.e("Unable to set up the camera", throwable = e)
			onBroken(e.toString())
			return
		}

		future.addListener({
			// Closed or left in the meantime
			if (!isResumed)
			{
				return@addListener
			}

			try
			{
				bindCamera(future.get())
			}
			catch (e: Exception)
			{
				// CameraX throws many kinds of exceptions when a camera is broken, and an
				// alarm must not crash here
				NacLog.e("Unable to start the camera", throwable = e)
				onBroken(e.toString())
			}
		}, ContextCompat.getMainExecutor(requireContext()))
	}

	private fun bindCamera(provider: ProcessCameraProvider)
	{
		cameraProvider = provider

		val selector = if (provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA))
		{
			CameraSelector.DEFAULT_BACK_CAMERA
		}
		else
		{
			CameraSelector.DEFAULT_FRONT_CAMERA
		}

		val preview = Preview.Builder().build()
		preview.surfaceProvider = previewView.surfaceProvider

		val analysis = ImageAnalysis.Builder()
			.setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
			.setResolutionSelector(ResolutionSelector.Builder()
				.setResolutionStrategy(ResolutionStrategy(Size(1280, 720),
					ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER))
				.build())
			.build()
		val reader = NacQrReader()

		executor = Executors.newSingleThreadExecutor()
		analysis.setAnalyzer(executor!!) { image -> image.use { readPicture(reader, it) } }

		provider.unbindAll()

		val newCamera = provider.bindToLifecycle(viewLifecycleOwner, selector, preview, analysis)

		camera = newCamera
		torchButton.isVisible = newCamera.cameraInfo.hasFlashUnit()
		torchButton.isChecked = false

		newCamera.cameraInfo.cameraState.removeObservers(viewLifecycleOwner)
		newCamera.cameraInfo.cameraState.observe(viewLifecycleOwner) { state ->
			val error = state.error

			// Without an error, only an open camera is fine again. It also closes after an error
			if (error != null)
			{
				NacLog.w("Camera error. code=${error.code}")
				onVerdict(cameraVerdict(error.code), "error ${error.code}")
			}
			else if (state.type == CameraState.Type.OPEN)
			{
				onVerdict(CameraVerdict.OK)
			}
		}
	}

	private fun stopCamera()
	{
		handler.removeCallbacks(brokenRunnable)
		camera?.cameraInfo?.cameraState?.removeObservers(viewLifecycleOwner)
		cameraProvider?.unbindAll()
		executor?.shutdown()
		executor = null
		camera = null
	}

	private fun onVerdict(newVerdict: CameraVerdict, reason: String = "")
	{
		if (newVerdict == verdict)
		{
			return
		}

		verdict = newVerdict

		when (newVerdict)
		{
			CameraVerdict.OK ->
			{
				showScanning()

				// The time in which the camera was not available does not count
				if (!hasPicture)
				{
					handler.removeCallbacks(brokenRunnable)
					handler.postDelayed(brokenRunnable, NO_PICTURE_TIMEOUT)
				}
			}

			CameraVerdict.WAIT -> showProblem(R.string.message_qr_camera_in_use)

			CameraVerdict.BLOCKED -> showCameraOff()

			CameraVerdict.BROKEN -> onBroken(reason)
		}
	}

	private fun onBroken(reason: String)
	{
		// Turned off is not broken
		if (isCameraOff())
		{
			verdict = CameraVerdict.BLOCKED
			showCameraOff()
			return
		}

		NacLog.e("Camera does not work: $reason")
		stopCamera()

		val listener = onQrScanListener
		dismissAllowingStateLoss()
		listener?.onCameraBroken()
	}

	/**
	 * Read a picture. Runs on its own thread.
	 */
	private fun readPicture(reader: NacQrReader, image: ImageProxy)
	{
		hasPicture = true

		if (isPaused)
		{
			return
		}

		val plane = image.planes[0]
		val luma = ByteArray(plane.rowStride * image.height)

		plane.buffer.rewind()
		plane.buffer.get(luma, 0, minOf(luma.size, plane.buffer.remaining()))

		val value = reader.read(luma, image.width, image.height, plane.rowStride) ?: return

		// Twice the same, so that a misread barcode does not count
		if (value != lastRead)
		{
			lastRead = value
			return
		}

		isPaused = true
		handler.post { onRead(value) }
	}

	private fun onRead(value: String)
	{
		if (!isResumed)
		{
			return
		}

		requireView().performHapticFeedback()

		val message = onQrScanListener?.onQrScanned(value)

		if (message == null)
		{
			dismiss()
			return
		}

		// Show the message for a moment, then go on
		messageView.text = message
		handler.postDelayed({
			messageView.setText(R.string.message_qr_scan)
			isPaused = false
		}, MESSAGE_TIME)
	}

	private fun showScanning()
	{
		messageView.setText(R.string.message_qr_scan)
		actionButton.isVisible = false
		frameView.isVisible = true
	}

	private fun showCameraOff()
	{
		stopCamera()

		showProblem(R.string.message_qr_camera_off, R.string.title_settings) {
			// Turned on in the meantime, with the quick settings
			if (!isCameraOff()) startCamera() else openSettings(Settings.ACTION_PRIVACY_SETTINGS)
		}
	}

	private fun showProblem(messageId: Int, actionId: Int? = null, action: () -> Unit = {})
	{
		messageView.setText(messageId)
		frameView.isVisible = false
		torchButton.isVisible = false
		actionButton.isVisible = (actionId != null)

		if (actionId != null)
		{
			actionButton.setText(actionId)
			actionButton.setOnClickListener { action() }
		}
	}

	companion object
	{

		const val TAG = "NacQrScanDialog"

		/** Time without any picture after which the camera counts as broken. */
		private const val NO_PICTURE_TIMEOUT = 10_000L

		/** Time to show a message such as "Wrong code". */
		private const val MESSAGE_TIME = 1_500L

	}

}
