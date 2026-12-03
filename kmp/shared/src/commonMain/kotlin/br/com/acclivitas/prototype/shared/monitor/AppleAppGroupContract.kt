package br.com.acclivitas.prototype.shared.monitor

import br.com.pausa.core.Profile
import br.com.pausa.core.monitor.AppleThresholdEvent
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Minimal App Group snapshot & event queue payloads shared with future Swift Screen Time extensions.
 *
 * Extensions never open Room or Compose and never grant study bonuses.
 */
@Serializable
data class ApplePolicySnapshotPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val monitorId: String,
    val policyRevision: Long,
    val profile: String,
    val period: String,
    val budgetGeneration: String,
    val remainingMs: Long,
    val active: Boolean,
    val focusEnabled: Boolean,
    val focusStartMinute: Int,
    val focusEndMinute: Int,
    val opaqueSelectionCount: Int,
    val issuedAtMs: Long,
) {
    init {
        require(schemaVersion == CURRENT_SCHEMA_VERSION)
        require(monitorId.isNotBlank())
        require(policyRevision >= 0L)
        require(profile == Profile.NORMAL.name || profile == Profile.DEMO.name)
        require(period.isNotBlank() && budgetGeneration.isNotBlank())
        require(remainingMs >= 0L)
        require(opaqueSelectionCount >= 0)
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

@Serializable
data class ApplePendingEventPayload(
    val eventId: String,
    val monitorId: String,
    val period: String,
    val profile: String,
    val budgetGeneration: String,
    val policyRevision: Long,
    val cumulativeThresholdMs: Long,
    val isPreviousActivity: Boolean = false,
) {
    fun toCoreEvent(): AppleThresholdEvent = AppleThresholdEvent(
        monitorId = monitorId,
        eventId = eventId,
        period = period,
        profile = Profile.valueOf(profile),
        budgetGeneration = budgetGeneration,
        policyRevision = policyRevision,
        cumulativeThresholdMs = cumulativeThresholdMs,
    )
}

object AppleAppGroupCodec {
    const val MAX_PAYLOAD_BYTES: Int = 64 * 1024

    private val json = Json {
        ignoreUnknownKeys = false
        encodeDefaults = true
    }

    fun encodePolicy(payload: ApplePolicySnapshotPayload): String {
        val encoded = json.encodeToString(payload)
        require(encoded.length <= MAX_PAYLOAD_BYTES) { "Apple policy snapshot exceeds size budget." }
        return encoded
    }

    fun decodePolicy(raw: String): ApplePolicySnapshotPayload {
        require(raw.length <= MAX_PAYLOAD_BYTES) { "Apple policy snapshot exceeds size budget." }
        return json.decodeFromString(raw)
    }

    fun encodePendingEvents(events: List<ApplePendingEventPayload>): String {
        val encoded = json.encodeToString(events)
        require(encoded.length <= MAX_PAYLOAD_BYTES) { "Apple pending event queue exceeds size budget." }
        return encoded
    }

    fun decodePendingEvents(raw: String): List<ApplePendingEventPayload> {
        require(raw.length <= MAX_PAYLOAD_BYTES) { "Apple pending event queue exceeds size budget." }
        return json.decodeFromString(raw)
    }
}
