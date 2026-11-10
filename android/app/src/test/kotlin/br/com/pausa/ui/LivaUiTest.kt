package br.com.pausa.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.graphics.asAndroidBitmap
import br.com.pausa.core.*
import br.com.pausa.data.*
import java.io.File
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
    @Test fun `nine native poses contain no red or green band and remain visible without movement`() {
        val pose=mutableStateOf(LivaExpression.WAVE)
        compose.setContent {AcclivitasTheme(true) {Column(Modifier.testTag("portrait").size(260.dp,285.dp)) {Liva(pose.value,Modifier.fillMaxSize())}}}
        val directory=File("build/reports/screenshots-0.7.0/liva").apply {mkdirs()}
        val images=mutableSetOf<Int>()
        LivaExpression.entries.filter {it!=LivaExpression.IDENTITY}.forEach {expression->
            compose.runOnIdle {pose.value=expression}
            compose.onNodeWithTag("liva_${expression.name.lowercase()}").assertIsDisplayed()
            lateinit var bitmap: Bitmap
            compose.runOnIdle {
                val view=compose.activity.window.decorView
                bitmap=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
                view.draw(Canvas(bitmap))
            }
            val pixels=IntArray(bitmap.width*bitmap.height);bitmap.getPixels(pixels,0,bitmap.width,0,0,bitmap.width,bitmap.height)
            assertFalse(expression.name,pixels.any {color->val r=(color shr 16) and 255;val g=(color shr 8) and 255;val b=color and 255
                ((color ushr 24)>128) && (r>150 && r>g*1.6 && r>b*1.6 || g>90 && g>r*1.6 && g>b*1.4)})
            images.add(pixels.contentHashCode())
            File(directory,"${expression.name.lowercase()}.png").outputStream().use {bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)}
        }
        assertEquals(9,images.size)
    }
    @Test fun `guide motion runs once per event and stops when movement is reduced`() {
        Settings.Global.putFloat(compose.activity.contentResolver,Settings.Global.ANIMATOR_DURATION_SCALE,1f)
        compose.mainClock.autoAdvance=false
        val reduced=mutableStateOf(false)
        val unrelated=mutableIntStateOf(0)
        compose.setContent {AcclivitasTheme(reduced.value) {Column {Text("${unrelated.intValue}");Liva(LivaExpression.GUIDE,eventKey="question-1:selection")}}}
        compose.mainClock.advanceTimeBy(160)
        val moving=compose.onNodeWithTag("liva_guide").fetchSemanticsNode().boundsInRoot
        compose.mainClock.advanceTimeBy(500)
        val settled=compose.onNodeWithTag("liva_guide").fetchSemanticsNode().boundsInRoot
        assertNotEquals(moving.top,settled.top)
        compose.runOnIdle {unrelated.intValue++}
        compose.mainClock.advanceTimeBy(160)
        assertEquals(settled,compose.onNodeWithTag("liva_guide").fetchSemanticsNode().boundsInRoot)
        compose.runOnIdle {reduced.value=true}
        compose.mainClock.advanceTimeBy(1000)
        assertEquals(settled,compose.onNodeWithTag("liva_guide").fetchSemanticsNode().boundsInRoot)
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
