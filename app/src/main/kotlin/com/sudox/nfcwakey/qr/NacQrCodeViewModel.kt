package com.sudox.nfcwakey.qr

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sudox.nfcwakey.alarm.NacAlarmRepository
import com.sudox.nfcwakey.alarm.db.NacAlarm
import com.sudox.nfcwakey.qr.db.NacQrCode
import com.sudox.nfcwakey.qr.db.NacQrCodeDao
import com.sudox.nfcwakey.shared.NacSharedPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Saved codes view model.
 */
@HiltViewModel
class NacQrCodeViewModel @Inject constructor(
	private val qrCodeDao: NacQrCodeDao,
	private val alarmRepository: NacAlarmRepository,
	@param:ApplicationContext private val context: Context
) : ViewModel()
{

	/**
	 * Live data list of all saved codes.
	 */
	val allCodes: LiveData<List<NacQrCode>> = qrCodeDao.getAllLive()

	/**
	 * Get all saved codes.
	 */
	suspend fun getAll(): List<NacQrCode> = qrCodeDao.getAll()

	/**
	 * Save a code.
	 */
	suspend fun insert(code: NacQrCode): Long = qrCodeDao.insert(code)

	/**
	 * Rename a code.
	 */
	fun rename(code: NacQrCode, name: String)
	{
		viewModelScope.launch { qrCodeDao.update(code.copy(name = name)) }
	}

	/**
	 * Delete a code and remove it from every alarm and from the default for new alarms. The
	 * time of the alarms does not change, so they are not scheduled again.
	 */
	fun delete(code: NacQrCode)
	{
		viewModelScope.launch {
			alarmRepository.getAllAlarms()
				.filter { a: NacAlarm -> a.removeQrCode(code.value) }
				.forEach { alarmRepository.update(it) }

			// Otherwise new alarms would need a code that does not exist anymore
			val sharedPreferences = NacSharedPreferences(context)
			val defaultAlarm = NacAlarm.build(sharedPreferences)

			if (defaultAlarm.removeQrCode(code.value))
			{
				sharedPreferences.shouldUseQr = defaultAlarm.shouldUseQr
				sharedPreferences.qrCodeKeys = defaultAlarm.qrCodeKeys
			}

			qrCodeDao.delete(code)
		}
	}

}
