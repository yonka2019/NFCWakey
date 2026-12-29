package com.sudox.nfcwakey.qr.db

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

/**
 * Data access object for saved codes.
 */
@Dao
interface NacQrCodeDao
{

	@Query("SELECT * FROM qr_code ORDER BY name")
	fun getAllLive(): LiveData<List<NacQrCode>>

	@Query("SELECT * FROM qr_code ORDER BY name")
	suspend fun getAll(): List<NacQrCode>

	/** A code that is already saved keeps its name. */
	@Insert(onConflict = OnConflictStrategy.IGNORE)
	suspend fun insert(code: NacQrCode): Long

	@Update
	suspend fun update(code: NacQrCode): Int

	@Delete
	suspend fun delete(code: NacQrCode): Int

}
