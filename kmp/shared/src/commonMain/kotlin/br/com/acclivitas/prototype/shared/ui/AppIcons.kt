package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
internal fun HomeGlyph(color: Color, modifier: Modifier = Modifier.size(21.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = size.minDimension * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val house = Path().apply {
            moveTo(w * 0.125f, h * 0.42f)
            lineTo(w * 0.50f, h * 0.125f)
            lineTo(w * 0.875f, h * 0.42f)
            lineTo(w * 0.875f, h * 0.83f)
            lineTo(w * 0.625f, h * 0.83f)
            lineTo(w * 0.625f, h * 0.58f)
            lineTo(w * 0.375f, h * 0.58f)
            lineTo(w * 0.375f, h * 0.83f)
            lineTo(w * 0.125f, h * 0.83f)
            close()
        }
        drawPath(house, color = color, style = stroke)
    }
}

@Composable
internal fun BookGlyph(color: Color, modifier: Modifier = Modifier.size(21.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = size.minDimension * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.25f)
            cubicTo(w * 0.38f, h * 0.17f, w * 0.24f, h * 0.17f, w * 0.125f, h * 0.21f)
            lineTo(w * 0.125f, h * 0.79f)
            cubicTo(w * 0.24f, h * 0.75f, w * 0.38f, h * 0.75f, w * 0.50f, h * 0.83f)
            cubicTo(w * 0.62f, h * 0.75f, w * 0.76f, h * 0.75f, w * 0.875f, h * 0.79f)
            lineTo(w * 0.875f, h * 0.21f)
            cubicTo(w * 0.76f, h * 0.17f, w * 0.62f, h * 0.17f, w * 0.50f, h * 0.25f)
            moveTo(w * 0.50f, h * 0.25f)
            lineTo(w * 0.50f, h * 0.83f)
        }
        drawPath(path, color = color, style = stroke)
    }
}

@Composable
internal fun DecksGlyph(color: Color, modifier: Modifier = Modifier.size(21.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = size.minDimension * 0.085f
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val backPath = Path().apply {
            moveTo(w * 0.29f, h * 0.125f)
            lineTo(w * 0.75f, h * 0.125f)
            quadraticTo(w * 0.833f, h * 0.125f, w * 0.833f, h * 0.21f)
            lineTo(w * 0.833f, h * 0.71f)
        }
        drawPath(backPath, color = color, style = stroke)
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.083f, h * 0.29f),
            size = Size(w * 0.667f, h * 0.583f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
            style = stroke,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.25f, h * 0.50f),
            end = Offset(w * 0.583f, h * 0.50f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.25f, h * 0.667f),
            end = Offset(w * 0.46f, h * 0.667f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
internal fun PersonGlyph(color: Color, modifier: Modifier = Modifier.size(21.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = size.minDimension * 0.085f
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(
            color = color,
            radius = w * 0.1875f,
            center = Offset(w * 0.50f, h * 0.35f),
            style = stroke,
        )
        val arcPath = Path().apply {
            moveTo(w * 0.167f, h * 0.875f)
            cubicTo(w * 0.167f, h * 0.66f, w * 0.31f, h * 0.56f, w * 0.50f, h * 0.56f)
            cubicTo(w * 0.69f, h * 0.56f, w * 0.833f, h * 0.66f, w * 0.833f, h * 0.875f)
        }
        drawPath(arcPath, color = color, style = stroke)
    }
}

@Composable
internal fun ArrowRightGlyph(color: Color, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = size.minDimension * 0.095f
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(
            color = color,
            start = Offset(w * 0.17f, h * 0.50f),
            end = Offset(w * 0.80f, h * 0.50f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        val head = Path().apply {
            moveTo(w * 0.54f, h * 0.25f)
            lineTo(w * 0.80f, h * 0.50f)
            lineTo(w * 0.54f, h * 0.75f)
        }
        drawPath(head, color = color, style = stroke)
    }
}

@Composable
internal fun ChevronRightGlyph(color: Color, modifier: Modifier = Modifier.size(16.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = size.minDimension * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(w * 0.375f, h * 0.25f)
            lineTo(w * 0.625f, h * 0.50f)
            lineTo(w * 0.375f, h * 0.75f)
        }
        drawPath(path, color = color, style = stroke)
    }
}

/**
 * Overlapping cards with check glyph matching HTML `review-cards` icon.
 */
@Composable
internal fun ReviewCardsGlyph(color: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = size.minDimension * 0.085f
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val backPath = Path().apply {
            moveTo(w * 0.33f, h * 0.125f)
            lineTo(w * 0.75f, h * 0.125f)
            quadraticTo(w * 0.833f, h * 0.125f, w * 0.833f, h * 0.21f)
            lineTo(w * 0.833f, h * 0.67f)
        }
        drawPath(backPath, color = color, style = stroke)
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.125f, h * 0.29f),
            size = Size(w * 0.583f, h * 0.583f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
            style = stroke,
        )
        val check = Path().apply {
            moveTo(w * 0.29f, h * 0.583f)
            lineTo(w * 0.375f, h * 0.667f)
            lineTo(w * 0.54f, h * 0.48f)
        }
        drawPath(check, color = color, style = stroke)
    }
}

@Composable
internal fun PauseGlyph(color: Color, modifier: Modifier = Modifier.size(18.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = size.minDimension * 0.14f
        drawLine(
            color = color,
            start = Offset(w * 0.35f, h * 0.22f),
            end = Offset(w * 0.35f, h * 0.78f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.65f, h * 0.22f),
            end = Offset(w * 0.65f, h * 0.78f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
internal fun FlagGlyph(color: Color, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = size.minDimension * 0.095f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(
            color = color,
            start = Offset(w * 0.25f, h * 0.16f),
            end = Offset(w * 0.25f, h * 0.86f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
        val banner = Path().apply {
            moveTo(w * 0.25f, h * 0.18f)
            lineTo(w * 0.78f, h * 0.28f)
            lineTo(w * 0.25f, h * 0.52f)
        }
        drawPath(banner, color = color, style = stroke)
    }
}

@Composable
internal fun TuneGlyph(color: Color, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = size.minDimension * 0.095f
        val rows = listOf(0.28f to 0.36f, 0.50f to 0.66f, 0.72f to 0.42f)
        rows.forEach { (yFrac, knobX) ->
            val y = h * yFrac
            drawLine(
                color = color,
                start = Offset(w * 0.15f, y),
                end = Offset(w * 0.85f, y),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = color,
                radius = size.minDimension * 0.10f,
                center = Offset(w * knobX, y),
            )
        }
    }
}

@Composable
internal fun TriangleArrowGlyph(
    color: Color,
    expanded: Boolean,
    modifier: Modifier = Modifier.size(12.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            if (expanded) {
                moveTo(w * 0.15f, h * 0.28f)
                lineTo(w * 0.85f, h * 0.28f)
                lineTo(w * 0.50f, h * 0.76f)
                close()
            } else {
                moveTo(w * 0.28f, h * 0.15f)
                lineTo(w * 0.78f, h * 0.50f)
                lineTo(w * 0.28f, h * 0.85f)
                close()
            }
        }
        drawPath(path, color = color)
    }
}
