package br.com.pausa.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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

@Composable internal fun CourseScreen(state: StudySnapshot, course: CourseBank, busy: Boolean,
    onLevel: (String)->Unit, onStudy: (StudySource)->Unit, onHistory: (String)->Unit,
    onLanguage:(String)->Unit = {},onApplication:(String)->Unit = {},onProduction:(String)->Unit = {},onEnglishCourse:(String)->Unit = {}) = ConversationPage(hero={CourseHero(state.language)}) {
    var expandedUnit by rememberSaveable(state.courseId,state.courseState.level) {mutableStateOf<String?>(null)}
    val sounds=LocalUiSounds.current
    val completed=state.completions.map { it.lessonId }.toSet()
    val level=state.courseState.level
    val language=StudyLanguage.from(state.language)
    val lessons=course.lessons(level,state.language,state.courseId)
    CourseLanguages(state.language,busy,onLanguage)
    Text("Seu próximo passo",style=MaterialTheme.typography.titleLarge)
    LevelPicker(level,busy,onLevel,state.language,state.courseId,compact=true)
    val next=course.next(level,completed,state.language,state.courseId)
    Surface(color=BlueSoft,shape=MaterialTheme.shapes.medium,modifier=Modifier.fillMaxWidth()) {
        Column(Modifier.padding(19.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            Eyebrow("${language.label} · $level · ${next?.title ?: "Concluído"}",Blue)
            Text(next?.unit?.title ?: "Nível concluído!",style=MaterialTheme.typography.headlineMedium)
            if(next!=null) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    lessons.filter {it.unit.id==next.unit.id}.forEach {lesson->
                        Surface(color=if(lesson.id in completed) Blue else MaterialTheme.colorScheme.surface,shape=androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                            border=androidx.compose.foundation.BorderStroke(if(lesson.id==next.id) 2.dp else 1.dp,if(lesson.id==next.id) Blue else MaterialTheme.colorScheme.outlineVariant),modifier=Modifier.weight(1f)) {
                            Text(if(lesson.id in completed) "✓" else if(lesson.checkpoint) "◇" else "${lesson.position+1}",Modifier.padding(vertical=8.dp),textAlign=androidx.compose.ui.text.style.TextAlign.Center,color=if(lesson.id in completed) androidx.compose.ui.graphics.Color.White else Blue)
                        }
                    }
                }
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
    course.units.filter { it.level==level && it.courseId==state.courseId }.forEachIndexed { index,unit ->
        Panel {
            val current=next?.unit?.id==unit.id
            Surface(onClick={sounds?.play(UiSound.CLICK);expandedUnit=if(expandedUnit==unit.id) null else unit.id},
                color=if(current) BlueSoft else MaterialTheme.colorScheme.surface,shape=MaterialTheme.shapes.medium,modifier=Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Eyebrow("$level • Unidade ${index+1}",if(current) Blue else Muted)
                    Text(unit.title,style=MaterialTheme.typography.titleLarge,color=if(current) Blue else Ink)
                    if(current) Text("Sua unidade atual",color=Blue)
                    Text(if(expandedUnit==unit.id) "⌃ Recolher unidade" else "⌄ Ampliar unidade",color=Blue)
                }
            }
            if(expandedUnit==unit.id) {
            Text(unit.description)
            if(unit.structured) {
                Text("Você vai conseguir: ${unit.objective}",fontWeight=FontWeight.Bold)
                if(unit.editorialStatus!=null) Text("Conteúdo autoral · revisão pedagógica pendente",color=Muted)
                var showSources by rememberSaveable(unit.id) {mutableStateOf(false)}
                TextButton(onClick={showSources=!showSources}) {Text("Referências e critérios do objetivo")}
                if(showSources) unit.references.forEach {Text(it,color=Muted)}
            }
            lessons.filter { it.unit.id==unit.id }.forEach { lesson ->
                val done=lesson.id in completed
                val started=state.attempts.any {it.sourceId==lesson.id && it.completedAt==null && it.generation==state.current.generation}
                val reviewing=done && lesson.items.any {item->state.progress.any {it.questionId==item.id && it.due?.let {d->d<=LocalDate.now().toString()}==true}}
                val unlocked=course.unlocked(lesson.id,completed)
                Row(horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                    Column(horizontalAlignment=Alignment.CenterHorizontally) {
                        Surface(color=if(done) Blue else BlueSoft,shape=androidx.compose.foundation.shape.RoundedCornerShape(13.dp),modifier=Modifier.size(42.dp)) {
                            Box(contentAlignment=Alignment.Center) {Text(if(done) "✓" else if(lesson.checkpoint) "◇" else "${lesson.position+1}",color=if(done) Color.White else Blue,fontWeight=FontWeight.Bold)}
                        }
                        if(!lesson.checkpoint) Box(Modifier.width(2.dp).height(68.dp).background(MaterialTheme.colorScheme.outlineVariant))
                    }
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        Text(if(lesson.checkpoint) "REVISÃO DA UNIDADE" else "UMA CONVERSA DE CADA VEZ",color=Muted,fontSize=10.sp,letterSpacing=1.sp)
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
    var showDetails by rememberSaveable(attempt.id) {mutableStateOf(reviewOnOpen)}
    val sounds=LocalUiSounds.current
    var resultSoundPlayed by rememberSaveable(attempt.id) {mutableStateOf(attempt.completedAt!=null)}
    if(result && attempt.correct!=null) {
        LaunchedEffect(attempt.id) {if(!resultSoundPlayed) {resultSoundPlayed=true;sounds?.play(UiSound.COMPLETE)}}
        ConversationPage(hero={
            Column(Modifier.fillMaxWidth().background(BrandBlue).padding(22.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
                BrandLine(if(attempt.source=="LESSON" && attempt.sourceId?.endsWith(":4")==true && attempt.correct>=4) "UNIDADE CONCLUÍDA" else "SESSÃO CONCLUÍDA")
                Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center) {
                    Liva(when {focusActive->LivaExpression.FOCUS;attempt.correct<4->LivaExpression.THINK;else->LivaExpression.CELEBRATE},Modifier.size(150.dp),eventKey="result:${attempt.id}")
                }
                Text(if(attempt.correct>=4) "Você deu mais\num passo." else "Cada tentativa\nensina.",style=MaterialTheme.typography.displaySmall,color=Color.White)
            }
        }) {
            Text("${attempt.correct} de ${items.size}",fontSize=48.sp,fontWeight=FontWeight.Bold)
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
    val positive=response?.optBoolean("correct")==true
    val pose=when {
        response!=null -> if(positive) LivaExpression.CORRECT else LivaExpression.ERROR
        busy || voiceState in setOf(VoiceState.PROCESSING,VoiceState.UNAVAILABLE,VoiceState.TRANSCRIPT) || speech -> LivaExpression.THINK
        voiceState==VoiceState.RECORDING -> LivaExpression.SPEAK
        voiceState==VoiceState.PLAYING -> LivaExpression.LISTEN
        revealed || selected>=0 -> LivaExpression.GUIDE
        item.kind==ExerciseKind.SPEAK && settings.offerSpeaking -> LivaExpression.SPEAK
        item.kind==ExerciseKind.LISTEN && settings.offerListening -> LivaExpression.LISTEN
        else -> LivaExpression.THINK
    }
    LessonLayout(label="${(item.language ?: attempt.language)?.let {StudyLanguage.from(it).label} ?: "Baralho"} · ${item.topic}",
        index=index,total=items.size,answered=attempt.answers.size,onExit=onDone,footer={
            if(response!=null) {
                StudyFeedback(positive,
                    if(item.kind==ExerciseKind.FLASHCARD) {if(positive) "✓ Você declarou: Lembrei" else "↻ Você declarou: Não lembrei"}
                    else if(positive) "Você acertou!" else "Vamos aprender com esta resposta.",
                    "Referência: ${item.reference}",item.explanation,"${attempt.id}:$index:feedback:${pose.name}") {
                    LocalMedia(item.media.filter {it.side=="back"})
                    if(index==items.lastIndex) Text("Última explicação · leia antes de concluir.",fontWeight=FontWeight.SemiBold)
                }
            }
            if(item.kind!=ExerciseKind.FLASHCARD || response!=null) Button(onClick={
                if(response==null) onAnswer(item.id,if(choices) StudyAnswer.Choice(selected)
                    else if(speech) StudyAnswer.Spoken(text) else StudyAnswer.Text(text))
                else if(index==items.lastIndex) {result=true;if(attempt.originPackage!=null) onConclude()}
                else index++
            },sound=if(response!=null) UiSound.ADVANCE else UiSound.CLICK,enabled=!busy && (response!=null || if(choices) selected>=0 else if(item.kind==ExerciseKind.SPEAK) speech && text.isNotBlank() else text.isNotBlank()),modifier=Modifier.fillMaxWidth().heightIn(min=54.dp)) {
                Text(if(busy) "Registrando…" else if(response==null) "Conferir resposta" else if(index==items.lastIndex) {if(attempt.originPackage!=null) "Concluir" else "Ver resultado"} else "Próxima questão")
            }
        }) {
        Column(Modifier.fillMaxWidth().background(BrandBlue).padding(horizontal=22.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Text(when(item.kind) {ExerciseKind.CHOICE->"LEIA E ESCOLHA";ExerciseKind.LISTEN->"OUÇA E ESCOLHA";ExerciseKind.GAP->"COMPLETE";ExerciseKind.TEXT->"ESCREVA";ExerciseKind.SPEAK->"DÊ VOZ ÀS PALAVRAS";ExerciseKind.FLASHCARD->"REENCONTRE SUAS PALAVRAS"},color=Color.White,fontSize=11.sp,letterSpacing=1.sp,fontWeight=FontWeight.Bold)
            val lines=item.prompt.lines()
            val split=item.comprehension && item.kind in setOf(ExerciseKind.CHOICE,ExerciseKind.TEXT) && lines.size>=3
            Text(if(split) lines.last() else when(item.kind) {ExerciseKind.GAP->"Complete a conversa.";ExerciseKind.LISTEN->"Ouça e encontre a resposta.";ExerciseKind.SPEAK->"Dê voz às palavras.";ExerciseKind.FLASHCARD->"O que ficou na memória?";else->"Uma conversa começa."},style=MaterialTheme.typography.headlineLarge,color=Color.White)
            item.context?.let {Text(it,color=Color.White.copy(alpha=.9f),style=MaterialTheme.typography.bodySmall)}
            if(split) Text(lines.first(),color=Color.White.copy(alpha=.9f),style=MaterialTheme.typography.bodySmall)
            ConversationPrompt(if(split) lines.drop(1).dropLast(1).joinToString("\n") else item.prompt,pose,"${attempt.id}:$index:${pose.name}:$voiceEvent")
        }
        AnswerSurface {
        Text(if(attempt.rewardEligible) "4 resultados positivos para liberar tempo." else "Prática livre • sem bônus nesta sessão.",color=Muted,style=MaterialTheme.typography.bodySmall)
        if(!item.helpPt.isNullOrBlank()) {
            val helped=item.id in attempt.helpedItemIds
            if(helped) Text(item.helpPt.orEmpty(),color=Muted)
            else if(response==null) TextButton(onClick={onHelp?.invoke(item.id)},enabled=!busy && onHelp!=null) {Text("Ajuda em português")}
            if(response!=null) Text(if(helped) "Resposta com ajuda em português." else "Resposta sem ajuda em português.",color=Muted)
        }
        LocalMedia(item.media.filter { it.side=="front" })
        if(item.kind in setOf(ExerciseKind.LISTEN,ExerciseKind.SPEAK)) {
            val offered=if(item.kind==ExerciseKind.LISTEN) settings.offerListening else settings.offerSpeaking
            if(offered) LocalVoice(item.speakText ?: item.reference,item.kind==ExerciseKind.SPEAK && response==null,
                onTranscript={ text=it;speech=true },onFallback={speech=false;onReplaceSpeech?.invoke(item.id)},onAvailability={listeningReady=it},
                language=item.language ?: attempt.language ?: "en",localeTag=item.locale,
                onState={if(it==VoiceState.UNAVAILABLE && item.kind==ExerciseKind.LISTEN && response==null && !busy) onReplaceListening?.invoke(item.id);if(voiceState!=it) {voiceState=it;voiceEvent++};if(it==VoiceState.UNAVAILABLE && item.kind==ExerciseKind.SPEAK && response==null && !busy) onReplaceSpeech?.invoke(item.id)})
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
                            ConversationOption(item.options[n],n,chosen,response==null && !busy,{selected=n},Modifier.weight(1f))
                        }
                        if(columns==2 && row.size==1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            ExerciseKind.FLASHCARD -> {
                if(revealed || response!=null) Panel {
                    Text(item.reference)
                    LocalMedia(item.media.filter { it.side=="back" })
                    Text("O resultado será registrado como declaração pessoal.",color=Muted)
                } else Button(onClick={revealed=true},enabled=!busy) { Text("Revelar verso") }
                if(response==null && revealed) Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick={onAnswer(item.id,StudyAnswer.SelfRating(false))},enabled=!busy) { Text("Não lembrei") }
                    Button(onClick={onAnswer(item.id,StudyAnswer.SelfRating(true))},enabled=!busy) { Text("Lembrei") }
                }
            }
            else -> if(response==null) {
                if(item.kind==ExerciseKind.GAP) {
                    val bank=Regex("""Banco:\s*([^\n]+)""").find(item.prompt)?.groupValues?.get(1)?.split(" · ").orEmpty()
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

private fun responseLabel(type: String,value: String,item: StudyItem) = when(type) {
    "choice" -> item.options.getOrNull(value.toIntOrNull() ?: -1).orEmpty()
    "self" -> if(value=="true") "Lembrei (declarado)" else "Não lembrei (declarado)"
    else -> value
}
