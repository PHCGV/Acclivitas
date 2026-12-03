package br.com.pausa.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

internal enum class MotionGlyph { CLOCK, BOOK, CARDS, PROFILE, PLAY, MICROPHONE, NEXT }

@Composable
internal fun NavIcon(index: Int, active: Boolean = false, event: Int = 0) {
    val glyph = when (index) {
        0 -> MotionGlyph.CLOCK
        1 -> MotionGlyph.BOOK
        2 -> MotionGlyph.CARDS
        else -> MotionGlyph.PROFILE
    }
    MotionIcon(glyph, active = active, event = event)
}

@Composable
internal fun MotionIcon(glyph: MotionGlyph, modifier: Modifier = Modifier, active: Boolean = false, event: Int = 0) {
    val color = LocalContentColor.current
    val reduce = LocalReducedMotion.current
    val phase = remember { Animatable(1f) }
    LaunchedEffect(active, event, reduce) {
        phase.snapTo(if (active && !reduce) 0f else 1f)
        if (active && !reduce) phase.animateTo(1f, tween(180))
    }

    Canvas(modifier.size(24.dp)) {
        val u = size.width / 24f
        val p = phase.value
        val kick = sin(p * PI).toFloat()
        val stroke = Stroke(width = 1.55f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun at(x: Float, y: Float) = Offset(x * u, y * u)
        fun line(x: Float, y: Float, x2: Float, y2: Float) {
            drawLine(color, at(x, y), at(x2, y2), stroke.width, StrokeCap.Round)
        }
        fun box(x: Float, y: Float, width: Float, height: Float, radius: Float = 2f) {
            drawRoundRect(color, at(x, y), Size(width * u, height * u), CornerRadius(radius * u), style = stroke)
        }

        when (glyph) {
            MotionGlyph.CLOCK -> {
                drawCircle(color, 9 * u, at(12f, 12f), style = stroke)
                rotate(360 * p, at(12f, 12f)) {
                    line(12f, 7f, 12f, 12f)
                    line(12f, 12f, 16f, 14f)
                }
            }
            MotionGlyph.BOOK -> {
                val outer = 2.5f - 1.5f * kick
                val dip = 2.3f * kick
                val pages = Path().apply {
                    moveTo(12 * u, (7f + dip) * u)
                    quadraticTo(7 * u, 3 * u, outer * u, 5.25f * u)
                    lineTo(outer * u, 18.25f * u)
                    quadraticTo(7 * u, 16 * u, 12 * u, (20f + dip * .25f) * u)
                    quadraticTo(17 * u, 16 * u, (24f - outer) * u, 18.25f * u)
                    lineTo((24f - outer) * u, 5.25f * u)
                    quadraticTo(17 * u, 3 * u, 12 * u, (7f + dip) * u)
                }
                drawPath(pages, color, style = stroke)
                line(12f, 7f + dip, 12f, 20f + dip * .25f)
            }
            MotionGlyph.CARDS -> {
                translate(kick * u, -kick * 2 * u) { box(7f, 3f, 13f, 13f) }
                drawRoundRect(color = color.copy(alpha = .18f), topLeft = at(3f, 7f),
                    size = Size(14 * u, 14 * u), cornerRadius = CornerRadius(2 * u))
                box(3f, 7f, 14f, 14f)
                line(6.5f, 12f, 13.5f, 12f)
                line(6.5f, 16f, 11.5f, 16f)
            }
            MotionGlyph.PROFILE -> {
                drawCircle(color, 3.4f * u, at(12f + 1.6f * kick, 7.1f + 1.3f * kick), style = stroke)
                drawArc(color, 180f, 180f, false, at(4f, 13f), Size(16 * u, 12 * u), style = stroke)
            }
            MotionGlyph.PLAY -> {
                if (active) {
                    line(6f, 9f + kick, 6f, 15f - kick)
                    line(12f, 4f + 3 * kick, 12f, 20f - 3 * kick)
                    line(18f, 8f, 18f, 16f)
                } else {
                    val triangle = Path().apply {
                        moveTo(7 * u, 4 * u)
                        lineTo(20 * u, 12 * u)
                        lineTo(7 * u, 20 * u)
                        close()
                    }
                    drawPath(triangle, color)
                }
            }
            MotionGlyph.MICROPHONE -> {
                box(8.5f, 3f, 7f, 12f, 3.5f)
                drawArc(color, 0f, 180f, false, at(5f, 7f), Size(14 * u, 12 * u), style = stroke)
                line(12f, 19f, 12f, 22f)
                if (active) drawCircle(color, (1.5f + kick) * u, at(12f, 9f))
            }
            MotionGlyph.NEXT -> translate(2 * u * kick) {
                line(5f, 12f, 18f, 12f)
                line(13f, 7f, 18f, 12f)
                line(18f, 12f, 13f, 17f)
            }
        }
    }
}
