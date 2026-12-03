package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.acclivitas.prototype.shared.presentation.LivaVariant
import br.com.acclivitas.prototype.shared.resources.flag_en
import br.com.acclivitas.prototype.shared.resources.flag_es
import br.com.acclivitas.prototype.shared.resources.flag_fr
import br.com.acclivitas.prototype.shared.resources.flag_it
import br.com.acclivitas.prototype.shared.resources.flag_de
import br.com.acclivitas.prototype.shared.resources.flag_ja
import br.com.acclivitas.prototype.shared.resources.flag_ko
import br.com.acclivitas.prototype.shared.resources.liva_2d_stop
import br.com.acclivitas.prototype.shared.resources.liva_2d_almost
import br.com.acclivitas.prototype.shared.resources.liva_2d_high_five
import br.com.acclivitas.prototype.shared.resources.liva_2d_reward_hand
import br.com.acclivitas.prototype.shared.resources.liva_2d_finger_tap
import br.com.acclivitas.prototype.shared.resources.liva_2d_relax
import br.com.acclivitas.prototype.shared.resources.liva_2d_idle
import br.com.acclivitas.prototype.shared.resources.liva_2d_listen
import br.com.acclivitas.prototype.shared.resources.liva_2d_speak
import br.com.acclivitas.prototype.shared.resources.liva_2d_reward
import br.com.acclivitas.prototype.shared.resources.liva_3d_stop
import br.com.acclivitas.prototype.shared.resources.liva_3d_almost
import br.com.acclivitas.prototype.shared.resources.liva_3d_high_five
import br.com.acclivitas.prototype.shared.resources.liva_3d_reward_hand
import br.com.acclivitas.prototype.shared.resources.liva_3d_finger_tap
import br.com.acclivitas.prototype.shared.resources.liva_3d_relax
import br.com.acclivitas.prototype.shared.resources.liva_3d_idle
import br.com.acclivitas.prototype.shared.resources.liva_3d_listen
import br.com.acclivitas.prototype.shared.resources.liva_3d_speak
import br.com.acclivitas.prototype.shared.resources.liva_3d_reward
import br.com.acclivitas.prototype.shared.resources.Res
import br.com.acclivitas.prototype.shared.resources.liva_2d_celebrate
import br.com.acclivitas.prototype.shared.resources.liva_2d_correct
import br.com.acclivitas.prototype.shared.resources.liva_2d_error
import br.com.acclivitas.prototype.shared.resources.liva_2d_focus
import br.com.acclivitas.prototype.shared.resources.liva_2d_guide
import br.com.acclivitas.prototype.shared.resources.liva_2d_think
import br.com.acclivitas.prototype.shared.resources.liva_2d_wave
import br.com.acclivitas.prototype.shared.resources.liva_3d_celebrate
import br.com.acclivitas.prototype.shared.resources.liva_3d_correct
import br.com.acclivitas.prototype.shared.resources.liva_3d_error
import br.com.acclivitas.prototype.shared.resources.liva_3d_focus
import br.com.acclivitas.prototype.shared.resources.liva_3d_guide
import br.com.acclivitas.prototype.shared.resources.liva_3d_think
import br.com.acclivitas.prototype.shared.resources.liva_3d_wave
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

internal enum class LivaPose(val id: String, val label: String) {
    WAVE("wave", "Aceno"), GUIDE("guide", "Guiar"), THINK("think", "Pensando"),
    CORRECT("correct", "Correto"), ERROR("error", "Rever resposta"), CELEBRATE("celebrate", "Celebrar unidade"),
    FOCUS("focus", "Foco"), STOP("stop", "Pausa"), ALMOST("almost", "Quase"), HIGH_FIVE("high_five", "High five"),
    REWARD_HAND("reward_hand", "Recompensa"), FINGER_TAP("finger_tap", "Aguardando"), RELAX("relax", "Relaxar"),
    IDLE("idle", "Repouso"), LISTEN("listen", "Ouvir"), SPEAK("speak", "Falar"), REWARD("reward", "Moeda de tempo"),
}

