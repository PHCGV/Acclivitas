package br.com.pausa.ui

import android.app.NotificationManager
import android.media.AudioManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Test
import org.junit.Assert.*

class ExperienceTest {
    @Test fun `both palettes meet text contrast for ordinary content and feedback`() {
        fun ratio(a:Color,b:Color):Float {val x=a.luminance();val y=b.luminance();return (maxOf(x,y)+.05f)/(minOf(x,y)+.05f)}
        listOf(false,true).forEach {dark->
            val c=acclivitasColors(dark)
            listOf(c.onSurface to c.surface,c.onSurfaceVariant to c.surface,c.primary to c.surface,c.onPrimary to c.primary,
                c.onPrimaryContainer to c.primaryContainer,c.primary to c.primaryContainer,c.error to c.errorContainer,c.tertiary to c.tertiaryContainer).forEach {(foreground,background)->
                assertTrue("dark=$dark contrast=${ratio(foreground,background)}",ratio(foreground,background)>=4.5f)
            }
        }
    }
    @Test fun `sound respects the app switch volume silent mode and do not disturb`() {
        assertTrue(soundsAllowed(true,AudioManager.RINGER_MODE_NORMAL,4,NotificationManager.INTERRUPTION_FILTER_ALL))
        assertFalse(soundsAllowed(false,AudioManager.RINGER_MODE_NORMAL,4,NotificationManager.INTERRUPTION_FILTER_ALL))
        assertFalse(soundsAllowed(true,AudioManager.RINGER_MODE_SILENT,4,NotificationManager.INTERRUPTION_FILTER_ALL))
        assertFalse(soundsAllowed(true,AudioManager.RINGER_MODE_VIBRATE,4,NotificationManager.INTERRUPTION_FILTER_ALL))
        assertFalse(soundsAllowed(true,AudioManager.RINGER_MODE_NORMAL,0,NotificationManager.INTERRUPTION_FILTER_ALL))
        assertFalse(soundsAllowed(true,AudioManager.RINGER_MODE_NORMAL,4,NotificationManager.INTERRUPTION_FILTER_PRIORITY))
    }
    @Test fun `suggestions include only recognized installed social apps`() {
        val installed=listOf(InstalledApp("com.instagram.android","Instagram"),InstalledApp("com.example.reader","Leitor"),InstalledApp("com.twitter.android","X"),InstalledApp("com.instagram.android.clone","Outro"))
        assertEquals(listOf("com.instagram.android","com.twitter.android"),suggestedApps(installed).map {it.packageName})
        assertTrue(suggestedApps(emptyList()).isEmpty())
    }
}
