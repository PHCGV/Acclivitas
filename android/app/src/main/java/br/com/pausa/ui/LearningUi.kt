package br.com.pausa.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin
import br.com.pausa.data.AttemptEntity
import br.com.pausa.data.CourseBank
import br.com.pausa.data.PracticeStats
import br.com.pausa.data.StudySnapshot
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal val LearningGradient = Brush.linearGradient(listOf(Color(0xFF123A60), Color(0xFF17649F)))
internal val RewardGold = Color(0xFFFFC857)
internal val RewardSurface: Color @Composable get() =
    if (MaterialTheme.colorScheme.surface.luminance() >= .5f) Color(0xFFFFF2D4) else Color(0xFF3C321E)
internal val RewardInk: Color @Composable get() =
    if (MaterialTheme.colorScheme.surface.luminance() >= .5f) Color(0xFF6B4800) else RewardGold

@Composable
internal fun AdaptiveColumns(first: @Composable ColumnScope.() -> Unit, second: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val spacing = Arrangement.spacedBy(16.dp)
        if (maxWidth >= 800.dp) {
            Row(horizontalArrangement = spacing) {
                Column(Modifier.weight(1.15f), verticalArrangement = spacing, content = first)
                Column(Modifier.weight(1f), verticalArrangement = spacing, content = second)
            }
        } else {
            Column(verticalArrangement = spacing) { first(); second() }
        }
    }
}

@Composable
internal fun LearningHero(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth(), contentColor = Color.White) {
        Column(Modifier.fillMaxWidth().background(LearningGradient).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
internal fun HeroLiva(expression: LivaExpression, eventKey: String, size: Int = 76, animate: Boolean = true) {
    Box(Modifier.size(size.dp).background(Color(0xFFD8ECFC), CircleShape), contentAlignment = Alignment.Center) {
        Liva(expression, Modifier.fillMaxSize(if (expression == LivaExpression.GUIDE) 1f else .91f), eventKey = eventKey, animate = animate)
    }
}

@Composable
internal fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge)
            Text(label, color = Muted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun LearningProgress(value: Float, modifier: Modifier = Modifier) {
    val progress by animateFloatAsState(value.coerceIn(0f, 1f),
        animationSpec = if (LocalReducedMotion.current) snap() else tween(240), label = "progresso")
    LinearProgressIndicator(progress = { progress }, modifier = modifier.fillMaxWidth())
}

@Composable
internal fun ResultRing(correct: Int, total: Int) {
    val progress by animateFloatAsState(if (total == 0) 0f else correct.toFloat() / total,
        animationSpec = if (LocalReducedMotion.current) snap() else tween(240), label = "resultado")
    val track = MaterialTheme.colorScheme.outlineVariant
    val fill = if (correct >= 4) Teal else Blue
    val diameter = 112.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.6f)
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(diameter).padding(6.dp)) {
            val stroke = Stroke(5.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(track, style = stroke)
            drawArc(fill, -90f, 360f * progress, false, style = stroke)
        }
        Text("$correct de $total", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun TrailStep(marker: String, done: Boolean, current: Boolean, advance: Boolean,
                       connection: Boolean, advanceConnection: Boolean) {
    val reduced = LocalReducedMotion.current
    val progress = remember { Animatable(1f) }
    val animate = (advance || advanceConnection) && !reduced
    LaunchedEffect(animate) {
        if (animate) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(280))
        } else progress.snapTo(1f)
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            color = if (done) Blue else BlueSoft,
            contentColor = if (done) MaterialTheme.colorScheme.onPrimary else Blue,
            shape = MaterialTheme.shapes.small,
            border = if (current) BorderStroke(2.dp, Blue) else null,
            modifier = Modifier.size(42.dp).graphicsLayer {
                val scale = if (advance) 1f + .13f * sin(progress.value * PI).toFloat() else 1f
                scaleX = scale
                scaleY = scale
            },
        ) {
            Box(contentAlignment = Alignment.Center) { Text(marker, fontWeight = FontWeight.Bold) }
        }
        if (connection) {
            Box(Modifier.width(3.dp).height(68.dp).background(MaterialTheme.colorScheme.outlineVariant)) {
                if (done) Box(Modifier.fillMaxWidth().fillMaxHeight(if (advanceConnection) progress.value else 1f)
                    .background(Blue))
            }
        }
    }
}

internal fun goalProgress(goal: String, stats: PracticeStats): Triple<Int, Int, String> = when (goal) {
    "REVIEW_WEEK" -> Triple(stats.reviewDaysThisWeek, 3, "dias de revisão nesta semana")
    "UNIT_WEEK" -> Triple(stats.unitsThisWeek, 1, "unidade nesta semana")
    else -> Triple(stats.sessionsToday, 1, "sessão hoje")
}

internal fun studyStreak(attempts: List<AttemptEntity>, today: LocalDate): Int {
    val zone = ZoneId.systemDefault()
    val dates = attempts.mapNotNull { attempt ->
        attempt.completedAt?.takeIf { attempt.answers.isNotEmpty() && attempt.answers.size == attempt.questionIds.size }
            ?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
    }.toSet()
    var day = if (today in dates) today else today.minusDays(1)
    var streak = 0
    while (day in dates) {
        streak++
        day = day.minusDays(1)
    }
    return streak
}

internal fun resumableLesson(state: StudySnapshot, course: CourseBank): AttemptEntity? = state.attempts
    .filter { it.source == "LESSON" && it.completedAt == null && it.itemsJson != null && it.originPackage == null &&
        it.courseId == state.courseId && it.language == state.language && it.generation == state.current.generation &&
        it.sourceId?.let(course::lesson)?.unit?.level == state.courseState.level }
    .maxByOrNull { it.createdAt }
