package br.com.pausa.ui

import br.com.pausa.R

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.pausa.data.*
import br.com.pausa.core.StudyLanguage
import br.com.pausa.core.StudyCourse

@Composable internal fun WelcomeScreen(state: StudySnapshot,busy:Boolean,onLevel:(String)->Unit,onStudy:()->Unit,onControl:()->Unit,onLanguage:(String)->Unit = {},onEnglishCourse:(String)->Unit = {}) = ConversationPage(hero={
    Column(Modifier.fillMaxWidth().background(BrandBlue).padding(22.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
        BrandLine()
        ConversationArt(state.language,welcome=true,eventKey="welcome")
        Text(appString(R.string.ui_take_a_break_nmake_a_fresh_start),fontFamily=DisplayFont,fontSize=40.sp,lineHeight=42.sp,fontWeight=FontWeight.Bold,color=Color.White)
        Text(appString(R.string.ui_learn_brazilian_portuguese_or_spanish_nmake_time),color=Color.White.copy(alpha=.9f))
    }
}) {
    MainLanguagePicker(!busy)
    Eyebrow(appString(R.string.ui_where_would_you_like_to_start),Blue)
    CourseLanguages(state.language,busy,onLanguage)
    Button(onClick=onStudy,enabled=!busy,modifier=Modifier.fillMaxWidth().heightIn(min=54.dp)) {Text(appString(R.string.ui_start_studying_without_monitoring))}
    Text(appString(R.string.ui_learn_at_your_own_pace_without_an),color=Muted)
    Text(appString(R.string.ui_you_can_change_levels_later_and_keep),color=Muted)
    LevelPicker(state.courseState.level,busy,onLevel,state.language,state.courseId)
    EnglishCoursePicker(state,busy,onEnglishCourse)
    OutlinedButton(onClick=onControl,enabled=!busy,modifier=Modifier.fillMaxWidth()) {Text(appString(R.string.ui_choose_apps_and_set_up_limits))}
    Text(appString(R.string.ui_accessibility_access_is_optional_and_requires_your),color=Muted)
}

@Composable internal fun LevelPicker(level:String,busy:Boolean,onLevel:(String)->Unit,language:String="en",courseId:String=StudyCourse.selected(language),compact:Boolean=false) {
    FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        StudyCourse.from(courseId).levels.forEach { value ->
            val label = appString(R.string.course_start_level, value)
            FilterChip(selected=level==value,onClick={onLevel(value)},enabled=!busy,label={Text(if(compact) value else label)},modifier=Modifier.semantics {contentDescription=label})
        }
    }
}

