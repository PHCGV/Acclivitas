package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.layout.ContentScale
import br.com.acclivitas.prototype.shared.resources.Res
import br.com.acclivitas.prototype.shared.resources.curriculum_path
import br.com.acclivitas.prototype.shared.presentation.nextCurriculumLesson
import org.jetbrains.compose.resources.painterResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.CancellationException
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.acclivitas.prototype.shared.data.CurriculumCatalog
import br.com.acclivitas.prototype.shared.data.GuidedAdvanceResult
import br.com.acclivitas.prototype.shared.data.GuidedState
import br.com.acclivitas.prototype.shared.data.StudySnapshot
import br.com.acclivitas.prototype.shared.presentation.isCurriculumLessonUnlocked

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CurriculumLanguagesScreen(
    catalog: CurriculumCatalog, snapshot: StudySnapshot, busy: Boolean, error: String?,
    onSelect: (String, String) -> Unit, onLesson: (String) -> Unit, onFoundations: (String) -> Unit,
    onOpenReview: () -> Unit, onApplication: (String) -> Unit, onOpenSkills: (() -> Unit)? = null,
) {
    val tokens = LocalAcclivitasTokens.current
    val language = snapshot.settings.learningLanguage
    val level = snapshot.settings.learningLevel
    val course = catalog.courses.firstOrNull { it.language == language }
    var expanded by rememberSaveable(course?.version, level) { mutableStateOf<String?>(null) }
    var unitDetail by androidx.compose.runtime.remember(course?.version, expanded) {
        mutableStateOf<br.com.acclivitas.prototype.shared.data.CurriculumUnit?>(null)
    }
    var detailError by androidx.compose.runtime.remember(course?.version, expanded) { mutableStateOf<String?>(null) }
    var detailRetry by androidx.compose.runtime.remember { mutableStateOf(0) }
    LaunchedEffect(course?.version, expanded, detailRetry) {
        expanded?.let { id ->
            try { unitDetail = catalog.unit(id); detailError = null }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: Exception) { detailError = failure.message ?: "Conteúdo indisponível. Abra a unidade novamente." }
        }
    }
    var chooseLanguage by rememberSaveable { mutableStateOf(false) }
    if (course?.language == "en" && level == "A1") {
        MobileEnglishTrail(course, snapshot, busy, onLesson, onSelect, catalog, onFoundations, onOpenReview, onApplication, onOpenSkills)
        return
    }
    PageScrollContainer(applySafeDrawingPadding = false) {
        Text("Trilha", style = MaterialTheme.typography.headlineLarge)
        if (error != null) Text(error, color = tokens.error)
        if (course != null) {
            OutlinedButton(onClick = { chooseLanguage = true }, enabled = !busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                LanguageFlag(language)
                Spacer(Modifier.width(10.dp))
                Text("${course.label} · $level")
            }
            Text("Seu caminho ganha forma.", style = MaterialTheme.typography.headlineMedium)
            Image(painterResource(Res.drawable.curriculum_path), contentDescription = null,
                contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().height(110.dp))
            Surface(
                onClick = { onFoundations(language) }, enabled = !busy,
                shape = AcclivitasDimens.CardShape, color = tokens.surface,
                border = BorderStroke(1.dp, tokens.line), modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(shape = CircleShape, color = tokens.soft, modifier = Modifier.size(50.dp)) {
                        Box(contentAlignment = Alignment.Center) { BookGlyph(tokens.accent, Modifier.size(28.dp)) }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(if (language in listOf("ja", "ko")) "Aprender escrita" else "Fundamentos", style = MaterialTheme.typography.titleMedium)
                        Text("Preparar antes de praticar", style = MaterialTheme.typography.bodySmall)
                    }
                    ArrowRightGlyph(tokens.accent)
                }
            }
            val nextLesson = nextCurriculumLesson(course, level, snapshot)
            val units = course.units.filter { it.level == level }
            units.forEachIndexed { index, unit ->
                val completed = unit.lessons.count { lesson -> snapshot.completions.any {
                    it.lessonId == lesson.id && it.courseVersion == course.version
                } }
                val current = unit.lessons.any { it.id == nextLesson?.id }
                val unlocked = isCurriculumLessonUnlocked(course, unit.lessons.first().id, snapshot)
                if (index > 0) Box(Modifier.padding(start = 33.dp).width(3.dp).height(14.dp).background(tokens.line))
                Surface(onClick = { expanded = if (expanded == unit.id) null else unit.id }, enabled = !busy,
                    shape = AcclivitasDimens.CardShape, color = if (current) tokens.soft else tokens.surface,
                    border = BorderStroke(if (current) 2.dp else 1.dp, if (current) tokens.accent else tokens.line), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(shape = CircleShape, color = if (current) tokens.accent else tokens.soft,
                            border = BorderStroke(2.dp, if (current) tokens.accent else tokens.line), modifier = Modifier.size(50.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                if (completed == unit.lessons.size) CheckGlyph(tokens.good)
                                else if (current) TriangleArrowGlyph(tokens.onAccent, expanded = false, modifier = Modifier.size(24.dp))
                                else Text(if (unlocked) "${index + 1}" else "—", color = tokens.muted,
                                    style = MaterialTheme.typography.titleLarge)
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Unidade ${index + 1}", style = MaterialTheme.typography.labelMedium, color = tokens.muted)
                            Text(unit.title, style = MaterialTheme.typography.titleLarge)
                            Text(when { completed == unit.lessons.size -> "Concluída · consultar novamente"
                                current -> "$completed/${unit.lessons.size} etapas · Continuar aqui"
                                unlocked -> "Disponível para estudar"
                                else -> "Após o checkpoint da unidade ${index}" },
                                style = MaterialTheme.typography.bodySmall, color = if (current) tokens.accent else tokens.muted)
                        }
                        ArrowRightGlyph(tokens.accent)
                    }
                }
                if (expanded == unit.id) unit.lessons.forEach { lesson ->
                    val done = snapshot.completions.any { it.lessonId == lesson.id && it.courseVersion == course.version }
                    val lessonUnlocked = isCurriculumLessonUnlocked(course, lesson.id, snapshot)
                    OutlinedButton(onClick = { onLesson(lesson.id) }, enabled = !busy && lessonUnlocked,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(when { done -> "${lesson.title} · Concluída"; lessonUnlocked -> lesson.title
                            else -> "${lesson.title} · Conclua a anterior" })
                    }
                }
            }
            if (detailError != null) {
                Text(detailError!!, color = tokens.error)
                TextButton(onClick = { detailRetry++ }, enabled = !busy) { Text("Tentar abrir unidade") }
            }
            unitDetail?.takeIf { it.id == expanded }?.let { unit ->
                Text(unit.objective, style = MaterialTheme.typography.bodyMedium)
                if (unit.application != null) {
                    val complete = unit.lessons.all { lesson -> snapshot.completions.any {
                        it.lessonId == lesson.id && it.courseVersion == course.version
                    } }
                    OutlinedButton(onClick = { onApplication(unit.id) }, enabled = !busy && complete,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Aplicar o que aprendi") }
                    if (!complete) Text("Conclua as lições e o checkpoint para aplicar.", style = MaterialTheme.typography.bodySmall)
                }
            }
            Button(onClick = { nextLesson?.let { onLesson(it.id) } }, enabled = !busy && nextLesson != null,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Continuar lição") }
            OutlinedButton(onClick = onOpenReview, enabled = !busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                ReviewCardsGlyph(color = tokens.accent, modifier = Modifier.size(20.dp))
                Text("Revisar", modifier = Modifier.padding(start = 8.dp))
            }
            if (onOpenSkills != null) OutlinedButton(onClick=onOpenSkills,enabled=!busy,
                modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) { Text("Minhas habilidades") }
            Text("Conteúdo em revisão editorial. O progresso na trilha não certifica proficiência.",
                style = MaterialTheme.typography.bodySmall, color = tokens.muted)
        }
    }
    if (chooseLanguage && course != null) AlertDialog(onDismissRequest = { chooseLanguage = false }, title = { Text("Idioma e nível") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    catalog.courses.forEach { item ->
                        FilterChip(selected = item.language == language, enabled = !busy,
                            onClick = { onSelect(item.language, level); chooseLanguage = false },
                            label = { Text(item.label) }, leadingIcon = { LanguageFlag(item.language) },
                            modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    course.units.map { it.level }.distinct().forEach { available ->
                        FilterChip(selected = available == level, enabled = !busy,
                            onClick = { onSelect(language, available); chooseLanguage = false }, label = { Text(available) },
                            modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = { chooseLanguage = false }) { Text("Concluir") } })
}

@Composable
internal fun GuidedLearningScreen(
    state: GuidedState, feedback: GuidedAdvanceResult?, busy: Boolean, error: String?,
    onAnswer: (String, Int?, String?) -> Unit, onContinue: () -> Unit, onBack: () -> Unit,
) {
    val tokens = LocalAcclivitasTokens.current
    val entry = state.plan.entries.getOrNull(state.nextIndex)
    if (entry == null) {
        PageScrollContainer { Text("Preparação concluída"); Button(onClick = onContinue) { Text("Continuar") } }
        return
    }
    var learning by rememberSaveable(state.progressKey, entry.id) { mutableStateOf(entry.phase == "guided") }
    var choice by rememberSaveable(state.progressKey, entry.id) { mutableStateOf<Int?>(null) }
    var reflection by rememberSaveable(state.progressKey, entry.id) { mutableStateOf("") }
    var showExplanation by rememberSaveable(state.progressKey, entry.id) { mutableStateOf(false) }
    val answeredCorrectly = feedback != null && feedback.state.nextIndex > state.nextIndex
    SystemBackHandler(enabled = !busy, onBack = onBack)
    StudyBlueSurfaceScaffold(
        actionError = error, onRetryActionError = null, onDismissActionError = {},
        topContent = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                BackIconButton(onClick = onBack, tint = tokens.studyOnBlue)
                Text("${state.nextIndex + 1}/${state.plan.entries.size}", color = tokens.studyOnBlue)
                OptionsOverflowButton(onClick = { showExplanation = true }, tint = tokens.studyOnBlue)
            }
            Text(if (learning) entry.title else if (entry.phase == "transfer") "Agora, de memória" else "Prática guiada",
                style = MaterialTheme.typography.headlineLarge, color = tokens.studyOnBlue)
            Text("Preparação · sem nota ou bônus", style = MaterialTheme.typography.bodyMedium, color = tokens.studyBlueSoft)
        },
        bottomContent = {
            if (learning) {
                WritingExplorer(entry, (state.target as? br.com.acclivitas.prototype.shared.data.GuidedTarget.Foundation)?.language)
                if (entry.vocabulary.isNotEmpty()) {
                    Text("Palavras e expressões desta lição", style = MaterialTheme.typography.titleMedium)
                    entry.vocabulary.forEach { words ->
                        Text(words.joinToString(" · "), fontFamily = curriculumFontFor(words.joinToString()), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Text(entry.note, fontFamily = curriculumFontFor(entry.note), style = MaterialTheme.typography.bodyLarge)
                entry.examples.forEach { example -> Text(example.joinToString(" · "), fontFamily = curriculumFontFor(example.joinToString()), style = MaterialTheme.typography.titleMedium) }
                entry.readingAid?.let { aid ->
                    if (entry.readingAidCollapsed) ExpandableDetails(summary = "Ver apoio de leitura") { Text(aid) }
                    else Text("Leitura de apoio: $aid", style = MaterialTheme.typography.bodyMedium)
                }
                entry.composition.takeIf { it.isNotEmpty() }?.let { Text(it.joinToString(" + ")) }
            } else {
                entry.productionPrompt?.let { prompt ->
                    Text(prompt, style = MaterialTheme.typography.bodyLarge)
                    OutlinedTextField(value = reflection, onValueChange = { reflection = it.take(10_000) },
                        label = { Text("Sua prática escrita") }, modifier = Modifier.fillMaxWidth(), enabled = !busy && !answeredCorrectly)
                    Text("Releia o sentido e a organização. Esta produção é autoavaliada.", style = MaterialTheme.typography.bodySmall)
                }
                entry.question?.let { question ->
                    Text(question.prompt, fontFamily = curriculumFontFor(question.prompt), style = MaterialTheme.typography.titleLarge)
                    question.options.forEachIndexed { index, text ->
                        OutlinedButton(onClick = { choice = index }, enabled = !busy && !answeredCorrectly,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            border = BorderStroke(if (choice == index) 2.dp else 1.dp, if (choice == index) tokens.accent else tokens.line)) {
                            Text(if (choice == index) "✓ $text" else text, fontFamily = curriculumFontFor(text))
                        }
                    }
                }
                feedback?.feedback?.let { Text(it, color = if (answeredCorrectly) tokens.good else tokens.error) }
            }
        },
        footerContent = {
            Button(onClick = {
                when { learning -> learning = false
                    answeredCorrectly -> onContinue()
                    else -> onAnswer(entry.id, choice, reflection.takeIf { it.isNotBlank() }) }
            }, enabled = !busy && (learning || answeredCorrectly || entry.question?.let { choice != null } ?: reflection.isNotBlank()),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = AcclivitasDimens.ButtonShape) {
                Text(when { learning -> "Ir para a atividade"; answeredCorrectly -> "Continuar"; feedback?.correct == false -> "Tentar novamente"; else -> "Conferir" })
            }
        },
    )
    if (showExplanation) AlertDialog(onDismissRequest = { showExplanation = false },
        title = { Text("Explicação da etapa") }, text = { Column(Modifier.verticalScroll(rememberScrollState())) { Text(entry.note); entry.vocabulary.forEach { Text(it.joinToString(" · "), fontFamily = curriculumFontFor(it.joinToString())) }; entry.examples.forEach { Text(it.joinToString(" · ")) } } },
        confirmButton = { TextButton(onClick = { showExplanation = false }) { Text("Voltar à prática") } })
}
