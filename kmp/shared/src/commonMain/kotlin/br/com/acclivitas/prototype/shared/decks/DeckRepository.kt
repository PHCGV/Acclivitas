package br.com.acclivitas.prototype.shared.decks

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import br.com.acclivitas.prototype.shared.data.*
import br.com.acclivitas.prototype.shared.data.db.*
import br.com.pausa.core.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json

data class DeckInfo(
    val id: String, val profile: Profile, val name: String, val mode: EvaluationMode,
    val itemCount: Int, val version: String, val importedAtMs: Long,
)
data class DeckPublication(
    val profile: Profile, val name: String, val sourceKey: String, val version: String,
    val mode: EvaluationMode, val items: List<StudyItem>,
)

interface DeckRepository {
    val state: StateFlow<List<DeckInfo>>
    suspend fun refresh(): List<DeckInfo>
    suspend fun publish(publication: DeckPublication): DeckInfo
    suspend fun studyEntry(id: String): StudyCatalogEntry?
}

/** New library rows are published together; historical study snapshots never reference mutable rows. */
class RoomDeckRepository(
    private val database: AcclivitasDatabase, private val clock: StudyClock = defaultStudyClock(),
) : DeckRepository {
    private val dao = database.dao()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val mutableState = MutableStateFlow<List<DeckInfo>>(emptyList())
    override val state = mutableState.asStateFlow()

    override suspend fun refresh(): List<DeckInfo> {
        val profile = dao.settings()?.activeProfile ?: Profile.DEMO.name
        return dao.localDecks(profile).map(::info).also { mutableState.value = it }
    }

    override suspend fun publish(publication: DeckPublication): DeckInfo {
        require(publication.name.isNotBlank() && publication.name.length <= 200)
        require(publication.sourceKey.matches(Regex("[0-9a-f]{64}")) && publication.version.isNotBlank())
        require(publication.items.size in 1..50_000 && publication.items.map { it.id }.distinct().size == publication.items.size)
        require(publication.items.all { item ->
            item.id.isNotBlank() && item.id.length <= 200 && item.prompt.length + item.reference.length <= 100_000 &&
                item.media.all { it.path.matches(Regex("anki-media/[0-9a-f]{64}/[a-zA-Z0-9_.-]+")) } &&
                when (publication.mode) {
                    EvaluationMode.SELF -> item.kind == ExerciseKind.FLASHCARD
                    EvaluationMode.VERIFIED -> item.kind == ExerciseKind.TEXT && item.accepted.isNotEmpty() &&
                        (item.prompt.isNotBlank() || item.media.any { it.side == "front" && it.kind == "image" }) &&
                        item.accepted.all { it.isNotBlank() && it.length <= 10_000 }
                }
        }) { "Confira os campos e as respostas verificáveis do baralho." }
        val id = "anki:${publication.profile.name.lowercase()}:${publication.sourceKey.take(32)}"
        val entity = LocalDeckEntity(id, publication.profile.name, publication.name, publication.sourceKey,
            publication.mode.name, publication.version, publication.items.size, clock.nowMillis())
        database.useWriterConnection { connection ->
            connection.immediateTransaction {
                check(dao.settings()?.activeProfile == publication.profile.name) { "O modo de estudo mudou. Importe novamente no modo desejado." }
                check(dao.localDeck(id)?.sourceKey.let { it == null || it == publication.sourceKey }) { "Identidade de baralho incompatível." }
                dao.saveLocalDeck(entity)
                dao.deleteLocalDeckItems(id)
                publication.items.withIndex().chunked(64).forEach { batch ->
                    dao.insertLocalDeckItems(batch.map { (position, item) -> LocalDeckItemEntity(id, item.id, position, json.encodeToString(item)) })
                }
            }
        }
        refresh()
        return info(entity)
    }

    override suspend fun studyEntry(id: String): StudyCatalogEntry? {
        return database.useWriterConnection { connection ->
            connection.immediateTransaction {
                val profile = dao.settings()?.activeProfile ?: return@immediateTransaction null
                val deck = dao.localDeck(id)?.takeIf { it.profile == profile } ?: return@immediateTransaction null
                val items = dao.localDeckStudyItems(id, profile, clock.today().toString()).map { json.decodeFromString<StudyItem>(it.itemJson) }
                StudyCatalogEntry(StudySource.Deck(id), null, deck.version, items.firstOrNull()?.language,
                    deck.name, EvaluationMode.valueOf(deck.mode), items, profile = Profile.valueOf(profile))
            }
        }
    }

    private fun info(entity: LocalDeckEntity) = DeckInfo(entity.id, Profile.valueOf(entity.profile), entity.name,
        EvaluationMode.valueOf(entity.mode), entity.cardCount, entity.version, entity.importedAtMs)
}

/** Keeps curriculum navigation available while deck entries are loaded transactionally from local storage. */
class LocalStudyCatalog(
    private val curriculum: CurriculumCatalog, val decks: DeckRepository,
) : CurriculumCatalog by curriculum {
    override suspend fun initialize() { curriculum.initialize(); decks.refresh() }
    override suspend fun loadEntry(source: StudySource): StudyCatalogEntry? =
        if (source is StudySource.Deck) decks.studyEntry(source.id) else curriculum.loadEntry(source)
}