@Composable internal fun ProfileScreen(page:String,state:StudySnapshot,course:CourseBank,busy:Boolean,onPage:(String)->Unit,
    onIdentity:(String,String)->Unit,onPreferences:(String,Boolean,Boolean,Boolean)->Unit,onLevel:(String)->Unit,
    onExperience:(String,Boolean)->Unit,onClear:()->Unit,onAttempt:(String)->Unit,
    onLanguage:(String)->Unit = {},onProduction:(String)->Unit = {},onEnglishCourse:(String)->Unit = {}) = Page {
    val settings=state.settings
    val stats=remember(state.attempts,state.completions,java.time.LocalDate.now()) {practiceStats(state.attempts,state.completions)}
    if(page!="profile") TextButton(onClick={onPage("profile")}) {Text(appString(R.string.ui_back_to_profile))}
    when(page) {
        "identity" -> {
            Text(appString(R.string.ui_make_it_yours),style=MaterialTheme.typography.headlineLarge)
            Text(appString(R.string.ui_your_name_and_avatar_stay_on_this),color=Muted)
            var name by rememberSaveable(settings.displayName) {mutableStateOf(settings.displayName)}
            var avatar by rememberSaveable(settings.avatar) {mutableStateOf(settings.avatar)}
            val names=listOf("wave" to appString(R.string.ui_welcoming),"think" to appString(R.string.ui_thoughtful),"celebrate" to appString(R.string.ui_celebrating))
            names.forEach { (value,label) ->
                Surface(onClick={avatar=value},shape=MaterialTheme.shapes.medium,color=if(avatar==value) BlueSoft else MaterialTheme.colorScheme.surface,
                    border=BorderStroke(if(avatar==value) 2.dp else 1.dp,if(avatar==value) Blue else MaterialTheme.colorScheme.outline),
                    modifier=Modifier.fillMaxWidth(),enabled=!busy) {
                    Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                        Liva(avatarPose(value),Modifier.size(64.dp),animate=false)
                        RadioButton(selected=avatar==value,onClick=null)
                        Text(label)
                    }
                }
            }
            OutlinedTextField(value=name,onValueChange={name=it.take(40)},enabled=!busy,label={Text(appString(R.string.ui_your_name_on_this_device))},
                supportingText={Text(appString(R.string.ui_optional_up_to_40_characters))},modifier=Modifier.fillMaxWidth())
            Button(onClick={onIdentity(name,avatar)},enabled=!busy,modifier=Modifier.fillMaxWidth()) {Text(appString(R.string.ui_save_profile))}
        }
        "goals", "preferences" -> {
            var goal by rememberSaveable(settings.goal) {mutableStateOf(settings.goal)}
            var reduced by rememberSaveable(settings.reduceMotion) {mutableStateOf(settings.reduceMotion)}
            var listening by rememberSaveable(settings.offerListening) {mutableStateOf(settings.offerListening)}
            var speaking by rememberSaveable(settings.offerSpeaking) {mutableStateOf(settings.offerSpeaking)}
            Text(if(page=="goals") appString(R.string.ui_set_a_goal_that_fits_your_day) else appString(R.string.ui_learn_your_way),style=MaterialTheme.typography.headlineLarge)
            if(page=="goals") {
                listOf("DAILY" to appString(R.string.ui_one_session_a_day),"REVIEW_WEEK" to appString(R.string.ui_review_three_days_a_week),"UNIT_WEEK" to appString(R.string.ui_complete_one_unit_a_week)).forEach { (value,label) ->
                    Row(Modifier.fillMaxWidth().selectable(goal==value,enabled=!busy,role=Role.RadioButton,onClick={goal=value}).padding(12.dp),
                        verticalAlignment=Alignment.CenterVertically) {
                        RadioButton(selected=goal==value,onClick=null);Text(label,Modifier.padding(start=8.dp))
                    }
                }
                Text(appString(R.string.ui_a_session_counts_when_you_complete_five),color=Muted)
            } else {
                MainLanguagePicker(!busy)
                Text(appString(R.string.ui_course_level),style=MaterialTheme.typography.titleLarge)
                LanguagePicker(state.language,busy,onLanguage)
        EnglishCoursePicker(state,busy,onEnglishCourse)
        LevelPicker(state.courseState.level,busy,onLevel,state.language,state.courseId)
                PreferenceToggle(appString(R.string.ui_offer_listening_activities),listening,!busy) {listening=it}
                PreferenceToggle(appString(R.string.ui_offer_speaking_activities_with_transcription),speaking,!busy) {speaking=it}
                PreferenceToggle(appString(R.string.ui_reduce_animations_in_the_app),reduced,!busy) {reduced=it}
                Text(appString(R.string.ui_without_a_microphone_speaking_activities_become_fill),color=Muted)
                Text(appString(R.string.ui_the_app_respects_android_animation_settings_expressions),color=Muted)
            }
            Button(onClick={onPreferences(goal,reduced,listening,speaking)},enabled=!busy,modifier=Modifier.fillMaxWidth()) {Text(if(page=="goals") appString(R.string.ui_save_goal) else appString(R.string.ui_save_preferences))}
        }
        "appearance" -> {
            var theme by rememberSaveable(settings.themeMode) {mutableStateOf(settings.themeMode)}
            var sounds by rememberSaveable(settings.soundEffects) {mutableStateOf(settings.soundEffects)}
            Text(appString(R.string.ui_appearance_and_sounds),style=MaterialTheme.typography.headlineLarge)
            Text(appString(R.string.ui_choose_what_feels_comfortable_to_you),color=Muted)
            listOf("SYSTEM" to appString(R.string.ui_use_system_theme),"LIGHT" to appString(R.string.ui_light_mode),"DARK" to appString(R.string.ui_dark_mode)).forEach {(value,label)->
                Row(Modifier.fillMaxWidth().selectable(theme==value,enabled=!busy,role=Role.RadioButton,onClick={theme=value}).padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                    RadioButton(selected=theme==value,onClick=null);Text(label,Modifier.padding(start=8.dp))
                }
            }
            PreferenceToggle("Efeitos sonoros",sounds,!busy) {sounds=it}
            Text(appString(R.string.label_brief_sounds_mark_taps_progress_and_results),color=Muted)
            Button(onClick={onExperience(theme,sounds)},enabled=!busy,modifier=Modifier.fillMaxWidth()) {Text(appString(R.string.ui_save_appearance_and_sounds))}
        }
        "privacy" -> {
            Text(appString(R.string.ui_your_study_data_stays_with_you),style=MaterialTheme.typography.headlineLarge)
            Panel {
                Text(appString(R.string.ui_offline_and_account_free),style=MaterialTheme.typography.titleLarge)
                Text(appString(R.string.ui_courses_reviews_decks_and_preferences_are_stored))
                Text(appString(R.string.ui_accessibility_access_detects_app_switches_and_does))
                Text(appString(R.string.ui_listening_uses_an_on_device_voice_recording))
                Text(appString(R.string.ui_searching_for_and_downloading_decks_uses_ankiweb))
            }
            OutlinedButton(onClick={onPage("wizard")},modifier=Modifier.fillMaxWidth()) {Text(appString(R.string.ui_view_accessibility_setup))}
            TextButton(onClick=onClear,enabled=!busy) {Text(appString(R.string.ui_delete_my_local_data),color=ErrorInk)}
        }
        "history" -> {
            Text(appString(R.string.ui_return_to_what_you_have_learned),style=MaterialTheme.typography.headlineLarge)
            ModeLabel(state)
            Panel {
                Text(appString(R.string.profile_verified_answers, stats.verifiedCorrect, stats.verifiedTotal),fontWeight=FontWeight.Bold)
                Text(appString(R.string.profile_declared_answers, stats.declaredRemembered, stats.declaredTotal),color=Muted)
                Text(appString(R.string.label_verified_and_self_reported_results_are_tracked),color=Muted)
            }
            val completed=state.attempts.filter {it.completedAt!=null}
            if(completed.isEmpty()) EmptyMessage(appString(R.string.label_your_history_starts_with_your_first_session),appString(R.string.label_answers_and_explanations_from_completed_sessions_appear))
            completed.forEach { attempt -> Panel {
                Text("${attempt.courseId?.let {studyCourseName(it) + " · "}.orEmpty()}${attempt.language?.let {studyLanguageName(it)} ?: appString(R.string.study_deck)} · " + (course.lesson(attempt.sourceId.orEmpty())?.let {"${it.unit.title} · ${lessonTitle(it)}"} ?: if(attempt.source=="DECK") appString(R.string.label_deck_study) else "Revisão de ${attempt.language?.let {studyLanguageName(it).lowercase()} ?: "idioma"}"),style=MaterialTheme.typography.titleMedium)
                Text(studyDate(attempt.createdAt),color=Muted)
                Text("${attempt.correct}/${attempt.questionIds.size} · ${if(attempt.evaluation=="SELF") appString(R.string.study_self_reported) else appString(R.string.study_verified)}")
                Text(if(attempt.grantedMs>0) "+${formatTime(attempt.grantedMs)} conquistados" else attempt.bonusReason?.let { appNotice(it) } ?: appString(R.string.ui_no_bonus_for_this_session),color=Muted)
                TextButton(onClick={onAttempt(attempt.id)}) {Text(appString(R.string.ui_review_answers_and_explanations))}
            } }
            state.applications.forEach { record ->
                TextButton(onClick={onProduction(record.id)}) {Text("${studyLanguageName(record.language)} · ${studyCourseName(record.courseId)} · Produção · ${ApplicationTask.read(record.taskJson).title} · autoavaliação")}
            }
        }
        else -> {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Liva(avatarPose(settings.avatar),Modifier.size(82.dp),animate=false)
                Column(Modifier.weight(1f)) {
                    Eyebrow(appString(R.string.label_your_space),Blue)
                    Text(settings.displayName.ifBlank {appString(R.string.label_your_profile)},style=MaterialTheme.typography.headlineLarge)
                    Text(appString(R.string.profile_this_device),color=Muted)
                }
            }
            OutlinedButton(onClick={onPage("identity")},modifier=Modifier.fillMaxWidth()) {Text(appString(R.string.profile_customize))}
            ModeLabel(state)
            Panel {
                Text(appString(R.string.home_practice_days, stats.daysThisWeek),style=MaterialTheme.typography.titleMedium)
                Text(appString(R.string.profile_units_complete, state.completions.count { course.lesson(it.lessonId)?.checkpoint == true }))
                Text(appString(R.string.profile_time_today, formatTime(stats.earnedTodayMs)))
            }
            Panel {
                Eyebrow(appString(R.string.label_your_goal),Blue)
                Text(when(settings.goal) {"REVIEW_WEEK" -> appString(R.string.profile_goal_review, stats.reviewDaysThisWeek); "UNIT_WEEK" -> appString(R.string.profile_goal_units, stats.unitsThisWeek);else -> appString(R.string.profile_goal_sessions, stats.sessionsToday)},style=MaterialTheme.typography.titleLarge)
                TextButton(onClick={onPage("goals")}) {Text(appString(R.string.profile_adjust_goal))}
            }
            ProfileLink(appString(R.string.label_learning_preferences),appString(R.string.label_language_level_listening_speaking_and_motion)) {onPage("preferences")}
            ProfileLink(appString(R.string.ui_history_and_explanations),appString(R.string.profile_verified_and_declared)) {onPage("history")}
            ProfileLink(appString(R.string.ui_appearance_and_sounds),appString(R.string.label_light_dark_or_system_theme)) {onPage("appearance")}
            Eyebrow(appString(R.string.label_time_limits),Blue)
            ProfileLink(appString(R.string.label_modes_and_schedules),appString(R.string.label_normal_and_demo_are_time_modes)) {onPage("settings")}
            Eyebrow(appString(R.string.label_your_data),Blue)
            ProfileLink(appString(R.string.profile_privacy),appString(R.string.label_local_storage_and_permissions)) {onPage("privacy")}
            Text(appString(R.string.label_learn_at_your_own_pace),color=Muted)
        }
    }
}

