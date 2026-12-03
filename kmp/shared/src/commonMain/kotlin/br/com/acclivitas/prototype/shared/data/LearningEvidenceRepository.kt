package br.com.acclivitas.prototype.shared.data

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import br.com.acclivitas.prototype.shared.data.db.*
import br.com.pausa.core.*
import kotlinx.serialization.json.Json
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus

/** Local learning records. Transactions use the same Room writer as answer submission. No rewards. */
class LearningEvidenceRepository(
    private val database: AcclivitasDatabase,
    private val catalog: CurriculumCatalog?,
    private val clock: StudyClock = defaultStudyClock(),
    private val ids: IdGenerator = defaultIdGenerator(),
) {
    private val dao = database.dao()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun sessionHelp(sessionId: String, itemId: String, kind: LearningHelp, lexicalId: String = ""): String = write {
        val settings = checkNotNull(dao.settings())
        val session = checkNotNull(dao.session(sessionId)) { "Sessão indisponível." }
        check(session.profile == settings.activeProfile) { "O perfil mudou. Abra a atividade novamente." }
        val answers = dao.answersForSession(sessionId)
        val items = json.decodeFromString<List<StudyItem>>(session.itemsSnapshotJson)
        val item = checkNotNull(items.firstOrNull { it.id == itemId }) { "Atividade indisponível." }
        val answered = answers.any { it.itemId == itemId }
        if (!answered) requireCurriculumQuestion(session,
            session.preparationJson?.let { json.decodeFromString<StudyPreparation>(it) }, items, answers)
        check(answered || (session.completedAtMs == null && items.getOrNull(answers.size)?.id == itemId)) { "Consulte somente a atividade atual." }
        val text = when (kind) {
            LearningHelp.WORD -> checkNotNull(LexicalLookup.resolve(item, lexicalId)) { "Tradução ainda não disponível para este trecho." }.translation
            LearningHelp.PORTUGUESE -> checkNotNull(item.helpPt?.takeIf { it.isNotBlank() }) { "Ajuda indisponível." }
            LearningHelp.EXPLANATION -> checkNotNull(session.preparationJson?.let { json.decodeFromString<StudyPreparation>(it) }) { "Explicação indisponível nesta versão." }.let {
                listOf(it.summary, *it.notes.toTypedArray()).joinToString("\n")
            }
        }
        // Committed before the UI receives the text; an interrupted reveal is conservatively assisted.
        dao.insertLearningHelp(LearningHelpEntity(sessionId, itemId, kind.name, lexicalId,
            if (answered) "AFTER" else "BEFORE", settings.activeProfile, clock.nowMillis(),
            if (!answered && item.skillId != null) clock.today().plus(1,DateTimeUnit.DAY).toString() else null))
        text
    }

    suspend fun sessionAssistance(sessionId: String, itemId: String): String {
        val session = checkNotNull(dao.session(sessionId))
        check(dao.settings()?.activeProfile == session.profile)
        return when {
            !session.assistanceTracked -> "UNKNOWN"
            dao.learningHelp(sessionId,itemId).any { it.timing == "BEFORE" } -> "ASSISTED"
            else -> "INDEPENDENT"
        }
    }

    suspend fun available(): List<AvailableSkill> {
        val settings = dao.settings() ?: return emptyList()
        val c = catalog ?: return emptyList()
        c.initialize()
        val course = c.courses.firstOrNull { it.language == settings.learningLanguage } ?: return emptyList()
        return buildList {
            if (settings.learningLevel == "A1") addAll(c.foundations(course.language).practice)
            for (ref in course.units.filter { it.level == settings.learningLevel }) addAll(c.unit(ref.id).practice)
        }.map { AvailableSkill(it, course.id, course.version, curriculumSha256(json.encodeToString(it))) }
    }

    suspend fun begin(skillId: String, mode: PracticeMode = PracticeMode.APPLICATION): PracticeAttempt {
        val context = checkNotNull(dao.settings())
        val available = checkNotNull(available().firstOrNull { it.plan.id == skillId }) { "Habilidade indisponível neste idioma e nível." }
        val plan = available.plan
        require(plan.variants.size >= 2 && plan.variants.all { it.correctIndex in it.options.indices && it.options.distinct().size == it.options.size })
        return write {
            val settings = checkNotNull(dao.settings())
            check(context.activeProfile == settings.activeProfile && context.learningLanguage == settings.learningLanguage && context.learningLevel == settings.learningLevel) { "O contexto de estudo mudou." }
            val previous = dao.skillAttempts(settings.activeProfile).filter {
                it.skillId == skillId && it.courseVersion == available.courseVersion && it.planVersion == available.planVersion
            }
            val existing = previous.lastOrNull { it.answeredAtMs == null && it.mode == mode.name }
            val entity = existing ?: SkillAttemptEntity(ids.nextId(), settings.activeProfile, plan.language,
                available.courseId, available.courseVersion, skillId, available.planVersion, json.encodeToString(plan),
                previous.size % plan.variants.size, mode.name, clock.nowMillis(), assisted = mode == PracticeMode.GUIDED).also { dao.saveSkillAttempt(it) }
            attempt(entity)
        }
    }

    suspend fun resume(attemptId: String): PracticeAttempt = write { attempt(ownedAttempt(attemptId)) }

    suspend fun saveChoice(attemptId: String, choice: Int): PracticeAttempt = write {
        val entity = ownedAttempt(attemptId)
        val current = attempt(entity)
        if (entity.answeredAtMs != null) return@write current
        require(choice in current.item.options.indices)
        val saved = entity.copy(choiceIndex = choice)
        dao.saveSkillAttempt(saved)
        attempt(saved)
    }

    suspend fun practiceHelp(attemptId: String, kind: LearningHelp, lexicalId: String = ""): String = write {
        val entity = ownedAttempt(attemptId)
        val attempt = attempt(entity)
        check(attempt.mode != PracticeMode.RESERVED || entity.answeredAtMs != null) { "Esta tentativa é sem consulta. Volte à prática com ajuda." }
        val text = when (kind) {
            LearningHelp.WORD -> checkNotNull(LexicalLookup.resolve(attempt.item,lexicalId)) { "Tradução ainda não disponível para este trecho." }.translation
            else -> attempt.plan.teaching
        }
        dao.insertLearningHelp(LearningHelpEntity(entity.id,attempt.item.id,kind.name,lexicalId,
            if (entity.answeredAtMs == null) "BEFORE" else "AFTER", entity.profile,clock.nowMillis()))
        if (entity.answeredAtMs == null) dao.saveSkillAttempt(entity.copy(assisted = true))
        text
    }

    suspend fun answer(attemptId: String, choice: Int): PracticeAttempt = write {
        val entity = ownedAttempt(attemptId)
        if (entity.answeredAtMs != null) return@write attempt(entity)
        val attempt = attempt(entity)
        require(choice in attempt.item.options.indices) { "Escolha uma resposta." }
        val correct = choice == attempt.item.correctIndex
        val prior = dao.skillAttempts(entity.profile).filter { it.skillId == entity.skillId && it.planVersion == entity.planVersion && it.answeredAtMs != null }
        // Track pedagogical retrieval separately. Assistance is not an error and does not erase a streak.
        val streak = prior.filter { !it.assisted }.asReversed().takeWhile { it.correct == true && !it.assisted }.size.coerceAtMost(2)
        val due = QuestionProgress(entity.skillId, streak = if (entity.assisted) 0 else streak)
            .answer(correct && !entity.assisted, clock.today(),clock.nowMillis()).due.toString()
        val saved = entity.copy(answeredAtMs = clock.nowMillis(),choiceIndex = choice,correct = correct,due = due)
        dao.saveSkillAttempt(saved)
        attempt(saved)
    }

    suspend fun summaries(): List<SkillEvidence> {
        val settings = dao.settings() ?: return emptyList()
        val available = available()
        return write {
        val currentSettings = checkNotNull(dao.settings())
        check(settings.activeProfile == currentSettings.activeProfile && settings.learningLanguage == currentSettings.learningLanguage && settings.learningLevel == currentSettings.learningLevel) { "O contexto de estudo mudou." }
        val attempts = dao.skillAttempts(settings.activeProfile)
        val sessions = dao.sessionsForProfile(settings.activeProfile)
        available.map { skill ->
            val records = attempts.filter { it.skillId == skill.plan.id && it.courseVersion == skill.courseVersion && it.planVersion == skill.planVersion }
            val seen = mutableSetOf<Int>()
            var independent = 0
            var repeated = 0
            var review = 0
            for (record in records) {
                val novel = seen.add(record.variantIndex)
                if (record.correct == true && !record.assisted) {
                    if (record.mode == PracticeMode.REVIEW.name) review++
                    else if (novel) independent++ else repeated++
                }
            }
            var assisted = records.count { it.assisted && it.answeredAtMs != null }
            var incorrect = records.count { it.correct == false }
            var legacy = 0
            var sessionOffered = 0
            val pendingReviews = mutableListOf<String>()
            val lastPracticeTime = records.mapNotNull {it.answeredAtMs}.maxOrNull() ?: Long.MIN_VALUE
            for (session in sessions.filter { it.courseId == skill.courseId && it.courseVersion == skill.courseVersion }) {
                val items = json.decodeFromString<List<StudyItem>>(session.itemsSnapshotJson)
                val answeredItems = dao.answersForSession(session.id)
                for (item in items.filter {it.skillId == skill.plan.id && answeredItems.none { a -> a.itemId == it.id }}) {
                    dao.learningHelp(session.id,item.id).filter {it.timing == "BEFORE" && it.createdAtMs > lastPracticeTime}
                        .mapNotNullTo(pendingReviews) {it.reviewDue}
                }
                for (answer in answeredItems) {
                    val item = items.firstOrNull { it.id == answer.itemId } ?: continue
                    if (item.skillId != skill.plan.id && !(item.skillId == null && session.sourceId?.substringBeforeLast(':') == skill.plan.unitId)) continue
                    if (!session.assistanceTracked) { legacy++; continue }
                    sessionOffered++
                    val events = dao.learningHelp(session.id,item.id)
                    events.filter {it.timing == "BEFORE" && it.createdAtMs > lastPracticeTime}.mapNotNullTo(pendingReviews) {it.reviewDue}
                    val help = events.any { it.timing == "BEFORE" }
                    if (help) assisted++
                    // Existing sessions include copying/repetition; only the new application variants
                    // contribute evidence of transfer without help.
                    if (!answer.correct) incorrect++
                }
            }
            SkillEvidence(skill.plan.id,skill.plan.title,records.size + sessionOffered,independent,assisted,incorrect,
                records.count { it.answeredAtMs == null },(pendingReviews + listOfNotNull(records.lastOrNull { it.due != null }?.due)).minOrNull(),legacy,sessionOffered,review,repeated)
        }
        }
    }

    private suspend fun ownedAttempt(id: String): SkillAttemptEntity {
        val e = checkNotNull(dao.skillAttempt(id)) { "Tentativa indisponível." }
        val settings = checkNotNull(dao.settings())
        check(e.profile == settings.activeProfile && e.language == settings.learningLanguage) { "O perfil ou idioma mudou." }
        return e
    }
    private suspend fun attempt(e: SkillAttemptEntity): PracticeAttempt {
        val plan = json.decodeFromString<SkillPracticePlan>(e.planJson)
        check(curriculumSha256(e.planJson) == e.planVersion) { "Versão da prática incompatível." }
        val novel = dao.skillAttempts(e.profile).filter { it.skillId == e.skillId && it.planVersion == e.planVersion }
            .takeWhile { it.id != e.id }.none { it.variantIndex == e.variantIndex }
        return PracticeAttempt(e.id,plan,e.variantIndex,PracticeMode.valueOf(e.mode),e.choiceIndex,e.correct,e.assisted,e.due,novel)
    }
    private suspend fun <T> write(block: suspend () -> T): T = database.useWriterConnection { it.immediateTransaction { block() } }
}

data class AvailableSkill(val plan: SkillPracticePlan, val courseId: String, val courseVersion: String, val planVersion: String)
data class PracticeAttempt(val id: String, val plan: SkillPracticePlan, val variantIndex: Int, val mode: PracticeMode,
    val choice: Int?, val correct: Boolean?, val assisted: Boolean, val due: String?, val novel: Boolean = true) {
    val variant get() = plan.variants[variantIndex]
    val item get() = variant.item(plan.language,plan.id)
}
