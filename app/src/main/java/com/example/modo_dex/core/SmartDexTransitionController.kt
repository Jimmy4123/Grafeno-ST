package com.example.modo_dex.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Origin of a Smart DeX environment transition.
 */
enum class SmartDexTrigger {
    /** User explicitly pressed the direct DeX / Mobile toggle button. */
    MANUAL_TOGGLE,

    /** Runtime orientation, screen size, DeX, external display, or TV change. */
    AUTO_ENVIRONMENT_CHANGE,
}

/**
 * Immutable descriptor of a single environment switch attempt.
 */
data class SmartDexTransitionRequest(
    val epoch: Long,
    val targetMode: DexSessionMode,
    val trigger: SmartDexTrigger,
) {
    val targetIsDex: Boolean get() = targetMode.isActive
    val targetProfile: DexProfile? get() = (targetMode as? DexSessionMode.Active)?.profile
}

/**
 * Explicit lifecycle phases of the Smart DeX transition sequence:
 * Idle -> Exiting -> Loading -> Entering -> Idle.
 */
sealed interface SmartDexTransitionPhase {
    data object Idle : SmartDexTransitionPhase

    data class Exiting(val request: SmartDexTransitionRequest) : SmartDexTransitionPhase

    data class Loading(val request: SmartDexTransitionRequest) : SmartDexTransitionPhase

    data class Entering(val request: SmartDexTransitionRequest) : SmartDexTransitionPhase

    val activeRequest: SmartDexTransitionRequest?
        get() = when (this) {
            Idle -> null
            is Exiting -> request
            is Loading -> request
            is Entering -> request
        }

    val isTransitioning: Boolean get() = this !is Idle
}

data class SmartDexTransitionState(
    val committedMode: DexSessionMode,
    val phase: SmartDexTransitionPhase = SmartDexTransitionPhase.Idle,
) {
    val isDexShellMounted: Boolean get() = committedMode.isActive
}

/**
 * Pure, deterministic state machine coordinating bidirectional Mobile <-> DeX transitions.
 *
 * Guarantees:
 * - Cold start commits the detected environment directly with zero intermediate screen.
 * - Rejects concurrent double-triggers while a transition is active.
 * - Defers mid-transition automatic orientation changes until the active transition finishes,
 *   then reconciles cleanly without leaving stale overlays or visual flashes.
 * - Supports safe lifecycle recovery so the overlay can never stay stuck.
 */
class SmartDexTransitionController(initialMode: DexSessionMode) {
    private var nextEpoch: Long = 1L
    private var latestObservedMode: DexSessionMode = initialMode
    private var pendingAutoReconcile: Boolean = false

    private val _state = MutableStateFlow(SmartDexTransitionState(committedMode = initialMode))
    val state: StateFlow<SmartDexTransitionState> = _state.asStateFlow()

    /**
     * Initiates a manual bidirectional toggle if idle.
     * Returns null when ignored because another transition is already running.
     */
    fun requestManualToggle(targetMode: DexSessionMode): SmartDexTransitionRequest? {
        val current = _state.value
        if (current.phase.isTransitioning) return null
        if (current.committedMode.isActive == targetMode.isActive) {
            _state.value = current.copy(committedMode = targetMode)
            return null
        }

        val request = SmartDexTransitionRequest(
            epoch = nextEpoch++,
            targetMode = targetMode,
            trigger = SmartDexTrigger.MANUAL_TOGGLE,
        )
        pendingAutoReconcile = false
        _state.value = current.copy(phase = SmartDexTransitionPhase.Exiting(request))
        return request
    }

