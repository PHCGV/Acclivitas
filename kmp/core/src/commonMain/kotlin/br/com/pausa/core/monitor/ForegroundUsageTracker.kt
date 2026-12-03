package br.com.pausa.core.monitor

import br.com.pausa.core.AccessDecision

/** Single foreground observation sample captured with a monotonic clock. */
data class ForegroundSample(
    val monotonicMs: Long,
    val packageName: String,
    val context: ObservedUsageContext,
)

/** Immutable snapshot of the serial foreground tracker's state. */
data class ForegroundTrackerState(
    val observerEpoch: Long = 0L,
    val lastSequence: Long = 0L,
    val anchor: ForegroundSample? = null,
) {
    init {
        require(observerEpoch >= 0L)
        require(lastSequence >= 0L)
    }
}

/**
 * Serial foreground usage tracker producing monotonic intervals only across consecutive
 * valid samples of the same authorized context within [maxSampleGapMs].
 *
 * Explicit serial ownership: callers must invoke [record] and [reset] from a single
 * serialized execution owner (no internal locks or coroutines in `:core`).
 * A new observer process/connection must negotiate a monotonically increasing persistent
 * `observerEpoch` (never derived from civil clock) in E3b; an epoch rollback never resets
 * the active epoch or sequence counter.
 */
class ForegroundUsageTracker(
    val maxSampleGapMs: Long = DEFAULT_MAX_SAMPLE_GAP_MS,
    initialState: ForegroundTrackerState = ForegroundTrackerState(),
) {
    init {
        require(maxSampleGapMs > 0L)
    }

    var state: ForegroundTrackerState = initialState
        private set

    fun record(sample: ForegroundSample): ObservedUsageInterval? {
        val sampleEpoch = sample.context.observerEpoch
        if (sampleEpoch <= 0L || sampleEpoch < state.observerEpoch) {
            state = state.copy(anchor = null)
            return null
        }

        val epochChanged = sampleEpoch > state.observerEpoch
        val activeEpoch = sampleEpoch
        val activeSequence = if (epochChanged) 0L else state.lastSequence
        val previous = if (epochChanged) null else state.anchor

        val sampleValid = sample.monotonicMs >= 0L &&
            sample.context.policyRevision >= 0L &&
            sample.context.budgetGeneration.isNotBlank() &&
            sample.packageName.isNotBlank() &&
            sample.packageName in sample.context.selectedPackages &&
            sample.context.screenUnlocked &&
            sample.context.accessDecision == AccessDecision.ALLOWED

        if (!sampleValid) {
            state = ForegroundTrackerState(
                observerEpoch = activeEpoch,
                lastSequence = activeSequence,
                anchor = null,
            )
            return null
        }

        if (previous != null && sample.monotonicMs < previous.monotonicMs) {
            state = ForegroundTrackerState(
                observerEpoch = activeEpoch,
                lastSequence = activeSequence,
                anchor = null,
            )
            return null
        }

        if (previous == null ||
            sample.monotonicMs == previous.monotonicMs ||
            previous.packageName != sample.packageName ||
            previous.context != sample.context ||
            sample.monotonicMs - previous.monotonicMs > maxSampleGapMs
        ) {
            state = ForegroundTrackerState(
                observerEpoch = activeEpoch,
                lastSequence = activeSequence,
                anchor = sample,
            )
            return null
        }

        if (activeSequence == Long.MAX_VALUE) {
            state = ForegroundTrackerState(
                observerEpoch = activeEpoch,
                lastSequence = Long.MAX_VALUE,
                anchor = null,
            )
            return null
        }

        val nextSequence = activeSequence + 1L
        val interval = ObservedUsageInterval(
            observerEpoch = activeEpoch,
            sequence = nextSequence,
            profile = sample.context.profile,
            budgetGeneration = sample.context.budgetGeneration,
            policyRevision = sample.context.policyRevision,
            packageName = sample.packageName,
            startMonotonicMs = previous.monotonicMs,
            endMonotonicMs = sample.monotonicMs,
        )
        state = ForegroundTrackerState(
            observerEpoch = activeEpoch,
            lastSequence = nextSequence,
            anchor = sample,
        )
        return interval
    }

    fun reset() {
        state = state.copy(anchor = null)
    }

    companion object {
        const val DEFAULT_MAX_SAMPLE_GAP_MS: Long = 2_500L
    }
}
