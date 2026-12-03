package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.acclivitas.prototype.shared.data.*
import br.com.acclivitas.prototype.shared.presentation.isCurriculumLessonUnlocked
import br.com.acclivitas.prototype.shared.presentation.nextCurriculumLesson
import br.com.acclivitas.prototype.shared.presentation.mobileRewardPreview
import br.com.acclivitas.prototype.shared.presentation.mobileResumableSession

@Composable
internal fun MobileEnglishTrail(
    course: CurriculumCourse, snapshot: StudySnapshot, busy: Boolean, onLesson: (String) -> Unit,
    onSelect: (String, String) -> Unit, catalog: CurriculumCatalog,
    onFoundations: (String) -> Unit, onReview: () -> Unit, onApplication: (String) -> Unit,
    onSkills: (() -> Unit)?,
) {
    val tokens = LocalAcclivitasTokens.current
    val stationHeight = (150 * LocalDensity.current.fontScale.coerceAtLeast(1f)).dp
    var selected by remember { mutableStateOf<CurriculumLessonReference?>(null) }
    var chooseLanguage by remember { mutableStateOf(false) }
    val next = nextCurriculumLesson(course, "A1", snapshot)
    val resumableId = mobileResumableSession(snapshot, MobileFirstLesson.LESSON_ID, course.version)?.sourceId
    PageScrollContainer(applySafeDrawingPadding = false) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Seu caminho", style = MaterialTheme.typography.headlineLarge)
                Text("Inglês · Iniciante", color = tokens.muted)
            }
            TextButton(onClick = { chooseLanguage = true }) { LanguageFlag("en"); Text("Inglês · A1", Modifier.padding(start = 6.dp)) }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LivaArtwork(LivaPose.GUIDE, Modifier.size(90.dp))
            Column(Modifier.weight(1f)) {
                Text("Vamos conhecer alguém?", style = MaterialTheme.typography.titleLarge)
                Text("Comece pelos cumprimentos e diga seu nome.", color = tokens.muted)
            }
        }
        course.units.filter { it.level == "A1" }.forEachIndexed { unitIndex, unit ->
            Text("UNIDADE ${unitIndex + 1}", style = MaterialTheme.typography.labelMedium, color = tokens.accent)
            Text(unit.title, style = MaterialTheme.typography.headlineSmall)
            Box(Modifier.fillMaxWidth()) {
                Canvas(Modifier.fillMaxWidth().height(stationHeight * unit.lessons.size)) {
                    val step = stationHeight.toPx()
                    val line = Path()
                    unit.lessons.indices.forEach { index ->
                        val x = if (index % 2 == 0) 95.dp.toPx() else size.width - 95.dp.toPx()
                        val y = step * index + 46.dp.toPx()
                        if (index == 0) line.moveTo(x, y) else {
                            val previousX = if ((index - 1) % 2 == 0) 95.dp.toPx() else size.width - 95.dp.toPx()
                            val previousY = y - step
                            line.cubicTo(previousX, previousY + step * .55f, x, y - step * .55f, x, y)
                        }
                    }
                    drawPath(line, tokens.line, style = Stroke(width = 5.dp.toPx()))
                }
                Column(Modifier.fillMaxWidth()) {
                    unit.lessons.forEachIndexed { index, lesson ->
                        val unlocked = isCurriculumLessonUnlocked(course, lesson.id, snapshot)
                        val done = snapshot.completions.any { it.lessonId == lesson.id && it.courseVersion == course.version }
                        val current = lesson.id == (resumableId ?: next?.id)
                        Box(Modifier.fillMaxWidth().height(stationHeight), contentAlignment = if (index % 2 == 0) Alignment.TopStart else Alignment.TopEnd) {
                            Column(Modifier.width(190.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(onClick = { selected = lesson }, enabled = unlocked && !busy,
                                    shape = CircleShape, shadowElevation = if (current) 8.dp else 0.dp,
                                    color = if (current) tokens.accent else tokens.surface,
                                    border = BorderStroke(if (current) 4.dp else 2.dp, if (current) tokens.onAccent else tokens.line),
                                    modifier = Modifier.size(84.dp).semantics {
                                        contentDescription = "Abrir " + if (lesson.id == MobileFirstLesson.LESSON_ID) MobileFirstLesson.TITLE else lesson.title
                                    }) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (done) CheckGlyph(tokens.good, Modifier.size(30.dp))
                                        else if (current) TriangleArrowGlyph(tokens.onAccent, false, Modifier.size(30.dp))
                                        else Text(if (unlocked) "${index + 1}" else "•", color = tokens.muted, style = MaterialTheme.typography.headlineMedium)
                                    }
                                }
                                Surface(color = tokens.paper) {
                                    Text(if (lesson.id == MobileFirstLesson.LESSON_ID) MobileFirstLesson.TITLE else lesson.title,
                                        textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 6.dp))
                                }
                                if (current) Surface(color = tokens.soft, shape = CircleShape) {
                                    Text(if (lesson.id == resumableId) "CONTINUAR" else "COMECE AQUI", color = tokens.accent, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                }
                            }
                        }
                    }
                }
            }
            if (unit.lessons.all { lesson -> snapshot.completions.any { it.lessonId == lesson.id && it.courseVersion == course.version } }) {
                TextButton(onClick = { onApplication(unit.id) }) { Text("Aplicar o que aprendi") }
            }
        }
        TextButton(onClick = { onFoundations("en") }) { Text("Explorar fundamentos") }
        TextButton(onClick = onReview) { Text("Revisar") }
        onSkills?.let { TextButton(onClick = it) { Text("Minhas habilidades") } }
    }
    selected?.let { lesson ->
        MobileLessonDialog(onDismissRequest = { selected = null },
            title = { Text(if (lesson.id == MobileFirstLesson.LESSON_ID) MobileFirstLesson.TITLE else lesson.title) },
            text = { Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (lesson.id == MobileFirstLesson.LESSON_ID) "Aprenda a cumprimentar e dizer seu nome em inglês." else "Continue seu caminho no inglês.")
            } },
            confirmButton = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (lesson.id == MobileFirstLesson.LESSON_ID) LessonRewardBadge(mobileRewardPreview(snapshot, lesson.id, course.version))
                    Button(onClick = { selected = null; onLesson(lesson.id) }, enabled = !busy) {
                        Text(if (lesson.id == resumableId) "Continuar" else "Começar")
                    }
                }
            },
            dismissButton = { TextButton(onClick = { selected = null }) { Text("Voltar") } })
    }
    if (chooseLanguage) AlertDialog(onDismissRequest = { chooseLanguage = false }, title = { Text("Seu idioma") },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) {
            catalog.courses.forEach { item ->
                TextButton(onClick = { chooseLanguage = false; onSelect(item.language, "A1") }) {
                    LanguageFlag(item.language)
                    Text(item.label, Modifier.padding(start = 6.dp))
                }
            }
            Row { course.units.map { it.level }.distinct().forEach { level ->
                TextButton(onClick = { chooseLanguage = false; onSelect("en", level) }) { Text(level) }
            } }
        } }, confirmButton = { TextButton(onClick = { chooseLanguage = false }) { Text("Concluir") } })
}