    /**
     * Reacts to runtime environment or policy resolution updates.
     * Profile-only updates within the active DeX shell apply silently with no loading overlay.
     */
    fun onEnvironmentChanged(latestMode: DexSessionMode): SmartDexTransitionRequest? {
        latestObservedMode = latestMode
        val current = _state.value

        if (current.phase.isTransitioning) {
            if (current.phase.activeRequest?.trigger == SmartDexTrigger.AUTO_ENVIRONMENT_CHANGE) {
                pendingAutoReconcile = true
            }
            return null
        }

        if (current.committedMode.isActive == latestMode.isActive) {
            if (current.committedMode != latestMode) {
                _state.value = current.copy(committedMode = latestMode)
            }
            return null
        }

        val request = SmartDexTransitionRequest(
            epoch = nextEpoch++,
            targetMode = latestMode,
            trigger = SmartDexTrigger.AUTO_ENVIRONMENT_CHANGE,
        )
        pendingAutoReconcile = false
        _state.value = current.copy(phase = SmartDexTransitionPhase.Exiting(request))
        return request
    }

    /**
     * Advances Exiting -> Loading and swaps [SmartDexTransitionState.committedMode] so the
     * target shell mounts behind the Dark Glass loading overlay.
     */
    fun onExitAnimationComplete(epoch: Long): Boolean {
        val current = _state.value
        val exiting = current.phase as? SmartDexTransitionPhase.Exiting ?: return false
        if (exiting.request.epoch != epoch) return false

        _state.value = SmartDexTransitionState(
            committedMode = exiting.request.targetMode,
            phase = SmartDexTransitionPhase.Loading(exiting.request),
        )
        return true
    }

    /**
     * Advances Loading -> Entering strictly when the target shell reports it is ready.
     */
    fun onTargetReady(epoch: Long): Boolean {
        val current = _state.value
        val loading = current.phase as? SmartDexTransitionPhase.Loading ?: return false
        if (loading.request.epoch != epoch) return false

        _state.value = current.copy(phase = SmartDexTransitionPhase.Entering(loading.request))
        return true
    }

    /**
     * Finishes Entering -> Idle. If an automatic environment change arrived mid-flight and
     * still disagrees with the newly committed shell, starts one clean reconciliation transition.
     */
    fun onEnterAnimationComplete(epoch: Long): SmartDexTransitionRequest? {
        val current = _state.value
        val entering = current.phase as? SmartDexTransitionPhase.Entering ?: return null
        if (entering.request.epoch != epoch) return null

        val shouldReconcile = pendingAutoReconcile &&
            latestObservedMode.isActive != current.committedMode.isActive
        pendingAutoReconcile = false

        if (shouldReconcile) {
            val followUp = SmartDexTransitionRequest(
                epoch = nextEpoch++,
                targetMode = latestObservedMode,
                trigger = SmartDexTrigger.AUTO_ENVIRONMENT_CHANGE,
            )
            _state.value = current.copy(phase = SmartDexTransitionPhase.Exiting(followUp))
            return followUp
        }

        _state.value = current.copy(phase = SmartDexTransitionPhase.Idle)
        return null
    }

    /**
     * Safe recovery hook when the host Activity stops or resumes mid-transition, ensuring
     * the overlay can never remain stuck on screen.
     */
    fun recoverFromInterruption() {
        val current = _state.value
        val activeRequest = current.phase.activeRequest ?: return
        pendingAutoReconcile = false
        _state.value = SmartDexTransitionState(
            committedMode = activeRequest.targetMode,
            phase = SmartDexTransitionPhase.Idle,
        )
    }

    companion object {
        fun subtitleFor(targetMode: DexSessionMode): String = when (targetMode) {
            DexSessionMode.MobilePortrait -> "Volviendo al modo móvil"
            is DexSessionMode.Active -> when {
                targetMode.profile == DexProfile.TV_10FT ->
                    "Adaptando interfaz para Android TV"
                targetMode.reason == DexActivationReason.AUTO_DEX ->
                    "Activando entorno de escritorio DeX"
                targetMode.profile == DexProfile.DEX_DESKTOP ->
                    "Activando entorno de escritorio"
                else ->
                    "Preparando vista horizontal"
            }
        }
    }
}
