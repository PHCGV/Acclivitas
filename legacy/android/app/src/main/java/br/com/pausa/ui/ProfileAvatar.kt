package br.com.pausa.ui

import android.graphics.ColorMatrixColorFilter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import br.com.pausa.data.*
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun ProfileAvatar(style: AvatarStyle, modifier: Modifier = Modifier) {
    val expression = when (style.pose) {
        "think" -> LivaExpression.THINK
        "celebrate" -> LivaExpression.CELEBRATE
        "correct" -> LivaExpression.CORRECT
        else -> LivaExpression.WAVE
    }
    val degrees = when (style.color) {
        AvatarColor.BLUE -> if (expression == LivaExpression.CORRECT) 53 else 0
        AvatarColor.MINT -> if (expression == LivaExpression.CORRECT) 0 else -53
        AvatarColor.VIOLET -> if (expression == LivaExpression.CORRECT) 118 else 65
    }
    val filter = remember(degrees) { if (degrees == 0) null else avatarHue(degrees) }
    Box(modifier.background(BlueSoft, CircleShape), contentAlignment = Alignment.Center) {
        Liva(expression, Modifier.fillMaxSize(), animate = false, hand = style.hand, colorFilter = filter)
        if (style.accessory != AvatarAccessory.NONE) {
            Canvas(Modifier.fillMaxSize().graphicsLayer { scaleX = if (style.hand == AvatarHand.LEFT) -1f else 1f }) {
                val gold = Color(0xFFFFC857)
                if (style.accessory == AvatarAccessory.BRACELET) {
                    val (x, y, tilt) = when (expression) {
                        LivaExpression.THINK -> Triple(.50f, .77f, 23f)
                        LivaExpression.CELEBRATE -> Triple(.59f, .78f, -8f)
                        LivaExpression.CORRECT -> Triple(.34f, .71f, -25f)
                        else -> Triple(.54f, .80f, -3f)
                    }
                    val center = Offset(size.width * x, size.height * y)
                    rotate(tilt, center) {
                        drawRoundRect(gold, Offset(center.x - size.width * .095f, center.y - size.height * .024f),
                            Size(size.width * .19f, size.height * .048f), CornerRadius(size.width * .04f))
                    }
                } else {
                    val star = Path().apply {
                        moveTo(size.width * .78f, size.height * .14f)
                        lineTo(size.width * .812f, size.height * .228f)
                        lineTo(size.width * .90f, size.height * .26f)
                        lineTo(size.width * .812f, size.height * .292f)
                        lineTo(size.width * .78f, size.height * .38f)
                        lineTo(size.width * .748f, size.height * .292f)
                        lineTo(size.width * .66f, size.height * .26f)
                        lineTo(size.width * .748f, size.height * .228f)
                        close()
                    }
                    drawPath(star, gold)
                }
            }
        }
    }
}

// Rotate hue without flattening the highlights, shadows or facial details.
private fun avatarHue(degrees: Int): ColorMatrixColorFilter {
    val angle = Math.toRadians(degrees.toDouble())
    val c = cos(angle).toFloat()
    val s = sin(angle).toFloat()
    return ColorMatrixColorFilter(floatArrayOf(
        .213f + .787f*c - .213f*s, .715f - .715f*c - .715f*s, .072f - .072f*c + .928f*s, 0f, 0f,
        .213f - .213f*c + .143f*s, .715f + .285f*c + .140f*s, .072f - .072f*c - .283f*s, 0f, 0f,
        .213f - .213f*c - .787f*s, .715f - .715f*c + .715f*s, .072f + .928f*c + .072f*s, 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    ))
}

@Composable
internal fun EditProfile(settings: SettingsEntity, busy: Boolean, onSave: (String, AvatarStyle) -> Unit) {
    val saved = settings.avatarStyle
    var name by rememberSaveable(settings.displayName) { mutableStateOf(settings.displayName) }
    var pose by rememberSaveable(saved.pose) { mutableStateOf(saved.pose) }
    var color by rememberSaveable(saved.color) { mutableStateOf(saved.color) }
    var accessory by rememberSaveable(saved.accessory) { mutableStateOf(saved.accessory) }
    var hand by rememberSaveable(saved.hand) { mutableStateOf(saved.hand) }
    val draft = AvatarStyle(pose, color, accessory, hand)
    Text("Editar perfil", style = MaterialTheme.typography.headlineLarge)
    AdaptiveColumns(first = {
        LearningHero {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ProfileAvatar(draft, Modifier.size(96.dp))
                Text(name.ifBlank { "Seu perfil" }, style = MaterialTheme.typography.headlineMedium)
            }
        }
        OutlinedTextField(name, { name = it.take(40) }, enabled = !busy,
            label = { Text("Seu nome neste aparelho") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
    }, second = {
        AvatarOptions("Pose", pose, listOf("wave" to "Aceno", "think" to "Pensando",
            "celebrate" to "Celebração", "correct" to "Joinha"), busy) { pose = it }
        AvatarOptions("Cor", color, listOf(AvatarColor.BLUE to "Azul", AvatarColor.MINT to "Menta",
            AvatarColor.VIOLET to "Violeta"), busy) { color = it }
        AvatarOptions("Acessório", accessory, listOf(AvatarAccessory.NONE to "Sem acessório",
            AvatarAccessory.BRACELET to "Pulseira", AvatarAccessory.STAR to "Estrela"), busy) { accessory = it }
        AvatarOptions("Mão", hand, listOf(AvatarHand.RIGHT to "Mão direita", AvatarHand.LEFT to "Mão esquerda"), busy) { hand = it }
        Button(onClick = { onSave(name, draft) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            Text("Salvar personalização")
        }
    })
}

@Composable
private fun <T> AvatarOptions(title: String, value: T, options: List<Pair<T, String>>, busy: Boolean, onSelect: (T) -> Unit) {
    Text(title, style = MaterialTheme.typography.titleMedium)
    FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (option, label) ->
            val selected = value == option
            Surface(
                modifier = Modifier.padding(vertical = 3.dp).selectable(selected, enabled = !busy, role = Role.RadioButton) {
                    onSelect(option)
                },
                color = if (selected) BlueSoft else MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, if (selected) Blue else MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    val swatch = when (option) {
                        AvatarColor.BLUE -> Color(0xFF2074BA)
                        AvatarColor.MINT -> Color(0xFF198462)
                        AvatarColor.VIOLET -> Color(0xFF8160C7)
                        else -> null
                    }
                    swatch?.let { Box(Modifier.size(14.dp).background(it, CircleShape)) }
                    Text(label, color = if (selected) Blue else Ink, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
