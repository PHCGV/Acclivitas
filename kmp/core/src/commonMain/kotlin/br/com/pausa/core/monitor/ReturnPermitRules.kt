package br.com.pausa.core.monitor

import br.com.pausa.core.AccessDecision
import br.com.pausa.core.Profile

/** Explicit execution backend separating simulation from real OS control. */
enum class MonitorBackendKind {
    SIMULATED,
    ANDROID_ACCESSIBILITY,
    APPLE_SCREEN_TIME,
}

enum class ReturnLaunchStatus {
    PENDING,
    LAUNCHED,
    BLOCKED_BY_OS,
    UNAVAILABLE,
    CANCELLED_REVOKED,
    EXPIRED,
    FAILED,
}

/**
 * Single-use return permit issued after an eligible study session completes.
 *
 * The permit is consumed atomically in local storage *before* attempting an external OS launch
 * so a crash, revoked permission, or OS launch block never re-grants time or retries launch.
 */
data class ReturnPermit(
    val permitId: String,
    val sessionId: String,
    val backend: MonitorBackendKind,
    val originId: String,
    val profile: Profile,
    val budgetGeneration: String,
    val policyRevision: Long,
    val issuedAtMs: Long,
    val expiresAtMs: Long,
    val consumedAtMs: Long? = null,
    val launchStatus: ReturnLaunchStatus = ReturnLaunchStatus.PENDING,
    val launchMessage: String? = null,
) {
    init {
        require(permitId.isNotBlank())
        require(sessionId.isNotBlank())
        require(originId.isNotBlank())
        require(budgetGeneration.isNotBlank())
        require(policyRevision >= 0L)
        require(expiresAtMs >= issuedAtMs)
    }

    val isConsumed: Boolean
        get() = consumedAtMs != null
}

enum class ReturnPermitCheckStatus {
    VALID,
    ALREADY_CONSUMED,
    EXPIRED,
    BACKEND_MISMATCH,
    GENERATION_MISMATCH,
    POLICY_MISMATCH,
    ACCESS_DENIED,
}

object ReturnPermitRules {
    fun evaluateConsumption(
        permit: ReturnPermit,
        nowMs: Long,
        activeBackend: MonitorBackendKind,
        activeProfile: Profile,
        activeGeneration: String,
        activePolicyRevision: Long,
        accessDecision: AccessDecision,
    ): ReturnPermitCheckStatus = when {
        permit.isConsumed -> ReturnPermitCheckStatus.ALREADY_CONSUMED
        nowMs > permit.expiresAtMs -> ReturnPermitCheckStatus.EXPIRED
        permit.backend != activeBackend -> ReturnPermitCheckStatus.BACKEND_MISMATCH
        permit.profile != activeProfile || permit.budgetGeneration != activeGeneration ->
            ReturnPermitCheckStatus.GENERATION_MISMATCH
        permit.policyRevision != activePolicyRevision -> ReturnPermitCheckStatus.POLICY_MISMATCH
        accessDecision != AccessDecision.ALLOWED -> ReturnPermitCheckStatus.ACCESS_DENIED
        else -> ReturnPermitCheckStatus.VALID
    }
}
