package br.com.acclivitas.prototype.shared.data

import androidx.room.Transactor
import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import br.com.acclivitas.prototype.shared.data.db.CurriculumCompletionEntity
import br.com.acclivitas.prototype.shared.data.db.AcclivitasDatabase
import br.com.acclivitas.prototype.shared.data.db.ActiveSessionEntity
import br.com.acclivitas.prototype.shared.data.db.AnswerEntity
import br.com.acclivitas.prototype.shared.data.db.AppleThresholdCursorEntity
import br.com.acclivitas.prototype.shared.data.db.BonusGrantEntity
import br.com.acclivitas.prototype.shared.data.db.BudgetEntity
import br.com.acclivitas.prototype.shared.data.db.DraftEntity
import br.com.acclivitas.prototype.shared.data.db.LessonCompletionEntity
import br.com.acclivitas.prototype.shared.data.db.NativePolicyEntity
import br.com.acclivitas.prototype.shared.data.db.ObserverCursorEntity
import br.com.acclivitas.prototype.shared.data.db.QuestionProgressEntity
import br.com.acclivitas.prototype.shared.data.db.ReturnPermitEntity
import br.com.acclivitas.prototype.shared.data.db.SessionEntity
import br.com.acclivitas.prototype.shared.data.db.SettingsEntity
import br.com.acclivitas.prototype.shared.monitor.ExternalLaunchResult
import br.com.pausa.core.AccessDecision
import br.com.pausa.core.Budget
import br.com.pausa.core.EvaluationMode
import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.FocusWindow
import br.com.pausa.core.Profile
import br.com.pausa.core.ReviewRules
import br.com.pausa.core.Reward
import br.com.pausa.core.StudyAnswer
import br.com.pausa.core.StudyItem
import br.com.pausa.core.StudyRules
import br.com.pausa.core.StudySource
import br.com.pausa.core.TimeRules
import br.com.pausa.core.monitor.AppleThresholdCursor
import br.com.pausa.core.monitor.AppleThresholdEvent
import br.com.pausa.core.monitor.AppleThresholdResult
import br.com.pausa.core.monitor.AppleThresholdRules
import br.com.pausa.core.monitor.MonitorBackendKind
import br.com.pausa.core.monitor.ObservedConsumptionResult
import br.com.pausa.core.monitor.ObservedConsumptionStatus
import br.com.pausa.core.monitor.ObservedUsageContext
import br.com.pausa.core.monitor.ObservedUsageCursor
import br.com.pausa.core.monitor.ObservedUsageInterval
import br.com.pausa.core.monitor.ObservedUsageRules
import br.com.pausa.core.monitor.ReturnLaunchStatus
import br.com.pausa.core.monitor.ReturnPermit
import br.com.pausa.core.monitor.ReturnPermitCheckStatus
import br.com.pausa.core.monitor.ReturnPermitRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

