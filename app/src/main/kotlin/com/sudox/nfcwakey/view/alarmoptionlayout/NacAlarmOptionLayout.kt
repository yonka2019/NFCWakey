package com.sudox.nfcwakey.view.alarmoptionlayout

import android.content.Context
import android.util.AttributeSet
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.withStyledAttributes
import androidx.core.view.isVisible
import com.google.android.material.button.MaterialButton
import com.sudox.nfcwakey.R

/**
 * Alarm option layout so that the layout can be consistent across each new alarm option.
 */
class NacAlarmOptionLayout @JvmOverloads constructor(
	context: Context,
	attrs: AttributeSet? = null
) : LinearLayout(context, attrs)
{

	/**
	 * Constructor.
	 */
	init
	{
		inflate(context, R.layout.nac_alarm_option_layout, this)

		// Set the title, if there is one
		context.withStyledAttributes(attrs, R.styleable.NacAlarmOptionLayout) {
			val title = getString(R.styleable.NacAlarmOptionLayout_sheetTitle)
			val titleView: TextView = findViewById(R.id.sheet_title)

			titleView.text = title
			titleView.isVisible = !title.isNullOrEmpty()
		}
	}

	/**
	 * Add child views when finished being inflated.
	 */
	override fun onFinishInflate()
	{
		// Super
		super.onFinishInflate()

		// Check if has more than one child. This should always be the case, but better to
		// be cautious
		if (childCount <= 1)
		{
			return
		}

		// Get the main and inner most layouts
		val mainLayout: LinearLayout = getChildAt(0) as LinearLayout
		val innerLayout: LinearLayout = findViewById(R.id.container)

		// Iterate over each child
		for (i in 1..<childCount)
		{
			// Get the child view
			val child = getChildAt(1)

			// Remove the child view
			removeView(child)

			// Check the type of the child to determine where to add it
			if (child is MaterialButton)
			{
				// Add the child above the OK and Cancel buttons
				mainLayout.addView(child, mainLayout.childCount - 1)
			}
			else
			{
				// Add the child to the inner most layout
				innerLayout.addView(child)
			}
		}
	}

}