@Composable private fun PreferenceToggle(label:String,checked:Boolean,enabled:Boolean,onChange:(Boolean)->Unit) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        Text(label,Modifier.weight(1f));Switch(checked=checked,onCheckedChange=onChange,enabled=enabled,modifier=Modifier.semantics {contentDescription=label})
    }
}
@Composable internal fun ProfileLink(title:String,description:String,onClick:()->Unit) {
    Surface(onClick=onClick,shape=MaterialTheme.shapes.medium,color=MaterialTheme.colorScheme.surface,modifier=Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {Text(title,style=MaterialTheme.typography.titleMedium);Text(description,color=Muted)}
    }
}
@Composable internal fun EmptyMessage(title:String,description:String) {
    Liva(LivaExpression.WAVE,eventKey="empty:$title")
    Text(title,style=MaterialTheme.typography.titleLarge);Text(description,color=Muted)
}
@Composable internal fun ModeLabel(state:StudySnapshot) {Text(appString(R.string.profile_mode_label, if (state.current.profile=="DEMO") appString(R.string.ui_demo) else "Normal"),color=Muted,style=MaterialTheme.typography.bodySmall)}
private fun avatarPose(avatar:String)=when(avatar) {"think"->LivaExpression.THINK;"celebrate"->LivaExpression.CELEBRATE;else->LivaExpression.WAVE}

@Composable internal fun LanguagePicker(language:String,busy:Boolean,onLanguage:(String)->Unit) {
    Text(appString(R.string.profile_study_language),style=MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        listOf(StudyLanguage.from(LocalMainLanguage.current.pairedCourseLanguage), StudyLanguage.SPANISH).forEach { value ->
            FilterChip(selected=language==value.code,onClick={onLanguage(value.code)},enabled=!busy,label={Text(studyLanguageName(value.code))})
        }
    }
}

@Composable internal fun EnglishCoursePicker(state:StudySnapshot,busy:Boolean,onCourse:(String)->Unit) {
    if(state.language=="en") {
        Column {
            StudyCourse.entries.filter {it.language=="en"}.forEach {course ->
                FilterChip(selected=state.courseId==course.id,onClick={onCourse(course.id)},enabled=!busy,label={Text(studyCourseName(course.id))})
            }
        }
    }
}