class RoomStudyRepository(
    private val database: AcclivitasDatabase,
    override val catalog: StudyCatalog = PrototypeSampleCatalog,
    private val clock: StudyClock = defaultStudyClock(),
    private val ids: IdGenerator = defaultIdGenerator(),
    private val backendKind: MonitorBackendKind = MonitorBackendKind.SIMULATED,
    private val beforeNormalRenewal: suspend (String) -> Unit = {},
) : StudyRepository {

    override val decks = (catalog as? br.com.acclivitas.prototype.shared.decks.LocalStudyCatalog)?.decks
    override val guidedLearning = (catalog as? CurriculumCatalog)?.let { GuidedLearningRepository(database, it, clock) }

    override val learningEvidence = LearningEvidenceRepository(database, catalog as? CurriculumCatalog, clock, ids)

    private val dao = database.dao()
    private val instanceMutex = Mutex()
    private val mutableState = MutableStateFlow<StudySnapshot?>(null)
    override val state: StateFlow<StudySnapshot?> = mutableState.asStateFlow()

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override suspend fun initialize(): StudySnapshot {
        catalog.initialize()
        return inWriteTransaction { _, _ -> }.second
    }

    override suspend fun refresh(): StudySnapshot = inWriteTransaction { _, _ -> }.second

    override suspend fun selectLearning(language: String, level: String): StudySnapshot {
        val curriculum = catalog as? CurriculumCatalog ?: error("Catálogo completo indisponível.")
        curriculum.initialize()
        require(curriculum.courses.any { it.language == language && it.units.any { unit -> unit.level == level } }) {
            "Escolha um idioma e nível disponíveis."
        }
        return inWriteTransaction { settings, _ ->
            dao.saveSettings(settings.copy(learningLanguage = language, learningLevel = level))
        }.second
    }

    override suspend fun startStudy(request: StartStudy): StudySession {
        require(!(request.integratedMobileLesson && request.curriculumMobilePresentation)) { "Escolha uma apresentação de estudo." }
        if (request.integratedMobileLesson) require(request.source == StudySource.Lesson(MobileFirstLesson.LESSON_ID)) {
            "A lição integrada está disponível somente no primeiro contato em inglês."
        }
        val loadedEntry = catalog.loadEntry(request.source)
        val curriculum = catalog as? CurriculumCatalog
        val selection = if (curriculum != null && request.source == StudySource.Review) state.value ?: initialize() else null
        val reviewCourse = selection?.let { selected -> curriculum!!.courses.firstOrNull { it.language == selected.settings.learningLanguage } }
        val reviewUnits = reviewCourse?.units?.filter { it.level == selection!!.settings.learningLevel }.orEmpty()
        val reviewUnit = reviewUnits.firstOrNull { ref -> ref.lessons.any { lesson -> selection!!.completions.none {
            it.lessonId == lesson.id && it.courseVersion == reviewCourse!!.version
        } } } ?: reviewUnits.firstOrNull()
        val freshReviewItems = reviewUnit?.let { curriculum!!.unit(it.id).lessons.flatMap { lesson -> lesson.items } }.orEmpty()
        val context = if (curriculum != null && request.source is StudySource.Lesson &&
            request.source.id != PrototypeSampleCatalog.DEFAULT_LESSON_ID) curriculum.lessonContext(request.source.id) else null
        val mobilePresentation = if (request.curriculumMobilePresentation) {
            MobileCurriculum.fromContext(requireNotNull(context) { "Apresentação disponível somente para lições do currículo." }, ::curriculumSha256)
        } else null
        val profileBeforeLoad = state.value?.settings?.activeProfile
        val requirements = if (context != null && profileBeforeLoad != null) buildList {
            if (context.unit.level == "A1") add(guidedLearning!!.load(profileBeforeLoad, GuidedTarget.Foundation(context.course.language)))
            add(guidedLearning!!.load(profileBeforeLoad, GuidedTarget.Lesson(context.lesson.id)))
        } else emptyList()
        return inWriteTransaction { settings, budget ->
            if (context != null) {
                check(profileBeforeLoad?.name == settings.activeProfile) { "O modo de estudo mudou. Tente novamente." }
                if (!request.integratedMobileLesson && !request.curriculumMobilePresentation) {
                    guidedLearning!!.requireReadyLocked(Profile.valueOf(settings.activeProfile), requirements, context)
                }
            }
            if (request.originAppId != null) {
                require(request.originAppId.isNotBlank()) {
                    "Origem de navegação inválida."
                }
                if (backendKind == MonitorBackendKind.SIMULATED) {
                    val selectedApps = decodeApps(settings.simulatedSelectedAppsJson)
                    require(request.originAppId in selectedApps) {
                        "Origem de navegação inválida para a política simulada."
                    }
                } else {
                    val nativePolicy = ensureNativePolicyRowLocked()
                    val selectedApps = decodeApps(nativePolicy.selectedAppsJson)
                    val validNativeOrigin = when (backendKind) {
                        MonitorBackendKind.ANDROID_ACCESSIBILITY -> request.originAppId in selectedApps
                        MonitorBackendKind.APPLE_SCREEN_TIME -> nativePolicy.opaqueSelectionCount > 0
                        MonitorBackendKind.SIMULATED -> false
                    }
                    require(validNativeOrigin) {
                        "Origem de navegação inválida para a política nativa."
                    }
                }
            }

            var reviewBankIds = emptySet<String>()
            val originalEntry = if (reviewCourse != null) {
                check(settings.activeProfile == selection!!.settings.activeProfile.name &&
                    settings.learningLanguage == selection.settings.learningLanguage &&
                    settings.learningLevel == selection.settings.learningLevel) { "O contexto de estudo mudou. Tente novamente." }
                val savedSessions = dao.sessionsForProfile(settings.activeProfile)
                val known = savedSessions.filter { it.courseId == reviewCourse.id && it.courseVersion == reviewCourse.version &&
                    it.sourceKind == "LESSON" && it.sourceId?.substringBeforeLast(':') in reviewUnits.map { ref -> ref.id }
                }.flatMap { decodeItems(it.itemsSnapshotJson) }
                val bank = (known + freshReviewItems).distinctBy { it.id }
                reviewBankIds = bank.map { it.id }.toSet()
                check(bank.size >= 5) { "Ainda não há cinco atividades distintas disponíveis para revisar." }
                val previous = savedSessions.firstOrNull { it.sourceKind == "REVIEW" && it.courseId == reviewCourse.id }
                    ?.let { decodeItems(it.itemsSnapshotJson).map { item -> item.id }.toSet() }.orEmpty()
                val selected = ReviewRules.selectStudyItems(bank, dao.progressForProfile(settings.activeProfile).map { it.toCore() }, clock.today(), previous)
                StudyCatalogEntry(StudySource.Review, reviewCourse.id, reviewCourse.version, reviewCourse.language,
                    "Revisar · ${reviewCourse.label}", EvaluationMode.VERIFIED, selected)
            } else requireNotNull(loadedEntry) { "Fonte de estudo indisponível." }
            check(originalEntry.profile == null || originalEntry.profile.name == settings.activeProfile) { "O modo de estudo mudou. Abra o baralho novamente." }
            val entry = if (request.integratedMobileLesson) {
                check(context?.course?.language == "en" && context.unit.level == "A1")
                originalEntry.copy(items = MobileFirstLesson.items(originalEntry.items),
                    preparation = StudyPreparation(MobileFirstLesson.TITLE, "Cumprimente e apresente seu nome.", emptyList(),
                        isSyntheticSample = false, mobileLesson = MobileLessonProgress()))
            } else if (request.useWrittenAlternatives) originalEntry.copy(items = originalEntry.items.map {
                LexicalLookup.rebase(it, requireNotNull(StudyRules.forWrittenStudy(it)) { "Esta atividade exige áudio e não possui alternativa escrita disponível." })
            }) else originalEntry
            require(entry.items.isNotEmpty()) { "A atividade não possui itens." }
            require(entry.items.map { it.id }.distinct().size == entry.items.size) {
                "A atividade contém itens duplicados."
            }

            val (sourceKind, sourceId) = encodeSource(request.source)
            val eligible = request.countForBalance &&
                entry.evaluationMode == EvaluationMode.VERIFIED &&
                entry.items.size == 5 &&
                budget.rewardCount < 6

            val existingPending = dao.sessionsForProfile(settings.activeProfile).firstOrNull { saved ->
                val savedPreparation = saved.preparationJson?.let { json.decodeFromString<StudyPreparation>(it) }
                val mobile = savedPreparation?.mobileLesson
                val partialPresentation = (savedPreparation?.mobilePresentation == null) != (savedPreparation?.mobileProgress == null)
                val mobilePending = partialPresentation || request.integratedMobileLesson && mobile?.version == 1 && mobile.phase != MobileLessonPhase.RESULT ||
                    (savedPreparation?.mobilePresentation != null || savedPreparation?.mobileProgress != null) &&
                    savedPreparation?.mobileProgress?.phase != MobileCurriculumPhase.RESULT
                (saved.completedAtMs == null || mobilePending) &&
                    saved.generation == budget.generation &&
                    saved.sourceKind == sourceKind &&
                    saved.sourceId == sourceId &&
                    saved.courseId == entry.courseId &&
                    saved.courseVersion == entry.courseVersion &&
                    (reviewCourse == null || decodeItems(saved.itemsSnapshotJson).all { it.id in reviewBankIds }) &&
                    (request.source == StudySource.Review || request.source is StudySource.Deck ||
                        mobilePresentation != null && decodeItems(saved.itemsSnapshotJson).let { items ->
                            items.map { it.id } == mobilePresentation.orderedItemIds && items.all {
                                it.courseId == mobilePresentation.courseId && it.language == mobilePresentation.language
                            }
                        } ||
                        request.integratedMobileLesson && saved.preparationJson?.let {
                            json.decodeFromString<StudyPreparation>(it).mobileLesson?.version == 1
                        } == true || saved.itemsSnapshotJson == json.encodeToString(entry.items)) &&
                    (saved.preparationJson?.let { json.decodeFromString<StudyPreparation>(it).mobileLesson != null } == true) == request.integratedMobileLesson &&
                    saved.evaluationMode == entry.evaluationMode.name &&
                    saved.countForBalance == request.countForBalance &&
                    (saved.rewardEligible == eligible || mobilePending || request.curriculumMobilePresentation) &&
                    saved.originAppId == request.originAppId
            }

            if (existingPending != null) {
                validateCurriculumSession(existingPending, existingPending.preparationJson?.let { json.decodeFromString<StudyPreparation>(it) },
                    decodeItems(existingPending.itemsSnapshotJson), dao.answersForSession(existingPending.id))
                dao.saveActiveSession(ActiveSessionEntity(profile = settings.activeProfile, sessionId = existingPending.id))
                return@inWriteTransaction mapSession(
                    entity = existingPending,
                    answerEntities = dao.answersForSession(existingPending.id),
                    draftEntities = dao.draftsForSession(existingPending.id),
                )
            }

            if (request.curriculumMobilePresentation) {
                guidedLearning!!.requireReadyLocked(Profile.valueOf(settings.activeProfile), requirements, requireNotNull(context))
            }

            val ineligibleReason = when {
                !request.countForBalance -> "Sessão iniciada como prática livre, sem contagem para saldo."
                entry.evaluationMode != EvaluationMode.VERIFIED -> "Autoavaliação não concede bônus de tempo."
                entry.items.size != 5 -> "São necessárias exatamente 5 atividades únicas para elegibilidade."
                budget.rewardCount >= 6 -> "O teto diário de 6 bônus foi atingido."
                else -> null
            }

            val newSessionId = ids.nextId()
            val preparation = if (mobilePresentation != null) {
                val scope = MobileCurriculumScope(newSessionId, settings.activeProfile, budget.generation,
                    mobilePresentation.courseId, mobilePresentation.courseVersion, mobilePresentation.language,
                    mobilePresentation.lessonId, mobilePresentation.contentHash)
                val facts = MobileCurriculumFacts(scope, entry.items.map { it.id }, emptyList(), emptyList(), false, 0,
                    entry.items.filter { it.kind in listOf(ExerciseKind.SPEAK, ExerciseKind.LISTEN) && br.com.pausa.core.StudyRules.forWrittenStudy(it) != null }.map { it.id }.toSet())
                (entry.preparation ?: StudyPreparation(entry.title, mobilePresentation.objective, emptyList(), isSyntheticSample = false))
                    .copy(mobilePresentation = mobilePresentation, mobileProgress = MobileCurriculum.start(mobilePresentation, facts, ::curriculumSha256))
            } else entry.preparation
            val created = SessionEntity(
                id = newSessionId,
                profile = settings.activeProfile,
                generation = budget.generation,
                sourceKind = sourceKind,
                sourceId = sourceId,
                courseId = entry.courseId,
                courseVersion = entry.courseVersion,
                language = entry.language,
                itemsSnapshotJson = json.encodeToString(entry.items),
                preparationJson = preparation?.let { json.encodeToString(it) },
                assistanceTracked = true,
                itemCount = entry.items.size,
                evaluationMode = entry.evaluationMode.name,
                countForBalance = request.countForBalance,
                rewardEligible = eligible,
                bonusIneligibleReason = ineligibleReason,
                originAppId = request.originAppId,
                createdAtMs = clock.nowMillis(),
            )
            dao.saveSession(created)
            dao.saveActiveSession(ActiveSessionEntity(profile = settings.activeProfile, sessionId = created.id))
            mapSession(created, emptyList())
        }.first
    }

    private suspend fun saveCurriculumTransition(session: SessionEntity, preparation: StudyPreparation,
        transition: MobileCurriculumTransition): SessionEntity = session.copy(
            feedbackAcknowledgedCount = transition.progress.acknowledgedCount,
            preparationJson = json.encodeToString(preparation.copy(mobileProgress = transition.progress)),
        ).also { dao.saveSession(it) }

    override suspend fun advanceCurriculumLesson(sessionId: String, revision: Int): StudySession =
        inWriteTransaction { settings, budget ->
            val session = checkNotNull(dao.session(sessionId)) { "Sessão indisponível." }
            check(session.profile == settings.activeProfile && session.generation == budget.generation) { "Esta sessão expirou." }
            val preparation = json.decodeFromString<StudyPreparation>(checkNotNull(session.preparationJson))
            val progress = checkNotNull(preparation.mobileProgress)
            val answers = dao.answersForSession(sessionId)
            if (progress.revision != revision) return@inWriteTransaction mapSession(session, answers, dao.draftsForSession(sessionId))
            val transition = MobileCurriculum.reduce(checkNotNull(preparation.mobilePresentation), progress,
                curriculumSessionFacts(session, preparation, decodeItems(session.itemsSnapshotJson), answers), revision,
                MobileCurriculumCommand.Next, ::curriculumSha256)
            mapSession(saveCurriculumTransition(session, preparation, transition), answers, dao.draftsForSession(sessionId))
        }.first

    override suspend fun reviewCurriculumAnswer(sessionId: String, revision: Int, answer: StudyAnswer): StudySession =
        inWriteTransaction { settings, budget ->
            val session = checkNotNull(dao.session(sessionId)) { "Sessão indisponível." }
            check(session.profile == settings.activeProfile && session.generation == budget.generation) { "Esta sessão expirou." }
            val preparation = json.decodeFromString<StudyPreparation>(checkNotNull(session.preparationJson))
            val progress = checkNotNull(preparation.mobileProgress)
            val answers = dao.answersForSession(sessionId)
            if (progress.revision != revision) return@inWriteTransaction mapSession(session, answers, dao.draftsForSession(sessionId))
            val items = decodeItems(session.itemsSnapshotJson)
            val facts = curriculumSessionFacts(session, preparation, items, answers)
            MobileCurriculum.validate(checkNotNull(preparation.mobilePresentation), progress, facts, ::curriculumSha256)
            check(progress.phase == MobileCurriculumPhase.REVIEW) { "Abra a questão de revisão atual." }
            val original = items.first { it.id == progress.reviewItemIds[progress.reviewIndex] }
            val item = if (progress.reviewWrittenAlternative) LexicalLookup.rebase(original,
                requireNotNull(StudyRules.forWrittenStudy(original)) { "Alternativa escrita indisponível." }) else original
            validateAnswerCompatibility(EvaluationMode.VERIFIED, item, answer)
            val transition = MobileCurriculum.reduce(preparation.mobilePresentation, progress, facts, revision,
                MobileCurriculumCommand.ReviewRecorded(original.id, StudyRules.correct(item, answer)), ::curriculumSha256)
            mapSession(saveCurriculumTransition(session, preparation, transition), answers, dao.draftsForSession(sessionId))
        }.first

    override suspend fun useCurriculumReviewWrittenAlternative(sessionId: String, revision: Int): StudySession =
        inWriteTransaction { settings, budget ->
            val session = checkNotNull(dao.session(sessionId)) { "Sessão indisponível." }
            check(session.profile == settings.activeProfile && session.generation == budget.generation) { "Esta sessão expirou." }
            val preparation = json.decodeFromString<StudyPreparation>(checkNotNull(session.preparationJson))
            val progress = checkNotNull(preparation.mobileProgress)
            val answers = dao.answersForSession(sessionId)
            if (progress.revision != revision) return@inWriteTransaction mapSession(session, answers, dao.draftsForSession(sessionId))
            val items = decodeItems(session.itemsSnapshotJson)
            val facts = curriculumSessionFacts(session, preparation, items, answers)
            MobileCurriculum.validate(checkNotNull(preparation.mobilePresentation), progress, facts, ::curriculumSha256)
            check(progress.phase == MobileCurriculumPhase.REVIEW) { "Abra a questão de revisão atual." }
            val itemId = progress.reviewItemIds[progress.reviewIndex]
            requireNotNull(StudyRules.forWrittenStudy(items.first { it.id == itemId })) { "Alternativa escrita indisponível." }
            val transition = MobileCurriculum.reduce(preparation.mobilePresentation, progress, facts, revision,
                MobileCurriculumCommand.UseWrittenReview(itemId), ::curriculumSha256)
            mapSession(saveCurriculumTransition(session, preparation, transition), answers, dao.draftsForSession(sessionId))
        }.first

    override suspend fun advanceMobileLesson(sessionId: String, revision: Int, command: MobileLessonCommand): StudySession =
        inWriteTransaction { settings, budget ->
            val session = checkNotNull(dao.session(sessionId))
            check(session.profile == settings.activeProfile && session.generation == budget.generation) { "Esta sessão expirou." }
            val preparation = json.decodeFromString<StudyPreparation>(checkNotNull(session.preparationJson))
            val progress = checkNotNull(preparation.mobileLesson)
            val answers = dao.answersForSession(sessionId)
            if (progress.revision != revision) return@inWriteTransaction mapSession(session, answers, dao.draftsForSession(sessionId))
            val items = decodeItems(session.itemsSnapshotJson)
            val recorded = mapSession(session, answers, emptyList()).answers
            val next = MobileFirstLesson.advance(progress, command, recorded, items)
            val updated = session.copy(
                preparationJson = json.encodeToString(preparation.copy(mobileLesson = next)),
                feedbackAcknowledgedCount = if (progress.phase == MobileLessonPhase.FEEDBACK) answers.size else session.feedbackAcknowledgedCount,
            )
            dao.saveSession(updated)
            mapSession(updated, answers, dao.draftsForSession(sessionId))
        }.first

    override suspend fun skipMobileSpeech(sessionId: String, revision: Int): StudySession =
        inWriteTransaction { settings, budget ->
            val session = checkNotNull(dao.session(sessionId))
            check(session.profile == settings.activeProfile && session.generation == budget.generation) { "Esta sessão expirou." }
            val preparation = json.decodeFromString<StudyPreparation>(checkNotNull(session.preparationJson))
            val progress = checkNotNull(preparation.mobileLesson)
            val answers = dao.answersForSession(sessionId)
            if (progress.revision != revision) return@inWriteTransaction mapSession(session, answers, dao.draftsForSession(sessionId))
            val items = decodeItems(session.itemsSnapshotJson)
            if (progress.phase == MobileLessonPhase.REVIEW) {
                val reviewed = items.first { it.id == progress.reviewQueue.first() }
                check(reviewed.kind == ExerciseKind.SPEAK && !progress.reviewWrittenAlternative)
                val next = progress.copy(revision = revision + 1, reviewWrittenAlternative = true)
                val updated = session.copy(preparationJson = json.encodeToString(preparation.copy(mobileLesson = next)))
                dao.saveSession(updated)
                return@inWriteTransaction mapSession(updated, answers, emptyList())
            }
            check(session.completedAtMs == null) { "Esta sessão já foi concluída." }
            val item = items.getOrNull(answers.size)
            check(progress.phase == MobileLessonPhase.QUESTION && item?.kind == ExerciseKind.SPEAK) { "A atividade de fala mudou." }
            val next = progress.copy(revision = revision + 1, phase = MobileLessonPhase.SKIPPED,
                skippedItemIds = progress.skippedItemIds + item!!.id)
            val updated = session.copy(itemsSnapshotJson = json.encodeToString(items.map { if (it.id == item.id) MobileFirstLesson.replacement(it) else it }),
                preparationJson = json.encodeToString(preparation.copy(mobileLesson = next)))
            dao.deleteDraft(sessionId, item.id)
            dao.saveSession(updated)
            mapSession(updated, answers, dao.draftsForSession(sessionId))
        }.first

    override suspend fun reviewMobileAnswer(sessionId: String, revision: Int, answer: StudyAnswer): StudySession =
        inWriteTransaction { settings, budget ->
            val session = checkNotNull(dao.session(sessionId))
            check(session.profile == settings.activeProfile && session.generation == budget.generation) { "Esta sessão expirou." }
            val preparation = json.decodeFromString<StudyPreparation>(checkNotNull(session.preparationJson))
            val progress = checkNotNull(preparation.mobileLesson)
            val answers = dao.answersForSession(sessionId)
            if (progress.revision != revision) return@inWriteTransaction mapSession(session, answers, emptyList())
            check(progress.phase == MobileLessonPhase.REVIEW)
            val original = decodeItems(session.itemsSnapshotJson).first { it.id == progress.reviewQueue.first() }
            val item = if (progress.reviewWrittenAlternative) MobileFirstLesson.replacement(original) else original
            validateAnswerCompatibility(EvaluationMode.VERIFIED, item, answer)
            val next = progress.copy(revision = revision + 1, phase = MobileLessonPhase.REVIEW_FEEDBACK,
                reviewCorrect = StudyRules.correct(item, answer))
            val updated = session.copy(preparationJson = json.encodeToString(preparation.copy(mobileLesson = next)))
            dao.saveSession(updated)
            mapSession(updated, answers, emptyList())
        }.first

    override suspend fun useWrittenAlternative(sessionId: String, itemId: String): StudySession = inWriteTransaction { settings, budget ->
        val session = checkNotNull(dao.session(sessionId)) { "Sessão indisponível." }
        check(session.profile == settings.activeProfile && session.generation == budget.generation && session.completedAtMs == null) {
            "Esta sessão expirou ou já foi concluída."
        }
        val answers = dao.answersForSession(sessionId)
        val items = decodeItems(session.itemsSnapshotJson)
        val current = items.getOrNull(answers.size)
        check(current?.id == itemId) { "A alternativa escrita só se aplica à atividade atual." }
        requireCurriculumQuestion(session, session.preparationJson?.let { json.decodeFromString<StudyPreparation>(it) }, items, answers)
        val alternative = LexicalLookup.rebase(current!!, requireNotNull(StudyRules.forWrittenStudy(current)) { "Alternativa escrita indisponível para esta atividade." })
        val changed = session.copy(itemsSnapshotJson = json.encodeToString(items.map { if (it.id == itemId) alternative else it }))
        dao.saveSession(changed)
        dao.deleteDraft(sessionId, itemId)
        mapSession(changed, answers, dao.draftsForSession(sessionId))
    }.first

    override suspend fun saveDraft(
        sessionId: String,
        itemId: String,
        answer: StudyAnswer?,
    ): StudySession = inWriteTransaction { settings, budget ->
        val session = checkNotNull(dao.session(sessionId)) { "Sessão de estudo indisponível." }
        check(session.profile == settings.activeProfile && session.generation == budget.generation) {
            "Esta sessão expirou. Inicie outra."
        }
        val items = decodeItems(session.itemsSnapshotJson)
        require(items.any { it.id == itemId }) { "Atividade inválida para esta sessão." }

        val existingAnswers = dao.answersForSession(sessionId)
        if (session.completedAtMs != null || existingAnswers.any { it.itemId == itemId }) {
            dao.deleteDraft(sessionId, itemId)
            val drafts = dao.draftsForSession(sessionId)
            return@inWriteTransaction mapSession(session, existingAnswers, drafts)
        }

        val currentItem = items.getOrNull(existingAnswers.size)
        check(currentItem != null && currentItem.id == itemId) {
            "Rascunho só pode ser salvo para a atividade atual."
        }

        requireCurriculumQuestion(session, session.preparationJson?.let { json.decodeFromString<StudyPreparation>(it) }, items, existingAnswers)
        if (answer == null || (answer is StudyAnswer.Text && answer.value.isEmpty())) {
            dao.deleteDraft(sessionId, itemId)
        } else {
            val draftEntity = when (answer) {
                is StudyAnswer.Choice -> {
                    require(
                        currentItem.kind in setOf(ExerciseKind.CHOICE, ExerciseKind.LISTEN) &&
                            answer.index in currentItem.options.indices,
                    ) { "Alternativa inválida para esta atividade." }
                    DraftEntity(
                        sessionId = sessionId,
                        itemId = itemId,
                        answerKind = "CHOICE",
                        choiceIndex = answer.index,
                        textValue = null,
                        updatedAtMs = clock.nowMillis(),
                    )
                }
                is StudyAnswer.Text -> {
                    require(
                        currentItem.kind in setOf(
                            ExerciseKind.TEXT,
                            ExerciseKind.GAP,
                            ExerciseKind.LISTEN,
                            ExerciseKind.SPEAK,
                        ) && answer.value.length <= 10_000,
                    ) { "Informe uma resposta escrita válida." }
                    DraftEntity(
                        sessionId = sessionId,
                        itemId = itemId,
                        answerKind = "TEXT",
                        choiceIndex = null,
                        textValue = answer.value,
                        updatedAtMs = clock.nowMillis(),
                    )
                }
                is StudyAnswer.Spoken,
                is StudyAnswer.SelfRating,
                -> throw IllegalArgumentException("Rascunho suporta apenas escolha ou texto.")
            }
            dao.saveDraft(draftEntity)
        }

        val drafts = dao.draftsForSession(sessionId)
        mapSession(session, existingAnswers, drafts)
    }.first

    override suspend fun submitAnswer(
        sessionId: String,
        itemId: String,
        answer: StudyAnswer,
    ): StudySession = inWriteTransaction { settings, budget ->
        val session = checkNotNull(dao.session(sessionId)) { "Sessão de estudo indisponível." }
        check(session.profile == settings.activeProfile && session.generation == budget.generation) {
            "Esta sessão expirou. Inicie outra."
        }

        val items = decodeItems(session.itemsSnapshotJson)
        require(items.any { it.id == itemId }) { "Atividade inválida para esta sessão." }

        val existingAnswers = dao.answersForSession(sessionId)
        if (session.completedAtMs != null || existingAnswers.any { it.itemId == itemId }) {
            return@inWriteTransaction mapSession(session, existingAnswers, dao.draftsForSession(sessionId))
        }

        val position = existingAnswers.size
        val preparation = session.preparationJson?.let { json.decodeFromString<StudyPreparation>(it) }
        preparation?.mobileLesson?.let { check(it.phase == MobileLessonPhase.QUESTION) { "Conclua o exemplo antes de responder." } }
        preparation?.mobileProgress?.let {
            check(it.phase == MobileCurriculumPhase.QUESTION) { "Leia a correção antes de responder à próxima questão." }
            MobileCurriculum.validate(checkNotNull(preparation.mobilePresentation), it,
                curriculumSessionFacts(session, preparation, items, existingAnswers), ::curriculumSha256)
        }
        val currentItem = items.getOrNull(position)
        check(currentItem != null && currentItem.id == itemId) {
            "Responda à atividade atual na sequência da sessão."
        }

        val mode = EvaluationMode.valueOf(session.evaluationMode)
        validateAnswerCompatibility(mode, currentItem, answer)

        val nowMs = clock.nowMillis()
        val today = clock.today()
        val isPositive = StudyRules.correct(currentItem, answer)
        val answerEntity = encodeAnswer(sessionId, itemId, position, answer, isPositive, nowMs)
        dao.insertAnswer(answerEntity)
        dao.deleteDraft(sessionId, itemId)

        updateQuestionProgress(
            profile = session.profile,
            itemId = itemId,
            isSelfRating = answer is StudyAnswer.SelfRating,
            isPositive = isPositive,
            today = today,
            nowMs = nowMs,
        )

        val allAnswers = existingAnswers + answerEntity
        val feedbackSession = preparation?.mobileLesson?.let { progress ->
            session.copy(preparationJson = json.encodeToString(preparation.copy(mobileLesson =
                progress.copy(phase = MobileLessonPhase.FEEDBACK, revision = progress.revision + 1))))
                .also { dao.saveSession(it) }
        } ?: session
        val finalized = if (allAnswers.size == items.size) {
            finalizeSession(feedbackSession, items, allAnswers, budget, nowMs)
        } else {
            feedbackSession
        }
        val updated = preparation?.mobileProgress?.let { progress ->
            val transition = MobileCurriculum.reduce(checkNotNull(preparation.mobilePresentation), progress,
                curriculumSessionFacts(finalized, preparation, items, allAnswers), progress.revision,
                MobileCurriculumCommand.AnswerRecorded, ::curriculumSha256)
            saveCurriculumTransition(finalized, preparation, transition)
        } ?: finalized
        mapSession(updated, allAnswers, dao.draftsForSession(sessionId))
    }.first

    override suspend fun acknowledgeFeedback(
        sessionId: String,
        itemId: String,
    ): StudySession = inWriteTransaction { settings, budget ->
        val session = checkNotNull(dao.session(sessionId)) { "Sessão de estudo indisponível." }
        check(session.profile == settings.activeProfile && session.generation == budget.generation) {
            "Esta sessão expirou. Inicie outra."
        }
        val answers = dao.answersForSession(sessionId)
        val answered = checkNotNull(answers.firstOrNull { it.itemId == itemId }) {
            "Responda à atividade antes de confirmar o feedback."
        }
        val preparation = session.preparationJson?.let { json.decodeFromString<StudyPreparation>(it) }
        preparation?.mobileProgress?.let { progress ->
            if (answered.position < session.feedbackAcknowledgedCount) return@inWriteTransaction mapSession(session, answers, dao.draftsForSession(sessionId))
            check(progress.phase == MobileCurriculumPhase.FEEDBACK && answers.last().itemId == itemId) { "Confirme a correção atual." }
            val transition = MobileCurriculum.reduce(checkNotNull(preparation.mobilePresentation), progress,
                curriculumSessionFacts(session, preparation, decodeItems(session.itemsSnapshotJson), answers), progress.revision,
                MobileCurriculumCommand.Next, ::curriculumSha256)
            return@inWriteTransaction mapSession(saveCurriculumTransition(session, preparation, transition), answers, dao.draftsForSession(sessionId))
        }
        val targetAckCount = maxOf(session.feedbackAcknowledgedCount, answered.position + 1)
        val updated = if (targetAckCount != session.feedbackAcknowledgedCount) {
            session.copy(feedbackAcknowledgedCount = targetAckCount).also { dao.saveSession(it) }
        } else {
            session
        }
        mapSession(updated, answers, dao.draftsForSession(sessionId))
    }.first

    override suspend fun claimReturn(sessionId: String): ReturnOutcome {
        check(backendKind == MonitorBackendKind.SIMULATED) {
            "Use o fluxo transacional de ReturnPermit no modo nativo."
        }
        return inWriteTransaction { settings, budget ->
            val session = dao.session(sessionId)
                ?: return@inWriteTransaction ReturnOutcome(
                    sessionId = sessionId,
                    status = ReturnStatus.MISSING_SESSION,
                    message = "Esta sessão não está mais disponível.",
                    isSimulated = true,
                    claimConsumed = false,
                )

            if (session.originAppId == null) {
                return@inWriteTransaction ReturnOutcome(
                    sessionId = sessionId,
                    status = ReturnStatus.NO_ORIGIN,
                    authorizedAppId = null,
                    message = "Nenhum aplicativo de origem associado.",
                    isSimulated = true,
                    claimConsumed = false,
                )
            }

            if (session.returnHandled) {
                return@inWriteTransaction ReturnOutcome(
                    sessionId = sessionId,
                    status = ReturnStatus.ALREADY_HANDLED,
                    authorizedAppId = null,
                    message = session.returnMessage ?: "O retorno desta sessão já foi tratado.",
                    isSimulated = true,
                    claimConsumed = false,
                )
            }

            if (session.completedAtMs == null) {
                return@inWriteTransaction ReturnOutcome(
                    sessionId = sessionId,
                    status = ReturnStatus.NOT_COMPLETED,
                    authorizedAppId = null,
                    message = "Conclua a sessão antes de solicitar o retorno.",
                    isSimulated = true,
                    claimConsumed = false,
                )
            }

            val selectedApps = decodeApps(settings.simulatedSelectedAppsJson)
            val focus = settings.focusWindow()
            val grant = dao.grantForSession(session.id)
            val evaluationMode = EvaluationMode.valueOf(session.evaluationMode)

            val (status, reason) = when {
                session.profile != settings.activeProfile || session.generation != budget.generation ->
                    ReturnStatus.DENIED_EXPIRED_SESSION to "Esta sessão expirou. Inicie outra."
                evaluationMode != EvaluationMode.VERIFIED || (session.score ?: 0) < 4 ->
                    ReturnStatus.DENIED_INSUFFICIENT_SCORE to
                        "São necessários pelo menos 4 acertos verificados para liberar tempo."
                !session.rewardEligible || session.grantedMs <= 0L || grant == null ->
                    ReturnStatus.DENIED_NO_GRANT to
                        (session.bonusIneligibleReason ?: "Esta sessão não concedeu bônus de tempo.")
                else -> {
                    val decision = AccessDecision.evaluate(
                        active = settings.simulatedMonitorActive,
                        selected = session.originAppId in selectedApps,
                        remainingMs = budget.remainingMs,
                        focus = focus,
                        now = clock.localNow(),
                    )
                    when (decision) {
                        AccessDecision.PAUSED -> ReturnStatus.DENIED_PAUSED to
                            "Monitor simulado pausado. Ative a política simulada antes de retornar."
                        AccessDecision.UNSELECTED -> ReturnStatus.DENIED_UNSELECTED to
                            "O aplicativo de origem não está mais selecionado na política simulada."
                        AccessDecision.FOCUS -> ReturnStatus.DENIED_FOCUS to
                            "O horário de foco está ativo. Seu bônus foi preservado."
                        AccessDecision.EXHAUSTED -> ReturnStatus.DENIED_EXHAUSTED to
                            "O saldo disponível já foi utilizado."
                        AccessDecision.ALLOWED -> ReturnStatus.AUTHORIZED_SIMULATED to null
                    }
                }
            }

            val authorized = status == ReturnStatus.AUTHORIZED_SIMULATED
            dao.saveSession(
                session.copy(
                    returnHandled = true,
                    returnAuthorized = authorized,
                    returnMessage = reason,
                ),
            )

            ReturnOutcome(
                sessionId = sessionId,
                status = status,
                authorizedAppId = if (authorized) session.originAppId else null,
                message = reason,
                isSimulated = true,
                claimConsumed = true,
            )
        }.first
    }

    override suspend fun changeProfile(profile: Profile): StudySnapshot =
        inWriteTransaction { settings, _ ->
            if (settings.activeProfile != profile.name) {
                dao.saveSettings(settings.copy(activeProfile = profile.name))
                ensureBudgetRowLocked(profile, settings.normalQuotaMinutes)
                bumpNativePolicyRevisionLocked()
            }
        }.second.also { decks?.refresh() }

    override suspend fun setSimulatedPolicy(
        active: Boolean?,
        selectedApps: Set<String>?,
        focusWindow: FocusWindow?,
    ): StudySnapshot {
        require(backendKind == MonitorBackendKind.SIMULATED) {
            "Política simulada não pode ser alterada no modo nativo."
        }
        return inWriteTransaction { settings, _ ->
            if (selectedApps != null) {
                require(selectedApps.size <= 100 && selectedApps.all { it.isNotBlank() && it.length <= 200 }) {
                    "Seleção simulada inválida."
                }
            }
            val updatedAppsJson = if (selectedApps != null) {
                json.encodeToString(selectedApps.toList().sorted())
            } else {
                settings.simulatedSelectedAppsJson
            }
            val updatedSettings = settings.copy(
                simulatedMonitorActive = active ?: settings.simulatedMonitorActive,
                simulatedSelectedAppsJson = updatedAppsJson,
                focusEnabled = focusWindow?.enabled ?: settings.focusEnabled,
                focusStartMinute = focusWindow?.startMinute ?: settings.focusStartMinute,
                focusEndMinute = focusWindow?.endMinute ?: settings.focusEndMinute,
            )
            dao.saveSettings(updatedSettings)
        }.second
    }

    override suspend fun setFocusWindow(window: FocusWindow): StudySnapshot =
        inWriteTransaction { settings, _ ->
            dao.saveSettings(
                settings.copy(
                    focusEnabled = window.enabled,
                    focusStartMinute = window.startMinute,
                    focusEndMinute = window.endMinute,
                ),
            )
            bumpNativePolicyRevisionLocked()
        }.second

    override suspend fun consumeSimulatedTime(
        elapsedMs: Long,
        foregroundAppId: String?,
        screenUnlocked: Boolean,
        expectedGeneration: String?,
    ): Budget {
        require(backendKind == MonitorBackendKind.SIMULATED) {
            "Consumo simulado não pode ser aplicado no modo nativo."
        }
        return inWriteTransaction { settings, budget ->
            require(elapsedMs >= 0L)
            if (expectedGeneration != null && budget.generation != expectedGeneration) {
                return@inWriteTransaction budget.toCore()
            }
            val selectedApps = decodeApps(settings.simulatedSelectedAppsJson)
            val decision = AccessDecision.evaluate(
                active = settings.simulatedMonitorActive,
                selected = foregroundAppId != null && foregroundAppId in selectedApps,
                remainingMs = budget.remainingMs,
                focus = settings.focusWindow(),
                now = clock.localNow(),
            )
            val updated = TimeRules.consume(
                budget = budget.toCore(),
                elapsedMs = elapsedMs,
                selectedForeground = decision == AccessDecision.ALLOWED,
                screenUnlocked = screenUnlocked,
            )
            if (updated != budget.toCore()) {
                dao.saveBudget(BudgetEntity.from(updated))
            }
            updated
        }.first
    }

    override suspend fun setNativePolicy(
        active: Boolean?,
        selectedApps: Set<String>?,
        focusWindow: FocusWindow?,
        opaqueSelectionCount: Int?,
        opaqueSelectionRef: String?,
    ): StudySnapshot {
        require(backendKind != MonitorBackendKind.SIMULATED) {
            "Política nativa indisponível no modo simulado."
        }
        if (selectedApps != null) {
            require(selectedApps.size <= 200 && selectedApps.all { it.isNotBlank() && it.length <= 200 }) {
                "Seleção nativa inválida."
            }
        }
        if (opaqueSelectionCount != null) {
            require(opaqueSelectionCount >= 0) { "Contagem opaca inválida." }
        }
        return inWriteTransaction { settings, _ ->
            val current = ensureNativePolicyRowLocked()
            val updatedAppsJson = if (selectedApps != null) {
                json.encodeToString(selectedApps.toList().sorted())
            } else {
                current.selectedAppsJson
            }
            dao.saveNativePolicy(
                current.copy(
                    active = active ?: current.active,
                    policyRevision = current.policyRevision + 1L,
                    selectedAppsJson = updatedAppsJson,
                    opaqueSelectionCount = opaqueSelectionCount ?: current.opaqueSelectionCount,
                    opaqueSelectionRef = opaqueSelectionRef ?: current.opaqueSelectionRef,
                    updatedAtMs = clock.nowMillis(),
                ),
            )
            if (focusWindow != null) {
                dao.saveSettings(
                    settings.copy(
                        focusEnabled = focusWindow.enabled,
                        focusStartMinute = focusWindow.startMinute,
                        focusEndMinute = focusWindow.endMinute,
                    ),
                )
            }
        }.second
    }

    override suspend fun allocateObserverEpoch(connectedAtMonotonicMs: Long): ObserverSessionContext {
        require(backendKind != MonitorBackendKind.SIMULATED) {
            "Epoch nativo indisponível no modo simulado."
        }
        require(connectedAtMonotonicMs >= 0L) {
            "Marca monotônica inicial inválida."
        }
        return inWriteTransaction { settings, budget ->
            val policy = ensureNativePolicyRowLocked()
            val existing = dao.observerCursor(backendKind.name)
            if (existing != null && existing.observerEpoch == Long.MAX_VALUE) {
                throw IllegalStateException("Limite máximo de epoch do observador atingido.")
            }
            val allocatedEpoch = if (existing == null) {
                1L
            } else {
                val candidate = maxOf(existing.nextEpoch, existing.observerEpoch + 1L)
                check(candidate > existing.observerEpoch) { "Limite máximo de epoch do observador atingido." }
                candidate
            }
            val nextEpoch = if (allocatedEpoch == Long.MAX_VALUE) Long.MAX_VALUE else allocatedEpoch + 1L
            val savedCursor = ObserverCursorEntity(
                backend = backendKind.name,
                nextEpoch = nextEpoch,
                observerEpoch = allocatedEpoch,
                connectedAtMonotonicMs = connectedAtMonotonicMs,
                lastSequence = 0L,
                lastEndMonotonicMs = connectedAtMonotonicMs,
                activeProfile = settings.activeProfile,
                budgetGeneration = budget.generation,
                policyRevision = policy.policyRevision,
            )
            dao.saveObserverCursor(savedCursor)
            val selectedPackages = decodeApps(policy.selectedAppsJson)
            val focus = settings.focusWindow()
            val decision = AccessDecision.evaluate(
                active = policy.active,
                selected = selectedPackages.isNotEmpty() || policy.opaqueSelectionCount > 0,
                remainingMs = budget.remainingMs,
                focus = focus,
                now = clock.localNow(),
            )
            ObserverSessionContext(
                context = ObservedUsageContext(
                    observerEpoch = allocatedEpoch,
                    policyRevision = policy.policyRevision,
                    profile = Profile.valueOf(settings.activeProfile),
                    budgetGeneration = budget.generation,
                    selectedPackages = selectedPackages,
                    screenUnlocked = true,
                    accessDecision = decision,
                ),
                cursor = ObservedUsageCursor.start(
                    observerEpoch = allocatedEpoch,
                    connectedAtMonotonicMs = connectedAtMonotonicMs,
                ),
            )
        }.first
    }

    override suspend fun consumeObservedInterval(
        interval: ObservedUsageInterval,
        screenUnlocked: Boolean,
    ): ObservedConsumptionResult {
        require(backendKind == MonitorBackendKind.ANDROID_ACCESSIBILITY) {
            "Consumo por intervalo monotônico exige backend Android nativo."
        }
        return inWriteTransaction { settings, budgetEntity ->
            val policy = ensureNativePolicyRowLocked()
            val cursorEntity = dao.observerCursor(backendKind.name)
            val currentBudget = budgetEntity.toCore()
            if (cursorEntity == null || cursorEntity.observerEpoch <= 0L) {
                val fallbackCursor = ObservedUsageCursor.start(
                    observerEpoch = interval.observerEpoch.coerceAtLeast(1L),
                    connectedAtMonotonicMs = 0L,
                )
                return@inWriteTransaction ObservedConsumptionResult(
                    budget = currentBudget,
                    cursor = fallbackCursor,
                    status = ObservedConsumptionStatus.REJECTED_EPOCH_MISMATCH,
                    consumedMs = 0L,
                )
            }

            val cursor = ObservedUsageCursor(
                observerEpoch = cursorEntity.observerEpoch,
                connectedAtMonotonicMs = cursorEntity.connectedAtMonotonicMs,
                lastSequence = cursorEntity.lastSequence,
                lastEndMonotonicMs = cursorEntity.lastEndMonotonicMs,
            )
            val selectedPackages = decodeApps(policy.selectedAppsJson)
            val decision = AccessDecision.evaluate(
                active = policy.active,
                selected = interval.packageName in selectedPackages,
                remainingMs = currentBudget.remainingMs,
                focus = settings.focusWindow(),
                now = clock.localNow(),
            )
            val context = ObservedUsageContext(
                observerEpoch = cursorEntity.observerEpoch,
                policyRevision = policy.policyRevision,
                profile = Profile.valueOf(settings.activeProfile),
                budgetGeneration = currentBudget.generation,
                selectedPackages = selectedPackages,
                screenUnlocked = screenUnlocked,
                accessDecision = decision,
            )
            val result = ObservedUsageRules.consume(
                budget = currentBudget,
                cursor = cursor,
                interval = interval,
                context = context,
            )
            if (result.applied) {
                dao.saveBudget(BudgetEntity.from(result.budget))
                dao.saveObserverCursor(
                    cursorEntity.copy(
                        lastSequence = result.cursor.lastSequence,
                        lastEndMonotonicMs = result.cursor.lastEndMonotonicMs,
                        activeProfile = settings.activeProfile,
                        budgetGeneration = result.budget.generation,
                        policyRevision = policy.policyRevision,
                    ),
                )
            }
            result
        }.first
    }

    override suspend fun reconcileAppleThresholds(events: List<AppleThresholdEvent>): List<AppleThresholdResult> {
        require(backendKind == MonitorBackendKind.APPLE_SCREEN_TIME) {
            "Reconciliação Apple exige backend Apple Screen Time."
        }
        return inWriteTransaction { settings, initialBudgetEntity ->
            val policy = ensureNativePolicyRowLocked()
            var currentBudget = initialBudgetEntity.toCore()
            val results = mutableListOf<AppleThresholdResult>()
            val focus = settings.focusWindow()
            events.forEach { event ->
                val stored = dao.appleThresholdCursor(event.monitorId)
                val cursor = if (stored != null &&
                    stored.period == currentBudget.period &&
                    stored.budgetGeneration == currentBudget.generation &&
                    stored.policyRevision == policy.policyRevision
                ) {
                    AppleThresholdCursor(
                        monitorId = stored.monitorId,
                        period = stored.period,
                        budgetGeneration = stored.budgetGeneration,
                        policyRevision = stored.policyRevision,
                        appliedCumulativeMs = stored.appliedCumulativeMs,
                        appliedEventIds = decodeApps(stored.appliedEventIdsJson),
                    )
                } else {
                    AppleThresholdCursor(
                        monitorId = event.monitorId.ifBlank { "unknown" },
                        period = currentBudget.period,
                        budgetGeneration = currentBudget.generation,
                        policyRevision = policy.policyRevision,
                    )
                }
                val decision = AccessDecision.evaluate(
                    active = policy.active,
                    selected = policy.opaqueSelectionCount > 0,
                    remainingMs = currentBudget.remainingMs,
                    focus = focus,
                    now = clock.localNow(),
                )
                val result = AppleThresholdRules.apply(
                    budget = currentBudget,
                    cursor = cursor,
                    event = event,
                    activeAccessDecision = decision,
                )
                results += result
                if (result.applied) {
                    currentBudget = result.budget
                    dao.saveBudget(BudgetEntity.from(currentBudget))
                    dao.saveAppleThresholdCursor(
                        AppleThresholdCursorEntity(
                            monitorId = result.cursor.monitorId,
                            period = result.cursor.period,
                            budgetGeneration = result.cursor.budgetGeneration,
                            policyRevision = result.cursor.policyRevision,
                            appliedCumulativeMs = result.cursor.appliedCumulativeMs,
                            appliedEventIdsJson = json.encodeToString(result.cursor.appliedEventIds.toList().sorted()),
                        ),
                    )
                }
            }
            results
        }.first
    }

    override suspend fun issueReturnPermit(sessionId: String): ReturnPermitOutcome {
        require(backendKind != MonitorBackendKind.SIMULATED) {
            "ReturnPermit nativo não se aplica ao modo simulado."
        }
        return inWriteTransaction { settings, budget ->
            val session = dao.session(sessionId)
                ?: return@inWriteTransaction ReturnPermitOutcome(
                    outcome = ReturnOutcome(
                        sessionId = sessionId,
                        status = ReturnStatus.MISSING_SESSION,
                        message = "Esta sessão não está mais disponível.",
                        isSimulated = false,
                        claimConsumed = false,
                    ),
                )

            if (session.originAppId == null) {
                return@inWriteTransaction ReturnPermitOutcome(
                    outcome = ReturnOutcome(
                        sessionId = sessionId,
                        status = ReturnStatus.NO_ORIGIN,
                        message = "Nenhum aplicativo de origem associado.",
                        isSimulated = false,
                        claimConsumed = false,
                    ),
                )
            }

            if (session.returnHandled) {
                return@inWriteTransaction ReturnPermitOutcome(
                    outcome = ReturnOutcome(
                        sessionId = sessionId,
                        status = ReturnStatus.ALREADY_HANDLED,
                        message = session.returnMessage ?: "O retorno desta sessão já foi tratado.",
                        isSimulated = false,
                        claimConsumed = false,
                    ),
                )
            }

            if (session.completedAtMs == null) {
                return@inWriteTransaction ReturnPermitOutcome(
                    outcome = ReturnOutcome(
                        sessionId = sessionId,
                        status = ReturnStatus.NOT_COMPLETED,
                        message = "Conclua a sessão antes de solicitar o retorno.",
                        isSimulated = false,
                        claimConsumed = false,
                    ),
                )
            }

            val nativePolicy = ensureNativePolicyRowLocked()
            val selectedApps = decodeApps(nativePolicy.selectedAppsJson)
            val grant = dao.grantForSession(session.id)
            val evaluationMode = EvaluationMode.valueOf(session.evaluationMode)
            val originSelected = when (backendKind) {
                MonitorBackendKind.ANDROID_ACCESSIBILITY -> session.originAppId in selectedApps
                MonitorBackendKind.APPLE_SCREEN_TIME -> nativePolicy.opaqueSelectionCount > 0
                MonitorBackendKind.SIMULATED -> false
            }

            val (denyStatus, denyReason) = when {
                session.profile != settings.activeProfile || session.generation != budget.generation ->
                    ReturnStatus.DENIED_EXPIRED_SESSION to "Esta sessão expirou. Inicie outra."
                evaluationMode != EvaluationMode.VERIFIED || (session.score ?: 0) < 4 ->
                    ReturnStatus.DENIED_INSUFFICIENT_SCORE to
                        "São necessários pelo menos 4 acertos verificados para liberar tempo."
                !session.rewardEligible || session.grantedMs <= 0L || grant == null ->
                    ReturnStatus.DENIED_NO_GRANT to
                        (session.bonusIneligibleReason ?: "Esta sessão não concedeu bônus de tempo.")
                else -> {
                    val decision = AccessDecision.evaluate(
                        active = nativePolicy.active,
                        selected = originSelected,
                        remainingMs = budget.remainingMs,
                        focus = settings.focusWindow(),
                        now = clock.localNow(),
                    )
                    when (decision) {
                        AccessDecision.PAUSED -> ReturnStatus.DENIED_PAUSED to
                            "Controle nativo pausado."
                        AccessDecision.UNSELECTED -> ReturnStatus.DENIED_UNSELECTED to
                            "O aplicativo de origem não está mais selecionado."
                        AccessDecision.FOCUS -> ReturnStatus.DENIED_FOCUS to
                            "O horário de foco está ativo. Seu bônus foi preservado."
                        AccessDecision.EXHAUSTED -> ReturnStatus.DENIED_EXHAUSTED to
                            "O saldo disponível já foi utilizado."
                        AccessDecision.ALLOWED -> null to null
                    }
                }
            }

            if (denyStatus != null) {
                dao.saveSession(
                    session.copy(
                        returnHandled = true,
                        returnAuthorized = false,
                        returnMessage = denyReason,
                    ),
                )
                return@inWriteTransaction ReturnPermitOutcome(
                    outcome = ReturnOutcome(
                        sessionId = sessionId,
                        status = denyStatus,
                        message = denyReason,
                        isSimulated = false,
                        claimConsumed = true,
                    ),
                )
            }

            val existingPermit = dao.returnPermitForSession(session.id)?.let(::toCorePermit)
            val nowMs = clock.nowMillis()
            val permit = if (
                existingPermit != null &&
                !existingPermit.isConsumed &&
                nowMs <= existingPermit.expiresAtMs &&
                existingPermit.policyRevision == nativePolicy.policyRevision &&
                existingPermit.budgetGeneration == budget.generation
            ) {
                existingPermit
            } else {
                val created = ReturnPermit(
                    permitId = ids.nextId(),
                    sessionId = session.id,
                    backend = backendKind,
                    originId = session.originAppId,
                    profile = Profile.valueOf(settings.activeProfile),
                    budgetGeneration = budget.generation,
                    policyRevision = nativePolicy.policyRevision,
                    issuedAtMs = nowMs,
                    expiresAtMs = nowMs + RETURN_PERMIT_TTL_MS,
                )
                dao.saveReturnPermit(toPermitEntity(created))
                created
            }

            ReturnPermitOutcome(
                outcome = ReturnOutcome(
                    sessionId = sessionId,
                    status = ReturnStatus.AUTHORIZED_NATIVE,
                    authorizedAppId = permit.originId,
                    isSimulated = false,
                    claimConsumed = false,
                ),
                permit = permit,
            )
        }.first
    }

    override suspend fun consumeReturnPermit(permitId: String): ReturnPermitConsumeResult {
        require(backendKind != MonitorBackendKind.SIMULATED) {
            "ReturnPermit nativo não se aplica ao modo simulado."
        }
        return inWriteTransaction { settings, budget ->
            val entity = dao.returnPermit(permitId)
                ?: return@inWriteTransaction ReturnPermitConsumeResult(
                    outcome = ReturnOutcome(
                        sessionId = "",
                        status = ReturnStatus.MISSING_SESSION,
                        message = "Permissão de retorno não encontrada.",
                        isSimulated = false,
                        claimConsumed = false,
                    ),
                )
            val permit = toCorePermit(entity)
            val session = dao.session(permit.sessionId)
                ?: return@inWriteTransaction ReturnPermitConsumeResult(
                    outcome = ReturnOutcome(
                        sessionId = permit.sessionId,
                        status = ReturnStatus.MISSING_SESSION,
                        message = "Esta sessão não está mais disponível.",
                        isSimulated = false,
                        claimConsumed = false,
                    ),
                )

            val nativePolicy = ensureNativePolicyRowLocked()
            val selectedApps = decodeApps(nativePolicy.selectedAppsJson)
            val originSelected = when (backendKind) {
                MonitorBackendKind.ANDROID_ACCESSIBILITY -> permit.originId in selectedApps
                MonitorBackendKind.APPLE_SCREEN_TIME -> nativePolicy.opaqueSelectionCount > 0
                MonitorBackendKind.SIMULATED -> false
            }
            val decision = AccessDecision.evaluate(
                active = nativePolicy.active,
                selected = originSelected,
                remainingMs = budget.remainingMs,
                focus = settings.focusWindow(),
                now = clock.localNow(),
            )
            val nowMs = clock.nowMillis()
            val checkStatus = ReturnPermitRules.evaluateConsumption(
                permit = permit,
                nowMs = nowMs,
                activeBackend = backendKind,
                activeProfile = Profile.valueOf(settings.activeProfile),
                activeGeneration = budget.generation,
                activePolicyRevision = nativePolicy.policyRevision,
                accessDecision = decision,
            )

            if (checkStatus != ReturnPermitCheckStatus.VALID) {
                val (denyStatus, message) = when (checkStatus) {
                    ReturnPermitCheckStatus.ALREADY_CONSUMED ->
                        ReturnStatus.ALREADY_HANDLED to "O retorno desta sessão já foi utilizado."
                    ReturnPermitCheckStatus.EXPIRED,
                    ReturnPermitCheckStatus.GENERATION_MISMATCH,
                    ReturnPermitCheckStatus.POLICY_MISMATCH,
                    ReturnPermitCheckStatus.BACKEND_MISMATCH,
                    -> ReturnStatus.DENIED_EXPIRED_SESSION to "Permissão de retorno expirada ou desatualizada."
                    ReturnPermitCheckStatus.ACCESS_DENIED -> when (decision) {
                        AccessDecision.PAUSED -> ReturnStatus.DENIED_PAUSED to "Controle nativo pausado."
                        AccessDecision.UNSELECTED -> ReturnStatus.DENIED_UNSELECTED to "Aplicativo não selecionado."
                        AccessDecision.FOCUS -> ReturnStatus.DENIED_FOCUS to "O horário de foco está ativo. Seu bônus foi preservado."
                        AccessDecision.EXHAUSTED -> ReturnStatus.DENIED_EXHAUSTED to "O saldo disponível já foi utilizado."
                        AccessDecision.ALLOWED -> ReturnStatus.DENIED_LAUNCH_FAILED to "Acesso indisponível."
                    }
                    ReturnPermitCheckStatus.VALID -> error("unreachable")
                }
                if (!session.returnHandled) {
                    dao.saveSession(
                        session.copy(
                            returnHandled = true,
                            returnAuthorized = false,
                            returnMessage = message,
                        ),
                    )
                }
                if (!entity.consumedAtMs.let { it != null }) {
                    dao.saveReturnPermit(
                        entity.copy(
                            consumedAtMs = nowMs,
                            launchStatus = ReturnLaunchStatus.CANCELLED_REVOKED.name,
                            launchMessage = message,
                        ),
                    )
                }
                return@inWriteTransaction ReturnPermitConsumeResult(
                    outcome = ReturnOutcome(
                        sessionId = permit.sessionId,
                        status = denyStatus,
                        message = message,
                        isSimulated = false,
                        claimConsumed = checkStatus != ReturnPermitCheckStatus.ALREADY_CONSUMED,
                    ),
                )
            }

            val consumed = permit.copy(consumedAtMs = nowMs)
            dao.saveReturnPermit(toPermitEntity(consumed))
            dao.saveSession(
                session.copy(
                    returnHandled = true,
                    returnAuthorized = false,
                    returnMessage = "Permissão de retorno consumida; aguardando abertura.",
                ),
            )
            ReturnPermitConsumeResult(
                permit = consumed,
                outcome = ReturnOutcome(
                    sessionId = permit.sessionId,
                    status = ReturnStatus.AUTHORIZED_NATIVE,
                    authorizedAppId = permit.originId,
                    isSimulated = false,
                    claimConsumed = true,
                ),
            )
        }.first
    }

    override suspend fun recordReturnLaunchResult(
        permitId: String,
        result: ExternalLaunchResult,
    ): ReturnOutcome {
        require(backendKind != MonitorBackendKind.SIMULATED) {
            "Registro de abertura nativa não se aplica ao modo simulado."
        }
        return inWriteTransaction { _, _ ->
            val entity = dao.returnPermit(permitId)
                ?: return@inWriteTransaction ReturnOutcome(
                    sessionId = "",
                    status = ReturnStatus.MISSING_SESSION,
                    message = "Permissão de retorno não encontrada.",
                    isSimulated = false,
                    claimConsumed = false,
                )
            dao.saveReturnPermit(
                entity.copy(
                    launchStatus = result.status.name,
                    launchMessage = result.message,
                ),
            )
            val session = dao.session(entity.sessionId)
            val status = if (result.launched) ReturnStatus.AUTHORIZED_NATIVE else ReturnStatus.DENIED_LAUNCH_FAILED
            if (session != null) {
                dao.saveSession(
                    session.copy(
                        returnHandled = true,
                        returnAuthorized = result.launched,
                        returnMessage = result.message ?: if (result.launched) {
                            "Retorno autorizado para ${entity.originId}."
                        } else {
                            "Não foi possível abrir ${entity.originId}."
                        },
                    ),
                )
            }
            ReturnOutcome(
                sessionId = entity.sessionId,
                status = status,
                authorizedAppId = if (result.launched) entity.originId else null,
                message = result.message,
                isSimulated = false,
                claimConsumed = true,
            )
        }.first
    }

    private suspend fun <T> inWriteTransaction(
        block: suspend (settings: SettingsEntity, activeBudget: BudgetEntity) -> T,
    ): Pair<T, StudySnapshot> = instanceMutex.withLock {
        val resultAndSnapshot = database.useWriterConnection { connection ->
            prepareBusyTimeout(connection)
            connection.immediateTransaction {
                val (settings, activeBudget) = ensureInitializedAndRenewDayLocked()
                val result = block(settings, activeBudget)
                val snapshot = loadSnapshotLocked()
                result to snapshot
            }
        }
        mutableState.value = resultAndSnapshot.second
        resultAndSnapshot
    }

    private suspend fun prepareBusyTimeout(connection: Transactor) {
        connection.usePrepared("PRAGMA busy_timeout = 5000") { statement ->
            statement.step()
        }
    }

    private suspend fun ensureInitializedAndRenewDayLocked(): Pair<SettingsEntity, BudgetEntity> {
        val settings = dao.settings() ?: SettingsEntity().also { dao.saveSettings(it) }
        if (backendKind != MonitorBackendKind.SIMULATED) {
            ensureNativePolicyRowLocked()
        }
        Profile.entries.forEach { profile ->
            ensureBudgetRowLocked(profile, settings.normalQuotaMinutes)
        }
        renewNormalDayIfNeededLocked()
        val refreshedSettings = requireNotNull(dao.settings())
        val activeBudget = requireNotNull(dao.budget(refreshedSettings.activeProfile))
        return refreshedSettings to activeBudget
    }

    private suspend fun ensureNativePolicyRowLocked(): NativePolicyEntity {
        val existing = dao.nativePolicy(backendKind.name)
        if (existing != null) return existing
        val created = NativePolicyEntity(
            backend = backendKind.name,
            active = false,
            policyRevision = 1L,
            selectedAppsJson = "[]",
            opaqueSelectionCount = 0,
            opaqueSelectionRef = null,
            updatedAtMs = clock.nowMillis(),
        )
        dao.saveNativePolicy(created)
        return created
    }

    private suspend fun bumpNativePolicyRevisionLocked() {
        if (backendKind == MonitorBackendKind.SIMULATED) return
        val current = ensureNativePolicyRowLocked()
        dao.saveNativePolicy(
            current.copy(
                policyRevision = current.policyRevision + 1L,
                updatedAtMs = clock.nowMillis(),
            ),
        )
    }

    private suspend fun ensureBudgetRowLocked(profile: Profile, normalQuotaMinutes: Int): BudgetEntity {
        val existing = dao.budget(profile.name)
        if (existing != null) return existing
        val minutes = if (profile == Profile.NORMAL) normalQuotaMinutes else 30
        val created = BudgetEntity.from(
            Budget.fresh(
                profile = profile,
                day = clock.today().toString(),
                generation = ids.nextId(),
                minutes = minutes,
            ),
        )
        dao.saveBudget(created)
        return created
    }

    private suspend fun renewNormalDayIfNeededLocked() {
        val row = dao.budget(Profile.NORMAL.name) ?: return
        val current = row.toCore()
        val renewed = current.forDay(clock.today().toString(), ids.nextId())
        if (renewed != current) {
            beforeNormalRenewal(current.generation)
            dao.saveBudget(BudgetEntity.from(renewed))
            bumpNativePolicyRevisionLocked()
        }
    }

    private suspend fun updateQuestionProgress(
        profile: String,
        itemId: String,
        isSelfRating: Boolean,
        isPositive: Boolean,
        today: kotlinx.datetime.LocalDate,
        nowMs: Long,
    ) {
        val prior = dao.progressForItem(profile, itemId)
        if (isSelfRating) {
            val updated = (prior ?: QuestionProgressEntity(profile = profile, questionId = itemId)).copy(
                declaredSeen = (prior?.declaredSeen ?: 0) + 1,
                declaredCorrect = (prior?.declaredCorrect ?: 0) + if (isPositive) 1 else 0,
                declaredLastAnsweredMs = nowMs,
            )
            dao.saveProgress(updated)
        } else {
            val nextVerified = (prior?.toCore() ?: br.com.pausa.core.QuestionProgress(itemId))
                .answer(isPositive, today, nowMs)
            dao.saveProgress(
                QuestionProgressEntity.fromVerified(
                    profile = profile,
                    progress = nextVerified,
                    declaredSeen = prior?.declaredSeen ?: 0,
                    declaredCorrect = prior?.declaredCorrect ?: 0,
                    declaredLastAnsweredMs = prior?.declaredLastAnsweredMs ?: 0L,
                ),
            )
        }
    }

    private suspend fun finalizeSession(
        session: SessionEntity,
        items: List<StudyItem>,
        allAnswers: List<AnswerEntity>,
        budgetEntity: BudgetEntity,
        nowMs: Long,
    ): SessionEntity {
        val positiveCount = allAnswers.count { it.correct }
        val mode = EvaluationMode.valueOf(session.evaluationMode)
        val isVerified = mode == EvaluationMode.VERIFIED
        val verifiedScore: Int? = if (isVerified) positiveCount else null
        val declaredRememberedCount: Int? = if (!isVerified) positiveCount else null

        val existingGrant = dao.grantForSession(session.id)
        val hasFiveUniqueItems = items.size == 5 && items.map { it.id }.distinct().size == 5
        val budgetCore = budgetEntity.toCore()

        val grantedMs: Long = if (
            existingGrant == null &&
            session.rewardEligible &&
            isVerified &&
            hasFiveUniqueItems &&
            budgetCore.rewardCount < 6
        ) {
            val reward: Reward = TimeRules.reward(budgetCore, positiveCount)
            if (reward.grantedMs > 0L) {
                dao.saveBudget(BudgetEntity.from(reward.budget))
                dao.insertGrant(
                    BonusGrantEntity(
                        sessionId = session.id,
                        profile = session.profile,
                        period = budgetEntity.period,
                        generation = budgetEntity.generation,
                        grantedMs = reward.grantedMs,
                        grantedAtMs = nowMs,
                    ),
                )
            }
            reward.grantedMs
        } else {
            existingGrant?.grantedMs ?: 0L
        }

        val ineligibleReason = when {
            grantedMs > 0L -> null
            session.bonusIneligibleReason != null -> session.bonusIneligibleReason
            !isVerified -> "Autoavaliação não concede bônus de tempo."
            !hasFiveUniqueItems -> "São necessárias exatamente 5 atividades únicas para conceder bônus."
            positiveCount < 4 -> "São necessários pelo menos 4 acertos em 5."
            budgetCore.rewardCount >= 6 -> "O teto diário de 6 bônus foi atingido."
            else -> "Esta sessão não concedeu bônus."
        }

        if (
            isVerified &&
            session.sourceKind == "LESSON" &&
            hasFiveUniqueItems &&
            (verifiedScore ?: 0) >= 4 &&
            session.sourceId != null
        ) {
            if (catalog is CurriculumCatalog && session.courseId != null && session.courseVersion != null &&
                session.sourceId != PrototypeSampleCatalog.DEFAULT_LESSON_ID) {
                dao.insertCurriculumCompletion(CurriculumCompletionEntity(session.profile, session.courseId,
                    session.courseVersion, session.sourceId, nowMs, session.id))
            } else dao.insertCompletionIgnore(
                LessonCompletionEntity(
                    profile = session.profile,
                    lessonId = session.sourceId,
                    completedAtMs = nowMs,
                    sessionId = session.id,
                    courseVersion = session.courseVersion,
                ),
            )
        }

        val completedSession = session.copy(
            completedAtMs = nowMs,
            score = verifiedScore,
            declaredRememberedCount = declaredRememberedCount,
            grantedMs = grantedMs,
            bonusIneligibleReason = ineligibleReason,
        )
        dao.saveSession(completedSession)
        return completedSession
    }

    private suspend fun loadSnapshotLocked(): StudySnapshot {
        val settings = requireNotNull(dao.settings())
        val activeProfile = Profile.valueOf(settings.activeProfile)
        val budgetsByProfile = dao.budgets().associate { Profile.valueOf(it.profile) to it.toCore() }
        val activeBudget = requireNotNull(budgetsByProfile[activeProfile])

        val answersBySession = dao.answersForProfile(activeProfile.name).groupBy { it.sessionId }
        val draftsBySession = dao.draftsForProfile(activeProfile.name).groupBy { it.sessionId }
        val sessions = dao.sessionsForProfile(activeProfile.name).map { entity ->
            mapSession(
                entity = entity,
                answerEntities = answersBySession[entity.id].orEmpty(),
                draftEntities = draftsBySession[entity.id].orEmpty(),
            )
        }

        val activePointer = dao.activeSession(activeProfile.name)
        val activeSession = activePointer?.let { pointer ->
            sessions.firstOrNull { session ->
                session.id == pointer.sessionId &&
                    session.profile == activeProfile &&
                    session.generation == activeBudget.generation
            }
        }

        val progress = dao.progressForProfile(activeProfile.name).map { entity ->
            QuestionProgressRecord(
                profile = Profile.valueOf(entity.profile),
                verified = entity.toCore(),
                declaredSeen = entity.declaredSeen,
                declaredCorrect = entity.declaredCorrect,
                declaredLastAnsweredMs = entity.declaredLastAnsweredMs,
            )
        }

        val completions = dao.completionsForProfile(activeProfile.name).map { entity ->
            LessonCompletion(
                profile = Profile.valueOf(entity.profile),
                lessonId = entity.lessonId,
                completedAtMs = entity.completedAtMs,
                sessionId = entity.sessionId,
                courseVersion = entity.courseVersion,
            )
        }

        val versionedCompletions = dao.curriculumCompletions(activeProfile.name).map {
            LessonCompletion(Profile.valueOf(it.profile), it.lessonId, it.completedAtMs, it.sessionId, it.courseVersion)
        }

        val grants = dao.grantsForProfile(activeProfile.name).map { entity ->
            BonusGrant(
                sessionId = entity.sessionId,
                profile = Profile.valueOf(entity.profile),
                period = entity.period,
                generation = entity.generation,
                grantedMs = entity.grantedMs,
                grantedAtMs = entity.grantedAtMs,
            )
        }

        val simulatedApps = decodeApps(settings.simulatedSelectedAppsJson)
        val focusWindow = settings.focusWindow()
        val nativePolicyEntity = if (backendKind != MonitorBackendKind.SIMULATED) {
            ensureNativePolicyRowLocked()
        } else {
            null
        }
        val nativePolicy = nativePolicyEntity?.let { entity ->
            NativeScreenTimePolicy(
                backend = backendKind,
                active = entity.active,
                policyRevision = entity.policyRevision,
                selectedApps = decodeApps(entity.selectedAppsJson),
                opaqueSelectionCount = entity.opaqueSelectionCount,
                focusWindow = focusWindow,
            )
        }
        val observerCursor = if (backendKind != MonitorBackendKind.SIMULATED) {
            dao.observerCursor(backendKind.name)?.takeIf { it.observerEpoch > 0L }?.let { cursor ->
                ObservedUsageCursor(
                    observerEpoch = cursor.observerEpoch,
                    connectedAtMonotonicMs = cursor.connectedAtMonotonicMs,
                    lastSequence = cursor.lastSequence,
                    lastEndMonotonicMs = cursor.lastEndMonotonicMs,
                )
            }
        } else {
            null
        }

        val decision = if (nativePolicy != null) {
            AccessDecision.evaluate(
                active = nativePolicy.active,
                selected = nativePolicy.hasAnySelection,
                remainingMs = activeBudget.remainingMs,
                focus = focusWindow,
                now = clock.localNow(),
            )
        } else {
            AccessDecision.evaluate(
                active = settings.simulatedMonitorActive,
                selected = simulatedApps.isNotEmpty(),
                remainingMs = activeBudget.remainingMs,
                focus = focusWindow,
                now = clock.localNow(),
            )
        }

        return StudySnapshot(
            settings = StudySettings(
                activeProfile = activeProfile,
                simulatedPolicy = SimulatedScreenTimePolicy(
                    active = settings.simulatedMonitorActive,
                    selectedApps = simulatedApps,
                    focusWindow = focusWindow,
                    isSimulatedOnly = true,
                ),
                normalQuotaMinutes = settings.normalQuotaMinutes,
                backend = backendKind,
                nativePolicy = nativePolicy,
                learningLanguage = settings.learningLanguage,
                learningLevel = settings.learningLevel,
            ),
            budget = activeBudget,
            budgetsByProfile = budgetsByProfile,
            activeSession = activeSession,
            sessions = sessions,
            progress = progress,
            completions = completions + versionedCompletions,
            bonusGrants = grants,
            accessDecision = decision,
            isSimulatedMonitor = backendKind == MonitorBackendKind.SIMULATED,
            backend = backendKind,
            observerCursor = observerCursor,
            currentLocalDate = clock.today().toString(),
        )
    }

    private fun validateAnswerCompatibility(
        mode: EvaluationMode,
        item: StudyItem,
        answer: StudyAnswer,
    ) {
        when (mode) {
            EvaluationMode.SELF -> {
                require(answer is StudyAnswer.SelfRating && item.kind == ExerciseKind.FLASHCARD) {
                    "Sessão de autoavaliação exige declaração para flashcard."
                }
            }
            EvaluationMode.VERIFIED -> {
                require(answer !is StudyAnswer.SelfRating) {
                    "Autoavaliação não pode responder atividade verificada."
                }
                when (answer) {
                    is StudyAnswer.Choice -> require(
                        item.kind in setOf(ExerciseKind.CHOICE, ExerciseKind.LISTEN) &&
                            answer.index in item.options.indices,
                    ) { "Alternativa inválida para esta atividade." }
                    is StudyAnswer.Text -> require(
                        item.kind in setOf(
                            ExerciseKind.TEXT,
                            ExerciseKind.GAP,
                            ExerciseKind.LISTEN,
                            ExerciseKind.SPEAK,
                        ) &&
                            answer.value.isNotBlank() &&
                            answer.value.length <= 10_000,
                    ) { "Informe uma resposta escrita válida." }
                    is StudyAnswer.Spoken -> require(
                        item.kind == ExerciseKind.SPEAK &&
                            answer.final &&
                            answer.transcript.isNotBlank() &&
                            answer.transcript.length <= 10_000,
                    ) { "Aguarde a transcrição final válida da fala." }
                    is StudyAnswer.SelfRating -> Unit
                }
            }
        }
    }

    private fun encodeAnswer(
        sessionId: String,
        itemId: String,
        position: Int,
        answer: StudyAnswer,
        correct: Boolean,
        nowMs: Long,
    ): AnswerEntity = when (answer) {
        is StudyAnswer.Choice -> AnswerEntity(
            sessionId = sessionId,
            itemId = itemId,
            position = position,
            answerKind = "CHOICE",
            choiceIndex = answer.index,
            correct = correct,
            answeredAtMs = nowMs,
        )
        is StudyAnswer.Text -> AnswerEntity(
            sessionId = sessionId,
            itemId = itemId,
            position = position,
            answerKind = "TEXT",
            textValue = answer.value,
            correct = correct,
            answeredAtMs = nowMs,
        )
        is StudyAnswer.Spoken -> AnswerEntity(
            sessionId = sessionId,
            itemId = itemId,
            position = position,
            answerKind = "SPOKEN",
            textValue = answer.transcript,
            spokenFinal = answer.final,
            correct = correct,
            answeredAtMs = nowMs,
        )
        is StudyAnswer.SelfRating -> AnswerEntity(
            sessionId = sessionId,
            itemId = itemId,
            position = position,
            answerKind = "SELF_RATING",
            selfRemembered = answer.remembered,
            correct = correct,
            answeredAtMs = nowMs,
        )
    }

    private fun decodeAnswer(entity: AnswerEntity): RecordedAnswer {
        val answer = when (entity.answerKind) {
            "CHOICE" -> StudyAnswer.Choice(requireNotNull(entity.choiceIndex))
            "TEXT" -> StudyAnswer.Text(requireNotNull(entity.textValue))
            "SPOKEN" -> StudyAnswer.Spoken(requireNotNull(entity.textValue), entity.spokenFinal ?: true)
            "SELF_RATING" -> StudyAnswer.SelfRating(requireNotNull(entity.selfRemembered))
            else -> error("Unknown answerKind: ${entity.answerKind}")
        }
        return RecordedAnswer(
            sessionId = entity.sessionId,
            itemId = entity.itemId,
            position = entity.position,
            answer = answer,
            correct = entity.correct,
            answeredAtMs = entity.answeredAtMs,
        )
    }

    private fun decodeDraft(entity: DraftEntity): SessionDraft {
        val answer = when (entity.answerKind) {
            "CHOICE" -> StudyAnswer.Choice(requireNotNull(entity.choiceIndex))
            "TEXT" -> StudyAnswer.Text(requireNotNull(entity.textValue))
            else -> error("Unknown draft answerKind: ${entity.answerKind}")
        }
        return SessionDraft(
            sessionId = entity.sessionId,
            itemId = entity.itemId,
            answer = answer,
            updatedAtMs = entity.updatedAtMs,
        )
    }

    private fun mapSession(
        entity: SessionEntity,
        answerEntities: List<AnswerEntity>,
        draftEntities: List<DraftEntity> = emptyList(),
    ): StudySession {
        val items = decodeItems(entity.itemsSnapshotJson)
        val answers = answerEntities.map(::decodeAnswer)
        val currentItem = if (entity.completedAtMs == null) items.getOrNull(answers.size) else null
        val currentDraft = currentItem?.let { item ->
            draftEntities.firstOrNull { it.itemId == item.id }?.let(::decodeDraft)
        }
        return StudySession(
            id = entity.id,
            profile = Profile.valueOf(entity.profile),
            generation = entity.generation,
            sourceKind = entity.sourceKind,
            sourceId = entity.sourceId,
            courseId = entity.courseId,
            courseVersion = entity.courseVersion,
            language = entity.language,
            items = items,
            evaluationMode = EvaluationMode.valueOf(entity.evaluationMode),
            countForBalance = entity.countForBalance,
            rewardEligible = entity.rewardEligible,
            bonusIneligibleReason = entity.bonusIneligibleReason,
            originAppId = entity.originAppId,
            createdAtMs = entity.createdAtMs,
            completedAtMs = entity.completedAtMs,
            score = entity.score,
            declaredRememberedCount = entity.declaredRememberedCount,
            grantedMs = entity.grantedMs,
            feedbackAcknowledgedCount = entity.feedbackAcknowledgedCount,
            returnHandled = entity.returnHandled,
            returnAuthorized = entity.returnAuthorized,
            returnMessage = entity.returnMessage,
            answers = answers,
            currentDraft = currentDraft,
            preparation = entity.preparationJson?.let { json.decodeFromString<StudyPreparation>(it) },
            assistanceTracked = entity.assistanceTracked,
        )
    }

    private fun encodeSource(source: StudySource): Pair<String, String?> = when (source) {
        is StudySource.Lesson -> "LESSON" to source.id
        is StudySource.Deck -> "DECK" to source.id
        StudySource.Review -> "REVIEW" to null
    }

    private fun decodeItems(rawJson: String): List<StudyItem> = json.decodeFromString(rawJson)

    private fun decodeApps(rawJson: String): Set<String> = json.decodeFromString<List<String>>(rawJson).toSet()

    private fun toCorePermit(entity: ReturnPermitEntity): ReturnPermit = ReturnPermit(
        permitId = entity.permitId,
        sessionId = entity.sessionId,
        backend = MonitorBackendKind.valueOf(entity.backend),
        originId = entity.originId,
        profile = Profile.valueOf(entity.profile),
        budgetGeneration = entity.budgetGeneration,
        policyRevision = entity.policyRevision,
        issuedAtMs = entity.issuedAtMs,
        expiresAtMs = entity.expiresAtMs,
        consumedAtMs = entity.consumedAtMs,
        launchStatus = ReturnLaunchStatus.valueOf(entity.launchStatus),
        launchMessage = entity.launchMessage,
    )

    private fun toPermitEntity(permit: ReturnPermit): ReturnPermitEntity = ReturnPermitEntity(
        permitId = permit.permitId,
        sessionId = permit.sessionId,
        backend = permit.backend.name,
        originId = permit.originId,
        profile = permit.profile.name,
        budgetGeneration = permit.budgetGeneration,
        policyRevision = permit.policyRevision,
        issuedAtMs = permit.issuedAtMs,
        expiresAtMs = permit.expiresAtMs,
        consumedAtMs = permit.consumedAtMs,
        launchStatus = permit.launchStatus.name,
        launchMessage = permit.launchMessage,
    )

    companion object {
        private const val RETURN_PERMIT_TTL_MS = 120_000L
    }
}
