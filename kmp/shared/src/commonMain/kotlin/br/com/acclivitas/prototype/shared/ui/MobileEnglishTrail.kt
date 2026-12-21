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
import androidx.compose.ui.semantics.stateDescription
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
internal fun MobileCurriculumTrail(
    course: CurriculumCourse, snapshot: StudySnapshot, busy: Boolean, onLesson: (String) -> Unit,
    onSelect: (String, String) -> Unit, catalog: CurriculumCatalog,
    onFoundations: (String) -> Unit, onReview: () -> Unit, onApplication: (String) -> Unit,
    onSkills: (() -> Unit)?, level: String, error: String?,
) {
    val tokens = LocalAcclivitasTokens.current
    val stationHeight = (150 * LocalDensity.current.fontScale.coerceAtLeast(1f)).dp
    var selected by remember(course.id, course.version, level) { mutableStateOf<CurriculumLessonReference?>(null) }
    var chooseLanguage by remember { mutableStateOf(false) }
    val next = nextCurriculumLesson(course, level, snapshot)
    val resumableId = snapshot.sessions.firstOrNull {
        it.sourceKind == "LESSON" && it.courseId == course.id && it.courseVersion == course.version &&
            it.profile == snapshot.budget.profile && it.generation == snapshot.budget.generation &&
            !it.isResultReady && it.countForBalance && it.originAppId == null &&
            course.units.any { unit -> unit.level == level && unit.lessons.any { lesson -> lesson.id == it.sourceId } }
    }?.sourceId
    PageScrollContainer(applySafeDrawingPadding = false) {
        error?.let { Text(it, color = tokens.error) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Seu caminho", style = MaterialTheme.typography.headlineLarge)
                Text("Uma etapa de cada vez", color = tokens.muted)
            }
            TextButton(onClick = { chooseLanguage = true }) { LanguageFlag(course.language); Text("${course.label} · $level", Modifier.padding(start = 6.dp)) }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LivaArtwork(LivaPose.GUIDE, Modifier.size(90.dp))
            Column(Modifier.weight(1f)) {
                Text("Seu próximo passo", style = MaterialTheme.typography.titleLarge)
                Text("Aprenda, pratique e retome o que precisa rever.", color = tokens.muted)
            }
        }
        OutlinedButton(onClick = { onFoundations(course.language) }, enabled = !busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(if (course.language in listOf("ja", "ko")) "Aprender escrita" else "Explorar fundamentos")
        }
        if (level == "A1") {
            val profile = snapshot.budget.profile
            val legacyGenerations = buildList {
                add(snapshot.budget.generation)
                snapshot.sessions.filter { it.profile == profile }.sortedByDescending { it.createdAtMs }
                    .forEach { add(it.generation) }
                snapshot.bonusGrants.filter { it.profile == profile }.sortedByDescending { it.grantedAtMs }
                    .forEach { add(it.generation) }
            }.distinct()
            FreePracticeEntry(course.language, course.label, catalog, !busy, profile.name, legacyGenerations)
        }
        course.units.filter { it.level == level }.forEachIndexed { unitIndex, unit ->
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
                        val pending = snapshot.sessions.firstOrNull { it.sourceId == lesson.id && it.courseVersion == course.version &&
                            it.profile == snapshot.budget.profile && it.generation == snapshot.budget.generation && !it.isResultReady && it.countForBalance && it.originAppId == null }
                        val reviewPending = pending?.preparation?.mobileProgress?.phase in listOf(MobileCurriculumPhase.REVIEW, MobileCurriculumPhase.REVIEW_FEEDBACK) ||
                            pending?.preparation?.mobileLesson?.phase in listOf(MobileLessonPhase.REVIEW, MobileLessonPhase.REVIEW_FEEDBACK)
                        Box(Modifier.fillMaxWidth().height(stationHeight), contentAlignment = if (index % 2 == 0) Alignment.TopStart else Alignment.TopEnd) {
                            Column(Modifier.width(190.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(onClick = { if (lesson.id == MobileFirstLesson.LESSON_ID) selected = lesson else onLesson(lesson.id) }, enabled = unlocked && !busy,
                                    shape = CircleShape, shadowElevation = if (current) 8.dp else 0.dp,
                                    color = if (current) tokens.accent else tokens.surface,
                                    border = BorderStroke(if (current) 4.dp else 2.dp, if (current) tokens.onAccent else tokens.line),
                                    modifier = Modifier.size(84.dp).semantics {
                                        contentDescription = "Abrir " + if (lesson.id == MobileFirstLesson.LESSON_ID) MobileFirstLesson.TITLE else "${lesson.title} · Unidade ${unitIndex + 1}"
                                        stateDescription = when { reviewPending -> "Revisão pendente"; pending?.isCompleted == true -> "Correção pendente"; done -> "Concluída"; current -> "Etapa atual"; unlocked -> "Disponível"; else -> "Conclua a etapa anterior" }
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
                                    Text(if (reviewPending) "REVISAR" else if (lesson.id == resumableId) "CONTINUAR" else "COMECE AQUI", color = tokens.accent, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                }
                                if (!unlocked) Text("Conclua a anterior", color = tokens.muted, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
            if (unit.lessons.all { lesson -> snapshot.completions.any { it.lessonId == lesson.id && it.courseVersion == course.version } }) {
                CompletedUnitApplication(catalog, unit.id, course.version, busy) { onApplication(unit.id) }
            }
        }
        TextButton(onClick = onReview) { Text("Revisar") }
        next?.let { lesson -> TextButton(onClick = { onLesson(lesson.id) }, enabled = !busy) { Text("Continuar lição") } }
        onSkills?.let { TextButton(onClick = it) { Text("Minhas habilidades") } }
    }
    selected?.let { lesson ->
        MobileLessonDialog(onDismissRequest = { selected = null },
            title = { Text(if (lesson.id == MobileFirstLesson.LESSON_ID) MobileFirstLesson.TITLE else lesson.title) },
            text = { Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(course.units.first { unit -> unit.lessons.any { it.id == lesson.id } }.title,
                    style = MaterialTheme.typography.titleMedium)
                Text(if (lesson.checkpoint) "Retome o conteúdo desta unidade em cinco atividades." else
                    "Conheça os exemplos e depois pratique em cinco atividades de ${course.label.lowercase()}.")
            } },
            confirmButton = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LessonRewardBadge(mobileRewardPreview(snapshot, lesson.id, course.version))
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
                TextButton(onClick = { chooseLanguage = false; onSelect(item.language, if (item.language == course.language) level else "A1") }) {
                    LanguageFlag(item.language)
                    Column(Modifier.padding(start = 6.dp)) {
                        Text(item.label)
                        Text(if (item.language == course.language) "Atual · $level" else "Começa em A1", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Row { course.units.map { it.level }.distinct().forEach { level ->
                TextButton(onClick = { chooseLanguage = false; onSelect(course.language, level) }) { Text(level) }
            } }
        } }, confirmButton = { TextButton(onClick = { chooseLanguage = false }) { Text("Concluir") } })
}

@Composable
private fun CompletedUnitApplication(catalog: CurriculumCatalog, unitId: String, version: String,
    busy: Boolean, onOpen: () -> Unit) {
    var available by remember(unitId, version) { mutableStateOf(false) }
    var failure by remember(unitId, version) { mutableStateOf(false) }
    var retry by remember(unitId, version) { mutableStateOf(0) }
    LaunchedEffect(unitId, version, retry) {
        try { available = catalog.unit(unitId).application != null; failure = false }
        catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
        catch (_: Exception) { failure = true }
    }
    if (available) TextButton(onClick = onOpen, enabled = !busy) { Text("Aplicar o que aprendi") }
    if (failure) TextButton(onClick = { retry++ }, enabled = !busy) { Text("Tentar abrir aplicação da unidade") }
}
