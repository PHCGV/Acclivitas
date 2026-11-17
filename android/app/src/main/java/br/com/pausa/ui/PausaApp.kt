package br.com.pausa.ui
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import android.content.Intent
import android.app.TimePickerDialog
import androidx.core.net.toUri
import br.com.pausa.R
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.zIndex
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.pausa.core.*
import br.com.pausa.core.Profile
import br.com.pausa.core.AccessDecision
import br.com.pausa.core.FocusWindow
import br.com.pausa.RestrictionRequest
import java.time.LocalDateTime
import java.time.LocalDate
import kotlinx.coroutines.delay
import br.com.pausa.data.*
import br.com.pausa.monitor.MonitorStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.StateFlow

fun formatTime(ms: Long): String {
    val seconds = (ms.coerceAtLeast(0) + 999) / 1000
    return "%02d:%02d".format(seconds / 60, seconds % 60)
}

@Composable
fun PausaApp(model: PausaViewModel, quizRequests: StateFlow<Int>, restrictionRequests: StateFlow<RestrictionRequest?>) {
    val selection by model.mainLanguageSelection.collectAsStateWithLifecycle()
    val snapshot by model.snapshot.collectAsStateWithLifecycle()
    val systemTag = androidx.compose.ui.platform.LocalConfiguration.current.locales[0].toLanguageTag()
    val requested = br.com.pausa.core.MainLanguage.resolve(selection, systemTag)
    val applied = snapshot?.mainLanguage
    LaunchedEffect(requested, applied) {
        if (applied != null && applied != requested) model.syncMainLanguage(requested)
    }
    LanguageContent(applied ?: requested, selection, model::selectMainLanguage) {
        PausaAppContent(model, quizRequests, restrictionRequests)
    }
}

