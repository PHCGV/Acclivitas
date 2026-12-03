package br.com.pausa.ui

import android.app.Application
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.BitmapDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.lifecycle.Lifecycle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.pausa.core.*
import br.com.pausa.data.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],application=Application::class,qualifiers="pt-rBR-w360dp-h800dp")
@SQLiteMode(SQLiteMode.Mode.LEGACY)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LivaUiTest {
    @get:Rule val compose=createAndroidComposeRule<ComponentActivity>()
    @Test fun `all Liva poses decode in reduced motion and use the expected feedback colors`() {
        val pose = mutableStateOf(LivaExpression.WAVE)
        compose.setContent { AcclivitasTheme(true) { Liva(pose.value, Modifier.size(240.dp)) } }
        val hashes = mutableSetOf<Int>()
        val assets = compose.activity.assets
        LivaExpression.entries.filter { it != LivaExpression.IDENTITY }.forEach { expression ->
            val key = expression.name.lowercase()
            compose.runOnIdle { pose.value = expression }
            compose.onNodeWithTag("liva_$key").assertIsDisplayed()
            compose.waitUntil(5_000) { loadedArt() is BitmapDrawable }
            val source = ImageDecoder.createSource(assets, "motion/$key-still.webp")
            val bitmap = ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            val colorCoverage = pixels.count { color ->
                val r = color shr 16 and 255
                val g = color shr 8 and 255
                val b = color and 255
                color ushr 24 > 200 && when (expression) {
                    LivaExpression.CORRECT -> g > r * 1.23 && g > b * 1.15
                    LivaExpression.ERROR -> r > g * 1.22 && r > b * 1.19
                    else -> b > r * 1.22 && b > g * 1.06
                }
            }
            assertTrue("$key has its expected tint", colorCoverage > 300)
            hashes.add(pixels.contentHashCode())
            bitmap.recycle()
        }
        assertEquals(9, hashes.size)
    }

    @Test fun `guide plays once and lifecycle and reduced motion settle it`() {
        Settings.Global.putFloat(compose.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        val reduced = mutableStateOf(false)
        val event = mutableStateOf("first")
        val unrelated = mutableIntStateOf(0)
        compose.setContent { AcclivitasTheme(reduced.value) {
            Column { Text("${unrelated.intValue}"); Liva(LivaExpression.GUIDE, eventKey = event.value) }
        } }
        compose.waitUntil(5_000) { loadedArt() is AnimatedImageDrawable }
        val first = loadedArt()
        compose.runOnIdle { unrelated.intValue++ }
        assertSame(first, loadedArt())
        compose.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitUntil(5_000) { loadedArt() is BitmapDrawable }
        compose.runOnIdle { event.value = "second" }
        compose.waitUntil(5_000) { loadedArt() is AnimatedImageDrawable }
        compose.runOnIdle { reduced.value = true }
        compose.waitUntil(5_000) { loadedArt() is BitmapDrawable }
        compose.runOnIdle { reduced.value = false }
        compose.waitForIdle()
        assertTrue(loadedArt() is BitmapDrawable)
    }

    private fun loadedArt() = compose.runOnIdle { imageIn(compose.activity.window.decorView)?.drawable }

    private fun imageIn(root: View): ImageView? = when (root) {
        is ImageView -> root
        is ViewGroup -> (0 until root.childCount).firstNotNullOfOrNull { imageIn(root.getChildAt(it)) }
        else -> null
    }

    @Test fun `equivalent feedback shows the positive pose under reduced motion`() {
        val item = StudyItem("free", ExerciseKind.TEXT, "Apresente-se em inglês.", "My name is Sam.",
            explanation = "A frase apresenta o nome exigido.")
        val result = org.json.JSONObject().put("type", "text").put("value", "Hi, my name is Sam")
            .put("correct", true).put("modelVerdict", "equivalente")
        val attempt = AttemptEntity("feedback", "DEMO", "g", listOf(item.id), rewardEligible = false,
            createdAt = 0, source = "LESSON", itemsJson = StudyCodec.items(listOf(item)), answers = listOf(1),
            typedAnswers = org.json.JSONArray().put(result).toString())
        compose.setContent {
            AcclivitasTheme(true) {
                StudyScreen(attempt, false, onAnswer = { _, _ -> }, onDone = {}, onConclude = {}, onRetry = {})
            }
        }
        compose.onNodeWithText("Equivalente").assertIsDisplayed()
        compose.onNodeWithTag("liva_correct").assertIsDisplayed()
        compose.waitUntil(5_000) { loadedArt() is BitmapDrawable }
    }

    @Test fun `stop hand expands once and reduced movement keeps final composition`() {
        Settings.Global.putFloat(compose.activity.contentResolver,Settings.Global.ANIMATOR_DURATION_SCALE,1f)
        compose.mainClock.autoAdvance=false
        val reduced=mutableStateOf(false)
        val unrelated=mutableIntStateOf(0)
        compose.setContent {AcclivitasTheme(reduced.value) {Column {Text("${unrelated.intValue}");StopHand("restriction-1")}}}
        compose.mainClock.advanceTimeBy(600)
        val expanded=compose.onNodeWithTag("liva_identity").fetchSemanticsNode().boundsInRoot
        compose.mainClock.advanceTimeBy(1100)
        val settled=compose.onNodeWithTag("liva_identity").fetchSemanticsNode().boundsInRoot
        assertTrue("The stop hand expands before settling",expanded.height>settled.height*2)
        compose.runOnIdle {unrelated.intValue++}
        compose.mainClock.advanceTimeBy(600)
        assertEquals(settled,compose.onNodeWithTag("liva_identity").fetchSemanticsNode().boundsInRoot)
        compose.runOnIdle {reduced.value=true}
        compose.mainClock.advanceTimeBy(1600)
        assertEquals(settled,compose.onNodeWithTag("liva_identity").fetchSemanticsNode().boundsInRoot)
    }
    @Test fun `welcome actions and level controls remain reachable with two hundred percent text`() {
        compose.setContent {AcclivitasTheme(true) {
            val density=LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density,2f)) {
                WelcomeScreen(StudySnapshot(SettingsEntity(),listOf(BudgetEntity.from(Budget.fresh(Profile.DEMO,"2026-11-04","g",30))),emptyList(),emptyList(),FocusEntity("DEMO"),emptyList()),false,{}, {}, {})
            }
        }}
        compose.onNodeWithContentDescription("Começar em A1").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Começar em A2").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Começar a estudar sem monitor").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Escolher apps e configurar controle").performScrollTo().assertIsDisplayed()
    }
}
