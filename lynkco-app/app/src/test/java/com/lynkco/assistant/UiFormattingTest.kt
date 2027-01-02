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
    fun `engine status treats 0 as running and 1 as stopped per official client`() {
        assertEquals("运行中", formatEngineStatus("0"))
        assertEquals("已熄火", formatEngineStatus("1"))
        assertEquals("运行中", formatEngineStatus("engine_running"))
        assertEquals("已熄火", formatEngineStatus("ENGINE_STOPPED"))
        assertEquals("—", formatEngineStatus("-"))
        assertEquals("—", formatEngineStatus(""))
        assertEquals("2", formatEngineStatus("2"))
    }

    @Test
    fun `interior temp normalizes units and filters minus 40 sentinel`() {
        assertEquals("26°C", formatInteriorTemp("26"))
        assertEquals("26°C", formatInteriorTemp("26.0"))
        assertEquals("26°C", formatInteriorTemp("26℃"))
        assertEquals("26°C", formatInteriorTemp("26°C"))
        assertEquals("26.5°C", formatInteriorTemp("26.5"))
        assertEquals("-5°C", formatInteriorTemp("-5"))
        assertEquals("—", formatInteriorTemp("-40.0"))
        assertEquals("—", formatInteriorTemp("-40"))
        assertEquals("—", formatInteriorTemp("-45"))
        assertEquals("—", formatInteriorTemp("85"))
        assertEquals("—", formatInteriorTemp("-"))
        assertEquals("—", formatInteriorTemp(" "))
    }
}
