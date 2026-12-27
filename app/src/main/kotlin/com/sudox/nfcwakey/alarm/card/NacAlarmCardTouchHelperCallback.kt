package com.sudox.nfcwakey.alarm.card

import com.sudox.nfcwakey.alarm.db.NacAlarm
import com.sudox.nfcwakey.card.NacBaseCardTouchHelperCallback

class NacAlarmCardTouchHelperCallback(
	onCardSwipedListener: OnCardSwipedListener<NacAlarm>
) : NacBaseCardTouchHelperCallback<NacAlarm>(onCardSwipedListener)