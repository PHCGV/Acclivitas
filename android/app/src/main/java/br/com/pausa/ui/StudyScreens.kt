package br.com.pausa.ui

import br.com.pausa.R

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
import java.util.*

@Composable internal fun CourseScreen(state: StudySnapshot, course: CourseBank, busy: Boolean,
    onLevel: (String)->Unit, onStudy: (StudySource)->Unit, onHistory: (String)->Unit,
    onLanguage:(String)->Unit = {},onApplication:(String)->Unit = {},onProduction:(String)->Unit = {},onEnglishCourse:(String)->Unit = {}) = ConversationPage(hero={CourseHero(state.language)}) {
    var expandedUnit by rememberSaveable(state.courseId,state.courseState.level) {mutableStateOf<String?>(null)}
    val sounds=LocalUiSounds.current
    val completed=state.completions.map { it.lessonId }.toSet()
    val level=state.courseState.level
    val language = studyLanguageName(state.language)
    val displayLanguage = if (LocalMainLanguage.current == MainLanguage.ENGLISH) language else language.lowercase()
    val lessons=course.lessons(level,state.language,state.courseId)
    CourseLanguages(state.language,busy,onLanguage)
    Text(appString(R.string.ui_your_next_step),style=MaterialTheme.typography.titleLarge)
    LevelPicker(level,busy,onLevel,state.language,state.courseId,compact=true)
    val next=course.next(level,completed,state.language,state.courseId)
    Surface(color=BlueSoft,shape=MaterialTheme.shapes.medium,modifier=Modifier.fillMaxWidth()) {
        Column(Modifier.padding(19.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            val nextTitle = next?.let { lessonTitle(it) } ?: appString(R.string.ui_complete)
            Eyebrow("$language · $level · $nextTitle",Blue)
            Text(next?.unit?.title ?: appString(R.string.ui_level_complete),style=MaterialTheme.typography.headlineMedium)
            if(next!=null) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    lessons.filter {it.unit.id==next.unit.id}.forEach {lesson->
                        Surface(color=if(lesson.id in completed) Blue else MaterialTheme.colorScheme.surface,shape=androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                            border=androidx.compose.foundation.BorderStroke(if(lesson.id==next.id) 2.dp else 1.dp,if(lesson.id==next.id) Blue else MaterialTheme.colorScheme.outlineVariant),modifier=Modifier.weight(1f)) {
                            Text(if(lesson.id in completed) "✓" else if(lesson.checkpoint) "◇" else "${lesson.position+1}",Modifier.padding(vertical=8.dp),textAlign=androidx.compose.ui.text.style.TextAlign.Center,color=if(lesson.id in completed) androidx.compose.ui.graphics.Color.White else Blue)
                        }
                    }
                }
                Button(onClick={onStudy(StudySource.Lesson(next.id))},enabled=!busy,modifier=Modifier.fillMaxWidth().heightIn(min=54.dp)) {Text(appString(R.string.start_course_lesson, displayLanguage))}
            } else Text(appString(R.string.ui_the_lessons_are_still_available_for_review),color=Teal)
        }
    }
    OutlinedButton(onClick={onStudy(StudySource.Review)},enabled=!busy,modifier=Modifier.fillMaxWidth()) { Text(appString(R.string.review_course_lesson, displayLanguage)) }
    Text(appString(R.string.course_stages, lessons.count { it.id in completed }, lessons.size, level),fontWeight=FontWeight.Bold)
    val ids=course.units.filter {it.courseId==state.courseId}.flatMap {it.items}.map { it.id }.toSet()
    val progress=state.progress.filter { it.questionId in ids }
    val seen=progress.sumOf { it.seen-it.declaredSeen }
    Text(appString(R.string.course_progress, progress.count { it.seen > 0 }, if (seen > 0) "${progress.sumOf { it.correct-it.declaredCorrect }*100/seen}%" else "—"),color=Muted)
    Text(appString(R.string.course_due, progress.count { it.due?.let { d -> d <= LocalDate.now().toString() } == true }),color=Muted)
    EnglishCoursePicker(state,busy,onEnglishCourse)
    Text(appString(R.string.ui_acclivitas_shows_your_course_progress_it_does),color=Muted)
    course.units.filter { it.level==level && it.courseId==state.courseId }.forEachIndexed { index,unit ->
        Panel {
            val current=next?.unit?.id==unit.id
            Surface(onClick={sounds?.play(UiSound.CLICK);expandedUnit=if(expandedUnit==unit.id) null else unit.id},
                color=if(current) BlueSoft else MaterialTheme.colorScheme.surface,shape=MaterialTheme.shapes.medium,modifier=Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Eyebrow(appString(R.string.course_unit_number, level, index + 1),if(current) Blue else Muted)
                    Text(unit.title,style=MaterialTheme.typography.titleLarge,color=if(current) Blue else Ink)
                    if(current) Text(appString(R.string.ui_your_current_unit),color=Blue)
                    Text(if(expandedUnit==unit.id) appString(R.string.ui_collapse_unit) else appString(R.string.ui_expand_unit),color=Blue)
                }
            }
            if(expandedUnit==unit.id) {
            Text(unit.description)
            if(unit.structured) {
                Text(appString(R.string.course_unit_goal, unit.objective),fontWeight=FontWeight.Bold)
                if(unit.editorialStatus!=null) Text(appString(R.string.ui_original_content_awaiting_pedagogical_review),color=Muted)
                var showSources by rememberSaveable(unit.id) {mutableStateOf(false)}
                TextButton(onClick={showSources=!showSources}) {Text(appString(R.string.ui_references_and_learning_criteria))}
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
                        Text(if(lesson.checkpoint) appString(R.string.ui_unit_review) else appString(R.string.ui_one_conversation_at_a_time),color=Muted,fontSize=10.sp,letterSpacing=1.sp)
                        Text("${lessonTitle(lesson)} · ${when {reviewing->appString(R.string.ui_in_review);done->appString(R.string.ui_complete_review);!unlocked->appString(R.string.ui_locked);started->appString(R.string.ui_continue);lesson.id==next?.id->appString(R.string.ui_next_activity);else->appString(R.string.ui_available)}}",style=MaterialTheme.typography.titleMedium)
                        if(lesson.id==next?.id) Button(onClick={onStudy(StudySource.Lesson(lesson.id))},enabled=!busy && unlocked,modifier=Modifier.fillMaxWidth()) {Text(appString(R.string.ui_continue))}
                        else OutlinedButton(onClick={onStudy(StudySource.Lesson(lesson.id))},enabled=!busy && unlocked,modifier=Modifier.fillMaxWidth()) {Text(if(done) appString(R.string.ui_review_lesson) else if(unlocked) appString(R.string.ui_start) else appString(R.string.ui_after_the_previous_stage))}
                    }
                }

            }
            course.applications.firstOrNull {it.unitId==unit.id}?.let { task ->
                OutlinedButton(onClick={onApplication(task.id)},enabled=!busy && "${unit.id}:4" in completed,modifier=Modifier.fillMaxWidth()) {Text(appString(R.string.ui_apply_what_i_learned_no_bonus))}
                Text(appString(R.string.ui_optional_open_ended_practice_after_the_checkpoint),color=Muted)
            }
            }
        }
    }
    val history=state.attempts.filter { it.completedAt!=null && it.courseId==state.courseId }
    if(history.isNotEmpty()) Panel {
        Text(appString(R.string.ui_study_history),style=MaterialTheme.typography.titleLarge)
        history.forEach { attempt ->
            TextButton(onClick={onHistory(attempt.id)},modifier=Modifier.fillMaxWidth()) {
                Text("${attempt.correct}/${attempt.questionIds.size} • ${studyDate(attempt.createdAt)} • ${appString(R.string.course_review_history)}${if(attempt.evaluation=="SELF") " · declaração pessoal" else ""}")
            }
        }
    }
    state.applications.filter {it.courseId==state.courseId}.forEach { record ->
        TextButton(onClick={onProduction(record.id)}) {Text(appString(R.string.study_application_history, ApplicationTask.read(record.taskJson).title, appString(if (record.completedAt == null) R.string.study_draft else R.string.study_self_assessment)))}
    }
}

