package br.com.pausa.core.monitor

import br.com.pausa.core.AccessDecision
import br.com.pausa.core.Profile
import kotlin.test.Test
import kotlin.test.assertEquals

class ReturnPermitRulesTest {
    private fun permit(consumedAtMs: Long? = null): ReturnPermit = ReturnPermit(
        permitId = "permit-1",
        sessionId = "session-1",
        backend = MonitorBackendKind.ANDROID_ACCESSIBILITY,
        originId = "com.example.social",
        profile = Profile.NORMAL,
        budgetGeneration = "gen-1",
        policyRevision = 3L,
        issuedAtMs = 1_000L,
        expiresAtMs = 61_000L,
        consumedAtMs = consumedAtMs,
    )

    @Test
    fun `valid permit passes once and rejects reuse expiry mismatch and denied access`() {
        val valid = ReturnPermitRules.evaluateConsumption(
            permit = permit(),
            nowMs = 10_000L,
            activeBackend = MonitorBackendKind.ANDROID_ACCESSIBILITY,
            activeProfile = Profile.NORMAL,
            activeGeneration = "gen-1",
            activePolicyRevision = 3L,
            accessDecision = AccessDecision.ALLOWED,
        )
        assertEquals(ReturnPermitCheckStatus.VALID, valid)

        val reused = ReturnPermitRules.evaluateConsumption(
            permit = permit(consumedAtMs = 10_000L),
            nowMs = 11_000L,
            activeBackend = MonitorBackendKind.ANDROID_ACCESSIBILITY,
            activeProfile = Profile.NORMAL,
            activeGeneration = "gen-1",
            activePolicyRevision = 3L,
            accessDecision = AccessDecision.ALLOWED,
        )
        assertEquals(ReturnPermitCheckStatus.ALREADY_CONSUMED, reused)

        val expired = ReturnPermitRules.evaluateConsumption(
            permit = permit(),
            nowMs = 61_001L,
            activeBackend = MonitorBackendKind.ANDROID_ACCESSIBILITY,
            activeProfile = Profile.NORMAL,
            activeGeneration = "gen-1",
            activePolicyRevision = 3L,
            accessDecision = AccessDecision.ALLOWED,
        )
        assertEquals(ReturnPermitCheckStatus.EXPIRED, expired)

        val backendMismatch = ReturnPermitRules.evaluateConsumption(
            permit = permit(),
            nowMs = 10_000L,
            activeBackend = MonitorBackendKind.SIMULATED,
            activeProfile = Profile.NORMAL,
            activeGeneration = "gen-1",
            activePolicyRevision = 3L,
            accessDecision = AccessDecision.ALLOWED,
        )
        assertEquals(ReturnPermitCheckStatus.BACKEND_MISMATCH, backendMismatch)

        val focusDenied = ReturnPermitRules.evaluateConsumption(
            permit = permit(),
            nowMs = 10_000L,
            activeBackend = MonitorBackendKind.ANDROID_ACCESSIBILITY,
            activeProfile = Profile.NORMAL,
            activeGeneration = "gen-1",
            activePolicyRevision = 3L,
            accessDecision = AccessDecision.FOCUS,
        )
        assertEquals(ReturnPermitCheckStatus.ACCESS_DENIED, focusDenied)
    }
}
