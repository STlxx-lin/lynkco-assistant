package com.lynkco.assistant

import com.lynkco.assistant.data.ThemeMode
import com.lynkco.assistant.ui.formatEngineStatus
import com.lynkco.assistant.ui.formatInteriorTemp
import org.junit.Assert.assertEquals
import org.junit.Test

class UiFormattingTest {
    @Test
    fun `theme mode parses known codes and falls back to system`() {
        assertEquals(ThemeMode.DARK, ThemeMode.fromCode("dark"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromCode(" LIGHT "))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromCode("unknown"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromCode(""))
    }

    @Test
    fun `engine status maps known codes and keeps raw fallback`() {
        assertEquals("运行中", formatEngineStatus("1"))
        assertEquals("已熄火", formatEngineStatus("0"))
        assertEquals("—", formatEngineStatus("-"))
        assertEquals("—", formatEngineStatus(""))
        assertEquals("2", formatEngineStatus("2"))
    }

    @Test
    fun `interior temp normalizes units`() {
        assertEquals("26°C", formatInteriorTemp("26"))
        assertEquals("26°C", formatInteriorTemp("26℃"))
        assertEquals("26°C", formatInteriorTemp("26°C"))
        assertEquals("—", formatInteriorTemp("-"))
        assertEquals("—", formatInteriorTemp(" "))
    }
}