@Composable
private fun PausaAppContent(model: PausaViewModel, quizRequests: StateFlow<Int>, restrictionRequests: StateFlow<RestrictionRequest?>) {
    val snapshot by model.snapshot.collectAsStateWithLifecycle()
    val course = model.course.localized(LocalMainLanguage.current)
    val monitor by model.monitor.collectAsStateWithLifecycle()
    val apps by model.apps.collectAsStateWithLifecycle()
    val enabled by model.permissionEnabled.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val message by model.message.collectAsStateWithLifecycle()
    val startupError by model.startupError.collectAsStateWithLifecycle()
    val importStatus by model.importStatus.collectAsStateWithLifecycle()
    val deckCards by model.deckCards.collectAsStateWithLifecycle()
    val request by quizRequests.collectAsStateWithLifecycle()
    val restriction by restrictionRequests.collectAsStateWithLifecycle()
    var deckId by rememberSaveable { mutableStateOf<String?>(null) }
    var appsReturn by rememberSaveable { mutableStateOf("settings") }
    var screen by rememberSaveable { mutableStateOf("home") }
    var pendingStudy by rememberSaveable {mutableStateOf<String?>(null)}
    var pendingLanguage by rememberSaveable {mutableStateOf("en")}
    var pendingCourse by rememberSaveable {mutableStateOf(br.com.pausa.core.StudyCourse.ENGLISH.id)}
    var applicationId by rememberSaveable {mutableStateOf<String?>(null)}
    var pendingOrigin by rememberSaveable {mutableStateOf<String?>(null)}
    var attemptId by rememberSaveable { mutableStateOf<String?>(null) }
    var originPackage by rememberSaveable { mutableStateOf<String?>(null) }
    var handledRestriction by rememberSaveable { mutableStateOf<String?>(null) }
    var accessHelp by remember { mutableStateOf(false) }
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { now = LocalDateTime.now(); delay(1000) } }
    var disclosure by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(screen) { snackbar.currentSnackbarData?.dismiss() }

    fun openQuiz(origin:String?=null) {pendingStudy="legacy";pendingOrigin=origin;pendingLanguage="en"}
    fun openStudy(source: StudySource, origin: String? = null) {
        if(origin!=null) {
            val state=snapshot ?: return
            model.startStudy(source,origin,countForBalance=true,
                allowSpeaking=state.settings.offerSpeaking && microphoneGranted(context) && localSpeechAvailable(context),
                onStarted={id->attemptId=id;screen="quiz"},language=state.language,courseId=state.courseId)
            return
        }
        pendingStudy=when(source) {is StudySource.Lesson->"lesson:${source.id}";is StudySource.Deck->"deck:${source.id}";StudySource.Review->"review"}
        pendingOrigin=origin
        pendingLanguage=snapshot?.language ?: "en"
        pendingCourse=snapshot?.courseId ?: br.com.pausa.core.StudyCourse.ENGLISH.id
    }
    fun nextStudy() {
        val state=snapshot ?: return
        val lesson=course.next(state.courseState.level,state.completions.map {it.lessonId}.toSet(),state.language,state.courseId)
        openStudy(lesson?.let {StudySource.Lesson(it.id)} ?: StudySource.Review)
    }
    fun returnHome() { context.startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }

    fun openAccess() {
        if (snapshot?.settings?.disclosureAccepted != true) disclosure = true
        else context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    LaunchedEffect(importStatus.running,importStatus.preview) {
        if(importStatus.running || importStatus.preview!=null) screen="import"
    }
    val localizedMessage = message?.let { appNotice(it) }
    LaunchedEffect(localizedMessage) {
        localizedMessage?.let { snackbar.showSnackbar(it); model.message.value = null }
    }
    LaunchedEffect(restriction, snapshot != null) {
        val pending = restriction
        if (pending != null && snapshot != null && handledRestriction != pending.id) {
            handledRestriction = pending.id
            originPackage = pending.origin
            screen = "restriction"
        }
    }
    LaunchedEffect(request, snapshot != null) { if (request > 0 && snapshot != null) nextStudy() }
    LaunchedEffect(snapshot?.current?.generation) {
        val state = snapshot
        if (attemptId != null && state != null && state.attempts.none {
            it.id == attemptId && (it.completedAt != null || it.generation == state.current.generation)
        }) {
            attemptId = null; screen = "home"
        }
    }
    LaunchedEffect(snapshot?.settings?.onboardingCompleted) {
        if (snapshot?.settings?.onboardingCompleted == false && restriction == null && request == 0 && screen == "home") screen = "onboarding"
    }
    BackHandler(screen !in listOf("home", "learn", "profile", "decks")) {
        when(screen) {
            "restriction" -> returnHome()
            "import" -> if(!busy) { model.cancelImport();screen="decks" }
            "deck", "browser" -> screen="decks"
            "apps" -> screen=appsReturn
            "quiz" -> screen="learn"
            "identity", "preferences", "goals", "privacy", "history", "appearance", "settings" -> screen="profile"
            else -> screen="home"
        }
    }

    AcclivitasTheme(snapshot?.settings?.reduceMotion ?: false,snapshot?.settings?.themeMode ?: "SYSTEM",snapshot?.settings?.soundEffects ?: true) {
        val sounds=LocalUiSounds.current
        val immersive=screen in listOf("onboarding","learn","quiz","restriction") && snapshot!=null
        val darkSurface=MaterialTheme.colorScheme.surface.luminance()<.5f
        SideEffect {
            (context as? android.app.Activity)?.let {activity->
                androidx.core.view.WindowCompat.getInsetsController(activity.window,activity.window.decorView).isAppearanceLightStatusBars=!immersive && !darkSurface
            }
        }
        Scaffold(
            containerColor = if(immersive) BrandBlue else Paper,
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = {
                if(!immersive) FlowRow(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Liva(LivaExpression.IDENTITY, Modifier.size(30.dp), animate = false)
                        Text("Acclivitas", fontFamily = DisplayFont, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                }
            },
            bottomBar = {
                if (screen !in listOf("quiz", "restriction", "import", "browser", "chooser", "onboarding", "application")) NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    listOf("home" to appString(R.string.ui_today), "learn" to appString(R.string.ui_languages), "decks" to appString(R.string.ui_decks), "profile" to appString(R.string.ui_profile)).forEachIndexed { index, (key, label) ->
                        NavigationBarItem(selected = screen == key || (key == "profile" && screen in listOf("settings", "apps", "diagnostics", "preferences", "identity", "goals", "privacy", "history", "appearance")),
                            onClick = { sounds?.play(UiSound.CLICK);originPackage=null;screen = key }, icon = { NavIcon(index) }, label = { Text(label) })
                    }
                } else Spacer(Modifier.fillMaxWidth().windowInsetsBottomHeight(WindowInsets.navigationBars).background(MaterialTheme.colorScheme.surface))
            },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding).imePadding()) {
                val state = snapshot
                when {
                    startupError != null -> Page { Text(appString(R.string.startup_failed)); Text(appString(R.string.ui_your_data_is_still_on_this_device), color = Muted) }
                    state == null -> if(LocalReducedMotion.current) Text(appString(R.string.ui_preparing_your_study_session),Modifier.align(Alignment.Center)) else CircularProgressIndicator(Modifier.align(Alignment.Center))
                    screen == "onboarding" -> WelcomeScreen(state,busy,model::setLevel,
                        {model.completeOnboarding();screen="learn"},{model.completeOnboarding();screen="wizard"},onEnglishCourse=model::setEnglishCourse,onLanguage=model::setLanguage)
                    screen in listOf("profile","identity","preferences","goals","privacy","history","appearance") -> ProfileScreen(
                        screen,state,course,busy,{screen=it},model::saveLocalProfile,model::setPreferences,model::setLevel,model::setExperience,
                        {confirm="clear"},{id->attemptId=id;screen="quiz"},onEnglishCourse=model::setEnglishCourse,onLanguage=model::setLanguage,onProduction={id->applicationId=id;screen="application"})
                    screen == "restriction" -> RestrictionScreen(state, originPackage, now, busy,eventKey=handledRestriction.orEmpty(),
                        onQuiz = { val next=course.next(state.courseState.level,state.completions.map {it.lessonId}.toSet(),state.language,state.courseId);openStudy(next?.let {StudySource.Lesson(it.id)} ?: StudySource.Review,originPackage) },
                        onReview={openStudy(StudySource.Review,originPackage)},onDecks={screen="decks"},onHome = ::returnHome, onSettings = { screen = "settings" })
                    screen == "quiz" -> {
                        val attempt = state.attempts.firstOrNull { it.id == attemptId }
                        if (attempt == null) Page {
                            Text(appString(R.string.ui_this_lesson_ended_or_was_restarted))
                            Button(onClick = { nextStudy() }, enabled = !busy) { Text(appString(R.string.ui_start_another_lesson)) }
                        } else if(attempt.source!="LEGACY") StudyScreen(attempt,busy,
                            onAnswer={id,answer->model.submitAnswer(attempt.id,id,answer)},settings=state.settings,onReplaceSpeech={model.replaceSpeech(attempt.id,it)},onReplaceListening={model.replaceListening(attempt.id,it)},onHelp={model.recordHelp(attempt.id,it)},focusActive=state.focus.window().endsAt(now)!=null,onDone={screen="home"},
                            onConclude={model.concludeQuiz(attempt.id) {context.startActivity(it)}},onRetry={originPackage=attempt.originPackage;screen="chooser"})
                        else QuizScreen(attempt, model.repository.bank, busy,
                            onAnswer = { question, option -> model.answer(attempt.id, question, option) },
                            onRetry = { openQuiz(attempt.originPackage) }, onDone = { screen = "home" },
                            onConclude = { model.concludeQuiz(attempt.id) { context.startActivity(it) } })
                    }
                    screen == "chooser" -> StudyChooser(state,course,busy,{openStudy(it,originPackage)},{screen="decks"})
                    screen == "decks" -> DeckLibrary(state,{model.importFile(it);screen="import"},{screen="browser"},{deckId=it;model.loadDeck(it);screen="deck"})
                    screen == "browser" -> AnkiBrowser {url,ua,cookie->model.downloadDeck(url,ua,cookie);screen="import"}
                    screen == "import" -> ImportScreen(importStatus,busy,model::confirmImport,{model.cancelImport();screen="decks"}, {
                        context.startActivity(Intent(Intent.ACTION_VIEW,"https://ankiweb.net/shared/decks".toUri()))
                    })
                    screen == "deck" -> {
                        val deck=state.decks.firstOrNull {it.id==deckId}
                        if(deck==null) Page {Text(appString(R.string.ui_deck_unavailable_in_this_mode))} else DeckScreen(deck,deckCards,state,busy,
                            {model.setDeckMode(deck.id,it)},{openStudy(StudySource.Deck(deck.id),originPackage)},
                            {card,variants->model.setCardAnswers(deck.id,card,variants)})
                    }
                    screen == "wizard" -> ActivationWizard(state,monitor,enabled,busy,
                        {appsReturn="wizard";model.loadApps();screen="apps"},::openAccess,{accessHelp=true},model::toggleControl,{screen="learn"},model::refresh)
                    screen == "apps" -> AppPicker(state.current, apps, busy, model::toggleApp,model::selectSuggestedApps) { screen = appsReturn }
                    screen == "diagnostics" -> Diagnostics(state, monitor)
                    screen == "settings" -> SettingsScreen(state, monitor, enabled, busy,
                        onProfile = model::switchProfile, onMinutes = model::setMinutes,
                        onAccess = ::openAccess, onApps = { appsReturn="settings";model.loadApps(); screen = "apps" },
                        onToggle = model::toggleControl, onReset = { confirm = "demo" },
                        onClear = { confirm = "clear" }, onDiagnostics = { screen = "diagnostics" },
                        onFocus = model::setFocus, onHelp = { accessHelp = true },onWizard={screen="wizard"},onAppearance={screen="appearance"},onModelImport=model::importLocalModel, hasBundledCorrection=model.hasBundledCorrection)
                    screen == "application" -> {
                        val record=state.applications.firstOrNull {it.id==applicationId}
                        if(record==null) Page {Text(appString(R.string.ui_application_activity_unavailable_in_this_mode));TextButton(onClick={screen="learn"}) {Text(appString(R.string.ui_back_to_the_course))}}
                        else ApplicationScreen(record,busy,state.settings,{response,modality,ratings,complete ->
                            model.saveApplication(record.id,response,modality,ratings,complete) {screen="learn"}
                        },{screen="learn"})
                    }
                    screen == "learn" -> CourseScreen(state,course,busy,model::setLevel,{openStudy(it)}, {id->attemptId=id;screen="quiz"},
                        onEnglishCourse=model::setEnglishCourse,onLanguage=model::setLanguage,
                        onApplication={task->model.startApplication(task) {id->applicationId=id;screen="application"}},
                        onProduction={id->applicationId=id;screen="application"})
                    else -> HomeScreen(state, monitor, enabled, busy, apps, now,
                        onQuiz = { nextStudy() }, onSettings = { screen = "wizard" },
                        onControl={screen="settings"},course=course,onReview={openStudy(StudySource.Review)},onHistory={screen="history"},
                        onApps = { appsReturn="settings";model.loadApps(); screen = "apps" }, onToggle = model::toggleControl)
                }
            }
        }
        pendingStudy?.let { pending -> snapshot?.let {state ->
            SessionStartDialog(pending,state,busy,{pendingStudy=null}) {count,speaking ->
                val origin=pendingOrigin
                pendingStudy=null
                val started:(String)->Unit={id->attemptId=id;screen="quiz"}
                when {
                    pending=="legacy" -> model.startQuiz(origin,count,started)
                    pending.startsWith("lesson:") -> model.startStudy(StudySource.Lesson(pending.removePrefix("lesson:")),origin,count,speaking,started,language=pendingLanguage,courseId=pendingCourse)
                    pending.startsWith("deck:") -> model.startStudy(StudySource.Deck(pending.removePrefix("deck:")),origin,count,speaking,started)
                    else -> model.startStudy(StudySource.Review,origin,count,speaking,started,language=pendingLanguage,courseId=pendingCourse)
                }
            }
        } }
        if (accessHelp) AlertDialog(
            onDismissRequest = { accessHelp = false }, title = { Text(appString(R.string.ui_i_can_t_enable_access)) },
            text = { Text(appString(R.string.label_if_android_shows_restricted_settings_open_acclivitas)) },
            confirmButton = { TextButton(onClick = {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()))
                accessHelp = false
            }) { Text(appString(R.string.ui_acclivitas_app_info)) } },
            dismissButton = { TextButton(onClick = { accessHelp = false }) { Text(appString(R.string.ui_close)) } },
        )
        if (disclosure) AlertDialog(
            onDismissRequest = { disclosure = false },
            title = { Text(appString(R.string.ui_how_acclivitas_uses_this_access)) },
            text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(appString(R.string.label_the_accessibility_service_identifies_the_active_app))
                Text(appString(R.string.label_acclivitas_does_not_request_screen_content_or))
                Text(appString(R.string.label_you_can_pause_limits_in_acclivitas_or))
                Text(appString(R.string.label_continue_to_accept_these_uses_and_open))
            } },
            confirmButton = { TextButton(onClick = {
                model.acceptDisclosure(); disclosure = false
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }, enabled = !busy) { Text(appString(R.string.label_accept_and_open_settings)) } },
            dismissButton = { TextButton(onClick = { disclosure = false }) { Text(appString(R.string.label_not_now)) } },
        )
        confirm?.let { kind -> AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(if (kind == "demo") appString(R.string.label_restart_demo) else "Apagar os dados locais?") },
            text = { Text(if (kind == "demo") appString(R.string.label_this_resets_demo_time_to_60_seconds)
                else appString(R.string.label_this_deletes_selections_balances_and_lessons_in)) },
            confirmButton = { TextButton(onClick = {
                if (kind == "demo") model.resetDemo() else model.clearData()
                if(kind=="clear") {screen="onboarding";originPackage=null}
                attemptId = null; confirm = null
            }) { Text(if (kind == "demo") "Reiniciar" else "Apagar dados") } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text(appString(R.string.ui_cancel)) } },
        ) }
    }
}

