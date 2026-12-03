package br.com.pausa.core.monitor

import br.com.pausa.core.AccessDecision
import br.com.pausa.core.Budget
import br.com.pausa.core.Profile

/** Authorized execution context checked before emitting or consuming observed intervals. */
data class ObservedUsageContext(
    val observerEpoch: Long,
    val policyRevision: Long,
    val profile: Profile,
    val budgetGeneration: String,
    val selectedPackages: Set<String>,
    val screenUnlocked: Boolean,
    val accessDecision: AccessDecision,
)

/** Monotonic usage interval emitted by a foreground observer for one active context. */
data class ObservedUsageInterval(
    val observerEpoch: Long,
    val sequence: Long,
    val profile: Profile,
    val budgetGeneration: String,
    val policyRevision: Long,
    val packageName: String,
    val startMonotonicMs: Long,
    val endMonotonicMs: Long,
) {
    val durationMs: Long
        get() = if (startMonotonicMs >= 0L && endMonotonicMs > startMonotonicMs) {
            endMonotonicMs - startMonotonicMs
        } else {
            0L
        }
}

/** Explicit consumption watermark scoped to a single observer connection epoch. */
data class ObservedUsageCursor(
    val observerEpoch: Long,
    val connectedAtMonotonicMs: Long,
    val lastSequence: Long = 0L,
    val lastEndMonotonicMs: Long = connectedAtMonotonicMs,
) {
    init {
        require(observerEpoch > 0L)
        require(connectedAtMonotonicMs >= 0L)
        require(lastSequence >= 0L)
        require(lastEndMonotonicMs >= connectedAtMonotonicMs)
    }

    companion object {
        fun start(observerEpoch: Long, connectedAtMonotonicMs: Long): ObservedUsageCursor =
            ObservedUsageCursor(
                observerEpoch = observerEpoch,
                connectedAtMonotonicMs = connectedAtMonotonicMs,
                lastSequence = 0L,
                lastEndMonotonicMs = connectedAtMonotonicMs,
            )
    }
}

enum class ObservedConsumptionStatus {
    APPLIED,
    REJECTED_INVALID_INTERVAL,
    REJECTED_EPOCH_MISMATCH,
    REJECTED_DUPLICATE_SEQUENCE,
    REJECTED_STALE_SEQUENCE,
    REJECTED_SEQUENCE_GAP,
    REJECTED_SEQUENCE_OVERFLOW,
    REJECTED_CONTEXT_MISMATCH,
    REJECTED_PACKAGE_UNSELECTED,
    REJECTED_SCREEN_LOCKED,
    REJECTED_ACCESS_DENIED,
    REJECTED_OVERLAP_OR_ROLLBACK,
}

data class ObservedConsumptionResult(
    val budget: Budget,
    val cursor: ObservedUsageCursor,
    val status: ObservedConsumptionStatus,
    val consumedMs: Long = 0L,
) {
    val applied: Boolean
        get() = status == ObservedConsumptionStatus.APPLIED
}
