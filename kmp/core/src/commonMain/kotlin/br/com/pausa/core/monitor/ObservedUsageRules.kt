package br.com.pausa.core.monitor

import br.com.pausa.core.AccessDecision
import br.com.pausa.core.Budget
import br.com.pausa.core.TimeRules

/**
 * Pure monotonic/idempotent consumption rules for observed foreground intervals.
 *
 * Delegates balance deduction to [TimeRules.consume] without deciding bonus grants,
 * session completion, or return claims.
 *
 * Recovery and durability contract:
 * - Sequence advancement is strictly sequential (`lastSequence + 1`) within an observer epoch;
 *   never skip a missing sequence inside an epoch and never bill an unobserved gap.
 * - After a rejected in-transit interval or context change, the caller must either re-deliver
 *   the expected sequence for the active context or allocate and persist a strictly higher
 *   monotonic `observerEpoch` (never civil clock) via [restartCursor].
 * - Pure rules do not guarantee concurrency or durability: in E3b, the updated [Budget] and
 *   [ObservedUsageCursor] must be persisted atomically in the same Room transaction.
 */
object ObservedUsageRules {
    fun restartCursor(
        current: ObservedUsageCursor,
        newEpoch: Long,
        connectedAtMonotonicMs: Long,
    ): ObservedUsageCursor {
        require(newEpoch > current.observerEpoch) {
            "New observer epoch ($newEpoch) must strictly advance past ${current.observerEpoch}."
        }
        require(connectedAtMonotonicMs >= 0L) {
            "Connection monotonic timestamp must be non-negative."
        }
        return ObservedUsageCursor.start(
            observerEpoch = newEpoch,
            connectedAtMonotonicMs = connectedAtMonotonicMs,
        )
    }

    fun consume(
        budget: Budget,
        cursor: ObservedUsageCursor,
        interval: ObservedUsageInterval,
        context: ObservedUsageContext,
    ): ObservedConsumptionResult {
        val rejection = when {
            interval.startMonotonicMs < 0L ||
                interval.endMonotonicMs <= interval.startMonotonicMs ||
                interval.sequence <= 0L ||
                interval.observerEpoch <= 0L ||
                interval.policyRevision < 0L ||
                interval.packageName.isBlank() -> ObservedConsumptionStatus.REJECTED_INVALID_INTERVAL

            interval.observerEpoch != cursor.observerEpoch ||
                context.observerEpoch != cursor.observerEpoch -> ObservedConsumptionStatus.REJECTED_EPOCH_MISMATCH

            cursor.lastSequence == Long.MAX_VALUE -> ObservedConsumptionStatus.REJECTED_SEQUENCE_OVERFLOW

            interval.sequence == cursor.lastSequence -> ObservedConsumptionStatus.REJECTED_DUPLICATE_SEQUENCE

            interval.sequence < cursor.lastSequence -> ObservedConsumptionStatus.REJECTED_STALE_SEQUENCE

            interval.sequence != cursor.lastSequence + 1L -> ObservedConsumptionStatus.REJECTED_SEQUENCE_GAP

            context.policyRevision < 0L ||
                context.budgetGeneration.isBlank() ||
                interval.profile != budget.profile ||
                context.profile != budget.profile ||
                interval.budgetGeneration != budget.generation ||
                context.budgetGeneration != budget.generation ||
                interval.policyRevision != context.policyRevision -> ObservedConsumptionStatus.REJECTED_CONTEXT_MISMATCH

            interval.packageName !in context.selectedPackages -> ObservedConsumptionStatus.REJECTED_PACKAGE_UNSELECTED

            !context.screenUnlocked -> ObservedConsumptionStatus.REJECTED_SCREEN_LOCKED

            context.accessDecision != AccessDecision.ALLOWED ||
                budget.remainingMs <= 0L -> ObservedConsumptionStatus.REJECTED_ACCESS_DENIED

            interval.startMonotonicMs < cursor.lastEndMonotonicMs -> ObservedConsumptionStatus.REJECTED_OVERLAP_OR_ROLLBACK

            else -> null
        }

        if (rejection != null) {
            return ObservedConsumptionResult(
                budget = budget,
                cursor = cursor,
                status = rejection,
                consumedMs = 0L,
            )
        }

        val elapsedMs = interval.endMonotonicMs - interval.startMonotonicMs
        val updatedBudget = TimeRules.consume(
            budget = budget,
            elapsedMs = elapsedMs,
            selectedForeground = true,
            screenUnlocked = true,
        )
        val consumedDeltaMs = (budget.remainingMs - updatedBudget.remainingMs).coerceAtLeast(0L)
        val updatedCursor = cursor.copy(
            lastSequence = interval.sequence,
            lastEndMonotonicMs = interval.endMonotonicMs,
        )
        return ObservedConsumptionResult(
            budget = updatedBudget,
            cursor = updatedCursor,
            status = ObservedConsumptionStatus.APPLIED,
            consumedMs = consumedDeltaMs,
        )
    }
}
