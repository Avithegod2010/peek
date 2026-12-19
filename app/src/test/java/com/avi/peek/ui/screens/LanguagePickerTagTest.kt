package com.avi.peek.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class LanguagePickerTagTest {
    @Test
    fun simplifiedChineseUsesTheScriptSpecificPickerTag() {
        for (tag in listOf("zh-Hans", "zh-Hans-CN", "zh-CN", "zh-SG")) {
            assertEquals(tag, "zh-Hans", languagePickerTag(Locale.forLanguageTag(tag)))
        }
    }

    @Test
    fun traditionalOrUnspecifiedChineseDoesNotSelectSimplified() {
        for (tag in listOf("zh", "zh-Hant", "zh-Hant-CN", "zh-Hant-TW", "zh-TW", "zh-HK", "zh-MO")) {
            assertEquals(tag, "zh", languagePickerTag(Locale.forLanguageTag(tag)))
        }
    }

    @Test
    fun preservesSystemAndExistingLanguageOptions() {
        assertEquals("", languagePickerTag(null))
        assertEquals("en", languagePickerTag(Locale.forLanguageTag("en-US")))
        assertEquals("pt", languagePickerTag(Locale.forLanguageTag("pt-BR")))
        assertEquals("ar", languagePickerTag(Locale.forLanguageTag("ar-EG")))
    }
}
