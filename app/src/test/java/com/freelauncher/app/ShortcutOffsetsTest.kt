package com.freelauncher.app

import com.freelauncher.app.ui.viewmodel.LauncherUiState
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShortcutOffsetsTest {

    @Test
    fun testDefaultShortcutOffsets_AreZero() {
        val state = LauncherUiState()

        assertEquals(0f, state.shortcut1OffsetX, 0.001f)
        assertEquals(0f, state.shortcut1OffsetY, 0.001f)
        assertEquals(0f, state.shortcut2OffsetX, 0.001f)
        assertEquals(0f, state.shortcut2OffsetY, 0.001f)
    }

    @Test
    fun testCustomShortcutOffsets_UpdatedInUiState() {
        val state = LauncherUiState(
            shortcut1OffsetX = 45f,
            shortcut1OffsetY = -120f,
            shortcut2OffsetX = -60f,
            shortcut2OffsetY = 150f
        )

        assertEquals(45f, state.shortcut1OffsetX, 0.001f)
        assertEquals(-120f, state.shortcut1OffsetY, 0.001f)
        assertEquals(-60f, state.shortcut2OffsetX, 0.001f)
        assertEquals(150f, state.shortcut2OffsetY, 0.001f)
    }
}
