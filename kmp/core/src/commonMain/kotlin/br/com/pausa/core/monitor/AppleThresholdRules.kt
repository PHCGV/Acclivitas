package br.com.pausa.core.monitor

import br.com.pausa.core.AccessDecision
import br.com.pausa.core.Budget
import br.com.pausa.core.Profile
import br.com.pausa.core.TimeRules

/**
 * Pure cumulative threshold observation models for Apple DeviceActivity events.
 *
 * Apple extensions emit discrete cumulative usage threshold events rather than monotonic
 * foreground intervals; this model never fabricates [ObservedUsageInterval] timestamps
 * from callback arrival times and rejects callbacks from prior periods or policy revisions.
 */
data class AppleThresholdEvent(
    val monitorId: String,
    val eventId: String,
    val period: String,
    val profile: Profile,
    val budgetGeneration: String,
    val policyRevision: Long,
    val cumulativeThresholdMs: Long,
)

data class AppleThresholdCursor(
    val monitorId: String,
    val period: String,
    val budgetGeneration: String,
    val policyRevision: Long,
    val appliedCumulativeMs: Long = 0L,
    val appliedEventIds: Set<String> = emptySet(),
) {
    init {
        require(monitorId.isNotBlank())
        require(period.isNotBlank())
        require(budgetGeneration.isNotBlank())
        require(policyRevision >= 0L)
        require(appliedCumulativeMs >= 0L)
    }
}

enum class AppleThresholdStatus {
    APPLIED,
    REJECTED_INVALID_EVENT,
    REJECTED_MONITOR_MISMATCH,
    REJECTED_PERIOD_MISMATCH,
    REJECTED_GENERATION_MISMATCH,
    REJECTED_POLICY_MISMATCH,
    REJECTED_DUPLICATE_EVENT,
    REJECTED_STALE_THRESHOLD,
    REJECTED_ACCESS_DENIED,
}

data class AppleThresholdResult(
    val budget: Budget,
    val cursor: AppleThresholdCursor,
    val status: AppleThresholdStatus,
    val consumedMs: Long = 0L,
) {
    val applied: Boolean
        get() = status == AppleThresholdStatus.APPLIED
}

object AppleThresholdRules {
    fun apply(
        budget: Budget,
        cursor: AppleThresholdCursor,
        event: AppleThresholdEvent,
        activeAccessDecision: AccessDecision,
    ): AppleThresholdResult {
        val rejection = when {
            event.monitorId.isBlank() ||
                event.eventId.isBlank() ||
                event.period.isBlank() ||
                event.budgetGeneration.isBlank() ||
                event.policyRevision < 0L ||
                event.cumulativeThresholdMs <= 0L -> AppleThresholdStatus.REJECTED_INVALID_EVENT

            event.monitorId != cursor.monitorId -> AppleThresholdStatus.REJECTED_MONITOR_MISMATCH

            event.period != budget.period ||
                event.period != cursor.period -> AppleThresholdStatus.REJECTED_PERIOD_MISMATCH

            event.profile != budget.profile ||
                event.budgetGeneration != budget.generation ||
                event.budgetGeneration != cursor.budgetGeneration -> AppleThresholdStatus.REJECTED_GENERATION_MISMATCH

            event.policyRevision != cursor.policyRevision -> AppleThresholdStatus.REJECTED_POLICY_MISMATCH

            event.eventId in cursor.appliedEventIds -> AppleThresholdStatus.REJECTED_DUPLICATE_EVENT

            event.cumulativeThresholdMs <= cursor.appliedCumulativeMs -> AppleThresholdStatus.REJECTED_STALE_THRESHOLD

            activeAccessDecision != AccessDecision.ALLOWED ||
                budget.remainingMs <= 0L -> AppleThresholdStatus.REJECTED_ACCESS_DENIED

            else -> null
        }

        if (rejection != null) {
            return AppleThresholdResult(
                budget = budget,
                cursor = cursor,
                status = rejection,
                consumedMs = 0L,
            )
        }

        val deltaMs = event.cumulativeThresholdMs - cursor.appliedCumulativeMs
        val updatedBudget = TimeRules.consume(
            budget = budget,
            elapsedMs = deltaMs,
            selectedForeground = true,
            screenUnlocked = true,
        )
        val consumedDeltaMs = (budget.remainingMs - updatedBudget.remainingMs).coerceAtLeast(0L)
        val updatedCursor = cursor.copy(
            appliedCumulativeMs = event.cumulativeThresholdMs,
            appliedEventIds = cursor.appliedEventIds + event.eventId,
        )
        return AppleThresholdResult(
            budget = updatedBudget,
            cursor = updatedCursor,
            status = AppleThresholdStatus.APPLIED,
            consumedMs = consumedDeltaMs,
        )
    }
}