internal fun LivaPose.drawableResource(variant: LivaVariant): DrawableResource = when (variant) {
    LivaVariant.TWO_D -> when (this) {
        LivaPose.WAVE -> Res.drawable.liva_2d_wave
        LivaPose.GUIDE -> Res.drawable.liva_2d_guide
        LivaPose.THINK -> Res.drawable.liva_2d_think
        LivaPose.CORRECT -> Res.drawable.liva_2d_correct
        LivaPose.ERROR -> Res.drawable.liva_2d_error
        LivaPose.CELEBRATE -> Res.drawable.liva_2d_celebrate
        LivaPose.FOCUS -> Res.drawable.liva_2d_focus
        LivaPose.STOP -> Res.drawable.liva_2d_stop
        LivaPose.ALMOST -> Res.drawable.liva_2d_almost
        LivaPose.HIGH_FIVE -> Res.drawable.liva_2d_high_five
        LivaPose.REWARD_HAND -> Res.drawable.liva_2d_reward_hand
        LivaPose.FINGER_TAP -> Res.drawable.liva_2d_finger_tap
        LivaPose.RELAX -> Res.drawable.liva_2d_relax
        LivaPose.IDLE -> Res.drawable.liva_2d_idle
        LivaPose.LISTEN -> Res.drawable.liva_2d_listen
        LivaPose.SPEAK -> Res.drawable.liva_2d_speak
        LivaPose.REWARD -> Res.drawable.liva_2d_reward
    }
    LivaVariant.THREE_D -> when (this) {
        LivaPose.WAVE -> Res.drawable.liva_3d_wave
        LivaPose.GUIDE -> Res.drawable.liva_3d_guide
        LivaPose.THINK -> Res.drawable.liva_3d_think
        LivaPose.CORRECT -> Res.drawable.liva_3d_correct
        LivaPose.ERROR -> Res.drawable.liva_3d_error
        LivaPose.CELEBRATE -> Res.drawable.liva_3d_celebrate
        LivaPose.FOCUS -> Res.drawable.liva_3d_focus
        LivaPose.STOP -> Res.drawable.liva_3d_stop
        LivaPose.ALMOST -> Res.drawable.liva_3d_almost
        LivaPose.HIGH_FIVE -> Res.drawable.liva_3d_high_five
        LivaPose.REWARD_HAND -> Res.drawable.liva_3d_reward_hand
        LivaPose.FINGER_TAP -> Res.drawable.liva_3d_finger_tap
        LivaPose.RELAX -> Res.drawable.liva_3d_relax
        LivaPose.IDLE -> Res.drawable.liva_3d_idle
        LivaPose.LISTEN -> Res.drawable.liva_3d_listen
        LivaPose.SPEAK -> Res.drawable.liva_3d_speak
        LivaPose.REWARD -> Res.drawable.liva_3d_reward
    }
}

/** Approved static fallback and bounded, event-driven frame playback. */
@Composable
internal fun LivaArtwork(
    pose: LivaPose,
    modifier: Modifier = Modifier,
    variant: LivaVariant = LocalLivaVariant.current,
    contentDescription: String? = null,
    eventKey: Any = pose,
) {
    AnimatedLivaArtwork(pose, modifier, variant, contentDescription, eventKey)
}

@Composable
internal fun LivaAvatarDisc(
    pose: LivaPose = LivaPose.WAVE,
    discSize: Dp = 42.dp,
    variant: LivaVariant = LocalLivaVariant.current,
    onClick: (() -> Unit)? = null,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAcclivitasTokens.current
    val interactionModifier = if (onClick != null) {
        modifier
            .sizeIn(minWidth = AcclivitasDimens.MinTouchTarget, minHeight = AcclivitasDimens.MinTouchTarget)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription ?: "Abrir perfil" }
    } else {
        modifier
    }
    Box(
        modifier = interactionModifier,
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.size(discSize),
            shape = CircleShape,
            color = tokens.avatarDiscBg,
        ) {
            LivaArtwork(
                pose = pose,
                variant = variant,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(scaleX = 1.06f, scaleY = 1.06f),
            )
        }
    }
}

@Composable
internal fun LivaHeroPortrait(
    pose: LivaPose = LivaPose.WAVE,
    size: Dp = 97.dp,
    variant: LivaVariant = LocalLivaVariant.current,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAcclivitasTokens.current
    val haloSize = size + 8.dp
    Box(
        modifier = modifier.size(haloSize),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(tokens.heroSoft.copy(alpha = 0.16f)),
        )
        Surface(
            modifier = Modifier.size(size),
            shape = CircleShape,
            color = Color(0xFFD8ECFF),
            border = BorderStroke(4.dp, PureWhite.copy(alpha = 0.22f)),
        ) {
            LivaArtwork(
                pose = pose,
                variant = variant,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(scaleX = 1.08f, scaleY = 1.08f),
            )
        }
    }
}

@Composable
internal fun LanguageFlag(
    languageCode: String?,
    modifier: Modifier = Modifier.size(width = 27.dp, height = 18.dp),
) {
    val flag = when (languageCode) {
        "en" -> Res.drawable.flag_en
        "es" -> Res.drawable.flag_es
        "fr" -> Res.drawable.flag_fr
        "it" -> Res.drawable.flag_it
        "de" -> Res.drawable.flag_de
        "ja" -> Res.drawable.flag_ja
        "ko" -> Res.drawable.flag_ko
        else -> null
    }
    if (flag != null) Image(painterResource(flag), contentDescription = null,
        modifier = modifier.clip(RoundedCornerShape(4.dp)), contentScale = ContentScale.FillBounds)
}
