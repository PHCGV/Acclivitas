package br.com.pausa.core

enum class Profile(val bonusMs: Long) { DEMO(30_000), NORMAL(300_000) }

data class Budget(
    val profile: Profile,
    val period: String,
    val generation: String,
    val baseMs: Long,
    val remainingMs: Long = baseMs,
    val consumedMs: Long = 0,
    val rewardCount: Int = 0,
) {
    init {
        require(baseMs > 0 && remainingMs >= 0 && consumedMs >= 0)
        require(rewardCount in 0..6)
    }

    fun forDay(day: String, newGeneration: String): Budget =
        if (profile == Profile.NORMAL && period != day) {
            fresh(profile, day, newGeneration, (baseMs / 60_000).toInt())
        } else this

    companion object {
        fun fresh(profile: Profile, day: String, generation: String, minutes: Int = 30): Budget {
            require(minutes == 30 || minutes == 60)
            return Budget(profile, day, generation, if (profile == Profile.DEMO) 60_000 else minutes * 60_000L)
        }
    }
}

data class Reward(val budget: Budget, val grantedMs: Long)

object TimeRules {
    fun consume(budget: Budget, elapsedMs: Long, selectedForeground: Boolean, screenUnlocked: Boolean): Budget {
        require(elapsedMs >= 0)
        if (!selectedForeground || !screenUnlocked) return budget
        val spent = minOf(elapsedMs, budget.remainingMs)
        return budget.copy(remainingMs = budget.remainingMs - spent, consumedMs = budget.consumedMs + spent)
    }

    fun reward(budget: Budget, correct: Int): Reward {
        require(correct in 0..5)
        if (correct < 4 || budget.rewardCount == 6) return Reward(budget, 0)
        val amount = budget.profile.bonusMs
        return Reward(budget.copy(remainingMs = budget.remainingMs + amount, rewardCount = budget.rewardCount + 1), amount)
    }
}
