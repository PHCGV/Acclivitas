package br.com.acclivitas.prototype.shared.data

import android.content.Context
import android.content.SharedPreferences
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import br.com.acclivitas.prototype.shared.resources.Res
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.ExperimentalResourceApi

internal sealed interface PracticeLoad {
    data class Ready(val journal: FreeJournal) : PracticeLoad
    data class PreviousRecords(val journals: List<FreeJournal>) : PracticeLoad
}

internal class AndroidFreePracticeStore(private val prefs: SharedPreferences) {
    private val json = Json { ignoreUnknownKeys = true }

    @OptIn(ExperimentalResourceApi::class)
    suspend fun load(owner: String, generations: List<String>, unit: CompetencyCandidateUnit, now: Long): PracticeLoad {
        val key = key(owner, generations, unit)
        prefs.getString(key, null)?.let { return PracticeLoad.Ready(decode(it).resume(unit, now)) }

        val previousVersion = editorialManifest().units.singleOrNull { entry ->
            entry.language == unit.language && entry.unitId == unit.unitId &&
                entry.target.candidateVersion == unit.candidateVersion && entry.target.contentHash == unit.contentHash
        }
        if (previousVersion != null) {
            val sourceKey = versionedKey(owner, generations, unit.unitId, previousVersion.source)
            prefs.getString(sourceKey, null)?.let { raw ->
                // Same task, option and route identities. Keep the original timeline and review cursor on disk.
                val resumed = decode(raw).resume(unit, now)
                return synchronized(journalWriteLock) {
                    val current = prefs.getString(key, null)
                    if (current != null) PracticeLoad.Ready(decode(current).resume(unit, now))
                    else {
                        persistNew(key, raw)
                        PracticeLoad.Ready(resumed)
                    }
                }
            }
        }

        val manifest = legacyManifest()
        val previous = manifest.units.singleOrNull { it.unitId == unit.unitId && it.language == unit.language }
            ?: return PracticeLoad.Ready(FreeJournal())
        // Only generations attributable to the same profile can lead to a legacy record.
        val candidates = if (owner == "DEMO") generations.take(1)
            else (generations + prefs.getStringSet(LEGACY_NORMAL_GENERATIONS, emptySet()).orEmpty()).distinct()
        val previousRecords = candidates.mapNotNull { generation ->
            val legacy = previous.key(owner, generation)
            prefs.getString(legacy, null)
        }.distinct().map { decode(it).migrated(unit, now, previous.rewordedOptions) }.distinct()
        return when (previousRecords.size) {
            0 -> PracticeLoad.Ready(FreeJournal())
            1 -> {
                val journal = previousRecords.single()
                selectPrevious(owner, generations, unit, journal)
                PracticeLoad.Ready(journal)
            }
            else -> PracticeLoad.PreviousRecords(previousRecords)
        }
    }

    fun selectPrevious(owner: String, generations: List<String>, unit: CompetencyCandidateUnit, journal: FreeJournal) {
        synchronized(journalWriteLock) {
            persistNew(key(owner, generations, unit), encode(journal))
        }
    }

    fun save(owner: String, generations: List<String>, unit: CompetencyCandidateUnit, record: FreeJournal) {
        synchronized(journalWriteLock) {
            prefs.edit().putString(key(owner, generations, unit), encode(record)).apply()
        }
    }

    private fun persistNew(key: String, raw: String) {
        check(!prefs.contains(key)) { "Já existe um diário para esta unidade." }
        check(prefs.edit().putString(key, raw).commit()) { "Falha ao recuperar o diário." }
    }

    private fun key(owner: String, generations: List<String>, unit: CompetencyCandidateUnit): String =
        versionedKey(owner, generations, unit.unitId, ContentIdentity(unit.candidateVersion, unit.contentHash))

    private fun versionedKey(
        owner: String, generations: List<String>, unitId: String, identity: ContentIdentity,
    ): String {
        val scope = if (owner == "DEMO") "$owner:${generations.first()}" else owner
        return "v2:" + curriculumSha256("$scope|$unitId|${identity.candidateVersion}|${identity.contentHash}")
    }

    private fun decode(raw: String) = json.decodeFromString(FreeJournal.serializer(), raw)
    private fun encode(record: FreeJournal) = json.encodeToString(FreeJournal.serializer(), record)

    @OptIn(ExperimentalResourceApi::class)
    private suspend fun editorialManifest(): EditorialManifest =
        json.decodeFromString(Res.readBytes("files/practice-migration/0.0.7.json").decodeToString())

    @OptIn(ExperimentalResourceApi::class)
    private suspend fun legacyManifest(): LegacyManifest =
        json.decodeFromString(Res.readBytes("files/practice-migration/0.0.6.json").decodeToString())

    suspend fun rememberNormalGeneration(generation: String) {
        val keys = prefs.all.keys
        if (keys.none { LEGACY_KEY.matches(it) }) return
        val known = prefs.getStringSet(LEGACY_NORMAL_GENERATIONS, emptySet()).orEmpty()
        if (generation in known || legacyManifest().units.none { it.key("NORMAL", generation) in keys }) return
        prefs.edit().putStringSet(LEGACY_NORMAL_GENERATIONS, known + generation).commit()
    }

    private companion object {
        val journalWriteLock = Any()
        const val LEGACY_NORMAL_GENERATIONS = "legacy-normal-generations"
        val LEGACY_KEY = Regex("[a-f0-9]{64}")
    }

    @Serializable private data class EditorialManifest(val units: List<EditorialMigration>)
    @Serializable private data class EditorialMigration(
        val language: String, val unitId: String, val source: ContentIdentity, val target: ContentIdentity,
    )
    @Serializable private data class ContentIdentity(val candidateVersion: String, val contentHash: String)

    @Serializable private data class LegacyManifest(val units: List<LegacyIdentity>)
    @Serializable private data class LegacyIdentity(
        val language: String, val unitId: String, val candidateVersion: String, val contentHash: String,
        val rewordedOptions: Map<String, Map<String, String>> = emptyMap(),
    ) {
        fun key(owner: String, generation: String): String =
            curriculumSha256("$owner:$generation|$unitId|$candidateVersion|$contentHash")
    }
}

/** Capture the last attributable 0.0.6 identity before the budget row is replaced. */
suspend fun recordLegacyNormalPracticeGeneration(context: Context, generation: String) {
    withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences("free-practice-v1", Context.MODE_PRIVATE)
        try {
            AndroidFreePracticeStore(prefs).rememberNormalGeneration(generation)
        } catch (_: IOException) {
            // The historical preference remains untouched if the compatibility index is unavailable.
        } catch (_: SerializationException) {
            // The budget still needs to roll over when migration metadata is corrupt.
        }
    }
}