@Composable internal fun Page(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp), content = content)
}

@Composable internal fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable internal fun Eyebrow(text: String, color: Color = Muted) {
    Text(text.uppercase(Locale.forLanguageTag(LocalMainLanguage.current.tag)), color = color, fontSize = 14.sp,
        letterSpacing = 1.sp, fontWeight = FontWeight.Bold)
}

@Composable private fun NavIcon(index: Int) {
    val color = LocalContentColor.current
    Canvas(Modifier.size(23.dp)) {
        val w = size.width; val h = size.height; val stroke = Stroke(2.dp.toPx())
        when (index) {
            0 -> { drawCircle(color, radius = w * .4f, style = stroke)
                drawLine(color, Offset(w / 2, h * .24f), Offset(w / 2, h / 2), 2.dp.toPx())
                drawLine(color, Offset(w / 2, h / 2), Offset(w * .7f, h * .6f), 2.dp.toPx()) }
            1 -> { drawRect(color, Offset(w * .12f, h * .15f), Size(w * .76f, h * .7f), style = stroke)
                drawLine(color, Offset(w / 2, h * .15f), Offset(w / 2, h * .85f), 2.dp.toPx()) }
            2 -> { drawRect(color,Offset(w*.1f,h*.28f),Size(w*.7f,h*.62f),style=stroke)
                drawRect(color,Offset(w*.25f,h*.1f),Size(w*.65f,h*.62f),style=stroke) }
            else -> {
                drawCircle(color, w*.17f, Offset(w/2,h*.25f),style=stroke)
                drawArc(color,180f,180f,false,Offset(w*.15f,h*.5f),Size(w*.7f,h*.65f),style=stroke)
            }
        }
    }
}

