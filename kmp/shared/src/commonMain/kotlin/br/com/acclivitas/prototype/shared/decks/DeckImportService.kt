package br.com.acclivitas.prototype.shared.decks

import br.com.pausa.core.EvaluationMode
import br.com.pausa.core.Profile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class LocalDocument(val handle: String, val displayName: String)
data class PreviewCard(val front: String, val back: String)
data class DeckImportPreview(
    val id: String, val profile: Profile, val name: String, val cardCount: Int, val mediaCount: Int,
    val fields: List<String>, val samples: List<PreviewCard>, val warnings: List<String>, val canVerify: Boolean,
    val replacesExisting: Boolean = false,
)
data class DeckImportOptions(val mode: EvaluationMode = EvaluationMode.SELF, val frontField: String? = null, val answerField: String? = null)
enum class DeckImportPhase { IDLE, PREPARING, PREVIEW, PUBLISHING, COMMITTING, COMPLETED, FAILED }
data class DeckImportState(
    val phase: DeckImportPhase = DeckImportPhase.IDLE, val preview: DeckImportPreview? = null,
    val bytesRead: Long = 0, val message: String? = null,
) {
    val busy: Boolean get() = phase in listOf(DeckImportPhase.PREPARING, DeckImportPhase.PUBLISHING, DeckImportPhase.COMMITTING)
}

interface DeckImportService {
    val available: Boolean
    val state: StateFlow<DeckImportState>
    fun prepare(document: LocalDocument)
    fun publish(options: DeckImportOptions)
    fun cancel()
    fun close() = cancel()
}

object UnavailableDeckImportService : DeckImportService {
    override val available = false
    override val state = MutableStateFlow(DeckImportState()).asStateFlow()
    override fun prepare(document: LocalDocument) {}
    override fun publish(options: DeckImportOptions) {}
    override fun cancel() {}
}
