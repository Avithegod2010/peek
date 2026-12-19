package com.avi.peek.ui.screens

import java.util.Locale

/** Match the script-specific Chinese setting without labeling Traditional Chinese as Simplified. */
internal fun languagePickerTag(locale: Locale?): String {
    val language = locale?.language.orEmpty()
    if (locale == null || language != "zh") return language

    return if (locale.script == "Hans" ||
        (locale.script.isEmpty() && (locale.country == "CN" || locale.country == "SG"))
    ) {
        "zh-Hans"
    } else {
        language
    }
}
