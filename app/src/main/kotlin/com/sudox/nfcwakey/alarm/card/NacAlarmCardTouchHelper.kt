package com.sudox.nfcwakey.alarm.card

import androidx.recyclerview.widget.ItemTouchHelper
import com.sudox.nfcwakey.alarm.db.NacAlarm
import com.sudox.nfcwakey.card.NacBaseCardTouchHelperCallback

/**
 * Card touch helper for alarms.
 */
class NacAlarmCardTouchHelper(
	onCardSwipedListener: NacBaseCardTouchHelperCallback.OnCardSwipedListener<NacAlarm>
) : ItemTouchHelper(NacAlarmCardTouchHelperCallback(onCardSwipedListener))