package br.com.acclivitas.prototype.shared.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.acclivitas.prototype.shared.data.MobileLessonLexicon
import br.com.acclivitas.prototype.shared.data.MobileLessonText
import br.com.acclivitas.prototype.shared.data.MobileWord
import br.com.acclivitas.prototype.shared.presentation.LivaMotionRuntime
import br.com.acclivitas.prototype.shared.resources.Res
import io.github.alexzhirkevich.compottie.*

/** No network module: both animations are bundled JSON with native, accessible text above them. */
@Composable
private fun mobileComposition(file: String) = rememberLottieComposition {
    LottieCompositionSpec.JsonString(Res.readBytes("files/mobile-motion/$file.json").decodeToString())
}

private fun Modifier.motionVisibility(onVisible: (Boolean) -> Unit): Modifier = onGloballyPositioned { coordinates ->
    val bounds = coordinates.boundsInWindow()
    val viewport = coordinates.findRootCoordinates().boundsInWindow()
    onVisible(bounds.width > 0 && bounds.height > 0 && bounds.overlaps(viewport))
}

@Composable
internal fun MobileFlipCard(
    word: MobileWord,
    revealed: Boolean,
    flipping: Boolean,
    enabled: Boolean,
    onReveal: () -> Unit,
    onFlipFinished: () -> Unit,
    front: MobileLessonText? = null,
    locale: String? = "en-US",
    readingAid: String? = null,
) {
    val tokens = LocalAcclivitasTokens.current
    val face = remember(word.text, front, locale) {
        front ?: if (locale == "en-US") MobileLessonLexicon.english(word.text) else MobileLessonText(word.text)
    }
    val composition by mobileComposition("card-turn")
    val motion by LivaMotionRuntime.state.collectAsState()
    var visible by remember { mutableStateOf(false) }
    val progress = remember(word) { Animatable(if (revealed) 1f else 0f) }
    val allowed = motion.permitsAnimation(visible)
    LaunchedEffect(flipping, revealed, allowed, composition) {
        if (flipping) {
            if (!revealed) return@LaunchedEffect
            if (allowed && composition != null) {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(500))
            } else progress.snapTo(1f)
            onFlipFinished()
        } else progress.snapTo(if (revealed) 1f else 0f)
    }
    val turn = if (flipping) progress.value else if (revealed) 1f else 0f
    Surface(shape = RoundedCornerShape(28.dp), color = tokens.surface,
        border = BorderStroke(2.dp, if (revealed) tokens.accent else tokens.line),
        modifier = Modifier.fillMaxWidth().motionVisibility { visible = it }
            .graphicsLayer { rotationY = if (turn < .5f) turn * 180f else turn * 180f - 180f; cameraDistance = 14 * density }
            .then(if (!revealed && !flipping) Modifier.clickable(enabled = enabled, role = Role.Button,
                onClickLabel = "Revelar tradução") { onReveal() } else Modifier)
            .semantics { stateDescription = if (flipping) "Virando cartão" else if (revealed) "Tradução revelada" else "Tradução oculta" }) {
        Box {
            if (flipping && composition != null && allowed) Image(
                rememberLottiePainter(composition, progress = { progress.value }), null,
                Modifier.matchParentSize(), colorFilter = ColorFilter.tint(tokens.accent))
            Column(Modifier.fillMaxWidth().padding(28.dp).heightIn(min = 220.dp),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                // One readable native face throughout; translation still waits for settlement.
                MobileWordText(face,
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 36.sp, fontWeight = FontWeight.Bold),
                    color = tokens.accent, textAlign = TextAlign.Center, enabled = enabled && !flipping,
                    locale = locale)
                if (revealed && !flipping && !readingAid.isNullOrBlank()) {
                    val support = "Leitura de apoio: $readingAid"
                    Spacer(Modifier.height(8.dp))
                    Text(support, style = MaterialTheme.typography.bodyMedium,
                        fontFamily = curriculumFontFor(support), color = tokens.muted, textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(24.dp))
                if (revealed && !flipping) Text(word.translation, style = MaterialTheme.typography.headlineSmall,
                    fontFamily = curriculumFontFor(word.translation), textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                else if (!flipping) Text("Toque para descobrir", color = tokens.muted, textAlign = TextAlign.Center)
            }
        }
    }
}

/** Reports the playback decision before moving, including a decision to stay still. */
@Composable
internal fun MobileRewardClock(
    eventKey: String,
    animateOnce: Boolean,
    modifier: Modifier = Modifier.size(36.dp),
    onPlaybackConsumed: ((String) -> Unit)? = null,
) {
    val composition by mobileComposition("reward-clock")
    val motion by LivaMotionRuntime.state.collectAsState()
    var visible by remember { mutableStateOf<Boolean?>(null) }
    var consumed by rememberSaveable(eventKey) { mutableStateOf(false) }
    val playbackConsumed by rememberUpdatedState(onPlaybackConsumed)
    val progress = remember(eventKey) { Animatable(1f) }
    val allowed = motion.permitsAnimation(visible == true)
    // animateOnce is admission for this event. A parent marking it consumed must not restart the effect.
    LaunchedEffect(eventKey, allowed, visible, composition) {
        if (consumed) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        if (animateOnce && visible == null) return@LaunchedEffect

        val shouldAnimate = animateOnce && allowed && composition != null
        consumed = true
        playbackConsumed?.invoke(eventKey)
        if (!shouldAnimate) return@LaunchedEffect

        progress.snapTo(0f)
        // Advance the authored Lottie timeline at 1x; keyframes provide easing.
        progress.animateTo(1f, tween(1000, easing = LinearEasing))
    }
    val measured = modifier.motionVisibility { visible = it }.clearAndSetSemantics { }
    if (composition != null && allowed) Image(rememberLottiePainter(composition, progress = { progress.value }), null, measured, colorFilter = ColorFilter.tint(LocalAcclivitasTokens.current.accent))
    else MobileRewardClockStill(LocalAcclivitasTokens.current.accent, measured)
}

/** Geometrically matches reward-clock.json at rest, including its transparent margin. */
@Composable
private fun MobileRewardClockStill(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val unit = size.minDimension / 96f
        fun point(x: Float, y: Float) = Offset(
            center.x + (x - 48f) * unit, center.y + (y - 48f) * unit,
        )
        drawCircle(color, radius = 33f * unit, center = center,
            style = Stroke(width = 5.5f * unit))
        drawLine(color, center, point(34.143593f, 40f),
            strokeWidth = 6.5f * unit, cap = StrokeCap.Round)
        drawLine(color, center, point(67.918584f, 36.5f),
            strokeWidth = 5.5f * unit, cap = StrokeCap.Round)
        drawCircle(color, radius = 3.5f * unit, center = center)
    }
}