@Composable private fun HomeScreen(
    state: StudySnapshot, monitor: MonitorStatus, enabled: Boolean, busy: Boolean, apps: List<InstalledApp>,
    now: LocalDateTime, onQuiz: () -> Unit, onSettings: () -> Unit, onApps: () -> Unit, onToggle: () -> Unit,
    onControl: ()->Unit, course: CourseBank, onReview: ()->Unit, onHistory: ()->Unit,
) = Page {
    val row=state.current
    val sounds=LocalUiSounds.current
    val demo=row.profile==Profile.DEMO.name
    val controlSettings = appString(R.string.label_app_limit_settings)
    val focusEnd=state.focus.window().endsAt(now)
    val next=course.next(state.courseState.level,state.completions.map {it.lessonId}.toSet(),state.language,state.courseId)
    val activeIds=course.units.filter {it.courseId==state.courseId}.flatMap {it.items}.map {it.id}.toSet()
    val due=state.progress.count {it.questionId in activeIds && it.due?.let {d->d<=now.toLocalDate().toString()}==true}
    val stats=practiceStats(state.attempts,state.completions,now.toLocalDate())
    Text(state.settings.displayName.takeIf {it.isNotBlank()}?.let {appString(R.string.home_greeting, it)} ?: appString(R.string.ui_your_space_to_learn),color=Muted)
    Text(appString(R.string.ui_a_little_today_na_little_further_tomorrow),style=MaterialTheme.typography.headlineLarge)
    Surface(color=BrandBlue,shape=RoundedCornerShape(28.dp),modifier=Modifier.fillMaxWidth()) {
        Column(Modifier.padding(22.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text(appString(R.string.ui_social_app_time),Modifier.weight(1f),color=Color.White,style=MaterialTheme.typography.labelMedium)
                androidx.compose.material3.IconButton(onClick={sounds?.play(UiSound.CLICK);onControl()},modifier=Modifier.semantics {contentDescription=controlSettings}) {
                    Text("⚙",color=Color.White,fontSize=28.sp)
                }
            }
            Text(formatTime(row.remainingMs),color=Color.White,fontFamily=DisplayFont,fontSize=50.sp,fontWeight=FontWeight.Bold)
            Surface(color=Color.White,shape=RoundedCornerShape(10.dp)) {
                Text(when {!enabled->appString(R.string.ui_access_off);!monitor.connected->appString(R.string.ui_waiting_for_connection);!row.active->appString(R.string.ui_limits_paused);else->appString(R.string.ui_limits_active)},Modifier.padding(10.dp),color=Color(0xFF195F99),style=MaterialTheme.typography.bodySmall)
            }
            LinearProgressIndicator(progress={(row.remainingMs.toFloat()/(row.baseMs+row.rewardCount*if(demo) 30_000L else 300_000L).coerceAtLeast(1L)).coerceIn(0f,1f)},
                modifier=Modifier.fillMaxWidth(),color=Color.White,trackColor=Color.White.copy(alpha=.25f))
            if(focusEnd!=null && row.active) Text(appString(R.string.home_focus_until, timeLabel(state.focus.endMinute)),color=Color.White)
            Text(if(demo) appString(R.string.ui_demo_accelerated_time) else appString(R.string.ui_normal_daily_allowance),color=Color.White)
            HorizontalDivider(color=Color.White.copy(alpha=.4f))
            Text(row.selectedPackages.joinToString(" e ") {pkg->apps.find {it.packageName==pkg}?.label ?: pkg}.ifBlank {appString(R.string.ui_no_apps_selected)},color=Color.White)
            if(row.selectedPackages.isNotEmpty()) Text(appString(R.string.ui_shared_time_balance),color=Color.White,style=MaterialTheme.typography.bodySmall)
        }
    }
    if(!enabled || !monitor.connected || !state.settings.disclosureAccepted) {
        OutlinedButton(onClick=onSettings,modifier=Modifier.fillMaxWidth()) {Text(appString(R.string.ui_set_up_acclivitas))}
    } else OutlinedButton(onClick=onToggle,enabled=!busy && row.selectedPackages.isNotEmpty(),modifier=Modifier.fillMaxWidth()) {
        Text(if(row.active) appString(R.string.ui_pause_limits) else appString(R.string.ui_start_limits))
    }
    Surface(color=BlueSoft,shape=RoundedCornerShape(26.dp),modifier=Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Eyebrow(appString(R.string.ui_your_next_lesson),MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(next?.unit?.title ?: appString(R.string.ui_keep_learning),style=MaterialTheme.typography.titleLarge)
                    Text(next?.let {"${it.unit.level} · ${lessonTitle(it)}"} ?: appString(R.string.ui_level_complete_time_to_review),color=Muted)
                }
                Liva(when {focusEnd!=null || row.active.not() && enabled -> LivaExpression.FOCUS
                    enabled && !monitor.connected -> LivaExpression.THINK
                    !enabled -> LivaExpression.WAVE
                    else -> LivaExpression.GUIDE},Modifier.size(90.dp),eventKey="home:${enabled}:${monitor.connected}:${row.active}:${focusEnd!=null}")
            }
            Button(onClick=onQuiz,enabled=!busy,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)) {Text(if(next==null) appString(R.string.review_course_lesson, studyLanguageName(state.language)) else appString(R.string.ui_continue_lesson))}
            Text(if(row.rewardCount<6) appString(R.string.bonus_session_eligibility, if (demo) "30 s" else "5 min") else appString(R.string.ui_you_have_used_all_six_bonuses_you),color=Muted)
        }
    }
    ProfileLink(appString(R.string.home_review_count, due),appString(R.string.ui_revisit_what_you_ve_already_seen),onReview)
    ProfileLink(appString(R.string.ui_history_and_explanations),appString(R.string.ui_revisit_answers_and_follow_your_progress),onHistory)
    Panel {
        Eyebrow(appString(R.string.ui_learning),Blue)
        val stages=course.lessons(state.courseState.level,state.language,state.courseId)
        Text(appString(R.string.home_course_summary, studyLanguageName(state.language), stages.count { stage -> state.completions.any { it.lessonId == stage.id } }, stages.size, state.courseState.level))
        Text(appString(R.string.home_practice_days, stats.daysThisWeek),color=Muted)
        HorizontalDivider()
        Text(appString(R.string.home_bonus_earned, formatTime(stats.earnedTodayMs), row.rewardCount))
        Text(appString(R.string.ui_course_progress_is_independent_of_your_time),color=Muted)
    }
    if(state.focus.enabled) Text(appString(R.string.home_focus_hours, timeLabel(state.focus.startMinute), timeLabel(state.focus.endMinute)),color=Muted)
    TextButton(onClick=onApps) {Text(appString(R.string.ui_choose_apps))}
    monitor.error?.let {Text(appNotice(it),color=ErrorInk)}
}