@Composable internal fun StudyChooser(state: StudySnapshot, course: CourseBank, busy: Boolean, onStudy: (StudySource)->Unit,
    onDecks: ()->Unit) = Page {
    Liva(LivaExpression.GUIDE,eventKey="study-chooser")
    Eyebrow(appString(R.string.ui_choose_an_activity),Blue)
    Text(appString(R.string.ui_how_would_you_like_nto_study_now),style=MaterialTheme.typography.headlineLarge)
    Text(appString(R.string.ui_all_activities_share_the_six_bonus_limit),color=Muted)
    val next=course.next(state.courseState.level,state.completions.map { it.lessonId }.toSet(),state.language,state.courseId)
    if(next!=null) Button(onClick={onStudy(StudySource.Lesson(next.id))},enabled=!busy,modifier=Modifier.fillMaxWidth()) { Text(appString(R.string.ui_continue_the_course)) }
    OutlinedButton(onClick={onStudy(StudySource.Review)},enabled=!busy,modifier=Modifier.fillMaxWidth()) { Text(appString(R.string.ui_review)) }
    Text(appString(R.string.ui_study_a_deck),style=MaterialTheme.typography.titleLarge)
    state.decks.forEach { deck ->
        OutlinedButton(onClick={onStudy(StudySource.Deck(deck.id))},enabled=!busy,modifier=Modifier.fillMaxWidth()) { Text(deck.name) }
    }
    TextButton(onClick=onDecks) { Text(appString(R.string.ui_my_decks_import_or_search)) }
    Text(appString(R.string.ui_you_can_study_decks_with_fewer_than),color=Muted)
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
                BrandLine(if(attempt.source=="LESSON" && attempt.sourceId?.endsWith(":4")==true && attempt.correct>=4) appString(R.string.label_unit_complete) else appString(R.string.label_session_complete))
                Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center) {
                    Liva(when {focusActive->LivaExpression.FOCUS;attempt.correct<4->LivaExpression.THINK;else->LivaExpression.CELEBRATE},Modifier.size(150.dp),eventKey="result:${attempt.id}")
                }
                Text(if(attempt.correct>=4) appString(R.string.ui_you_took_nanother_step) else appString(R.string.ui_every_attempt_nhelps_you_learn),style=MaterialTheme.typography.displaySmall,color=Color.White)
            }
        }) {
            Text(appString(R.string.study_score, attempt.correct, items.size),fontSize=48.sp,fontWeight=FontWeight.Bold)
            if(attempt.evaluation=="SELF") Text(appString(R.string.ui_self_reported_results_self_assessment),color=Teal)
            Panel {
                Text(if(attempt.grantedMs>0) if(attempt.profile=="DEMO") "+${attempt.grantedMs/1000} segundos conquistados" else "+${attempt.grantedMs/60000} minutos conquistados" else
                    "Sem bônus: ${attempt.bonusReason?.let { appNotice(it) } ?: "esta sessão não liberou tempo; sessões antigas podem não registrar o motivo detalhado."}",fontWeight=FontWeight.Bold)
                Text(if(focusActive) appString(R.string.label_focus_hours_continue_the_minutes_you_earned) else appString(R.string.label_course_progress_is_independent_of_your_time),color=Muted)
            }
            attempt.returnMessage?.let { Panel { Text(appNotice(it),color=Blue) } }
            if(attempt.originPackage!=null && !attempt.returnHandled) Button(onClick=onConclude,enabled=!busy) { Text(appString(R.string.ui_finish_and_check_access)) }
            Button(onClick=onDone,modifier=Modifier.fillMaxWidth()) { Text(appString(R.string.ui_back_to_my_time_balance)) }
            OutlinedButton(onClick=onRetry,enabled=!busy) { Text(appString(R.string.ui_start_another_lesson_145)) }
            OutlinedButton(onClick={showDetails=!showDetails},modifier=Modifier.fillMaxWidth()) {Text(if(showDetails) appString(R.string.ui_hide_answers_and_explanations) else appString(R.string.ui_show_answers_and_explanations))}
            if(showDetails) {
            items.forEachIndexed { i,item -> Panel {
                Text(item.prompt,fontWeight=FontWeight.Bold)
                val response=responses.optJSONObject(i)
                Text(appString(R.string.study_your_answer, response?.let { responseLabel(it.optString("type"), it.optString("value"), item) }.orEmpty()))
                Text(appString(R.string.study_answer_reference, item.reference))
                if(!item.helpPt.isNullOrBlank()) Text(if(item.id in attempt.helpedItemIds) appString(R.string.ui_answered_with_help_in_portuguese) else appString(R.string.ui_answered_without_help_in_portuguese),color=Muted)
                LocalMedia(item.media)
                Text(item.explanation,color=Muted)
                response?.optString("modelExplanation")?.takeIf { it.isNotBlank() }?.let {
                    Text(appString(R.string.ui_on_device_feedback) + it)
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
    LessonLayout(label="${(item.language ?: attempt.language)?.let {studyLanguageName(it)} ?: appString(R.string.study_deck)} · ${item.topic}",
        index=index,total=items.size,answered=attempt.answers.size,onExit=onDone,footer={
            if(response!=null) {
                StudyFeedback(positive,
                    if(item.kind==ExerciseKind.FLASHCARD) {if(positive) appString(R.string.label_you_reported_remembering_this) else appString(R.string.label_you_reported_forgetting_this)}
                    else if(positive && response.optString("modelVerdict") == "equivalente") appString(R.string.label_equivalent)
                    else if(positive) appString(R.string.label_correct) else appString(R.string.label_incorrect),
                    appString(R.string.study_answer_reference, item.reference),item.explanation,"${attempt.id}:$index:feedback:${pose.name}") {
                    if (response.optString("correctionSource") == "cascade_preview") {
                        val preview = if (response.optString("modelVerdict") == "equivalente") appString(R.string.label_equivalent) else appString(R.string.label_incorrect)
                        Text(appString(R.string.study_cascade_preview, preview))
                    }
                    response.optString("modelExplanation").takeIf { it.isNotBlank() }?.let {
                        Text(appString(R.string.ui_on_device_feedback) + it)
                    }
                    if (response.optString("correctionSource") == "rules_fallback") {
                        Text(appString(R.string.ui_additional_feedback_was_unavailable_the_exercise_was))
                    }
                    LocalMedia(item.media.filter {it.side=="back"})
                    if(index==items.lastIndex) Text(appString(R.string.ui_final_explanation_read_before_finishing),fontWeight=FontWeight.SemiBold)
                }
            }
            if (busy && response == null && item.semanticCorrection) Text(appString(R.string.ui_checking_your_answer))
            if(item.kind!=ExerciseKind.FLASHCARD || response!=null) Button(onClick={
                if(response==null) onAnswer(item.id,if(choices) StudyAnswer.Choice(selected)
                    else if(speech) StudyAnswer.Spoken(text) else StudyAnswer.Text(text))
                else if(index==items.lastIndex) {result=true;if(attempt.originPackage!=null) onConclude()}
                else index++
            },sound=if(response!=null) UiSound.ADVANCE else UiSound.CLICK,enabled=!busy && (response!=null || if(choices) selected>=0 else if(item.kind==ExerciseKind.SPEAK) speech && text.isNotBlank() else text.isNotBlank()),modifier=Modifier.fillMaxWidth().heightIn(min=54.dp)) {
                Text(if(busy) appString(R.string.ui_saving) else if(response==null) appString(R.string.ui_check_answer) else if(index==items.lastIndex) {if(attempt.originPackage!=null) appString(R.string.ui_finish) else appString(R.string.ui_see_results)} else appString(R.string.ui_next_question))
            }
        }) {
        Column(Modifier.fillMaxWidth().background(BrandBlue).padding(horizontal=22.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Text(when(item.kind) {ExerciseKind.CHOICE->appString(R.string.ui_read_and_choose);ExerciseKind.LISTEN->appString(R.string.ui_listen_and_choose);ExerciseKind.GAP->appString(R.string.ui_fill_in_the_blank);ExerciseKind.TEXT->appString(R.string.ui_write);ExerciseKind.SPEAK->appString(R.string.ui_speak);ExerciseKind.FLASHCARD->appString(R.string.ui_recall_your_words)},color=Color.White,fontSize=11.sp,letterSpacing=1.sp,fontWeight=FontWeight.Bold)
            val lines=item.prompt.lines()
            val split=item.comprehension && item.kind in setOf(ExerciseKind.CHOICE,ExerciseKind.TEXT) && lines.size>=3
            Text(if(split) lines.last() else when(item.kind) {ExerciseKind.GAP->appString(R.string.ui_complete_the_conversation);ExerciseKind.LISTEN->appString(R.string.ui_listen_and_find_the_answer);ExerciseKind.SPEAK->appString(R.string.ui_say_it_aloud);ExerciseKind.FLASHCARD->appString(R.string.ui_what_do_you_remember);else->appString(R.string.ui_a_conversation_begins)},style=MaterialTheme.typography.headlineLarge,color=Color.White)
            item.context?.let {Text(it,color=Color.White.copy(alpha=.9f),style=MaterialTheme.typography.bodySmall)}
            if(split) Text(lines.first(),color=Color.White.copy(alpha=.9f),style=MaterialTheme.typography.bodySmall)
            ConversationPrompt(if(split) lines.drop(1).dropLast(1).joinToString("\n") else item.prompt,pose,"${attempt.id}:$index:${pose.name}:$voiceEvent")
        }
        AnswerSurface {
        Text(if(attempt.rewardEligible) appString(R.string.ui_get_four_answers_right_to_earn_time) else appString(R.string.ui_free_practice_no_bonus_for_this_session),color=Muted,style=MaterialTheme.typography.bodySmall)
        if(!item.helpPt.isNullOrBlank()) {
            val helped=item.id in attempt.helpedItemIds
            if(helped) Text(item.helpPt.orEmpty(),color=Muted)
            else if(response==null) TextButton(onClick={onHelp?.invoke(item.id)},enabled=!busy && onHelp!=null) {Text(appString(R.string.ui_help_in_portuguese))}
            if(response!=null) Text(if(helped) appString(R.string.ui_answered_with_help_in_portuguese) else appString(R.string.ui_answered_without_help_in_portuguese),color=Muted)
        }
        LocalMedia(item.media.filter { it.side=="front" })
        if(item.kind in setOf(ExerciseKind.LISTEN,ExerciseKind.SPEAK)) {
            val offered=if(item.kind==ExerciseKind.LISTEN) settings.offerListening else settings.offerSpeaking
            if(offered) LocalVoice(item.speakText ?: item.reference,item.kind==ExerciseKind.SPEAK && response==null,
                onTranscript={ text=it;speech=true },onFallback={speech=false;onReplaceSpeech?.invoke(item.id)},onAvailability={listeningReady=it},
                language=item.language ?: attempt.language ?: "en",localeTag=item.locale,
                onState={if(it==VoiceState.UNAVAILABLE && item.kind==ExerciseKind.LISTEN && response==null && !busy) onReplaceListening?.invoke(item.id);if(voiceState!=it) {voiceState=it;voiceEvent++};if(it==VoiceState.UNAVAILABLE && item.kind==ExerciseKind.SPEAK && response==null && !busy) onReplaceSpeech?.invoke(item.id)})
            else {
                Text(appString(R.string.ui_written_activity_based_on_your_preference),color=Muted)
                Text(item.reference)
            }
        }
        when(item.kind) {
            ExerciseKind.CHOICE,ExerciseKind.LISTEN -> if(!choices && response==null) {
                if(item.comprehension || item.language=="es") {
                    Text(appString(R.string.ui_preparing_listening_activity),color=Muted)
                    TextButton(onClick={onReplaceListening?.invoke(item.id)},enabled=!busy && onReplaceListening!=null) {Text(appString(R.string.ui_use_written_version))}
                } else {
                    Text(appString(R.string.ui_written_alternative_translate_the_reference_into_portuguese),color=Muted)
                    OutlinedTextField(value=text,onValueChange={text=it.take(10_000)},label={Text(appString(R.string.ui_your_translation))},modifier=Modifier.fillMaxWidth(),enabled=!busy)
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
                    Text(appString(R.string.ui_the_result_will_be_saved_as_your),color=Muted)
                } else Button(onClick={revealed=true},enabled=!busy) { Text(appString(R.string.ui_reveal_the_back)) }
                if(response==null && revealed) Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick={onAnswer(item.id,StudyAnswer.SelfRating(false))},enabled=!busy) { Text(appString(R.string.ui_i_didn_t_remember)) }
                    Button(onClick={onAnswer(item.id,StudyAnswer.SelfRating(true))},enabled=!busy) { Text(appString(R.string.ui_i_remembered)) }
                }
            }
            else -> if(response==null) {
                if(item.kind==ExerciseKind.GAP) {
                    val bank=Regex("""(?:Banco:|Word bank:)\s*([^\n]+)""").find(item.prompt)?.groupValues?.get(1)?.split(" · ").orEmpty()
                    FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        bank.forEach {word->AssistChip(onClick={text=word.trim();speech=false},enabled=!busy,label={Text(word.trim())})}
                    }
                }
                if(item.kind!=ExerciseKind.SPEAK || speech) OutlinedTextField(value=text,onValueChange={text=it.take(10_000);speech=false},label={Text(if(speech) appString(R.string.ui_recognized_phrase_review_before_confirming) else appString(R.string.ui_your_answer))},modifier=Modifier.fillMaxWidth(),enabled=!busy,readOnly=item.kind==ExerciseKind.SPEAK)
                if(item.kind==ExerciseKind.SPEAK) {
                    Text(appString(R.string.ui_record_the_phrase_and_review_the_transcription),color=Muted)
                    OutlinedButton(onClick={onReplaceSpeech?.invoke(item.id)},enabled=!busy && onReplaceSpeech!=null) {Text(appString(R.string.ui_i_can_t_speak_now_switch_activity))}
                }
            }
        }
        TextButton(onClick=onDone) {Text(appString(R.string.ui_continue_later))}
        }
    }
}

@Composable private fun responseLabel(type: String,value: String,item: StudyItem) = when(type) {
    "choice" -> item.options.getOrNull(value.toIntOrNull() ?: -1).orEmpty()
    "self" -> if(value=="true") appString(R.string.label_remembered_self_reported) else appString(R.string.label_forgot_self_reported)
    else -> value
}
