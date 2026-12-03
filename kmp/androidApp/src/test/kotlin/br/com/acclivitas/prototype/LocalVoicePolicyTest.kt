package br.com.acclivitas.prototype

import android.speech.tts.Voice
import br.com.acclivitas.prototype.shared.media.selectOfflineVoice
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LocalVoicePolicyTest {
    @Test fun voiceSelectionRejectsRemoteAndMissingModelsAndPrefersRequestedLocale() {
        fun voice(name: String, locale: String, network: Boolean, features: Set<String> = emptySet()) =
            Voice(name, Locale.forLanguageTag(locale), Voice.QUALITY_NORMAL, Voice.LATENCY_NORMAL, network, features)
        val remote = voice("remote", "en-US", true)
        val missing = voice("missing", "en-US", false, setOf("notInstalled"))
        val us = voice("us", "en-US", false)
        val gb = voice("gb", "en-GB", false)
        assertNull(selectOfflineVoice(setOf(remote, missing), "en-US"))
        assertEquals(gb, selectOfflineVoice(setOf(us, gb, remote), "en-GB"))
        assertNull(selectOfflineVoice(setOf(us, gb), "ja-JP"))
    }
}