@Composable private fun SettingsScreen(
    state: StudySnapshot, monitor: MonitorStatus, enabled: Boolean, busy: Boolean,
    onProfile: (Profile) -> Unit, onMinutes: (Int) -> Unit, onAccess: () -> Unit, onApps: () -> Unit,
    onToggle: () -> Unit, onReset: () -> Unit, onClear: () -> Unit, onDiagnostics: () -> Unit,
    onFocus: (FocusWindow) -> Unit, onHelp: () -> Unit, onWizard: ()->Unit,onAppearance: ()->Unit,
    onModelImport: (android.net.Uri)->Unit, hasBundledCorrection: Boolean,
) = Page {
    val row = state.current
    Text(appString(R.string.ui_settings), style = MaterialTheme.typography.headlineLarge)
    val modelPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(onModelImport)
    }
    if (hasBundledCorrection) {
        Text(appString(R.string.label_an_offline_feedback_model_is_included_the))
    } else {
        OutlinedButton(onClick={modelPicker.launch(arrayOf("application/octet-stream", "*/*"))}, enabled=!busy) {
            Text(appString(R.string.label_import_an_offline_feedback_package))
        }
    }
    OutlinedButton(onClick=onAppearance) {Text(appString(R.string.ui_appearance_and_sounds))}
    OutlinedButton(onClick=onWizard) { Text(appString(R.string.ui_guided_setup)) }
    Panel {
        Text(appString(R.string.label_time_limit_mode), fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Profile.entries.forEach { profile ->
                FilterChip(selected = row.profile == profile.name, onClick = { onProfile(profile) }, enabled = !busy,
                    label = { Text(if (profile == Profile.DEMO) appString(R.string.ui_demo) else "Normal") })
            }
        }
        Text(if (row.profile == "DEMO") appString(R.string.label_start_with_60_seconds_each_passing_session)
            else appString(R.string.label_daily_time_is_shared_across_selected_apps), color = Muted)
        if (row.profile == "NORMAL") {
            val editable = !row.active && row.consumedMs == 0L && row.rewardCount == 0
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(30, 60).forEach { minutes -> FilterChip(selected = row.baseMs == minutes * 60_000L,
                    onClick = { onMinutes(minutes) }, enabled = !busy && editable, label = { Text(appString(R.string.minutes_count, minutes)) }) }
            }
            if (!editable) Text(appString(R.string.label_today_s_time_allowance_is_already_in), fontSize = 14.sp, color = Muted)
        }
    }
    Panel {
        Text(appString(R.string.label_android_access), fontWeight = FontWeight.Bold)
        Text(accessStatus(enabled, monitor.connected, row.active),
            color = if (enabled && monitor.connected) Teal else Muted)
        OutlinedButton(onClick = onAccess, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(appString(R.string.ui_open_accessibility_settings)) }
        Text(appString(R.string.label_enable_access_manually_you_can_revoke_it), fontSize = 14.sp, color = Muted)
        TextButton(onClick = onHelp) { Text(appString(R.string.ui_i_can_t_enable_access)) }
        Text(appString(R.string.label_after_restarting_the_device_or_app_tap), fontSize = 14.sp, color = Muted)
    }
    Panel {
        Text(appString(R.string.setup_selected_apps, row.selectedPackages.size), fontWeight = FontWeight.Bold)
        OutlinedButton(onClick = onApps, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(appString(R.string.ui_choose_apps)) }
        Button(onClick = onToggle, enabled = !busy && (row.active || (enabled && monitor.connected && row.selectedPackages.isNotEmpty())),
            modifier = Modifier.fillMaxWidth()) { Text(if (row.active) appString(R.string.ui_pause_limits) else appString(R.string.ui_start_limits)) }
    }
    FocusEditor(state.focus, busy, onFocus)
    if (row.profile == "DEMO") OutlinedButton(onClick = onReset, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(appString(R.string.ui_restart_demo)) }
    TextButton(onClick = onDiagnostics) { Text(appString(R.string.ui_view_diagnostics_and_events)) }
    TextButton(onClick = onClear, enabled = !busy) { Text(appString(R.string.ui_delete_my_local_data), color = MaterialTheme.colorScheme.error) }
    Text(appString(R.string.label_progress_and_time_balance_stay_on_this), fontSize = 14.sp, color = Muted)
}

