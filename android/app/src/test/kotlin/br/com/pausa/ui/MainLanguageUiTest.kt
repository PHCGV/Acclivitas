package br.com.pausa.ui

import android.os.Looper
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.pausa.MainActivity
import br.com.pausa.PausaApplication
import br.com.pausa.core.MainLanguage
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rGB-w411dp-h891dp")
@SQLiteMode(SQLiteMode.Mode.LEGACY)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainLanguageUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val graph get() = (compose.activity.application as PausaApplication).graph

    @After fun close() {
        graph.languagePreferences.select(null)
        graph.scope.cancel()
        graph.database.close()
    }

    @Test fun onboardingFollowsAndroidAndSwitchesTheOfferedCourse() {
        waitForLanguage(MainLanguage.ENGLISH)
        compose.onNodeWithText("Main language").assertExists()
        compose.onNodeWithText("Portuguese").assertExists()
        compose.onNodeWithText("Spanish").assertExists()

        compose.onNodeWithText("Português (Brasil)").performScrollTo().performClick()
        waitForLanguage(MainLanguage.PORTUGUESE)
        compose.onNodeWithText("Idioma principal").assertExists()
        compose.onNodeWithText("Inglês").assertExists()
        compose.onNodeWithText("Espanhol").assertExists()

        compose.onNodeWithText("Usar idioma do sistema").performScrollTo().performClick()
        waitForLanguage(MainLanguage.ENGLISH)
        compose.onNodeWithText("Portuguese").assertExists()
    }

    private fun waitForLanguage(language: MainLanguage) {
        compose.waitUntil(10_000) {
            shadowOf(Looper.getMainLooper()).idle()
            graph.repository.snapshot.value?.mainLanguage == language
        }
    }
}
