package br.com.pausa.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.pausa.core.*
import br.com.pausa.data.*
import org.json.JSONArray
import java.time.LocalDate
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.delay

@Composable internal fun CourseScreen(state: StudySnapshot, course: CourseBank, busy: Boolean,
    onLevel: (String)->Unit, onStudy: (StudySource)->Unit, onHistory: (String)->Unit,
    onLanguage:(String)->Unit = {},onApplication:(String)->Unit = {},onProduction:(String)->Unit = {},onEnglishCourse:(String)->Unit = {}) = Page {
    var expandedUnit by rememberSaveable(state.courseId,state.courseState.level) {mutableStateOf<String?>(null)}
    val sounds=LocalUiSounds.current
    val completed=state.completions.map { it.lessonId }.toSet()
    val level=state.courseState.level
    val language=StudyLanguage.from(state.language)
    val fromPreview=StudyCourse.from(state.courseId).fromPreview
    val lessons=course.lessons(level,state.language,state.courseId)
    Text("Sua jornada", style = MaterialTheme.typography.headlineLarge)
    CourseLanguages(state.language,busy,onLanguage)
    if(fromPreview) Text("Conteúdo autoral · revisão humana de idioma pendente",color=Muted)
    val next = course.next(level, completed, state.language, state.courseId)
    var shownAdvance by rememberSaveable(state.courseId, level) { mutableStateOf<String?>(null) }
    val nextIndex = if (next == null) -1 else lessons.indexOfFirst { it.id == next.id }
    val advance = next != null && nextIndex > 0 && expandedUnit == next.unit.id && shownAdvance != next.id
    val motionReduced = LocalReducedMotion.current
    LaunchedEffect(next?.id, advance, motionReduced) {
        if (advance) {
            if (!motionReduced) delay(320)
            shownAdvance = next?.id
        }
    }
    AdaptiveColumns(first = {
        Text("Seu próximo passo",style=MaterialTheme.typography.titleLarge)
        LevelPicker(level,busy,onLevel,state.language,state.courseId,compact=true)
        Surface(color=BlueSoft,shape=MaterialTheme.shapes.medium,modifier=Modifier.fillMaxWidth()) {
            Column(Modifier.padding(19.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    LanguageFlag(language.code)
                    Eyebrow("${language.label} · $level · ${next?.title ?: "Concluído"}",Blue)
                }
                Text(next?.unit?.title ?: "Nível concluído!",style=MaterialTheme.typography.headlineMedium)
                if(next!=null) {
                    val unitLessons = lessons.filter { it.unit.id == next.unit.id }
                    val completedCount = unitLessons.count { it.id in completed }
                    Text("$completedCount de ${unitLessons.size} etapas na unidade", color = Muted)
                    LearningProgress(completedCount.toFloat() / unitLessons.size.coerceAtLeast(1))
                    Button(onClick={onStudy(StudySource.Lesson(next.id))},enabled=!busy,modifier=Modifier.fillMaxWidth().heightIn(min=54.dp)) {Text("Começar lição de ${language.label.lowercase()}")}
                } else Text("As lições continuam disponíveis para revisão.",color=Teal)
            }
        }
        OutlinedButton(onClick={onStudy(StudySource.Review)},enabled=!busy,modifier=Modifier.fillMaxWidth()) { Text("Revisar ${language.label.lowercase()}") }
        Text("${lessons.count { it.id in completed }}/${lessons.size} etapas concluídas em $level",fontWeight=FontWeight.Bold)
        val ids=course.units.filter {it.courseId==state.courseId}.flatMap {it.items}.map { it.id }.toSet()
        val progress=state.progress.filter { it.questionId in ids }
        val seen=progress.sumOf { it.seen-it.declaredSeen }
        Text("${progress.count { it.seen>0 }} exercícios estudados • ${if(seen>0) "${progress.sumOf { it.correct-it.declaredCorrect }*100/seen}%" else "—"} de acertos",color=Muted)
        Text("${progress.count { it.due?.let { d -> d<=LocalDate.now().toString() }==true }} revisões pendentes • minutos no painel Hoje",color=Muted)
        EnglishCoursePicker(state,busy,onEnglishCourse)
        Text("Avanço no curso do Acclivitas • não representa certificação de proficiência.",color=Muted)
        }, second = {
        course.units.filter { it.level==level && it.courseId==state.courseId }.forEachIndexed { index,unit ->
            Panel {
                val current=next?.unit?.id==unit.id
                val unitLessons = lessons.filter { it.unit.id == unit.id }
                val completeCount = unitLessons.count { it.id in completed }
                Surface(onClick={sounds?.play(UiSound.CLICK);expandedUnit=if(expandedUnit==unit.id) null else unit.id},
                    color=if(current) BlueSoft else MaterialTheme.colorScheme.surface,shape=MaterialTheme.shapes.medium,modifier=Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        Eyebrow("$level • Unidade ${index+1}",if(current) Blue else Muted)
                        Text(unit.title,style=MaterialTheme.typography.titleLarge,color=if(current) Blue else Ink)
                        if(current) Text("Sua unidade atual",color=Blue)
                        Text("$completeCount de ${unitLessons.size} etapas", color = Muted)
                        if (completeCount > 0) LearningProgress(completeCount.toFloat() / unitLessons.size)
                        Text(if(expandedUnit==unit.id) "⌃ Recolher unidade" else "⌄ Ampliar unidade",color=Blue)
                    }
                }
                if(expandedUnit==unit.id) {
                Text(unit.description)
                if(unit.structured) {
                    Text("Você vai conseguir: ${unit.objective}",fontWeight=FontWeight.Bold)
                    if(!fromPreview && unit.editorialStatus!=null) Text("Conteúdo autoral · revisão pedagógica pendente",color=Muted)
                    var showSources by rememberSaveable(unit.id) {mutableStateOf(false)}
                    TextButton(onClick={showSources=!showSources}) {Text("Referências e critérios do objetivo")}
                    if(showSources) unit.references.forEach {Text(it,color=Muted)}
                }
                unitLessons.forEachIndexed { step, lesson ->
                    val done=lesson.id in completed
                    val started=state.attempts.any {it.sourceId==lesson.id && it.completedAt==null && it.generation==state.current.generation}
                    val reviewing=done && lesson.items.any {item->state.progress.any {it.questionId==item.id && it.due?.let {d->d<=LocalDate.now().toString()}==true}}
                    val unlocked=course.unlocked(lesson.id,completed)
                    Row(horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                        val currentStep = lesson.id == next?.id
                        val marker = when {
                            done -> "✓"
                            !unlocked -> "–"
                            lesson.checkpoint -> "◇"
                            else -> "${lesson.position+1}"
                        }
                        TrailStep(marker, done, currentStep, advance && currentStep,
                            connection = step < unitLessons.lastIndex,
                            advanceConnection = advance && unitLessons.getOrNull(step + 1)?.id == next?.id)
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            Text("${lesson.title} · ${when {reviewing->"↻ Em revisão";done->"✓ Concluída · revisar";!unlocked->"Bloqueada";started->"Continuar";lesson.id==next?.id->"Próxima atividade";else->"Disponível"}}",style=MaterialTheme.typography.titleMedium)
                            if(lesson.id==next?.id) Button(onClick={onStudy(StudySource.Lesson(lesson.id))},enabled=!busy && unlocked,modifier=Modifier.fillMaxWidth()) {Text("Continuar  ↗")}
                            else OutlinedButton(onClick={onStudy(StudySource.Lesson(lesson.id))},enabled=!busy && unlocked,modifier=Modifier.fillMaxWidth()) {Text(if(done) "Rever lição" else if(unlocked) "Começar" else "Após a etapa anterior")}
                        }
                    }

                }
                course.applications.firstOrNull {it.unitId==unit.id}?.let { task ->
                    OutlinedButton(onClick={onApplication(task.id)},enabled=!busy && "${unit.id}:4" in completed,modifier=Modifier.fillMaxWidth()) {Text("Aplicar o que aprendi · sem bônus")}
                    Text("Produção aberta com exemplo e rubrica de autoavaliação. Opcional após o checkpoint.",color=Muted)
                }
                }
            }
        }
    })
    val history=state.attempts.filter { it.completedAt!=null && it.courseId==state.courseId }
    if(history.isNotEmpty()) Panel {
        Text("Histórico de estudos",style=MaterialTheme.typography.titleLarge)
        history.forEach { attempt ->
            TextButton(onClick={onHistory(attempt.id)},modifier=Modifier.fillMaxWidth()) {
                Text("${attempt.correct}/${attempt.questionIds.size} • ${SimpleDateFormat("dd/MM HH:mm",Locale.forLanguageTag("pt-BR")).format(Date(attempt.createdAt))} • Revisar explicações${if(attempt.evaluation=="SELF") " · declaração pessoal" else ""}")
            }
        }
    }
    state.applications.filter {it.courseId==state.courseId}.forEach { record ->
        TextButton(onClick={onProduction(record.id)}) {Text("Produção · ${ApplicationTask.read(record.taskJson).title} · ${if(record.completedAt==null) "rascunho" else "autoavaliação"}")}
    }
}

