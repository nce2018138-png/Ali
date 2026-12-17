package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.M3uPlaylistParser
import com.example.ui.MatchesUiState
import com.example.ui.MatchesViewModel
import com.example.ui.StreamQuality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("aloosh tv", appName)
    }

    @Test
    fun `bundled channels m3u contains only exact 10 channels in order`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val rawM3u = context.resources.openRawResource(R.raw.channels).bufferedReader().use { it.readText() }
        val channels = M3uPlaylistParser.parse(rawM3u)
        assertEquals(10, channels.size)
        assertEquals(
            listOf(
                "Premier Sports",
                "beIN SPORTS 1",
                "beIN SPORTS 2",
                "beIN SPORTS 3",
                "beIN SPORTS 4",
                "beIN SPORTS 5",
                "beIN SPORTS 6",
                "beIN SPORTS 7",
                "beIN SPORTS 8",
                "beIN SPORTS 9",
            ),
            channels.map { it.name },
        )
    }

    @Test
    fun `initial state starts on welcome screen with beIN SPORTS 1 selected`() {
        val state = MatchesUiState()
        assertTrue(state.showWelcomeScreen)
        assertFalse(state.isPlaybackRequested)
        assertEquals("bein1", state.activeChannelId)
    }

    @Test
    fun `entering app and playing custom m3u8 updates playback state`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = MatchesViewModel(app)
        vm.enterApp()
        assertFalse(vm.uiState.value.showWelcomeScreen)

        vm.playCustomM3u8Stream("https://example.com/live/stream.m3u8", "بث خاص")
        val updated = vm.uiState.value
        assertNull(updated.activeChannelId)
        assertEquals("https://example.com/live/stream.m3u8", updated.activeStreamUrl)
        assertEquals("بث خاص", updated.activeDisplayTitle)
        assertTrue(updated.isPlaybackRequested)
    }

    @Test
    fun `selecting stream quality updates state across real resolution presets`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = MatchesViewModel(app)
        assertEquals(StreamQuality.AUTO, vm.uiState.value.selectedQuality)
        listOf(
            StreamQuality.P1080,
            StreamQuality.P720,
            StreamQuality.P420,
            StreamQuality.P360,
            StreamQuality.P240,
        ).forEach { quality ->
            vm.selectStreamQuality(quality)
            assertEquals(quality, vm.uiState.value.selectedQuality)
        }
    }

    @Test
    fun `floating player toggles expand, lock, and yields to fullscreen`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = MatchesViewModel(app)
        assertFalse(vm.uiState.value.isFloatingPlayerActive)

        vm.toggleFloatingPlayer()
        assertTrue(vm.uiState.value.isFloatingPlayerActive)
        assertFalse(vm.uiState.value.isFullscreen)

        vm.toggleFloatingPlayerExpanded()
        vm.toggleFloatingPlayerLocked()
        assertTrue(vm.uiState.value.isFloatingPlayerExpanded)
        assertTrue(vm.uiState.value.isFloatingPlayerLocked)

        vm.setFullscreen(true)
        assertTrue(vm.uiState.value.isFullscreen)
        assertFalse(vm.uiState.value.isFloatingPlayerActive)
    }
}
