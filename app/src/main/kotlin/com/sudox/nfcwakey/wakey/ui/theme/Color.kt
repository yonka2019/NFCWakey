package com.sudox.nfcwakey.wakey.ui.theme

import androidx.compose.ui.graphics.Color

// Wakey is dark only. The app is used in a dark bedroom, and a light flash at
// 2am is the one thing a sleep app must never do — so there is no light palette
// to fall back to, by design.

// Pure black and neutral grays. NightSky is the top of a page, and fades to black.
val NightBase = Color(0xFF000000)
val NightSky = Color(0xFF0B1022)
val NightSurface = Color(0xFF141414)
val NightSurfaceHigh = Color(0xFF282828)

// Buttons of the Sleep tab. Navy, to fit its night sky
val NightButton = Color(0xFF1D2238)

val NightOutline = Color(0xFF383838)
val NightText = Color(0xFFF2F2F2)
val NightTextMuted = Color(0xFFA8A8AD)
val NightGray = Color(0xFF8A8A90)
val MoonLight = Color(0xFFD6D6DB)

// The one accent of the app, used for wake moments and the best option.
val Accent = Color(0xFF4DA3FF)
val OnAccent = Color(0xFF141414)

// Only for the streak flame
val Sunrise = Color(0xFFFFB84D)
