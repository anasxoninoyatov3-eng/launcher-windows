package com.anasxon.win11launcher

import android.graphics.drawable.Drawable

enum class SpecialAction {
    NONE,
    THIS_PC,
    CHROME,
    WORD,
    EXCEL,
    SETTINGS,
    SCREEN_CAST
}

data class AppItem(
    val id: String,
    val label: String,
    val packageName: String,
    val activityName: String = "",
    val specialAction: SpecialAction = SpecialAction.NONE,
    val fallbackResIcon: Int = 0,
    val isSystemApp: Boolean = false
) {
    @Volatile
    var cachedIcon: Drawable? = null
}
