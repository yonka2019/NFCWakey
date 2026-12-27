package com.sudox.nfcwakey.alarm.card

import com.sudox.nfcwakey.R
import com.sudox.nfcwakey.alarm.db.NacAlarm
import com.sudox.nfcwakey.card.NacBaseCardAdapter

/**
 * Alarm card adapter.
 */
class NacAlarmCardAdapter
	: NacBaseCardAdapter<NacAlarm, NacAlarmCardHolder>(::NacAlarmCardHolder)
{

	/**
	 * Layout resource ID.
	 */
	override val layoutId: Int = R.layout.card_alarm_frame

}