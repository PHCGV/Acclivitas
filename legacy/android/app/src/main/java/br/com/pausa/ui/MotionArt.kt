package br.com.pausa.ui

import android.graphics.ImageDecoder
import android.graphics.ColorFilter
import android.graphics.drawable.Animatable2
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import br.com.pausa.R
import br.com.pausa.data.AvatarHand
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

internal enum class LivaExpression(val asset: Int) {
    WAVE(R.drawable.liva_wave), GUIDE(R.drawable.liva_guide), THINK(R.drawable.liva_think),
    LISTEN(R.drawable.liva_listen), SPEAK(R.drawable.liva_speak), FOCUS(R.drawable.liva_focus),
    CELEBRATE(R.drawable.liva_celebrate), CORRECT(R.drawable.liva_correct), ERROR(R.drawable.liva_error),
    IDENTITY(R.drawable.liva),
}

internal val LocalAvatarHand = staticCompositionLocalOf { AvatarHand.RIGHT }

@Composable
internal fun Liva(expression: LivaExpression, modifier: Modifier = Modifier,
                  eventKey: String = expression.name, animate: Boolean = true,
                  hand: AvatarHand = LocalAvatarHand.current, colorFilter: ColorFilter? = null) {
    val name = expression.name.lowercase()
    val art = modifier.size(112.dp).testTag("liva_$name")
    if (expression == LivaExpression.IDENTITY) {
        Image(painterResource(expression.asset), contentDescription = null, modifier = art)
    } else {
        MotionArt(name, expression.asset, eventKey, art.graphicsLayer {
            scaleX = if (hand == AvatarHand.LEFT) -1f else 1f
        }, animate, colorFilter = colorFilter)
    }
}

@Composable
internal fun RewardToken(eventKey: String, animate: Boolean, modifier: Modifier = Modifier) {
    MotionArt("reward", R.drawable.motion_reward, eventKey, modifier.size(56.dp).testTag("reward-token"),
        animate, startDelay = 1100)
}

@Composable
private fun MotionArt(name: String, fallback: Int, eventKey: String, modifier: Modifier, animate: Boolean,
                      startDelay: Long = 0, colorFilter: ColorFilter? = null) {
    val assets = LocalContext.current.assets
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val reduced = LocalReducedMotion.current
    var played by rememberSaveable(name, eventKey) { mutableStateOf(false) }
    var animation by remember(name, eventKey) { mutableStateOf<AnimatedImageDrawable?>(null) }
    var still by remember(name, assets) { mutableStateOf<Drawable?>(null) }
    LaunchedEffect(name, assets) {
        still = withContext(Dispatchers.IO) {
            runCatching {
                ImageDecoder.decodeDrawable(ImageDecoder.createSource(assets, "motion/$name-still.webp")) { decoder, _, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            }.getOrNull()
        }
    }
    LaunchedEffect(name, eventKey, reduced, animate, lifecycle) {
        if (reduced || !animate) {
            played = true
            return@LaunchedEffect
        }
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (played) return@repeatOnLifecycle
            delay(startDelay)
            val clip = withContext(Dispatchers.IO) {
                runCatching {
                    ImageDecoder.decodeDrawable(ImageDecoder.createSource(assets, "motion/$name.webp")) as? AnimatedImageDrawable
                }.getOrNull()
            }
            played = true
            if (clip == null) return@repeatOnLifecycle
            val finished = CompletableDeferred<Unit>()
            clip.repeatCount = 0
            clip.registerAnimationCallback(object : Animatable2.AnimationCallback() {
                override fun onAnimationEnd(drawable: Drawable) { finished.complete(Unit) }
            })
            animation = clip
            try {
                finished.await()
            } finally {
                // The drawable owns this callback and is discarded after a single playback.
                clip.stop()
                if (animation === clip) animation = null
            }
        }
    }
    val current = animation
    AndroidView(
        modifier = modifier,
        factory = { context ->
            ImageView(context).apply {
                importantForAccessibility = ImageView.IMPORTANT_FOR_ACCESSIBILITY_NO
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
        },
        update = { view ->
            view.tag = "motion/$name"
            view.colorFilter = colorFilter
            val drawable = current ?: still
            if (drawable == null) {
                view.setImageResource(fallback)
            } else if (view.drawable !== drawable) {
                view.setImageDrawable(drawable)
                current?.start()
            }
        },
        onRelease = { it.setImageDrawable(null) },
    )
}