@Composable internal fun StudyChooser(state: StudySnapshot, course: CourseBank, busy: Boolean, onStudy: (StudySource)->Unit,
    onDecks: ()->Unit) = Page {
    Liva(LivaExpression.GUIDE,eventKey="study-chooser")
    Eyebrow("Escolha sua pausa",Blue)
    Text("Como quer\naprender agora?",style=MaterialTheme.typography.headlineLarge)
    Text("Todas as fontes compartilham o teto de 6 bônus. São necessárias cinco atividades e quatro resultados positivos.",color=Muted)
    val next=course.next(state.courseState.level,state.completions.map { it.lessonId }.toSet(),state.language,state.courseId)
    if(next!=null) Button(onClick={onStudy(StudySource.Lesson(next.id))},enabled=!busy,modifier=Modifier.fillMaxWidth()) { Text("Continuar trilha") }
    OutlinedButton(onClick={onStudy(StudySource.Review)},enabled=!busy,modifier=Modifier.fillMaxWidth()) { Text("Revisar") }
    Text("Estudar baralho",style=MaterialTheme.typography.titleLarge)
    state.decks.forEach { deck ->
        OutlinedButton(onClick={onStudy(StudySource.Deck(deck.id))},enabled=!busy,modifier=Modifier.fillMaxWidth()) { Text(deck.name) }
    }
    TextButton(onClick=onDecks) { Text("Meus baralhos • importar ou buscar") }
    Text("Baralhos com menos de cinco cards utilizáveis permitem estudo livre. Na autoavaliação, Lembrei é uma declaração sua.",color=Muted)
}

