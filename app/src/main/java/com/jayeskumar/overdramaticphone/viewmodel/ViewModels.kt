package com.jayeskumar.overdramaticphone.viewmodel

import androidx.lifecycle.ViewModel
import com.jayeskumar.overdramaticphone.logic.AlibiCategory
import com.jayeskumar.overdramaticphone.logic.ChaosLevel
import com.jayeskumar.overdramaticphone.logic.DramaEngine
import com.jayeskumar.overdramaticphone.logic.DramaReaction
import com.jayeskumar.overdramaticphone.logic.DramaState
import com.jayeskumar.overdramaticphone.logic.Excuse
import com.jayeskumar.overdramaticphone.logic.ExcuseGenerator
import com.jayeskumar.overdramaticphone.logic.ForbiddenButtonStateMachine
import com.jayeskumar.overdramaticphone.logic.ForbiddenState
import com.jayeskumar.overdramaticphone.logic.PolygraphEngine
import com.jayeskumar.overdramaticphone.logic.PolygraphVerdict
import com.jayeskumar.overdramaticphone.logic.RigMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class DramaViewModel : ViewModel() {
    val engine = DramaEngine()
    private val _state = MutableStateFlow(engine.tick(0))
    val state: StateFlow<DramaState> = _state.asStateFlow()

    private fun apply(reaction: DramaReaction): DramaReaction {
        _state.value = reaction.state
        return reaction
    }

    fun onBattery(percent: Int, charging: Boolean, nowMs: Long) = apply(engine.onBattery(percent, charging, nowMs))
    fun onShake(intensity: Float, nowMs: Long) = apply(engine.onShake(intensity, nowMs))
    fun onPoke(nowMs: Long) = apply(engine.onPoke(nowMs))
    fun tick(nowMs: Long) {
        _state.value = engine.tick(nowMs)
    }
}

class ForbiddenViewModel : ViewModel() {
    private val machine = ForbiddenButtonStateMachine()
    private val _state = MutableStateFlow(machine.state)
    val state: StateFlow<ForbiddenState> = _state.asStateFlow()

    fun press() { _state.value = machine.press() }
    fun pressDecoy(index: Int): ForbiddenState = machine.pressDecoy(index).also { _state.value = it }
    fun tickProgress(delta: Float) { _state.value = machine.tickProgress(delta) }
    fun reset() { _state.value = machine.reset() }
}

data class AlibiUiState(
    val category: AlibiCategory = AlibiCategory.LATE_TO_WORK,
    val slider: Float = 1f,
    val excuse: Excuse? = null,
    val generatedCount: Int = 0,
) {
    val chaos: ChaosLevel get() = ChaosLevel.fromSlider(slider)
}

class AlibiViewModel : ViewModel() {
    private val generator = ExcuseGenerator()
    private val _state = MutableStateFlow(AlibiUiState())
    val state: StateFlow<AlibiUiState> = _state.asStateFlow()

    fun setCategory(category: AlibiCategory) {
        _state.update { it.copy(category = category) }
        if (_state.value.excuse != null) generate()
    }

    fun setSlider(value: Float) {
        _state.update { it.copy(slider = value.coerceIn(1f, 3f)) }
    }

    fun generate() {
        _state.update {
            val excuse = generator.generate(it.category, it.chaos, avoid = it.excuse?.text)
            it.copy(excuse = excuse, generatedCount = it.generatedCount + 1)
        }
    }
}

enum class ScanStage { IDLE, SCANNING, ANALYZING, VERDICT }

data class PolygraphUiState(
    val stage: ScanStage = ScanStage.IDLE,
    val progress: Float = 0f,
    val verdict: PolygraphVerdict? = null,
    val rig: RigMode = RigMode.RANDOM,
    val history: List<PolygraphVerdict> = emptyList(),
)

class PolygraphViewModel : ViewModel() {
    val engine = PolygraphEngine()
    private val _state = MutableStateFlow(PolygraphUiState())
    val state: StateFlow<PolygraphUiState> = _state.asStateFlow()

    fun startScan() {
        _state.update {
            if (it.stage == ScanStage.SCANNING) it else it.copy(stage = ScanStage.SCANNING, progress = 0f, verdict = null)
        }
    }

    fun updateProgress(progress: Float) {
        _state.update { if (it.stage == ScanStage.SCANNING) it.copy(progress = progress.coerceIn(0f, 1f)) else it }
    }

    /** Finger lifted before the scan finished. */
    fun cancelScan() {
        _state.update { if (it.stage == ScanStage.SCANNING) it.copy(stage = ScanStage.IDLE, progress = 0f) else it }
    }

    fun scanComplete() {
        _state.update { if (it.stage == ScanStage.SCANNING) it.copy(stage = ScanStage.ANALYZING, progress = 1f) else it }
    }

    fun reveal(): PolygraphVerdict {
        val verdict = engine.verdict(_state.value.rig)
        _state.update {
            it.copy(stage = ScanStage.VERDICT, verdict = verdict, history = (listOf(verdict) + it.history).take(5))
        }
        return verdict
    }

    fun reset() {
        _state.update { it.copy(stage = ScanStage.IDLE, progress = 0f, verdict = null) }
    }

    /** Secret prank control: cycles Random -> Force LIE -> Force TRUTH. */
    fun cycleRig() {
        _state.update { it.copy(rig = it.rig.next()) }
    }
}

class SettingsViewModel : ViewModel() {
    private val _muted = MutableStateFlow(false)
    val muted: StateFlow<Boolean> = _muted.asStateFlow()

    fun toggleMute() = _muted.update { !it }
}
