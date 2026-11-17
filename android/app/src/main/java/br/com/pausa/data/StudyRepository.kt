package br.com.pausa.data

import androidx.room.withTransaction
import br.com.pausa.anki.digest
import org.json.JSONArray
import br.com.pausa.core.*
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Instant
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class StudySnapshot(
    val settings: SettingsEntity,
    val budgets: List<BudgetEntity>,
    val attempts: List<AttemptEntity>,
    val events: List<DiagnosticEntity>,
    val focus: FocusEntity,
    val progress: List<QuestionProgressEntity>,
    val decks: List<DeckEntity> = emptyList(),
    val completions: List<LessonCompletionEntity> = emptyList(),
    val courseState: CourseStateEntity = CourseStateEntity(settings.profile),
    val applications: List<ApplicationRecordEntity> = emptyList(),
    val mainLanguage: MainLanguage = MainLanguage.PORTUGUESE,
) {
    val language: String get() = mainLanguage.studyLanguage(settings.studyLanguage)
    val courseId: String get() = StudyCourse.selected(language,settings.englishCourse)
    val current: BudgetEntity get() = budgets.first { it.profile == settings.profile }
}

class StudyRepository(
    private val database: PausaDatabase,
    val bank: QuestionBank,
    private val today: () -> String = { LocalDate.now().toString() },
    private val now: () -> Long = System::currentTimeMillis,
    private val localNow: () -> LocalDateTime = LocalDateTime::now,
    val course: CourseBank? = null,
    private val semanticCorrection: SemanticCorrection? = null,
    initialMainLanguage: MainLanguage = MainLanguage.PORTUGUESE,
) {
    private var mainLanguage = initialMainLanguage
    private val dao = database.dao()
    private val mutex = Mutex()
    private val answerMutex = Mutex()
    private val ready = CompletableDeferred<Unit>()
    private val mutableSnapshot = MutableStateFlow<StudySnapshot?>(null)
    val snapshot = mutableSnapshot.asStateFlow()

    suspend fun initialize() {
        mutex.withLock {
            try {
                database.withTransaction {
                    if (dao.settings() == null) dao.saveSettings(SettingsEntity())
                    Profile.entries.forEach { profile ->
                        if (dao.budget(profile.name) == null) dao.saveBudget(fresh(profile))
                        if (dao.focus(profile.name) == null) dao.saveFocus(FocusEntity(profile.name))
                        StudyCourse.entries.forEach { track ->
                            if (dao.courseState(profile.name,track.id) == null) dao.saveCourseState(CourseStateEntity(profile.name,language=track.language,courseId=track.id))
                        }
                    }
                    // A new process cannot reconstruct foreground usage while it was absent.
                    backfillProgress()
                    dao.pauseAll()
                    renewDay()
                }
                publish()
                ready.complete(Unit)
            } catch (error: Exception) {
                ready.completeExceptionally(error)
                throw error
            }
        }
    }

    private suspend fun backfillProgress() {
        val settings = requireNotNull(dao.settings())
        if (settings.progressBackfilled) return
        dao.allAttempts().forEach { attempt ->
            val date = Instant.ofEpochMilli(attempt.createdAt).atZone(ZoneId.systemDefault()).toLocalDate()
            attempt.answers.forEachIndexed { i, option ->
                val question = bank.questions.firstOrNull { it.id == attempt.questionIds.getOrNull(i) }
                if (question != null && option in question.options.indices) {
                    updateProgress(attempt.profile, question, option, date, attempt.createdAt)
                }
            }
        }
        dao.saveSettings(settings.copy(progressBackfilled = true))
    }

    private suspend fun updateProgress(profile: String, question: Question, option: Int, day: LocalDate, timestamp: Long) {
        val prior = dao.progress(profile).firstOrNull { it.questionId == question.id }?.progress() ?: QuestionProgress(question.id)
        dao.saveProgress(QuestionProgressEntity.from(profile, prior.answer(option == question.answerIndex, day, timestamp)))
    }

    private suspend fun decision(row: BudgetEntity, pkg: String?) = AccessDecision.evaluate(
        row.active, pkg in row.selectedPackages, row.remainingMs, requireNotNull(dao.focus(row.profile)).window(), localNow())

    suspend fun setFocus(window: FocusWindow) = update {
        val row = current()
        dao.saveFocus(FocusEntity(row.profile, window.enabled, window.startMinute, window.endMinute))
        event(row.profile, if (window.enabled) "Horário de foco diário atualizado." else "Horário de foco desativado.")
    }

    private fun fresh(profile: Profile, minutes: Int = 30) =
        BudgetEntity.from(Budget.fresh(profile, today(), UUID.randomUUID().toString(), minutes))

    private suspend fun current(): BudgetEntity = requireNotNull(dao.budget(requireNotNull(dao.settings()).profile))

    private suspend fun renewDay() {
        val row = dao.budget(Profile.NORMAL.name) ?: return
        val budget = row.budget().forDay(today(), UUID.randomUUID().toString())
        if (budget != row.budget()) {
            dao.saveBudget(row.withBudget(budget))
            event(Profile.NORMAL.name, "Novo dia: cota renovada, sem acumular bônus.")
        }
    }

    private suspend fun publish() {
        val settings = requireNotNull(dao.settings())
        mutableSnapshot.value = StudySnapshot(settings, dao.budgets(), dao.attempts(settings.profile), dao.events(settings.profile),
            requireNotNull(dao.focus(settings.profile)), dao.progress(settings.profile),
            dao.decks(settings.profile), dao.completions(settings.profile), requireNotNull(dao.courseState(settings.profile,effectiveCourse(settings))),dao.applications(settings.profile), mainLanguage)
    }

    private fun effectiveCourse(settings: SettingsEntity): String =
        StudyCourse.selected(mainLanguage.studyLanguage(settings.studyLanguage), settings.englishCourse)

    suspend fun setMainLanguage(language: MainLanguage) {
        ready.await()
        mutex.withLock {
            if (language != mainLanguage) {
                mainLanguage = language
                publish()
            }
        }
    }

    private suspend fun <T> update(block: suspend () -> T): T {
        ready.await()
        return mutex.withLock {
            val result = database.withTransaction { renewDay(); block() }
            publish()
            result
        }
    }

    private suspend fun event(profile: String, message: String) {
        dao.insertEvent(DiagnosticEntity(profile = profile, timestamp = now(), message = message))
        dao.trimEvents()
    }

    suspend fun acceptDisclosure() = update {
        dao.saveSettings(requireNotNull(dao.settings()).copy(disclosureAccepted = true))
        event(current().profile, "Explicação do acesso aceita pelo usuário.")
    }

    suspend fun switchProfile(profile: Profile) = update {
        dao.pauseAll()
        dao.saveSettings(requireNotNull(dao.settings()).copy(profile = profile.name))
        event(profile.name, "Perfil selecionado; toque em iniciar para retomar o controle.")
    }

    suspend fun setSelectedPackages(packages: Set<String>) = update {
        require(packages.size <= 100 && packages.all { it.matches(Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+")) }) {
            "Seleção de aplicativos inválida."
        }
        val row = current()
        dao.saveBudget(row.copy(selectedPackages = packages.sorted(), active = false))
        event(row.profile, "Seleção atualizada: ${packages.size} aplicativo(s). Controle pausado.")
    }

    suspend fun setNormalMinutes(minutes: Int) = update {
        require(minutes == 30 || minutes == 60)
        val row = requireNotNull(dao.budget(Profile.NORMAL.name))
        check(!row.active && row.consumedMs == 0L && row.rewardCount == 0) { "A cota já foi usada hoje. Altere no próximo dia." }
        dao.saveBudget(fresh(Profile.NORMAL, minutes).copy(selectedPackages = row.selectedPackages))
    }

    suspend fun setActive(active: Boolean) = update {
        val row = current()
        if (active) {
            check(requireNotNull(dao.settings()).disclosureAccepted) { "Leia e aceite a explicação do acesso antes de iniciar." }
            check(row.selectedPackages.isNotEmpty()) { "Escolha pelo menos um aplicativo." }
        }
        dao.saveBudget(row.copy(active = active))
        if (row.active != active) event(row.profile, if (active) "Controle iniciado." else "Controle pausado.")
    }

    suspend fun consume(elapsedMs: Long, foregroundPackage: String?, screenUnlocked: Boolean, expectedGeneration: String? = null) = update {
        val row = current()
        if (expectedGeneration == null || row.generation == expectedGeneration) {
            val budget = TimeRules.consume(row.budget(), elapsedMs, decision(row, foregroundPackage) == AccessDecision.ALLOWED, screenUnlocked)
            if (budget != row.budget()) {
                dao.saveBudget(row.withBudget(budget))
                if (budget.remainingMs == 0L) event(row.profile, "Saldo esgotado: acesso restrito até uma lição aprovada.")
            }
        }
    }

    suspend fun startQuiz(originPackage: String? = null, countForBalance: Boolean? = null): AttemptEntity = update {
        val row = current()
        require(originPackage == null || originPackage in row.selectedPackages) { "Origem de navegação inválida. Escolha uma lição no Pausa." }
        val eligible = (countForBalance ?: (row.remainingMs == 0L)) && row.rewardCount < 6
        val previous = dao.attempts(row.profile)
        previous.firstOrNull { it.source == "LEGACY" && it.completedAt == null && it.generation == row.generation &&
            it.rewardEligible == eligible && it.originPackage == originPackage && (countForBalance == null || it.countForBalance == countForBalance) } ?: run {
            val last = previous.firstOrNull()
            val lastDay = last?.let { Instant.ofEpochMilli(it.completedAt ?: it.createdAt).atZone(ZoneId.systemDefault()).toLocalDate().toString() }
            val excluded = if (lastDay == today()) last.questionIds.toSet() else emptySet()
            val questions = ReviewRules.select(bank.questions, dao.progress(row.profile).map { it.progress() }, LocalDate.parse(today()), excluded)
            val attempt = AttemptEntity(
                UUID.randomUUID().toString(), row.profile, row.generation, questions.map { it.id },
                rewardEligible = eligible, createdAt = now(), originPackage = originPackage,
                language = "en", courseId=StudyCourse.ENGLISH_LEGACY.id, countForBalance = countForBalance ?: (row.remainingMs == 0L),
                bonusReason = when {
                    countForBalance == false -> "Você escolheu só estudar, sem acrescentar tempo ao saldo."
                    row.rewardCount >= 6 -> "O teto compartilhado de seis bônus já foi atingido."
                    !eligible -> "Esta sessão foi iniciada sem elegibilidade para bônus."
                    else -> null
                },
            )
            dao.saveAttempt(attempt)
            event(row.profile, if (attempt.rewardEligible) "Lição para liberar tempo iniciada." else "Prática de inglês iniciada, sem bônus.")
            attempt
        }
    }

    suspend fun setCourseLevel(level: String) = update {
        val settings=requireNotNull(dao.settings())
        val track=StudyCourse.from(effectiveCourse(settings))
        require(level in track.levels)
        dao.saveCourseState(CourseStateEntity(current().profile, level, track.language,track.id))
    }

    suspend fun setCourseLanguage(language: String) = update {
        StudyLanguage.from(language)
        dao.saveSettings(requireNotNull(dao.settings()).copy(studyLanguage=if (language == "es") "es" else "en"))
    }

    suspend fun setEnglishCourse(courseId: String) = update {
        require(StudyCourse.from(courseId).language=="en")
        dao.saveSettings(requireNotNull(dao.settings()).copy(englishCourse=courseId))
    }

    suspend fun recordHelp(attemptId: String, itemId: String) = update {
        val saved=checkNotNull(dao.attempt(attemptId))
        val row=current()
        check(saved.profile==row.profile && saved.generation==row.generation && saved.completedAt==null)
        check(saved.questionIds.getOrNull(saved.answers.size)==itemId)
        val item=StudyCodec.readItems(requireNotNull(saved.itemsJson))[saved.answers.size]
        check(!item.helpPt.isNullOrBlank())
        dao.saveAttempt(saved.copy(helpedItemIds=(saved.helpedItemIds+itemId).distinct()))
    }

    suspend fun startApplication(taskId: String): ApplicationRecordEntity = update {
        val row=current()
        val task=checkNotNull(course?.localized(mainLanguage)?.applications?.firstOrNull {it.id==taskId}) { "Atividade indisponível." }
        check(dao.completions(row.profile).any {it.lessonId=="${task.unitId}:4"}) { "Conclua o checkpoint desta unidade." }
        dao.applications(row.profile).firstOrNull {it.taskId==taskId && it.completedAt==null} ?: run {
            val time=now()
            ApplicationRecordEntity(UUID.randomUUID().toString(),row.profile,task.id,task.language,task.json(),
                createdAt=time,updatedAt=time,courseId=task.courseId).also {dao.saveApplication(it)}
        }
    }

    suspend fun saveApplication(id: String, response: String, modality: String, ratings: List<Int>, complete: Boolean) = update {
        val record=checkNotNull(dao.application(id)) { "Produção indisponível." }
        check(record.profile==current().profile) { "O modo de estudo mudou. Reabra a atividade." }
        check(record.completedAt==null) { "Esta produção já foi concluída." }
        val task=ApplicationTask.read(record.taskJson)
        require(response.length<=10_000 && ratings.size==task.rubric.size && ratings.all {it in -1..2})
        require(modality=="TEXT" || modality=="SPEECH" && task.modality=="SPEECH")
        if(complete) require(response.isNotBlank() && ratings.all {it>=0}) { "Responda e avalie cada critério." }
        dao.saveApplication(record.copy(response=response,modality=modality,ratingsJson=JSONArray(ratings).toString(),
            updatedAt=now(),completedAt=now().takeIf {complete}))
    }

    suspend fun installDeck(name: String, sourceKey: String, mode: EvaluationMode, items: List<StudyItem>, expectedProfile: String): DeckEntity = update {
        val row = current()
        check(row.profile == expectedProfile) { "O perfil mudou. Reabra a importação neste perfil." }
        require(name.isNotBlank() && items.isNotEmpty() && items.size <= 50_000 && items.map { it.id }.distinct().size == items.size)
        val id = digest("${row.profile}:$sourceKey".toByteArray()).take(40)
        val old=dao.cards(id).associateBy {it.id}
        val cards=items.map { item ->
            val custom=old[item.id]?.customAnswers
            val effective=if(custom==null) item else item.copy(accepted=StudyCodec.strings(JSONArray(custom)))
            ImportedCardEntity(id,item.id,StudyCodec.items(listOf(effective)),effective.accepted.isNotEmpty(),custom)
        }
        val deck = DeckEntity(id,row.profile,name.take(200),mode.name,now(),sourceKey,items.size,cards.count {it.verified})
        dao.saveDeck(deck)
        dao.deleteCards(id)
        dao.saveCards(cards)
        event(row.profile, "Baralho importado: ${items.size} cards. Progresso anterior preservado.")
        deck
    }

    suspend fun deckCards(deckId: String): List<ImportedCardEntity> = update {
        check(dao.deck(deckId)?.profile == current().profile) { "Baralho indisponível neste perfil." }
        dao.cards(deckId)
    }

    suspend fun setDeckMode(deckId: String, mode: EvaluationMode) = update {
        val deck = checkNotNull(dao.deck(deckId)) { "Baralho indisponível." }
        check(deck.profile == current().profile)
        dao.saveDeck(deck.copy(evaluation = mode.name))
    }

    suspend fun setCardAnswers(deckId: String, cardId: String, variants: List<String>) = update {
        val deck = checkNotNull(dao.deck(deckId))
        check(deck.profile == current().profile)
        require(variants.size <= 30 && variants.all { it.isNotBlank() && it.length <= 10_000 })
        val cards = dao.cards(deckId)
        val card = checkNotNull(cards.firstOrNull { it.id == cardId })
        val item = StudyCodec.readItems(card.itemJson).single().copy(accepted = variants.distinct())
        dao.saveCards(listOf(card.copy(itemJson = StudyCodec.items(listOf(item)),verified = variants.isNotEmpty(),customAnswers=JSONArray(variants.distinct()).toString())))
        dao.saveDeck(deck.copy(verifiedCount = cards.count { if(it.id == cardId) variants.isNotEmpty() else it.verified }))
    }

    suspend fun startStudy(source: StudySource, originPackage: String? = null, countForBalance: Boolean = true, allowSpeaking: Boolean = true, language: String? = null, courseId: String? = null): AttemptEntity = update {
        val row = current()
        require(originPackage == null || originPackage in row.selectedPackages) { "Origem de navegação inválida." }
        val curriculum = requireNotNull(course) { "Curso indisponível." }.localized(mainLanguage)
        val settings = requireNotNull(dao.settings())
        var studyLanguage: String? = language ?: mainLanguage.studyLanguage(settings.studyLanguage)
        StudyLanguage.from(requireNotNull(studyLanguage))
        var studyCourse: String? = courseId ?: StudyCourse.selected(requireNotNull(studyLanguage),requireNotNull(dao.settings()).englishCourse)
        require(StudyCourse.from(requireNotNull(studyCourse)).language==studyLanguage)
        var mode = EvaluationMode.VERIFIED
        val sourceName: String
        val sourceId: String?
        val candidates: List<StudyItem>
        when(source) {
            is StudySource.Lesson -> {
                val lesson = checkNotNull(curriculum.lesson(source.id)) { "Lição indisponível." }
                check(curriculum.unlocked(source.id,dao.completions(row.profile).map { it.lessonId }.toSet())) { "Conclua a lição anterior para avançar." }
                sourceName="LESSON"; sourceId=source.id; candidates=lesson.items; studyLanguage=lesson.unit.language; studyCourse=lesson.unit.courseId
            }
            is StudySource.Deck -> {
                val deck = checkNotNull(dao.deck(source.id)) { "Baralho indisponível." }
                check(deck.profile == row.profile)
                mode=EvaluationMode.valueOf(deck.evaluation)
                candidates=dao.cards(deck.id).filter { mode==EvaluationMode.SELF || it.verified }.map {
                    StudyCodec.readItems(it.itemJson).single().copy(id="deck:${deck.id}:${it.id}",kind=if(mode==EvaluationMode.SELF) ExerciseKind.FLASHCARD else ExerciseKind.TEXT)
                }
                check(candidates.isNotEmpty()) { "Este baralho não tem respostas verificáveis. Configure os campos ou use autoavaliação." }
                sourceName="DECK"; sourceId=deck.id; studyLanguage=null; studyCourse=null
            }
            StudySource.Review -> {
                val seen=dao.progress(row.profile).map { it.questionId }.toSet()
                val introduced=curriculum.units.filter {it.courseId==studyCourse}.flatMap {it.items}.filter { it.id in seen }
                candidates=(introduced + curriculum.lessons(requireNotNull(dao.courseState(row.profile,requireNotNull(studyCourse))).level,requireNotNull(studyLanguage),requireNotNull(studyCourse)).first().items).distinctBy { it.id }
                sourceName="REVIEW"; sourceId=null
            }
        }
        val eligible=countForBalance && row.rewardCount<6 && candidates.size>=5
        val speakingAllowed=allowSpeaking && requireNotNull(dao.settings()).offerSpeaking
        val previous=dao.attempts(row.profile)
        previous.firstOrNull { it.completedAt==null && it.generation==row.generation && it.originPackage==originPackage &&
            it.source==sourceName && it.sourceId==sourceId && it.language==studyLanguage && it.courseId==studyCourse && it.evaluation==mode.name && it.rewardEligible==eligible && it.countForBalance==countForBalance && it.speakingAllowed==speakingAllowed } ?: run {
            val selectedItems = if(source is StudySource.Lesson) candidates else {
                val progress=dao.progress(row.profile).associateBy { it.questionId }
                val last=previous.firstOrNull()
                val day=last?.let { Instant.ofEpochMilli(it.completedAt ?: it.createdAt).atZone(ZoneId.systemDefault()).toLocalDate().toString() }
                val excluded=if(day==today()) last!!.questionIds.toSet() else emptySet()
                val available=candidates.filter { it.id !in excluded }
                val due=available.filter { progress[it.id]?.due?.let { date -> date<=today() }==true }.sortedBy { progress[it.id]?.due }
                val unseen=available.filter { it.id !in progress }.shuffled()
                (due.take(3)+unseen.take(2)+due+unseen+available.sortedBy { progress[it.id]?.lastAnswered ?: 0 }+candidates).distinctBy { it.id }.take(5)
            }
            val listeningAllowed=requireNotNull(dao.settings()).offerListening
            val items=selectedItems.map { item ->
                val spoken=if(speakingAllowed) item else StudyRules.withoutSpeech(item)
                if(listeningAllowed) spoken else StudyRules.withoutListening(spoken)
            }
            val attempt=AttemptEntity(UUID.randomUUID().toString(),row.profile,row.generation,items.map { it.id },
                rewardEligible=eligible,createdAt=now(),originPackage=originPackage,source=sourceName,sourceId=sourceId,
                evaluation=mode.name,itemsJson=StudyCodec.items(items),language=studyLanguage,courseId=studyCourse,countForBalance=countForBalance,speakingAllowed=speakingAllowed,bonusReason=when {
                    !countForBalance -> "Você escolheu só estudar, sem acrescentar tempo ao saldo."
                    items.size<5 -> "Este baralho tem menos de cinco atividades utilizáveis."
                    row.rewardCount>=6 -> "O teto compartilhado de seis bônus já foi atingido."
                    else -> null
                })
            dao.saveAttempt(attempt)
            event(row.profile,"Estudo iniciado: $sourceName (${items.size} atividades).")
            attempt
        }
    }

    suspend fun submitAnswer(attemptId: String, itemId: String, answer: StudyAnswer): AttemptEntity = answerMutex.withLock {
        ready.await()
        val original = dao.attempt(attemptId)
        val itemBefore = original?.itemsJson?.let(StudyCodec::readItems)?.getOrNull(original.answers.size)
        val eligible = original?.source == "LESSON" && original.completedAt == null &&
            itemBefore?.id == itemId && itemBefore.kind == ExerciseKind.TEXT && itemBefore.semanticCorrection &&
            itemBefore.language in setOf("en", "es") && !itemBefore.objective.isNullOrBlank() &&
            answer is StudyAnswer.Text && answer.value.isNotBlank() && answer.value.length <= 10_000 &&
            !StudyRules.correct(itemBefore, answer)
        val decision = if (eligible)
            semanticCorrection?.evaluate(itemBefore, answer.value) else null

        update {
            val saved=checkNotNull(dao.attempt(attemptId)) { "Estudo indisponível." }
            val row=current()
            check(saved.source!="LEGACY" && saved.profile==row.profile && saved.generation==row.generation) { "Esta lição expirou. Inicie outra." }
            if(saved.completedAt!=null || itemId in saved.questionIds.take(saved.answers.size)) return@update saved
            check(saved.questionIds[saved.answers.size]==itemId) { "Responda à atividade atual." }
            require(answer !is StudyAnswer.Spoken || answer.final) { "Aguarde o reconhecimento final da frase." }
            val items=StudyCodec.readItems(requireNotNull(saved.itemsJson))
            val item=items[saved.answers.size]
            require(when(answer) {
                is StudyAnswer.Choice -> item.kind in setOf(ExerciseKind.CHOICE,ExerciseKind.LISTEN) && answer.index in item.options.indices
                is StudyAnswer.Text -> item.kind in setOf(ExerciseKind.TEXT,ExerciseKind.GAP,ExerciseKind.SPEAK,ExerciseKind.LISTEN) && answer.value.isNotBlank() && answer.value.length<=10_000
                is StudyAnswer.Spoken -> item.kind==ExerciseKind.SPEAK && answer.final && answer.transcript.isNotBlank() && answer.transcript.length<=10_000
                is StudyAnswer.SelfRating -> item.kind==ExerciseKind.FLASHCARD
            }) { "Resposta incompatível com esta atividade. Tente novamente." }
            val applicable = decision.takeIf { item == itemBefore && saved.generation == original?.generation }
            val right = StudyRules.correct(item,answer) || (applicable?.experimental == false && applicable.verdict == "equivalente")
            val prior=dao.progress(row.profile).firstOrNull { it.questionId==itemId }
            val progress=(prior?.progress() ?: QuestionProgress(itemId)).answer(right,LocalDate.parse(today()),now())
            val declared=answer is StudyAnswer.SelfRating
            dao.saveProgress(QuestionProgressEntity.from(row.profile,progress).copy(
                declaredSeen=(prior?.declaredSeen ?: 0)+if(declared) 1 else 0,
                declaredCorrect=(prior?.declaredCorrect ?: 0)+if(declared && right) 1 else 0))
            val typed=JSONArray(saved.typedAnswers).put(StudyCodec.answer(answer).put("correct",right).put("helpUsed",itemId in saved.helpedItemIds))
            if (eligible && item == itemBefore) {
                typed.getJSONObject(typed.length()-1).apply {
                    put("correctionSource", when {
                        applicable == null -> "rules_fallback"
                        applicable.experimental -> "cascade_preview"
                        else -> "local_model"
                    })
                    applicable?.let {
                        put("modelVersion", it.model)
                        put("modelVerdict", it.verdict)
                        put("modelExplanation", it.explanation)
                    }
                }
            }
            var result=saved.copy(answers=saved.answers+if(right) 1 else 0,typedAnswers=typed.toString())
            if(result.answers.size==items.size) {
                val correct=result.answers.sum()
                val reward=if(result.rewardEligible && items.size==5) TimeRules.reward(row.budget(),correct) else Reward(row.budget(),0)
                dao.saveBudget(row.withBudget(reward.budget))
                result=result.copy(completedAt=now(),correct=correct,grantedMs=reward.grantedMs,bonusReason=when {
                    reward.grantedMs>0 -> null
                    result.bonusReason!=null -> result.bonusReason
                    correct<4 -> "São necessários pelo menos quatro resultados positivos em cinco."
                    row.rewardCount>=6 -> "O teto compartilhado de seis bônus foi atingido."
                    else -> "Esta sessão não tem elegibilidade para bônus."
                })
                if(result.source=="LESSON" && correct>=4 && dao.completions(row.profile).none {it.lessonId==result.sourceId}) dao.saveCompletion(LessonCompletionEntity(row.profile,requireNotNull(result.sourceId),now()))
                event(row.profile,"Estudo concluído: $correct/${items.size}. Bônus: ${reward.grantedMs/1000} segundos.")
            }
            dao.saveAttempt(result)
            result
        }
    }

    suspend fun claimReturn(attemptId: String): ReturnResult = update {
        val a = dao.attempt(attemptId) ?: return@update ReturnResult(message = "Esta lição não está mais disponível.")
        if (a.originPackage == null) return@update ReturnResult()
        if (a.returnHandled) return@update ReturnResult(message = "O retorno desta lição já foi tratado.")
        if (a.completedAt == null) return@update ReturnResult(message = "Conclua a lição e revise a última resposta.")
        val row = current()
        val reason = when {
            a.profile != row.profile || a.generation != row.generation -> "Esta lição expirou. Inicie outra."
            (a.correct ?: 0) < 4 -> "Acerte pelo menos 4 questões em uma nova lição para liberar tempo."
            !a.rewardEligible || a.grantedMs == 0L -> "Esta lição não liberou tempo: prática livre ou limite de bônus atingido."
            else -> when (decision(row, a.originPackage)) {
                AccessDecision.PAUSED -> "Controle pausado. Retome o controle no Acclivitas antes de acessar a rede social."
                AccessDecision.UNSELECTED -> "O aplicativo de origem não está mais selecionado."
                AccessDecision.FOCUS -> "O horário de foco continua ativo. Seu bônus foi preservado."
                AccessDecision.EXHAUSTED -> "O saldo disponível já foi utilizado. Faça outra lição."
                AccessDecision.ALLOWED -> null
            }
        }
        dao.saveAttempt(a.copy(returnHandled = true, returnMessage = reason))
        if (reason == null) event(row.profile, "Retorno autorizado ao aplicativo de origem.")
        ReturnResult(if (reason == null) a.originPackage else null, reason)
    }

    suspend fun answer(attemptId: String, questionId: String, option: Int): AttemptEntity = update {
        val saved = checkNotNull(dao.attempt(attemptId)) { "Esta lição não está mais disponível." }
        val row = current()
        check(saved.source == "LEGACY" && saved.profile == row.profile && saved.generation == row.generation) { "Esta lição expirou. Inicie outra." }
        if (saved.completedAt != null || questionId in saved.questionIds.take(saved.answers.size)) return@update saved
        check(saved.questionIds[saved.answers.size] == questionId) { "Responda à questão atual." }
        val questions = bank.resolve(saved.questionIds)
        require(option in questions[saved.answers.size].options.indices) { "Escolha uma alternativa válida." }
        updateProgress(row.profile, questions[saved.answers.size], option, LocalDate.parse(today()), now())
        var attempt = saved.copy(answers = saved.answers + option)
        if (attempt.answers.size == 5) {
            val correct = QuizRules.score(questions, attempt.answers)
            val reward = if (attempt.rewardEligible) TimeRules.reward(row.budget(), correct) else Reward(row.budget(), 0)
            dao.saveBudget(row.withBudget(reward.budget))
            attempt = attempt.copy(completedAt = now(), correct = correct, grantedMs = reward.grantedMs,bonusReason=when {
                reward.grantedMs>0 -> null
                attempt.bonusReason!=null -> attempt.bonusReason
                correct<4 -> "São necessários pelo menos quatro acertos em cinco."
                row.rewardCount>=6 -> "O teto compartilhado de seis bônus foi atingido."
                else -> "Esta sessão não tem elegibilidade para bônus."
            })
            event(row.profile, "Lição concluída: $correct/5. Bônus: ${reward.grantedMs / 1000} segundos.")
        }
        dao.saveAttempt(attempt)
        attempt
    }

    suspend fun resetDemo() = update {
        val row = requireNotNull(dao.budget(Profile.DEMO.name))
        dao.saveBudget(fresh(Profile.DEMO).copy(selectedPackages = row.selectedPackages))
        dao.deleteApplications(Profile.DEMO.name)
        dao.deleteAttempts(Profile.DEMO.name)
        dao.deleteProgress(Profile.DEMO.name)
        dao.deleteCompletions(Profile.DEMO.name)
        dao.deleteEvents(Profile.DEMO.name)
        event(Profile.DEMO.name, "Demonstração reiniciada com 60 segundos. Controle pausado.")
    }

    suspend fun clearData() = update {
        dao.clearApplications()
        dao.clearAttempts()
        dao.clearCards()
        dao.clearDecks()
        dao.clearCompletions()
        dao.clearCourseState()
        dao.clearProgress()
        dao.clearEvents()
        dao.saveSettings(SettingsEntity(progressBackfilled = true))
        Profile.entries.forEach { dao.saveBudget(fresh(it)); dao.saveFocus(FocusEntity(it.name)); StudyCourse.entries.forEach { track -> dao.saveCourseState(CourseStateEntity(it.name,language=track.language,courseId=track.id)) } }
    }

    suspend fun replaceListening(attemptId: String, itemId: String) = update {
        val attempt=checkNotNull(dao.attempt(attemptId))
        val row=current()
        check(attempt.profile==row.profile && attempt.generation==row.generation && attempt.completedAt==null)
        check(attempt.questionIds.getOrNull(attempt.answers.size)==itemId)
        val items=StudyCodec.readItems(requireNotNull(attempt.itemsJson))
        dao.saveAttempt(attempt.copy(itemsJson=StudyCodec.items(items.map {if(it.id==itemId) StudyRules.withoutListening(it) else it})))
    }

    suspend fun replaceSpeech(attemptId: String, itemId: String) = update {
        val attempt = checkNotNull(dao.attempt(attemptId))
        val row=current()
        check(attempt.profile==row.profile && attempt.generation==row.generation && attempt.completedAt==null) { "Esta sessão terminou. Inicie outra." }
        check(attempt.questionIds.getOrNull(attempt.answers.size)==itemId) { "Troque apenas a atividade atual, antes de responder." }
        val items=StudyCodec.readItems(requireNotNull(attempt.itemsJson))
        val replacement=items.map {if(it.id==itemId) StudyRules.withoutSpeech(it) else it}
        dao.saveAttempt(attempt.copy(itemsJson=StudyCodec.items(replacement)))
    }

    suspend fun setExperience(themeMode: String, soundEffects: Boolean) = update {
        require(themeMode in setOf("SYSTEM","LIGHT","DARK")) { "Escolha um tema disponível." }
        dao.saveSettings(requireNotNull(dao.settings()).copy(themeMode=themeMode,soundEffects=soundEffects))
    }

    suspend fun saveLocalProfile(displayName: String, avatar: String) = update {
        require(displayName.trim().length <= 40) { "Use até 40 caracteres para seu nome." }
        require(avatar in setOf("wave", "think", "celebrate")) { "Escolha um avatar disponível." }
        val settings = requireNotNull(dao.settings())
        dao.saveSettings(settings.copy(displayName = displayName.trim(), avatar = avatar))
    }

    suspend fun setPreferences(goal: String, reduceMotion: Boolean, offerListening: Boolean, offerSpeaking: Boolean) = update {
        require(goal in setOf("DAILY", "REVIEW_WEEK", "UNIT_WEEK")) { "Escolha um objetivo disponível." }
        val settings = requireNotNull(dao.settings())
        dao.saveSettings(settings.copy(goal = goal, reduceMotion = reduceMotion, offerListening = offerListening, offerSpeaking = offerSpeaking))
    }

    suspend fun completeOnboarding() = update {
        dao.saveSettings(requireNotNull(dao.settings()).copy(onboardingCompleted = true))
    }

    suspend fun recordReturnMessage(attemptId: String, message: String) = update {
        val attempt = checkNotNull(dao.attempt(attemptId))
        check(attempt.profile == current().profile)
        dao.saveAttempt(attempt.copy(returnMessage = message.take(500)))
    }

    suspend fun recordMonitorEvent(message: String) = update { event(current().profile, message.take(200)) }
    suspend fun refresh() = update { Unit }
}

data class ReturnResult(val packageName: String? = null, val message: String? = null)