@Composable internal fun AppPicker(row: BudgetEntity, apps: List<InstalledApp>, busy: Boolean, onToggle: (InstalledApp) -> Unit,onSuggest:()->Unit, onDone: () -> Unit) {
    var search by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(appString(R.string.ui_choose_your_apps), style = MaterialTheme.typography.titleLarge)
        Text(appString(R.string.ui_the_apps_share_a_time_balance_changing), color = Muted)
        OutlinedTextField(value = search, onValueChange = { search = it }, label = { Text(appString(R.string.ui_search_for_an_app)) },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val filtered=apps.filter {it.label.contains(search,true)}
            val suggestions=suggestedApps(filtered)
            if(suggestions.isNotEmpty()) {
                item {Text(appString(R.string.ui_suggested_social_apps),style=MaterialTheme.typography.titleMedium)}
                if(search.isBlank()) item {OutlinedButton(onClick=onSuggest,enabled=!busy) {Text(appString(R.string.ui_select_suggested_social_apps))}}
            }
            if(filtered.isEmpty()) item {Text(appString(R.string.ui_no_apps_found_reopen_this_screen_after),color=Muted)}
            items(suggestions,key={it.packageName}) {app->AppSelectionRow(app,app.packageName in row.selectedPackages,busy,onToggle)}
            val others=filtered.filter {it.packageName !in suggestedSocialPackages}
            if(others.isNotEmpty()) item {Text(appString(R.string.ui_other_apps),style=MaterialTheme.typography.titleMedium)}
            items(others,key={it.packageName}) {app->AppSelectionRow(app,app.packageName in row.selectedPackages,busy,onToggle)}
        }
        Button(onClick = onDone, enabled = !busy, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
            Text(appString(R.string.apps_done_count, row.selectedPackages.size))
        }
    }
}

@Composable private fun AppSelectionRow(app:InstalledApp,selected:Boolean,busy:Boolean,onToggle:(InstalledApp)->Unit) {
    val sounds=LocalUiSounds.current
    Row(Modifier.fillMaxWidth().toggleable(selected,enabled=!busy,role=Role.Checkbox,onValueChange={sounds?.play(UiSound.CLICK);onToggle(app)}).padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
        InstalledAppIcon(app)
        Text(app.label,Modifier.weight(1f).padding(horizontal=12.dp),fontWeight=FontWeight.SemiBold)
        Checkbox(checked=selected,onCheckedChange=null,enabled=!busy)
    }
}

