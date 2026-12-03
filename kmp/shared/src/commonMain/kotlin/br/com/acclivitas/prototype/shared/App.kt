package br.com.acclivitas.prototype.shared

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import br.com.acclivitas.prototype.shared.media.*
import br.com.acclivitas.prototype.shared.data.CurriculumCatalog
import br.com.acclivitas.prototype.shared.data.GuidedState
import br.com.acclivitas.prototype.shared.data.GuidedTarget
import br.com.acclivitas.prototype.shared.data.GuidedAdvanceResult
import br.com.acclivitas.prototype.shared.presentation.nextCurriculumLesson
import br.com.acclivitas.prototype.shared.ui.CurriculumLanguagesScreen
import br.com.acclivitas.prototype.shared.ui.FoundationMapScreen
import br.com.acclivitas.prototype.shared.ui.GuidedLearningScreen
import br.com.acclivitas.prototype.shared.data.PrototypeSampleCatalog
import br.com.acclivitas.prototype.shared.data.ReturnOutcome
import br.com.acclivitas.prototype.shared.data.StartStudy
import br.com.acclivitas.prototype.shared.data.StudyCatalog
import br.com.acclivitas.prototype.shared.data.StudyRepository
import br.com.acclivitas.prototype.shared.data.StudySession
import br.com.acclivitas.prototype.shared.data.StudySnapshot
import br.com.acclivitas.prototype.shared.monitor.MonitorAuthorization
import br.com.acclivitas.prototype.shared.monitor.ScreenTimeGateway
import br.com.acclivitas.prototype.shared.monitor.SelectableApp
import br.com.acclivitas.prototype.shared.monitor.SettingsLaunchResult
import br.com.acclivitas.prototype.shared.monitor.SimulatedScreenTimeGateway
import br.com.acclivitas.prototype.shared.presentation.AppearancePreferencesStore
import br.com.acclivitas.prototype.shared.presentation.InMemoryAppearancePreferencesStore
import br.com.acclivitas.prototype.shared.presentation.ThemePreference
import br.com.acclivitas.prototype.shared.ui.AcclivitasTheme
import br.com.acclivitas.prototype.shared.ui.AppShellScaffold
import br.com.acclivitas.prototype.shared.ui.AppearanceScreen
import br.com.acclivitas.prototype.shared.ui.BalanceManagementScreen
import br.com.acclivitas.prototype.shared.ui.DecksScreen
import br.com.acclivitas.prototype.shared.ui.HomeScreen
import br.com.acclivitas.prototype.shared.ui.LanguagesScreen
import br.com.acclivitas.prototype.shared.ui.ProfileScreen
import br.com.acclivitas.prototype.shared.ui.SessionChoiceScreen
import br.com.acclivitas.prototype.shared.ui.ShellTab
import br.com.acclivitas.prototype.shared.ui.StartupFailureScreen
import br.com.acclivitas.prototype.shared.ui.StartupLoadingScreen
import br.com.acclivitas.prototype.shared.ui.StudyFlowScreen
import br.com.acclivitas.prototype.shared.ui.SystemBackHandler
import br.com.acclivitas.prototype.shared.ui.accessDecisionLabel
import br.com.acclivitas.prototype.shared.ui.formatClockTime
import br.com.pausa.core.FocusWindow
import br.com.pausa.core.StudyAnswer
import br.com.pausa.core.StudySource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private const val ROUTE_SHELL = "shell"
private const val ROUTE_SESSION_CHOICE = "session_choice"
private const val ROUTE_STUDY_FLOW = "study_flow"
private const val ROUTE_BALANCE = "balance"
private const val ROUTE_APPEARANCE = "appearance"
private const val ROUTE_GUIDED = "guided"
private const val ROUTE_UNIT_APPLICATION = "unit-application"
private const val ROUTE_FOUNDATIONS = "foundations"
private const val ROUTE_SKILLS = "skills"

private const val SOURCE_LESSON = "LESSON"
private const val SOURCE_REVIEW = "REVIEW"
private const val SOURCE_DECK = "DECK"

