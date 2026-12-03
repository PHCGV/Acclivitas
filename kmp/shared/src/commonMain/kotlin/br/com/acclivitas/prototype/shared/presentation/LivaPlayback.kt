package br.com.acclivitas.prototype.shared.presentation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class LivaMotionState(val foreground: Boolean = false, val reducedMotion: Boolean = true) {
    fun permitsAnimation(visible: Boolean): Boolean = visible && foreground && !reducedMotion
}

/** Updated only from native lifecycle and accessibility settings; safe static default. */
object LivaMotionRuntime {
    private val mutableState = MutableStateFlow(LivaMotionState())
    val state = mutableState.asStateFlow()
    fun setForeground(active: Boolean) { mutableState.update { it.copy(foreground = active) } }
    fun setReducedMotion(reduced: Boolean) { mutableState.update { it.copy(reducedMotion = reduced) } }
}

/** Owned by one animation event, independent of recomposition and representation. */
class LivaPlayback(private val frames: Int, private val fps: Int, private val loop: Boolean) {
    init { require(frames > 0 && fps > 0) }
    private var previousVariant: String? = null
    private var began = false
    private var finished = false

    fun frame(elapsedMs: Long, variant: String, allowed: Boolean): Int? {
        if (previousVariant != null && previousVariant != variant && !loop) finished = true
        previousVariant = variant
        if (!allowed) {
            if (began && !loop) finished = true
            return null
        }
        if (finished || elapsedMs < 0) return null
        began = true
        val frame = elapsedMs / 1000 * fps + elapsedMs % 1000 * fps / 1000
        if (!loop && frame >= frames) { finished = true; return null }
        return (frame % frames).toInt()
    }
}