@Composable private fun QuizScreen(
    attempt: AttemptEntity, bank: QuestionBank, busy: Boolean,
    onAnswer: (String, Int) -> Unit, onRetry: () -> Unit, onDone: () -> Unit, onConclude: () -> Unit,
) {
    val questions = remember(attempt.id) { bank.resolve(attempt.questionIds) }
    var index by rememberSaveable(attempt.id) { mutableIntStateOf(attempt.answers.size.coerceAtMost(4)) }
    var selected by rememberSaveable(attempt.id, index) { mutableIntStateOf(-1) }
    var showResult by rememberSaveable(attempt.id) { mutableStateOf(attempt.completedAt != null) }
    var showDetails by rememberSaveable(attempt.id) {mutableStateOf(false)}
    val sounds=LocalUiSounds.current
    var resultSoundPlayed by rememberSaveable(attempt.id) {mutableStateOf(attempt.completedAt!=null)}
    if (showResult && attempt.correct != null) {
        LaunchedEffect(attempt.id) {if(!resultSoundPlayed) {resultSoundPlayed=true;sounds?.play(UiSound.COMPLETE)}}
        ConversationPage(hero={
            Column(Modifier.fillMaxWidth().background(BrandBlue).padding(22.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
                BrandLine(appString(R.string.label_lesson_complete))
                Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center) {Liva(if(attempt.correct>=4) LivaExpression.CELEBRATE else LivaExpression.THINK,Modifier.size(144.dp),eventKey="legacy-result:${attempt.id}")}
                Text(if(attempt.correct>=4) appString(R.string.ui_you_took_nanother_step) else appString(R.string.ui_every_attempt_nhelps_you_learn),style=MaterialTheme.typography.displaySmall,color=Color.White)
            }
        }) {
            Text(appString(R.string.score_of_five, attempt.correct), fontSize = 48.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            Text(if (attempt.correct >= 4) appString(R.string.label_another_step_in_english) else appString(R.string.label_let_s_practice_a_little_more), style = MaterialTheme.typography.titleLarge)
            Panel {
                Text(if (attempt.grantedMs > 0) if(attempt.profile=="DEMO") "+${attempt.grantedMs / 1000} segundos liberados" else "+${attempt.grantedMs / 60000} minutos liberados" else
                    "Sem bônus: ${attempt.bonusReason?.let { appNotice(it) } ?: "esta sessão não liberou tempo; sessões antigas podem não registrar o motivo detalhado."}", fontWeight = FontWeight.Bold)
                Text(appString(R.string.label_get_at_least_four_answers_right_to), color = Muted)
            }
            attempt.returnMessage?.let { Panel {Text(appNotice(it),color=Blue)} }
            if (attempt.originPackage != null && !attempt.returnHandled) Button(onClick = onConclude,
                enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(appString(R.string.ui_finish_and_check_access)) }
            Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text(appString(R.string.ui_back_to_my_time_balance)) }
            OutlinedButton(onClick = onRetry, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(appString(R.string.ui_start_another_lesson_145)) }
            OutlinedButton(onClick={showDetails=!showDetails}) {Text(if(showDetails) appString(R.string.ui_hide_answers_and_explanations) else appString(R.string.ui_show_answers_and_explanations))}
            if(showDetails) {
            questions.forEachIndexed { i, q -> Panel {
                Text(q.prompt, fontWeight = FontWeight.SemiBold)
                Text(appString(R.string.quiz_answer, q.options[attempt.answers[i]]), color = if (attempt.answers[i] == q.answerIndex) Teal else MaterialTheme.colorScheme.error)
                Text(appString(R.string.quiz_correct_answer, q.options[q.answerIndex]))
                Text(q.explanation, color = Muted)
            } }
            }

        }
        return
    }
    val question = questions[index]
    val answered = attempt.answers.getOrNull(index)
    var feedbackPlayed by rememberSaveable(attempt.id,index) {mutableStateOf(answered!=null)}
    LaunchedEffect(answered) {if(answered!=null && !feedbackPlayed) {feedbackPlayed=true;sounds?.play(if(answered==question.answerIndex) UiSound.CORRECT else UiSound.REVIEW)}}
    LessonLayout("Inglês · ${question.topic}",index,questions.size,attempt.answers.size,onDone,footer={
        if(answered!=null) StudyFeedback(answered==question.answerIndex,
            if(answered==question.answerIndex) appString(R.string.label_that_s_right) else "Vamos aprender com esta resposta.",
            "Resposta: ${question.options[question.answerIndex]}",question.explanation,"${attempt.id}:$index:feedback")
        Button(onClick={
            if(answered==null) onAnswer(question.id,selected)
            else if(index==questions.lastIndex) {showResult=true;if(attempt.originPackage!=null) onConclude()}
            else {index++;selected=-1}
        },sound=if(answered!=null) UiSound.ADVANCE else UiSound.CLICK,enabled=!busy && (answered!=null || selected>=0),modifier=Modifier.fillMaxWidth().heightIn(min=54.dp)) {
            Text(if(answered==null) appString(R.string.ui_check_answer) else if(index==questions.lastIndex) {if(attempt.originPackage!=null) appString(R.string.ui_finish) else appString(R.string.ui_see_results)} else appString(R.string.ui_next_question))
        }
    }) {
        Column(Modifier.fillMaxWidth().background(BrandBlue).padding(22.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text(appString(R.string.ui_read_and_choose),color=Color.White,fontSize=11.sp,letterSpacing=1.sp,fontWeight=FontWeight.Bold)
            Text(appString(R.string.label_a_conversation_nbegins),style=MaterialTheme.typography.headlineLarge,color=Color.White)
            ConversationPrompt(question.prompt,if(answered!=null) {if(answered==question.answerIndex) LivaExpression.CORRECT else LivaExpression.ERROR} else LivaExpression.GUIDE,"${attempt.id}:$index:prompt")
        }
        AnswerSurface {
            Text(if(attempt.rewardEligible) "4 acertos para liberar tempo." else appString(R.string.label_free_practice_no_bonus_for_this_lesson),color=Muted,fontSize=14.sp)
            val columns=if(question.options.all {it.length<=24} && androidx.compose.ui.platform.LocalDensity.current.fontScale<1.5f) 2 else 1
            question.options.indices.chunked(columns).forEach {row->
                Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    row.forEach {option->
                        val chosen=if(answered==null) selected==option else answered==option
                        ConversationOption(question.options[option],option,chosen,answered==null && !busy,{selected=option},Modifier.weight(1f))
                    }
                    if(columns==2 && row.size==1) Spacer(Modifier.weight(1f))
                }
            }
            TextButton(onClick=onDone) {Text(appString(R.string.ui_continue_later))}
        }
    }
}

@Composable private fun Diagnostics(state: StudySnapshot, monitor: MonitorStatus) = Page {
    Text(appString(R.string.ui_diagnostics), style = MaterialTheme.typography.headlineLarge)
    Panel {
        Text("Serviço: ${if (monitor.connected) "conectado" else "desconectado"}")
        Text("Controle: ${if (state.current.active) "ativo" else "pausado"}")
        Text("Contagem: ${if (monitor.counting) "em andamento" else "parada"}")
        Text("Restrição: ${if (monitor.blocked) "acesso impedido" else "sem tentativa de acesso agora"}")
        Text("Modo: ${if (state.current.profile == "DEMO") "demonstração" else "normal"}")
        Text(appString(R.string.diagnostics_balance, formatTime(state.current.remainingMs), state.current.rewardCount))
        Text("Android ${android.os.Build.VERSION.RELEASE} • ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}", color = Muted, fontSize = 14.sp)
        monitor.error?.let { Text(appNotice(it), color = MaterialTheme.colorScheme.error) }
    }
    Eyebrow(appString(R.string.ui_recent_local_events))
    if (state.events.isEmpty()) Text(appString(R.string.ui_events_appear_as_you_set_up_and), color = Muted)
    val language = LocalMainLanguage.current
    val format = remember(language) { SimpleDateFormat("HH:mm:ss", Locale.forLanguageTag(language.tag)) }
    state.events.forEach { event ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(format.format(Date(event.timestamp)), fontFamily = FontFamily.Monospace, color = Muted, fontSize = 14.sp)
            Text(appNotice(event.message), fontSize = 14.sp)
        }
        HorizontalDivider(color = Color(0xFFDDE3EF))
    }
}

private fun timeLabel(minute: Int) = "%02d:%02d".format(minute / 60, minute % 60)