@Composable
fun App(
    repository: StudyRepository,
    startupError: String? = null,
    onRetryStartup: (() -> Unit)? = null,
    refreshError: String? = null,
    onRetryRefresh: (() -> Unit)? = null,
    onDismissRefreshError: (() -> Unit)? = null,
    catalog: StudyCatalog = repository.catalog,
    appearanceStore: AppearancePreferencesStore = remember { InMemoryAppearancePreferencesStore() },
    darkTheme: Boolean? = null,
    gateway: ScreenTimeGateway = remember { SimulatedScreenTimeGateway() },
    selectableApps: List<SelectableApp> = emptyList(),
    onRefreshMonitor: (suspend () -> Unit)? = null,
    onExecuteReturnClaim: (suspend (String) -> ReturnOutcome)? = null,
    pendingRestrictionOrigin: String? = null,
    onConsumeRestrictionOrigin: (() -> Unit)? = null,
    speechGateway: SpeechGateway = UnavailableSpeechGateway,
    ttsGateway: TtsGateway = UnavailableTtsGateway,
    requestMicrophonePermission: (() -> Unit)? = null,
    voicePermissionRevision: Int = 0,
    deckImports: br.com.acclivitas.prototype.shared.decks.DeckImportService = br.com.acclivitas.prototype.shared.decks.UnavailableDeckImportService,
    onPickDeck: (() -> Unit)? = null,
    onOpenAnkiWeb: (() -> Boolean)? = null,
    localMedia: LocalMediaGateway = UnavailableLocalMediaGateway,
) {
    val snapshot by repository.state.collectAsState()
    val appearance by appearanceStore.preferences.collectAsState()
    val importState by deckImports.state.collectAsState()
    val deckFlow = repository.decks?.state ?: remember { kotlinx.coroutines.flow.MutableStateFlow(emptyList<br.com.acclivitas.prototype.shared.decks.DeckInfo>()) }
    val decks by deckFlow.collectAsState()
    val monitorAuthorization by gateway.authorization.collectAsState()
    val scope = rememberCoroutineScope()

    var localStartupError by remember { mutableStateOf<String?>(null) }
    var startupRetryNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(repository, startupError, startupRetryNonce) {
        if (snapshot == null && startupError == null && onRetryStartup == null) {
            localStartupError = null
            try {
                repository.initialize()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                localStartupError = error.message?.takeIf { it.isNotBlank() }
                    ?: "Não foi possível abrir os dados locais. Tente novamente."
            }
        }
    }

    var route by rememberSaveable { mutableStateOf(ROUTE_SHELL) }
    var selectedTabName by rememberSaveable { mutableStateOf(ShellTab.HOJE.name) }
    val selectedTab = ShellTab.entries.firstOrNull { it.name == selectedTabName } ?: ShellTab.HOJE
    var activeSessionId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingOriginAppId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingStudySourceKind by rememberSaveable { mutableStateOf(SOURCE_LESSON) }
    var pendingDeckId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingLessonId by rememberSaveable { mutableStateOf(PrototypeSampleCatalog.DEFAULT_LESSON_ID) }
    var useVoice by rememberSaveable { mutableStateOf(false) }
    var voiceAvailable by remember { mutableStateOf(false) }
    var pendingCountForBalance by rememberSaveable { mutableStateOf(false) }
    var applicationUnitId by rememberSaveable { mutableStateOf<String?>(null) }
    var foundationOnlyLanguage by rememberSaveable { mutableStateOf<String?>(null) }
    var guidedState by remember { mutableStateOf<GuidedState?>(null) }
    var guidedFeedback by remember { mutableStateOf<GuidedAdvanceResult?>(null) }
    val curriculum = catalog as? CurriculumCatalog

    fun nextLessonId(state: StudySnapshot): String {
        val course = curriculum?.courses?.firstOrNull { it.language == state.settings.learningLanguage }
            ?: return PrototypeSampleCatalog.DEFAULT_LESSON_ID
        return nextCurriculumLesson(course, state.settings.learningLevel, state)?.id
            ?: course.units.first { it.level == state.settings.learningLevel }.lessons.first().id
    }
    var busy by remember { mutableStateOf(false) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var retryFailedCommand by remember { mutableStateOf<(() -> Unit)?>(null) }
    var lastClaimOutcome by remember { mutableStateOf<ReturnOutcome?>(null) }
    var lastConsumeNote by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(pendingRestrictionOrigin, snapshot != null) {
        if (pendingRestrictionOrigin != null && snapshot != null) {
            actionError = null
            retryFailedCommand = null
            pendingOriginAppId = pendingRestrictionOrigin
            pendingLessonId = nextLessonId(snapshot!!)
            pendingStudySourceKind = SOURCE_LESSON
            route = ROUTE_SESSION_CHOICE
            onConsumeRestrictionOrigin?.invoke()
        }
    }

    fun selectTab(tab: ShellTab) {
        actionError = null
        retryFailedCommand = null
        selectedTabName = tab.name
        route = ROUTE_SHELL
    }

    fun runCommand(
        onRetry: (() -> Unit)? = null,
        block: suspend () -> Unit,
    ) {
        if (busy) return
        busy = true
        actionError = null
        retryFailedCommand = null
        scope.launch {
            try {
                block()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                actionError = error.message?.takeIf { it.isNotBlank() }
                    ?: "Não foi possível concluir esta ação."
                retryFailedCommand = onRetry
            } finally {
                busy = false
            }
        }
    }

    LaunchedEffect(snapshot?.settings?.learningLanguage, voicePermissionRevision) {
        voiceAvailable = false
        val locale = br.com.pausa.core.StudyLanguage.entries.firstOrNull { it.code == snapshot?.settings?.learningLanguage }?.locale
        if (locale != null) {
            try {
                val speech = speechGateway.availability(locale)
                if (speech.status != VoiceAvailability.UNAVAILABLE) {
                    voiceAvailable = ttsGateway.availability(locale).status == VoiceAvailability.AVAILABLE
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { voiceAvailable = false }
        }
    }

    fun startOrGuide(countForBalance: Boolean) {
        runCommand {
            if (pendingStudySourceKind == SOURCE_LESSON && pendingLessonId == br.com.acclivitas.prototype.shared.data.MobileFirstLesson.LESSON_ID && curriculum != null) {
                val started = repository.startStudy(StartStudy(StudySource.Lesson(pendingLessonId), countForBalance = true,
                    originAppId = pendingOriginAppId, integratedMobileLesson = true))
                pendingOriginAppId = null
                lastClaimOutcome = null
                activeSessionId = started.id
                route = ROUTE_STUDY_FLOW
                return@runCommand
            }
            pendingCountForBalance = countForBalance
            foundationOnlyLanguage = null
            val profile = repository.state.value!!.settings.activeProfile
            val pending = if (curriculum != null && pendingStudySourceKind == SOURCE_LESSON &&
                pendingLessonId != PrototypeSampleCatalog.DEFAULT_LESSON_ID) {
                repository.guidedLearning?.pendingForLesson(profile, pendingLessonId)
            } else null
            if (pending != null) {
                guidedState = pending
                guidedFeedback = null
                route = ROUTE_GUIDED
            } else {
                val source = when (pendingStudySourceKind) {
                    SOURCE_REVIEW -> StudySource.Review
                    SOURCE_DECK -> StudySource.Deck(checkNotNull(pendingDeckId))
                    else -> StudySource.Lesson(pendingLessonId)
                }
                val started = repository.startStudy(StartStudy(source, countForBalance, pendingOriginAppId, useWrittenAlternatives = curriculum != null && !(useVoice && voiceAvailable),
                    curriculumMobilePresentation = curriculum != null && source is StudySource.Lesson && source.id != PrototypeSampleCatalog.DEFAULT_LESSON_ID))
                pendingOriginAppId = null
                lastClaimOutcome = null
                activeSessionId = started.id
                route = ROUTE_STUDY_FLOW
            }
        }
    }

    LaunchedEffect(route, snapshot?.settings?.activeProfile) {
        if (route in listOf(ROUTE_GUIDED, ROUTE_FOUNDATIONS) && snapshot != null && repository.guidedLearning != null) {
            try {
                val profile = snapshot!!.settings.activeProfile
                guidedState = foundationOnlyLanguage?.let {
                    repository.guidedLearning!!.load(profile, GuidedTarget.Foundation(it))
                } ?: repository.guidedLearning!!.pendingForLesson(profile, pendingLessonId)
                guidedFeedback = null
                if (guidedState == null) route = ROUTE_SESSION_CHOICE
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                actionError = error.message
                route = ROUTE_SHELL
            }
        }
    }

    LaunchedEffect(
        snapshot?.settings?.activeProfile,
        snapshot?.budget?.generation,
        snapshot?.activeSession?.id,
        snapshot?.sessions?.size,
        route,
        activeSessionId,
    ) {
        val state = snapshot ?: return@LaunchedEffect
        if (route == ROUTE_STUDY_FLOW) {
            val resolved = resolveDisplayedSession(state, activeSessionId)
            if (resolved == null) {
                activeSessionId = null
                lastClaimOutcome = null
                selectedTabName = ShellTab.HOJE.name
                route = ROUTE_SHELL
                actionError = "Esta sessão expirou após a virada de período."
                retryFailedCommand = null
            }
        }
    }

    val effectiveStartupError = startupError ?: localStartupError
    val retryStartupHandler: (() -> Unit)? = when {
        onRetryStartup != null -> onRetryStartup
        localStartupError != null -> {
            {
                localStartupError = null
                startupRetryNonce++
            }
        }
        else -> null
    }

    val displayedBannerError: String?
    val displayedBannerRetry: (() -> Unit)?
    val displayedBannerDismiss: () -> Unit
    if (actionError != null) {
        displayedBannerError = actionError
        displayedBannerRetry = retryFailedCommand
        displayedBannerDismiss = {
            actionError = null
            retryFailedCommand = null
        }
    } else if (refreshError != null) {
        displayedBannerError = refreshError
        displayedBannerRetry = onRetryRefresh ?: {
            runCommand {
                repository.refresh()
            }
        }
        displayedBannerDismiss = {
            onDismissRefreshError?.invoke()
        }
    } else {
        displayedBannerError = null
        displayedBannerRetry = null
        displayedBannerDismiss = {}
    }

    val systemDark = isSystemInDarkTheme()
    val resolvedDarkTheme = darkTheme ?: when (appearance.theme) {
        ThemePreference.SYSTEM -> systemDark
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    AcclivitasTheme(
        darkTheme = resolvedDarkTheme,
        livaVariant = appearance.livaVariant,
        speechGateway = speechGateway, ttsGateway = ttsGateway,
        localMedia = localMedia,
        requestMicrophonePermission = requestMicrophonePermission, voicePermissionRevision = voicePermissionRevision,
    ) {
        val currentSnapshot = snapshot
        when {
            effectiveStartupError != null && currentSnapshot == null -> {
                StartupFailureScreen(
                    errorMessage = effectiveStartupError,
                    onRetry = retryStartupHandler,
                )
            }

            currentSnapshot == null -> {
                StartupLoadingScreen()
            }

            importState.phase != br.com.acclivitas.prototype.shared.decks.DeckImportPhase.IDLE -> {
                br.com.acclivitas.prototype.shared.ui.DeckImportScreen(importState, deckImports::publish) {
                    deckImports.cancel()
                    selectedTabName = ShellTab.BARALHOS.name
                    route = ROUTE_SHELL
                }
            }

            route == ROUTE_UNIT_APPLICATION -> {
                val applicationRepository = repository.guidedLearning?.applications
                val unitId = applicationUnitId
                if (applicationRepository != null && unitId != null) br.com.acclivitas.prototype.shared.ui.UnitApplicationScreen(
                    applicationRepository, currentSnapshot.settings.activeProfile, unitId,
                    onBack = { selectedTabName = ShellTab.IDIOMAS.name; route = ROUTE_SHELL },
                ) else StartupLoadingScreen()
            }

            route == ROUTE_FOUNDATIONS -> {
                val prepared = guidedState
                if (prepared == null) StartupLoadingScreen() else FoundationMapScreen(prepared,
                    onContinue = { route = ROUTE_GUIDED },
                    onBack = { foundationOnlyLanguage = null; selectedTabName = ShellTab.IDIOMAS.name; route = ROUTE_SHELL })
            }

            route == ROUTE_GUIDED -> {
                val prepared = guidedState
                if (prepared == null) StartupLoadingScreen() else GuidedLearningScreen(
                    state = prepared, feedback = guidedFeedback, busy = busy, error = displayedBannerError,
                    onAnswer = { entryId, choice, reflection ->
                        runCommand {
                            guidedFeedback = repository.guidedLearning!!.advance(prepared.profile, prepared.target,
                                entryId, choice, reflection, prepared.plan.version)
                        }
                    },
                    onContinue = {
                        val next = guidedFeedback?.state ?: prepared
                        guidedFeedback = null
                        if (!next.complete) guidedState = next
                        else if (foundationOnlyLanguage != null) {
                            guidedState = next
                            route = ROUTE_FOUNDATIONS
                        } else startOrGuide(pendingCountForBalance)
                    },
                    onBack = { guidedFeedback = null; route = ROUTE_SHELL },
                )
            }

            route == ROUTE_SKILLS && repository.learningEvidence != null -> {
                br.com.acclivitas.prototype.shared.ui.SkillPracticeScreen(repository.learningEvidence!!,
                    "${currentSnapshot.settings.activeProfile}|${currentSnapshot.settings.learningLanguage}|${currentSnapshot.settings.learningLevel}",
                    currentSnapshot.currentLocalDate) { route = ROUTE_SHELL }
            }

            route == ROUTE_APPEARANCE -> {
                AppearanceScreen(
                    appearance = appearance,
                    busy = busy,
                    actionError = displayedBannerError,
                    onRetryActionError = displayedBannerRetry,
                    onDismissActionError = displayedBannerDismiss,
                    onBack = {
                        actionError = null
                        retryFailedCommand = null
                        selectedTabName = ShellTab.PERFIL.name
                        route = ROUTE_SHELL
                    },
                    onSelectLivaVariant = appearanceStore::setLivaVariant,
                    onSelectTheme = appearanceStore::setTheme,
                )
            }

            route == ROUTE_BALANCE -> {
                AppShellScaffold(
                    selectedTab = null,
                    onSelectTab = ::selectTab,
                ) {
                    BalanceManagementScreen(
                        snapshot = currentSnapshot,
                        busy = busy,
                        actionError = displayedBannerError,
                        lastConsumeNote = lastConsumeNote,
                        onRetryActionError = displayedBannerRetry,
                        onDismissActionError = displayedBannerDismiss,
                        onBack = {
                            actionError = null
                            retryFailedCommand = null
                            route = ROUTE_SHELL
                        },
                        onChangeProfile = { profile ->
                            runCommand {
                                lastConsumeNote = null
                                repository.changeProfile(profile)
                            }
                        },
                        onToggleSimulationActive = { active ->
                            runCommand {
                                lastConsumeNote = null
                                if (currentSnapshot.isSimulatedMonitor) {
                                    repository.setSimulatedPolicy(active = active)
                                } else {
                                    repository.setNativePolicy(active = active)
                                }
                            }
                        },
                        onToggleSelectedApp = { appId ->
                            runCommand {
                                lastConsumeNote = null
                                if (currentSnapshot.isSimulatedMonitor) {
                                    val updated = currentSnapshot.settings.simulatedPolicy.selectedApps.toMutableSet()
                                    if (!updated.add(appId)) updated.remove(appId)
                                    repository.setSimulatedPolicy(selectedApps = updated)
                                } else {
                                    val currentSelected = currentSnapshot.settings.nativePolicy?.selectedApps ?: emptySet()
                                    val updated = currentSelected.toMutableSet()
                                    if (!updated.add(appId)) updated.remove(appId)
                                    repository.setNativePolicy(selectedApps = updated)
                                }
                            }
                        },
                        onConsumeSimulatedTime = { appId ->
                            runCommand {
                                val beforeBudget = currentSnapshot.budget
                                val afterBudget = repository.consumeSimulatedTime(
                                    elapsedMs = 15_000L,
                                    foregroundAppId = appId,
                                    screenUnlocked = true,
                                    expectedGeneration = beforeBudget.generation,
                                )
                                val updatedDecision = repository.state.value?.accessDecision
                                    ?: currentSnapshot.accessDecision
                                lastConsumeNote = when {
                                    afterBudget.generation != beforeBudget.generation ->
                                        "Período renovado (${accessDecisionLabel(updatedDecision)}). Nenhum tempo descontado."
                                    else -> {
                                        val spent = (beforeBudget.remainingMs - afterBudget.remainingMs)
                                            .coerceAtLeast(0L)
                                        if (spent > 0L) {
                                            "Uso simulado registrado (-${formatClockTime(spent)}). Saldo atual: ${formatClockTime(afterBudget.remainingMs)}."
                                        } else {
                                            "Nenhum tempo descontado (${accessDecisionLabel(updatedDecision)})."
                                        }
                                    }
                                }
                            }
                        },
                        onSaveFocusWindow = { window: FocusWindow ->
                            runCommand {
                                lastConsumeNote = null
                                repository.setFocusWindow(window)
                            }
                        },
                        onStartStudyFromSimulatedPause = { appId ->
                            actionError = null
                            retryFailedCommand = null
                            pendingOriginAppId = appId
                            pendingStudySourceKind = SOURCE_LESSON
                            pendingLessonId = nextLessonId(currentSnapshot)
                            route = ROUTE_SESSION_CHOICE
                        },
                        insideShell = true,
                        monitorAuthorization = monitorAuthorization,
                        selectableApps = selectableApps,
                        onOpenAuthorizationSettings = if (currentSnapshot.isSimulatedMonitor) {
                            null
                        } else {
                            {
                                val launched = gateway.openAuthorizationSettings()
                                if (launched == SettingsLaunchResult.UNAVAILABLE) {
                                    actionError = "Não foi possível abrir as configurações do sistema neste aparelho."
                                    retryFailedCommand = null
                                }
                            }
                        },
                        onRefreshAuthorization = if (currentSnapshot.isSimulatedMonitor) {
                            null
                        } else {
                            {
                                runCommand {
                                    if (onRefreshMonitor != null) {
                                        onRefreshMonitor()
                                    } else {
                                        gateway.refreshAuthorization()
                                    }
                                }
                            }
                        },
                    )
                }
            }

            route == ROUTE_SESSION_CHOICE -> {
                val selectedSource: StudySource = when (pendingStudySourceKind) {
                    SOURCE_REVIEW -> StudySource.Review
                    SOURCE_DECK -> StudySource.Deck(checkNotNull(pendingDeckId))
                    else -> StudySource.Lesson(pendingLessonId)
                }
                val selectedDeck = decks.firstOrNull { it.id == pendingDeckId }.takeIf { selectedSource is StudySource.Deck }
                val selectedCourse = curriculum?.courses?.firstOrNull { course -> course.units.any { unit -> unit.lessons.any { it.id == pendingLessonId } } }
                val selectedUnit = selectedCourse?.units?.firstOrNull { unit -> unit.lessons.any { it.id == pendingLessonId } }
                val lessonTitle = curriculum?.courses?.asSequence()
                    ?.flatMap { it.units.asSequence() }
                    ?.flatMap { it.lessons.asSequence() }
                    ?.firstOrNull { it.id == pendingLessonId }
                    ?.title ?: "Lição 1"
                if (selectedSource == StudySource.Lesson(br.com.acclivitas.prototype.shared.data.MobileFirstLesson.LESSON_ID) && curriculum != null) {
                    LaunchedEffect(selectedSource) { startOrGuide(true) }
                    if (displayedBannerError != null) StartupFailureScreen(
                        errorMessage = displayedBannerError,
                        onRetry = { startOrGuide(true) },
                    ) else StartupLoadingScreen()
                } else SessionChoiceScreen(
                    snapshot = currentSnapshot,
                    originAppId = pendingOriginAppId,
                    busy = busy,
                    actionError = displayedBannerError,
                    onRetryActionError = displayedBannerRetry,
                    onDismissActionError = displayedBannerDismiss,
                    onBack = {
                        actionError = null
                        retryFailedCommand = null
                        pendingOriginAppId = null
                        route = ROUTE_SHELL
                    },
                    onStartStudy = ::startOrGuide,
                    source = selectedSource,
                    sourceTitle = selectedDeck?.name ?: if (selectedSource is StudySource.Review) "Revisar" else lessonTitle,
                    balanceEligible = selectedSource !is StudySource.Deck || (selectedDeck?.mode == br.com.pausa.core.EvaluationMode.VERIFIED && selectedDeck.itemCount >= 5),
                    curriculumLesson = selectedSource is StudySource.Lesson && selectedCourse != null,
                    courseId = selectedCourse?.id, courseVersion = selectedCourse?.version,
                    sourceDescription = selectedUnit?.title,
                    writtenAlternatives = curriculum != null,
                    voiceAvailable = voiceAvailable, useVoice = useVoice,
                    onChangeUseVoice = { useVoice = it },
                )
            }

            route == ROUTE_STUDY_FLOW -> {
                val displayedSession = resolveDisplayedSession(currentSnapshot, activeSessionId)
                if (displayedSession != null) {
                    if (displayedSession.preparation?.mobileLesson != null) br.com.acclivitas.prototype.shared.ui.MobileFirstLessonScreen(
                        session = displayedSession, busy = busy, error = displayedBannerError,
                        onCommand = { revision, command -> runCommand { repository.advanceMobileLesson(displayedSession.id, revision, command) } },
                        onAnswer = { itemId, answer -> runCommand { repository.submitAnswer(displayedSession.id, itemId, answer) } },
                        onReview = { revision, answer -> runCommand { repository.reviewMobileAnswer(displayedSession.id, revision, answer) } },
                        onSkipSpeech = { revision -> runCommand { repository.skipMobileSpeech(displayedSession.id, revision) } },
                        onDraft = { itemId, answer -> scope.launch {
                            try { repository.saveDraft(displayedSession.id, itemId, answer) }
                            catch (cancelled: CancellationException) { throw cancelled }
                            catch (failure: Exception) { actionError = failure.message }
                        } },
                        onExit = { selectedTabName = ShellTab.IDIOMAS.name; route = ROUTE_SHELL },
                    ) else StudyFlowScreen(
                        learningEvidence = repository.learningEvidence,
                        onAdvanceCurriculum = { revision -> runCommand { repository.advanceCurriculumLesson(displayedSession.id, revision) } },
                        onReviewCurriculum = { revision, answer -> runCommand { repository.reviewCurriculumAnswer(displayedSession.id, revision, answer) } },
                        onUseWrittenReview = { revision -> runCommand { repository.useCurriculumReviewWrittenAlternative(displayedSession.id, revision) } },
                        session = displayedSession,
                        catalog = catalog,
                        busy = busy,
                        actionError = displayedBannerError,
                        claimOutcome = lastClaimOutcome?.takeIf { it.sessionId == displayedSession.id },
                        onRetryActionError = displayedBannerRetry,
                        onDismissActionError = displayedBannerDismiss,
                        onSaveDraftSync = { sessionId, itemId, answer ->
                            try {
                                repository.saveDraft(sessionId, itemId, answer)
                                actionError = null
                                retryFailedCommand = null
                                true
                            } catch (cancellation: CancellationException) {
                                throw cancellation
                            } catch (saveError: Throwable) {
                                val originalErrorMessage = saveError.message?.takeIf { it.isNotBlank() }
                                    ?: "Não foi possível salvar o rascunho."
                                val refreshedSnapshot = try {
                                    repository.refresh()
                                } catch (cancellation: CancellationException) {
                                    throw cancellation
                                } catch (_: Throwable) {
                                    null
                                }
                                val sessionStillValid = refreshedSnapshot?.let { state ->
                                    resolveDisplayedSession(state, sessionId) != null
                                } ?: true
                                if (sessionStillValid) {
                                    actionError = originalErrorMessage
                                    retryFailedCommand = {
                                        runCommand {
                                            repository.saveDraft(sessionId, itemId, answer)
                                        }
                                    }
                                }
                                false
                            }
                        },
                        onUseWrittenAlternative = { sessionId, itemId -> runCommand { repository.useWrittenAlternative(sessionId, itemId) } },
                        onSubmitAnswer = { sessionId, itemId, answer: StudyAnswer ->
                            runCommand {
                                repository.submitAnswer(sessionId, itemId, answer)
                            }
                        },
                        onAcknowledgeFeedback = { sessionId, itemId ->
                            runCommand {
                                repository.acknowledgeFeedback(sessionId, itemId)
                            }
                        },
                        onClaimReturn = { sessionId ->
                            runCommand {
                                lastClaimOutcome = if (onExecuteReturnClaim != null) {
                                    onExecuteReturnClaim(sessionId)
                                } else {
                                    repository.claimReturn(sessionId)
                                }
                            }
                        },
                        onExitToHome = {
                            actionError = null
                            retryFailedCommand = null
                            selectedTabName = if (curriculum?.courses?.any { it.id == displayedSession.courseId } == true) ShellTab.IDIOMAS.name else ShellTab.HOJE.name
                            route = ROUTE_SHELL
                        },
                        isSimulatedMonitor = currentSnapshot.isSimulatedMonitor,
                        backendLabel = currentSnapshot.backend.name,
                        preparationAlreadyCompleted = curriculum != null && displayedSession.sourceId != PrototypeSampleCatalog.DEFAULT_LESSON_ID,
                    )
                } else {
                    StartupLoadingScreen()
                }
            }

            else -> {
                SystemBackHandler(enabled = selectedTab != ShellTab.HOJE) {
                    selectTab(ShellTab.HOJE)
                }
                ShellRootContent(
                    onOpenSkills = { route = ROUTE_SKILLS },                    selectedTab = selectedTab,
                    onSelectTab = ::selectTab,
                    snapshot = currentSnapshot,
                    catalog = catalog,
                    onSelectLearning = { language, level -> runCommand { repository.selectLearning(language, level) } },
                    onSelectLesson = { lessonId ->
                        pendingLessonId = lessonId
                        pendingOriginAppId = null
                        pendingStudySourceKind = SOURCE_LESSON
                        route = ROUTE_SESSION_CHOICE
                    },
                    onOpenApplication = { unitId -> applicationUnitId = unitId; route = ROUTE_UNIT_APPLICATION },
                    onOpenFoundations = { language ->
                        runCommand {
                            foundationOnlyLanguage = language
                            guidedState = repository.guidedLearning!!.load(currentSnapshot.settings.activeProfile, GuidedTarget.Foundation(language))
                            guidedFeedback = null
                            route = ROUTE_FOUNDATIONS
                        }
                    },
                    appearance = appearance,
                    busy = busy,
                    actionError = displayedBannerError,
                    onRetryActionError = displayedBannerRetry,
                    onDismissActionError = displayedBannerDismiss,
                    onContinueLesson = {
                        actionError = null
                        retryFailedCommand = null
                        val resumable = currentSnapshot.activeSession?.takeIf {
                            !it.isResultReady && it.sourceKind == SOURCE_LESSON
                        }
                        if (resumable != null) {
                            lastClaimOutcome = null
                            activeSessionId = resumable.id
                            route = ROUTE_STUDY_FLOW
                        } else {
                            pendingOriginAppId = null
                            pendingStudySourceKind = SOURCE_LESSON
                            pendingLessonId = nextLessonId(currentSnapshot)
                            route = ROUTE_SESSION_CHOICE
                        }
                    },
                    onOpenReview = {
                        actionError = null
                        retryFailedCommand = null
                        val resumableReview = currentSnapshot.activeSession?.takeIf {
                            !it.isResultReady && it.sourceKind == SOURCE_REVIEW
                        }
                        if (resumableReview != null) {
                            lastClaimOutcome = null
                            activeSessionId = resumableReview.id
                            route = ROUTE_STUDY_FLOW
                        } else {
                            pendingOriginAppId = null
                            pendingStudySourceKind = SOURCE_REVIEW
                            route = ROUTE_SESSION_CHOICE
                        }
                    },
                    onOpenBalanceManagement = {
                        actionError = null
                        retryFailedCommand = null
                        lastConsumeNote = null
                        route = ROUTE_BALANCE
                    },
                    decks = decks,
                    onImportDeck = onPickDeck?.takeIf { deckImports.available },
                    onAnkiWeb = onOpenAnkiWeb?.let { open -> { if (!open()) actionError = "Não foi possível abrir o navegador." } },
                    onStudyDeck = { id ->
                        pendingDeckId = id
                        pendingOriginAppId = null
                        pendingStudySourceKind = SOURCE_DECK
                        route = ROUTE_SESSION_CHOICE
                    },
                    onOpenAppearance = {
                        actionError = null
                        retryFailedCommand = null
                        route = ROUTE_APPEARANCE
                    },
                )
            }
        }
    }
}

@Composable
private fun ShellRootContent(
    selectedTab: ShellTab,
    onSelectTab: (ShellTab) -> Unit,
    snapshot: StudySnapshot,
    catalog: StudyCatalog,
    onSelectLearning: (String, String) -> Unit,
    onSelectLesson: (String) -> Unit,
    onOpenFoundations: (String) -> Unit,
    onOpenApplication: (String) -> Unit,
    onOpenSkills: () -> Unit,
    appearance: br.com.acclivitas.prototype.shared.presentation.AppearancePreferences,
    busy: Boolean,
    actionError: String?,
    onRetryActionError: (() -> Unit)?,
    onDismissActionError: () -> Unit,
    onContinueLesson: () -> Unit,
    onOpenReview: () -> Unit,
    onOpenBalanceManagement: () -> Unit,
    onOpenAppearance: () -> Unit,
    decks: List<br.com.acclivitas.prototype.shared.decks.DeckInfo>,
    onImportDeck: (() -> Unit)?,
    onAnkiWeb: (() -> Unit)?,
    onStudyDeck: (String) -> Unit,
) {
    AppShellScaffold(
        selectedTab = selectedTab,
        onSelectTab = onSelectTab,
    ) {
        when (selectedTab) {
            ShellTab.HOJE -> HomeScreen(
                snapshot = snapshot,
                curriculum = catalog as? CurriculumCatalog,
                busy = busy,
                actionError = actionError,
                onRetryActionError = onRetryActionError,
                onDismissActionError = onDismissActionError,
                onContinueStudy = onContinueLesson,
                onOpenBalanceManagement = onOpenBalanceManagement,
                onOpenLanguages = { onSelectTab(ShellTab.IDIOMAS) },
                onOpenProfile = { onSelectTab(ShellTab.PERFIL) },
                onOpenReview = onOpenReview,
            )

            ShellTab.IDIOMAS -> if (catalog is CurriculumCatalog) CurriculumLanguagesScreen(
                catalog = catalog, snapshot = snapshot, busy = busy, error = actionError,
                onSelect = onSelectLearning, onLesson = onSelectLesson, onFoundations = onOpenFoundations,
                onOpenReview = onOpenReview, onApplication = onOpenApplication, onOpenSkills = onOpenSkills,
            ) else LanguagesScreen(
                snapshot = snapshot, busy = busy, actionError = actionError,
                onRetryActionError = onRetryActionError, onDismissActionError = onDismissActionError,
                onContinueStudy = onContinueLesson,
            )

            ShellTab.BARALHOS -> DecksScreen(
                decks = decks, onImport = onImportDeck, onAnkiWeb = onAnkiWeb, onStudyDeck = onStudyDeck,
                curriculumAvailable = catalog is CurriculumCatalog,
                busy = busy,
                actionError = actionError,
                onRetryActionError = onRetryActionError,
                onDismissActionError = onDismissActionError,
                onOpenReview = onOpenReview,
            )

            ShellTab.PERFIL -> ProfileScreen(
                snapshot = snapshot,
                curriculum = catalog as? CurriculumCatalog,
                appearance = appearance,
                busy = busy,
                actionError = actionError,
                onRetryActionError = onRetryActionError,
                onDismissActionError = onDismissActionError,
                onOpenAppearance = onOpenAppearance,
                onOpenLanguages = { onSelectTab(ShellTab.IDIOMAS) },
                onOpenBalanceManagement = onOpenBalanceManagement,
            )
        }
    }
}

private fun resolveDisplayedSession(
    snapshot: StudySnapshot,
    selectedId: String?,
): StudySession? {
    val activeProfile = snapshot.settings.activeProfile
    val currentGeneration = snapshot.budget.generation
    val candidate = if (selectedId != null) {
        snapshot.activeSession?.takeIf { it.id == selectedId }
            ?: snapshot.sessions.firstOrNull { it.id == selectedId }
    } else {
        snapshot.activeSession
    }
    return candidate?.takeIf {
        it.profile == activeProfile && it.generation == currentGeneration
    }
}