@Composable internal fun StudyScreen(attempt: AttemptEntity, busy: Boolean, onAnswer: (String,StudyAnswer)->Unit,
    onDone: ()->Unit, onConclude: ()->Unit, onRetry: ()->Unit,
    settings: SettingsEntity = SettingsEntity(), focusActive: Boolean = false,onReplaceSpeech: ((String)->Unit)? = null,reviewOnOpen:Boolean=false,onReplaceListening:((String)->Unit)?=null,onHelp:((String)->Unit)?=null) {
    val items=remember(attempt.id,attempt.itemsJson) { StudyCodec.readItems(requireNotNull(attempt.itemsJson)) }
    val responses=remember(attempt.typedAnswers) { JSONArray(attempt.typedAnswers) }
    var index by rememberSaveable(attempt.id) { mutableIntStateOf(attempt.answers.size.coerceAtMost(items.lastIndex)) }
    var result by rememberSaveable(attempt.id) { mutableStateOf(attempt.completedAt!=null) }
    val liveResult = rememberSaveable(attempt.id) { attempt.completedAt == null }
    var showDetails by rememberSaveable(attempt.id) {mutableStateOf(reviewOnOpen)}
    val sounds=LocalUiSounds.current
    var resultSoundPlayed by rememberSaveable(attempt.id) {mutableStateOf(attempt.completedAt!=null)}
    if(result && attempt.correct!=null) {
        LaunchedEffect(attempt.id) {if(!resultSoundPlayed) {resultSoundPlayed=true;sounds?.play(UiSound.COMPLETE)}}
        Page {
            val passed = attempt.correct >= 4 && items.size == 5
            val unitComplete = passed && attempt.source == "LESSON" && attempt.sourceId?.endsWith(":4") == true
            LearningHero {
                Text(if (unitComplete) "Unidade concluída" else "Sessão concluída",
                    style = MaterialTheme.typography.headlineLarge)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HeroLiva(when {
                        unitComplete -> LivaExpression.CELEBRATE
                        focusActive -> LivaExpression.FOCUS
                        passed -> LivaExpression.CELEBRATE
                        else -> LivaExpression.THINK
                    }, "result:${attempt.id}", size = 90, animate = liveResult)
                    Text(if (passed) "Você avançou na prática." else "Revise suas respostas antes de tentar de novo.",
                        color = Color(0xFFDDEFFF), modifier = Modifier.weight(1f))
                }
                if (attempt.grantedMs > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        RewardToken("reward:${attempt.id}", liveResult)
                        Text("+${formatTime(attempt.grantedMs)} no saldo", color = RewardGold,
                            style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    }
                }
            }
            ResultRing(attempt.correct, items.size)
            if(attempt.evaluation=="SELF") Text("Resultados declarados por você • autoavaliação",color=Teal)
            Panel {
                Text(if(attempt.grantedMs>0) if(attempt.profile=="DEMO") "+${attempt.grantedMs/1000} segundos conquistados" else "+${attempt.grantedMs/60000} minutos conquistados" else
                    "Sem bônus: ${attempt.bonusReason ?: "esta sessão não liberou tempo; sessões antigas podem não registrar o motivo detalhado."}",fontWeight=FontWeight.Bold)
                Text(if(focusActive) "Ⅱ Seu foco continua. Os minutos conquistados ficam guardados para depois." else "O avanço na trilha é separado do saldo e não representa certificação de proficiência.",color=Muted)
            }
            attempt.returnMessage?.let { Panel { Text(it,color=Blue) } }
            if(attempt.originPackage!=null && !attempt.returnHandled) Button(onClick=onConclude,enabled=!busy) { Text("Concluir e verificar acesso") }
            Button(onClick=onDone,modifier=Modifier.fillMaxWidth()) { Text("Voltar ao meu saldo") }
            OutlinedButton(onClick=onRetry,enabled=!busy) { Text("Fazer outra lição") }
            OutlinedButton(onClick={showDetails=!showDetails},modifier=Modifier.fillMaxWidth()) {Text(if(showDetails) "Ocultar respostas e explicações" else "Ver respostas e explicações")}
            if(showDetails) {
            items.forEachIndexed { i,item -> Panel {
                Text(item.prompt,fontWeight=FontWeight.Bold)
                val response=responses.optJSONObject(i)
                Text("Sua resposta: ${response?.let { responseLabel(it.optString("type"),it.optString("value"),item) }.orEmpty()}")
                Text("Referência: ${item.reference}")
                if(!item.helpPt.isNullOrBlank()) Text(if(item.id in attempt.helpedItemIds) "Resposta com ajuda em português." else "Resposta sem ajuda em português.",color=Muted)
                LocalMedia(item.media)
                Text(item.explanation,color=Muted)
                response?.optString("modelExplanation")?.takeIf { it.isNotBlank() }?.let {
                    Text("Correção local · " + it)
                }
            } }
            }

        }
        return
    }
    val item=items[index]
    val response=responses.optJSONObject(index)
    val context=androidx.compose.ui.platform.LocalContext.current
    val owner=androidx.lifecycle.compose.LocalLifecycleOwner.current
    var micGranted by remember {mutableStateOf(microphoneGranted(context))}
    val speechAvailable=remember {localSpeechAvailable(context)}
    DisposableEffect(owner) {
        val observer=androidx.lifecycle.LifecycleEventObserver {_,event->if(event==androidx.lifecycle.Lifecycle.Event.ON_RESUME) micGranted=microphoneGranted(context)}
        owner.lifecycle.addObserver(observer);onDispose {owner.lifecycle.removeObserver(observer)}
    }
    LaunchedEffect(item.id,item.kind,micGranted,settings.offerSpeaking,busy) {
        if(item.kind==ExerciseKind.SPEAK && response==null && !busy && (!micGranted || !speechAvailable || !settings.offerSpeaking)) onReplaceSpeech?.invoke(item.id)
    }
    var selected by rememberSaveable(attempt.id,index) { mutableIntStateOf(-1) }
    var text by rememberSaveable(attempt.id,index,item.kind) { mutableStateOf("") }
    var revealed by rememberSaveable(attempt.id,index,item.kind) { mutableStateOf(false) }
    var speech by rememberSaveable(attempt.id,index,item.kind) { mutableStateOf(false) }
    var listeningReady by remember(attempt.id,index) {mutableStateOf(false)}
    var voiceState by remember(attempt.id,index) {mutableStateOf(VoiceState.IDLE)}
    var voiceEvent by rememberSaveable(attempt.id,index) {mutableIntStateOf(0)}
    val choices=item.kind==ExerciseKind.CHOICE || item.kind==ExerciseKind.LISTEN && ((settings.offerListening && listeningReady) || response?.optString("type")=="choice")
    var feedbackPlayed by rememberSaveable(attempt.id,index) {mutableStateOf(response!=null)}
    LaunchedEffect(response!=null) {if(response!=null && !feedbackPlayed) {feedbackPlayed=true;sounds?.play(if(response.optBoolean("correct")) UiSound.CORRECT else UiSound.REVIEW)}}
    DisposableEffect(voiceState,sounds) {
        sounds?.duringVoice(voiceState in setOf(VoiceState.PLAYING,VoiceState.RECORDING,VoiceState.PROCESSING))
        onDispose {sounds?.duringVoice(false)}
    }
    val liveFeedback = rememberSaveable(attempt.id, index) { response == null }
    val positive=response?.optBoolean("correct")==true
    val checkingSpeech = voiceState in setOf(VoiceState.PREPARING, VoiceState.RECORDING, VoiceState.PROCESSING)
    val pose=when {
        response!=null -> if(positive) LivaExpression.CORRECT else LivaExpression.ERROR
        voiceState==VoiceState.RECORDING -> LivaExpression.SPEAK
        voiceState==VoiceState.PLAYING -> LivaExpression.LISTEN
        busy || voiceState in setOf(VoiceState.PREPARING,VoiceState.PROCESSING,VoiceState.UNAVAILABLE,VoiceState.TRANSCRIPT) || speech -> LivaExpression.THINK
        revealed || selected>=0 -> LivaExpression.GUIDE
        item.kind==ExerciseKind.SPEAK && settings.offerSpeaking -> LivaExpression.SPEAK
        item.kind==ExerciseKind.LISTEN && settings.offerListening -> LivaExpression.LISTEN
        else -> LivaExpression.THINK
    }
    val itemLanguage = (item.language ?: attempt.language).takeUnless { attempt.source == "DECK" }
    LessonLayout(label="${itemLanguage?.let {StudyLanguage.from(it).label} ?: "Baralho"} · ${item.topic}",
        index=index,total=items.size,answered=attempt.answers.size,onExit=onDone,language=itemLanguage,footer={
            if(response!=null) {
                StudyFeedback(positive,
                    if(item.kind==ExerciseKind.FLASHCARD) {if(positive) "✓ Você declarou: Lembrei" else "↻ Você declarou: Não lembrei"}
                    else if(positive && response.optString("modelVerdict") == "equivalente") "Equivalente"
                    else if(positive) "Correto" else "Incorreto",
                    "Referência: ${item.reference}",item.explanation,"${attempt.id}:$index:feedback:${pose.name}",animate=liveFeedback) {
                    if (response.optString("correctionSource") == "cascade_preview") {
                        val preview = if (response.optString("modelVerdict") == "equivalente") "Equivalente" else "Incorreto"
                        Text("Prévia da cascata · $preview (sem efeito na nota)")
                    }
                    response.optString("modelExplanation").takeIf { it.isNotBlank() }?.let {
                        Text("Correção local · " + it)
                    }
                    if (response.optString("correctionSource") == "rules_fallback") {
                        Text("Avaliação complementar indisponível. Foram usadas as regras do exercício.")
                    }
                    if (item.kind != ExerciseKind.FLASHCARD) LocalMedia(item.media.filter { it.side == "back" })
                    if(index==items.lastIndex) Text("Última explicação · leia antes de concluir.",fontWeight=FontWeight.SemiBold)
                }
            }
            if (busy && response == null && item.semanticCorrection) Text("Conferindo a resposta…")
            if(item.kind!=ExerciseKind.FLASHCARD || response!=null) Button(onClick={
                if(response==null) onAnswer(item.id,if(choices) StudyAnswer.Choice(selected)
                    else if(speech) StudyAnswer.Spoken(text) else StudyAnswer.Text(text))
                else if(index==items.lastIndex) {result=true;if(attempt.originPackage!=null) onConclude()}
                else index++
            },sound=if(response!=null) UiSound.ADVANCE else UiSound.CLICK,enabled=!busy && (response!=null || if(choices) selected>=0 else if(item.kind==ExerciseKind.SPEAK) !checkingSpeech && speech && text.isNotBlank() else text.isNotBlank()),modifier=Modifier.fillMaxWidth().heightIn(min=54.dp)) {
                Text(if(busy) "Registrando…" else if(response==null) "Conferir resposta" else if(index==items.lastIndex) {if(attempt.originPackage!=null) "Concluir" else "Ver resultado"} else "Próxima questão")
                if (response != null && !busy) {
                    Spacer(Modifier.width(6.dp))
                    MotionIcon(MotionGlyph.NEXT, modifier = Modifier.size(19.dp), active = true, event = index)
                }
            }
        }) {
        val transition = remember(index) { Animatable(1f) }
        val reduced = LocalReducedMotion.current
        LaunchedEffect(index, reduced) {
            if (!reduced && index > 0) {
                transition.snapTo(0f)
                transition.animateTo(1f, tween(240))
            } else transition.snapTo(1f)
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)
            .graphicsLayer { alpha = .75f + .25f * transition.value },
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val lines = item.prompt.lines()
            val split = item.comprehension && item.kind in setOf(ExerciseKind.CHOICE, ExerciseKind.TEXT) && lines.size >= 3
            val hasPassage = split || item.kind in setOf(ExerciseKind.GAP, ExerciseKind.SPEAK) && lines.size > 1
            val headline = when {
                split -> lines.last()
                hasPassage -> lines.first().substringBefore(" Banco:").substringBefore(" Bank:")
                else -> item.prompt
            }
            if (item.kind == ExerciseKind.FLASHCARD) {
                Flashcard(item, revealed || response != null) {
                    if (response == null) FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = { onAnswer(item.id,StudyAnswer.SelfRating(false)) },enabled=!busy) { Text("Não lembrei") }
                        Button(onClick = { onAnswer(item.id,StudyAnswer.SelfRating(true)) },enabled=!busy) { Text("Lembrei") }
                    }
                }
            } else Text(headline, modifier = if (split || hasPassage && item.kind != ExerciseKind.SPEAK) Modifier
                else Modifier.testTag("conversation-question"), style = MaterialTheme.typography.headlineMedium)
            if (item.kind in setOf(ExerciseKind.LISTEN, ExerciseKind.SPEAK)) {
                val voiceMotion = response == null && (busy || voiceState in setOf(
                    VoiceState.PREPARING, VoiceState.PROCESSING, VoiceState.RECORDING, VoiceState.PLAYING,
                ))
                Liva(pose, Modifier.size(68.dp), eventKey = "${attempt.id}:$index:${pose.name}:$voiceEvent:$busy", animate = voiceMotion)
            }
            item.context?.let { Text(it, color = Muted, style = MaterialTheme.typography.bodySmall) }
            if (split) {
                Text(lines.first(), color = Muted, style = MaterialTheme.typography.bodySmall)
                ConversationPrompt(lines.drop(1).dropLast(1).joinToString("\n"), pose, "${attempt.id}:$index:${pose.name}:$voiceEvent:$busy", animate = response == null)
            } else if (hasPassage && item.kind != ExerciseKind.SPEAK) {
                ConversationPrompt(lines.drop(1).joinToString("\n"), pose, "${attempt.id}:$index:${pose.name}:$voiceEvent:$busy", animate = response == null)
            }
        }
        AnswerSurface {
        Text(if(attempt.rewardEligible) "4 resultados positivos para liberar tempo." else "Prática livre • sem bônus nesta sessão.",color=Muted,style=MaterialTheme.typography.bodySmall)
        if(!item.helpPt.isNullOrBlank()) {
            val helped=item.id in attempt.helpedItemIds
            if(helped) Text(item.helpPt.orEmpty(),color=Muted)
            else if(response==null) TextButton(onClick={onHelp?.invoke(item.id)},enabled=!busy && onHelp!=null) {Text("Ajuda em português")}
            if(response!=null) Text(if(helped) "Resposta com ajuda em português." else "Resposta sem ajuda em português.",color=Muted)
        }
        if (item.kind != ExerciseKind.FLASHCARD) LocalMedia(item.media.filter { it.side == "front" })
        if(item.kind in setOf(ExerciseKind.LISTEN,ExerciseKind.SPEAK)) {
            val offered=if(item.kind==ExerciseKind.LISTEN) settings.offerListening else settings.offerSpeaking
            if(offered) LocalVoice(item.speakText ?: item.reference,item.kind==ExerciseKind.SPEAK && response==null,
                onTranscript={ text=it;speech=true },onFallback={speech=false;onReplaceSpeech?.invoke(item.id)},onAvailability={listeningReady=it},
                language=item.language ?: attempt.language ?: "en",localeTag=item.locale,
                onState = { state ->
                    if (voiceState != state) { voiceState = state; voiceEvent++ }
                    if (state == VoiceState.RECORDING) { text = ""; speech = false }
                    if (state == VoiceState.UNAVAILABLE && response == null && !busy) {
                        if (item.kind == ExerciseKind.LISTEN) onReplaceListening?.invoke(item.id)
                        if (item.kind == ExerciseKind.SPEAK) onReplaceSpeech?.invoke(item.id)
                    }
                })
            else {
                Text("Atividade por escrito · conforme sua preferência",color=Muted)
                Text(item.reference)
            }
        }
        when(item.kind) {
            ExerciseKind.CHOICE,ExerciseKind.LISTEN -> if(!choices && response==null) {
                if(item.comprehension || item.language=="es") {
                    Text("Preparando atividade de escuta…",color=Muted)
                    TextButton(onClick={onReplaceListening?.invoke(item.id)},enabled=!busy && onReplaceListening!=null) {Text("Usar versão escrita")}
                } else {
                    Text("Exercício equivalente: traduza a referência escrita para português.",color=Muted)
                    OutlinedTextField(value=text,onValueChange={text=it.take(10_000)},label={Text("Sua tradução")},modifier=Modifier.fillMaxWidth(),enabled=!busy)
                }
            } else {
                val columns=if(item.options.all {it.length<=24} && LocalDensity.current.fontScale<1.5f) 2 else 1
                item.options.indices.chunked(columns).forEach {row->
                    Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                        row.forEach {n->
                            val chosen=if(response!=null) response.optInt("value",-1)==n else selected==n
                            val outcome = when {
                                response == null -> null
                                n == item.correctIndex -> true
                                chosen -> false
                                else -> null
                            }
                            ConversationOption(item.options[n], n, chosen, response == null && !busy,
                                { selected = n }, Modifier.weight(1f), outcome)
                        }
                        if(columns==2 && row.size==1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            ExerciseKind.FLASHCARD -> if (!revealed && response == null) {
                Button(onClick = { revealed = true }, enabled = !busy) { Text("Revelar verso") }
            }
            else -> if(response==null) {
                if(item.kind==ExerciseKind.GAP) {
                    val bank=Regex("""(?:Banco|Bank):\s*([^\n]+)""").find(item.prompt)?.groupValues?.get(1)?.split(" · ").orEmpty()
                    FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        bank.forEach {word->AssistChip(onClick={text=word.trim();speech=false},enabled=!busy,label={Text(word.trim())})}
                    }
                }
                if(item.kind!=ExerciseKind.SPEAK || speech) OutlinedTextField(value=text,onValueChange={text=it.take(10_000);speech=false},label={Text(if(speech) "Frase reconhecida • confira antes de confirmar" else "Sua resposta")},modifier=Modifier.fillMaxWidth(),enabled=!busy,readOnly=item.kind==ExerciseKind.SPEAK)
                if(item.kind==ExerciseKind.SPEAK) {
                    Text("Grave a frase e confira a transcrição. Não há nota fonética de pronúncia.",color=Muted)
                    OutlinedButton(onClick={onReplaceSpeech?.invoke(item.id)},enabled=!busy && onReplaceSpeech!=null) {Text("Não posso falar agora · trocar atividade")}
                }
            }
        }
        TextButton(onClick=onDone) {Text("Continuar depois")}
        }
    }
}