@Composable internal fun accessStatus(enabled: Boolean, connected: Boolean, active: Boolean) = when {
    !enabled -> appString(R.string.label_accessibility_access_is_off_acclivitas_is_not)
    !connected -> appString(R.string.label_access_is_on_waiting_for_the_service)
    !active -> appString(R.string.label_service_connected_limits_paused)
    else -> appString(R.string.label_service_connected_limits_active)
}

@Composable private fun FocusEditor(focus: FocusEntity, busy: Boolean, onSave: (FocusWindow) -> Unit) {
    val context = LocalContext.current
    val enableFocus = appString(R.string.label_enable_focus_hours)
    var enabled by rememberSaveable(focus) { mutableStateOf(focus.enabled) }
    var start by rememberSaveable(focus) { mutableIntStateOf(focus.startMinute) }
    var end by rememberSaveable(focus) { mutableIntStateOf(focus.endMinute) }
    Panel {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(appString(R.string.ui_focus_hours), fontWeight = FontWeight.Bold)
            Switch(modifier = Modifier.semantics { contentDescription = enableFocus }, checked = enabled, enabled = !busy, onCheckedChange = { enabled = it })
        }
        Text(appString(R.string.ui_set_one_daily_window_for_this_mode), color = Muted)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(modifier = Modifier.weight(1f), enabled = !busy, onClick = {
                TimePickerDialog(context, { _, h, m -> start = h * 60 + m }, start / 60, start % 60, true).show()
            }) { Text(appString(R.string.focus_start, timeLabel(start))) }
            OutlinedButton(modifier = Modifier.weight(1f), enabled = !busy, onClick = {
                TimePickerDialog(context, { _, h, m -> end = h * 60 + m }, end / 60, end % 60, true).show()
            }) { Text(appString(R.string.focus_end, timeLabel(end))) }
        }
        if (start == end) Text(appString(R.string.ui_choose_different_start_and_end_times), color = MaterialTheme.colorScheme.error)
        if (start > end) Text(appString(R.string.ui_focus_hours_end_the_next_day), color = Muted, fontSize = 14.sp)
        Button(enabled = !busy && start != end, onClick = { onSave(FocusWindow(enabled, start, end)) }) { Text(appString(R.string.ui_save_focus_hours)) }
        Text(if (focus.enabled) appString(R.string.focus_saved, timeLabel(focus.startMinute), timeLabel(focus.endMinute)) else appString(R.string.ui_saved_off), fontSize = 14.sp, color = Muted)
    }
}

@Composable private fun RestrictionScreen(state: StudySnapshot, origin: String?, now: LocalDateTime, busy: Boolean,
    onQuiz: () -> Unit, onHome: () -> Unit, onSettings: () -> Unit,onReview: ()->Unit,onDecks: ()->Unit,eventKey:String="restriction") {
    val row=state.current
    val decision=AccessDecision.evaluate(row.active,origin in row.selectedPackages,row.remainingMs,state.focus.window(),now)
    ConversationPage(hero={
        Column(Modifier.fillMaxWidth().background(BrandBlue).padding(horizontal=22.dp,vertical=16.dp).zIndex(1f)) {
            BrandLine()
            StopHand(eventKey)
        }
    }) {
        Text(when(decision) {
            AccessDecision.FOCUS->appString(R.string.ui_time_to_nfocus)
            AccessDecision.EXHAUSTED->appString(R.string.ui_your_time_nis_up)
            else->appString(R.string.ui_a_break_nto_learn)
        },style=MaterialTheme.typography.displaySmall)
        Text(when(decision) {
            AccessDecision.FOCUS->appString(R.string.focus_notice, timeLabel(state.focus.endMinute), formatTime(row.remainingMs))
            AccessDecision.EXHAUSTED->if(row.rewardCount<6) appString(R.string.ui_you_can_earn_more_time_by_completing) else appString(R.string.ui_you_have_reached_the_bonus_limit_you)
            AccessDecision.PAUSED->appString(R.string.ui_app_limits_are_paused_resume_them_in)
            AccessDecision.UNSELECTED->appString(R.string.ui_the_app_you_came_from_is_no)
            AccessDecision.ALLOWED->appString(R.string.ui_you_have_time_remaining_and_focus_hours)
        },color=Muted)
        if(row.rewardCount<6) Row(horizontalArrangement=Arrangement.spacedBy(14.dp),verticalAlignment=Alignment.CenterVertically) {
            Text(appString(R.string.ui_4_out_of_5),fontFamily=DisplayFont,fontSize=30.sp,fontWeight=FontWeight.Bold,color=Blue)
            Text(if(decision==AccessDecision.FOCUS) appString(R.string.ui_get_four_answers_right_to_earn_a) else appString(R.string.ui_get_at_least_four_answers_right_in),Modifier.weight(1f),color=Blue,style=MaterialTheme.typography.bodySmall)
        }
        Button(onClick=onQuiz,enabled=!busy && origin in row.selectedPackages,modifier=Modifier.fillMaxWidth().heightIn(min=54.dp)) {Text(appString(R.string.ui_start_a_lesson))}
        Text(appString(R.string.ui_the_daily_bonus_limit_applies_you_can),color=Muted,style=MaterialTheme.typography.bodySmall)
        TextButton(onClick=onHome,modifier=Modifier.fillMaxWidth()) {Text(appString(R.string.return_home))}
        var otherSources by rememberSaveable {mutableStateOf(false)}
        TextButton(onClick={otherSources=!otherSources}) {Text(if(otherSources) appString(R.string.ui_hide_other_options) else appString(R.string.ui_other_ways_to_study))}
        if(otherSources) {
            OutlinedButton(onClick=onReview,enabled=!busy,modifier=Modifier.fillMaxWidth()) {Text(appString(R.string.ui_review))}
            OutlinedButton(onClick=onDecks,enabled=!busy,modifier=Modifier.fillMaxWidth()) {Text(appString(R.string.ui_study_a_deck))}
            TextButton(onClick=onSettings) {Text(appString(R.string.ui_adjust_my_limits))}
        }
    }
}