@Composable
private fun Flashcard(item: StudyItem, revealed: Boolean, rating: @Composable () -> Unit) {
    val reduce = LocalReducedMotion.current
    val flip = remember(item.id) { Animatable(if (revealed) 1f else 0f) }
    LaunchedEffect(item.id, revealed, reduce) {
        if (reduce || !revealed) flip.snapTo(if (revealed) 1f else 0f)
        else flip.animateTo(1f, tween(260))
    }
    val back by remember(flip) { derivedStateOf { flip.value >= .5f } }
    val settled by remember(flip) { derivedStateOf { flip.value == 1f } }
    Box(Modifier.fillMaxWidth().graphicsLayer {
        cameraDistance = size.width * 1.35f
        rotationY = 180f * flip.value - if (back) 180f else 0f
    }) {
        Panel(tint = if (back) MaterialTheme.colorScheme.surface else BlueSoft) {
            Text(if (back) "Verso" else "Frente", color = Blue, style = MaterialTheme.typography.labelMedium)
            Text(if (back) item.reference else item.prompt, style = MaterialTheme.typography.headlineMedium)
            LocalMedia(item.media.filter { it.side == if (back) "back" else "front" })
            if (back) Text("O resultado será registrado como declaração pessoal.", color = Muted)
        }
    }
    if (settled) rating()
}

private fun responseLabel(type: String,value: String,item: StudyItem) = when(type) {
    "choice" -> item.options.getOrNull(value.toIntOrNull() ?: -1).orEmpty()
    "self" -> if(value=="true") "Lembrei (declarado)" else "Não lembrei (declarado)"
    else -> value
}
