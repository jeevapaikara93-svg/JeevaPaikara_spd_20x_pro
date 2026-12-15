package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.OctapadAudioEngine
import com.example.data.FactoryPatchSeeder
import com.example.data.OctapadDatabase
import com.example.data.OctapadRepository
import com.example.model.AppSettings
import com.example.model.BuiltinSound
import com.example.model.CustomSample
import com.example.model.PadConfig
import com.example.model.PadLedColor
import com.example.model.Patch
import com.example.model.PatchSummary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class OctapadUiState(
    val isInitializing: Boolean = true,
    val currentPatch: Patch = FactoryPatchSeeder.createFactoryPatch(1),
    val hasUnsavedEdits: Boolean = false,
    val selectedPadIndex: Int = 0,
    val isEditMode: Boolean = false,
    val masterVolume: Float = 0.90f,
    val bpm: Int = 120,
    val metronomeEnabled: Boolean = false,
    val metronomeBeat: Int = 0,
    val metronomePulseTick: Int = 0,
    val padHitTicks: List<Int> = List(8) { 0 },
    val patchSummaries: List<PatchSummary> = emptyList(),
    val customSamples: List<CustomSample> = emptyList(),
    val copiedPadConfig: PadConfig? = null,
    val pendingImportedSample: CustomSample? = null,
    val showPatchBrowser: Boolean = false,
    val showSoundPicker: Boolean = false,
    val showSaveDialog: Boolean = false,
    val showBpmDialog: Boolean = false,
    val statusMessage: String? = null
)

class OctapadViewModel(application: Application) : AndroidViewModel(application) {

    private val database = OctapadDatabase.getInstance(application)
    private val repository = OctapadRepository(database)
    private val audioEngine = OctapadAudioEngine(application)
    private val flushScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _uiState = MutableStateFlow(OctapadUiState())
    val uiState: StateFlow<OctapadUiState> = _uiState.asStateFlow()

    private var metronomeJob: Job? = null
    private var settingsSaveJob: Job? = null
    private var patchAutoSaveJob: Job? = null
    private val tapTimestamps = ArrayDeque<Long>()

    @Volatile
    private var dirtyPatchToFlush: Patch? = null

    @Volatile
    private var dirtySettingsToFlush: AppSettings? = null

    init {
        bootstrap()
    }

    private fun bootstrap() {
        viewModelScope.launch {
            repository.ensureInitialized()
            audioEngine.initializeBuiltinSounds()

            val samples = repository.getAllCustomSamplesOnce()
            audioEngine.preloadCustomSamples(samples)

            val savedSettings = repository.appSettings.first()
            val initialPatch = repository.getPatchOnce(savedSettings.currentPatchNumber)

            _uiState.update {
                it.copy(
                    isInitializing = false,
                    currentPatch = initialPatch,
                    hasUnsavedEdits = false,
                    masterVolume = savedSettings.masterVolume,
                    bpm = savedSettings.bpm,
                    metronomeEnabled = savedSettings.metronomeEnabled
                )
            }

            if (savedSettings.metronomeEnabled) {
                startMetronomeLoop()
            }
        }

        viewModelScope.launch {
            repository.patchSummaries.collect { summaries ->
                _uiState.update { it.copy(patchSummaries = summaries) }
            }
        }

        viewModelScope.launch {
            repository.customSamples.collect { samples ->
                audioEngine.preloadCustomSamples(samples)
                _uiState.update { it.copy(customSamples = samples) }
            }
        }
    }

    fun onPadTriggered(padIndex: Int) {
        val state = _uiState.value
        val pad = state.currentPatch.pads.getOrNull(padIndex) ?: return
        audioEngine.triggerPad(pad, state.masterVolume)

        _uiState.update { current ->
            val updatedTicks = current.padHitTicks.toMutableList()
            updatedTicks[padIndex] = updatedTicks[padIndex] + 1
            current.copy(
                padHitTicks = updatedTicks,
                selectedPadIndex = if (current.isEditMode) padIndex else current.selectedPadIndex
            )
        }
    }

    fun selectPadForEdit(padIndex: Int) {
        _uiState.update { it.copy(selectedPadIndex = padIndex.coerceIn(0, 7)) }
    }

    fun toggleEditMode() {
        _uiState.update { it.copy(isEditMode = !it.isEditMode) }
    }

    fun closeEditMode() {
        _uiState.update { it.copy(isEditMode = false) }
    }

    fun stepPatch(delta: Int) {
        val currentNum = _uiState.value.currentPatch.patchNumber
        val nextNum = ((currentNum - 1 + delta + FactoryPatchSeeder.TOTAL_PATCHES) % FactoryPatchSeeder.TOTAL_PATCHES) + 1
        loadPatch(nextNum)
    }

    fun loadPatch(patchNumber: Int) {
        val target = patchNumber.coerceIn(1, FactoryPatchSeeder.TOTAL_PATCHES)
        viewModelScope.launch {
            flushPendingPatchSync()
            val loaded = repository.getPatchOnce(target)
            _uiState.update {
                it.copy(
                    currentPatch = loaded,
                    hasUnsavedEdits = false,
                    showPatchBrowser = false,
                    statusMessage = "Patch ${target.toString().padStart(3, '0')} · ${loaded.name}"
                )
            }
            persistSettingsDebounced()
        }
    }

    fun setMasterVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _uiState.update { it.copy(masterVolume = clamped) }
        persistSettingsDebounced()
    }

    fun setBpm(newBpm: Int) {
        val clamped = newBpm.coerceIn(40, 240)
        _uiState.update { it.copy(bpm = clamped) }
        persistSettingsDebounced()
    }

    fun adjustBpm(delta: Int) {
        setBpm(_uiState.value.bpm + delta)
    }

    fun toggleMetronome() {
        val nextEnabled = !_uiState.value.metronomeEnabled
        _uiState.update {
            it.copy(
                metronomeEnabled = nextEnabled,
                metronomeBeat = 0
            )
        }
        if (nextEnabled) {
            startMetronomeLoop()
        } else {
            metronomeJob?.cancel()
            metronomeJob = null
        }
        persistSettingsDebounced()
    }

    fun tapTempo() {
        val now = System.currentTimeMillis()
        if (tapTimestamps.isNotEmpty() && now - tapTimestamps.last() > 2200L) {
            tapTimestamps.clear()
        }
        tapTimestamps.addLast(now)
        if (tapTimestamps.size > 6) {
            tapTimestamps.removeFirst()
        }
        if (tapTimestamps.size >= 2) {
            val intervals = mutableListOf<Long>()
            val list = tapTimestamps.toList()
            for (i in 1 until list.size) {
                val diff = list[i] - list[i - 1]
                if (diff in 220L..1600L) {
                    intervals.add(diff)
                }
            }
            if (intervals.isNotEmpty()) {
                val avgMs = intervals.average()
                val calculatedBpm = (60_000.0 / avgMs).toInt().coerceIn(40, 240)
                setBpm(calculatedBpm)
            }
        }
    }

    fun stopAllSounds() {
        audioEngine.stopAll()
        _uiState.update { it.copy(statusMessage = "All voices stopped") }
    }

    fun updateActivePad(transform: (PadConfig) -> PadConfig) {
        updatePadAt(_uiState.value.selectedPadIndex, transform)
    }

    private fun updatePadAt(padIndex: Int, transform: (PadConfig) -> PadConfig) {
        _uiState.update { state ->
            val idx = padIndex.coerceIn(0, 7)
            val updatedPads = state.currentPatch.pads.toMutableList()
            updatedPads[idx] = transform(updatedPads[idx])
            val updatedPatch = state.currentPatch.copy(
                pads = updatedPads,
                isModified = true
            )
            dirtyPatchToFlush = updatedPatch
            state.copy(
                currentPatch = updatedPatch,
                hasUnsavedEdits = true
            )
        }
        autoSaveCurrentPatchDebounced()
    }

    fun copyActivePad() {
        val state = _uiState.value
        val activePad = state.currentPatch.pads[state.selectedPadIndex]
        _uiState.update {
            it.copy(
                copiedPadConfig = activePad,
                statusMessage = "Copied Pad ${state.selectedPadIndex + 1} (${activePad.label})"
            )
        }
    }

    fun pasteToActivePad() {
        val copied = _uiState.value.copiedPadConfig ?: return
        val targetIndex = _uiState.value.selectedPadIndex
        updatePadAt(targetIndex) {
            copied.copy(padIndex = targetIndex)
        }
        val activePad = _uiState.value.currentPatch.pads[targetIndex]
        audioEngine.triggerPad(activePad, _uiState.value.masterVolume)
        _uiState.update {
            it.copy(statusMessage = "Pasted '${copied.label}' to Pad ${targetIndex + 1}")
        }
    }

    fun assignSoundToPad(padIndex: Int, soundId: String, defaultLabel: String, defaultLed: PadLedColor? = null) {
        val idx = padIndex.coerceIn(0, 7)
        updatePadAt(idx) { pad ->
            pad.copy(
                soundId = soundId,
                label = defaultLabel.take(11).uppercase(),
                ledColor = defaultLed ?: pad.ledColor
            )
        }
        val targetPad = _uiState.value.currentPatch.pads[idx]
        audioEngine.triggerPad(targetPad, _uiState.value.masterVolume)
    }

    fun assignSoundToActivePad(soundId: String, defaultLabel: String, defaultLed: PadLedColor? = null) {
        assignSoundToPad(_uiState.value.selectedPadIndex, soundId, defaultLabel, defaultLed)
    }

    fun previewSound(soundId: String) {
        audioEngine.triggerSound(
            soundId = soundId,
            volume = 0.9f,
            masterVolume = _uiState.value.masterVolume
        )
    }

    fun importAudioFile(uri: Uri, autoAssignActivePad: Boolean) {
        viewModelScope.launch {
            val result = audioEngine.importAudioFromUri(uri)
            result.onSuccess { sample ->
                repository.addCustomSample(sample)
                val soundKey = "${BuiltinSound.PREFIX_USER}${sample.id}"
                if (autoAssignActivePad) {
                    assignSoundToActivePad(
                        soundId = soundKey,
                        defaultLabel = sample.displayName.take(10).uppercase()
                    )
                    _uiState.update {
                        it.copy(
                            pendingImportedSample = null,
                            statusMessage = "Imported '${sample.displayName}' → Pad ${_uiState.value.selectedPadIndex + 1}"
                        )
                    }
                } else {
                    // In Play Mode, let user pick which of Pads 1..8 receives the imported sample
                    _uiState.update {
                        it.copy(
                            pendingImportedSample = sample,
                            statusMessage = "Imported '${sample.displayName}' — select a pad"
                        )
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(statusMessage = "Import failed: ${err.localizedMessage ?: "Unsupported file"}")
                }
            }
        }
    }

    fun assignPendingSampleToPad(padIndex: Int) {
        val sample = _uiState.value.pendingImportedSample ?: return
        val soundKey = "${BuiltinSound.PREFIX_USER}${sample.id}"
        assignSoundToPad(
            padIndex = padIndex,
            soundId = soundKey,
            defaultLabel = sample.displayName.take(10).uppercase()
        )
        _uiState.update {
            it.copy(
                pendingImportedSample = null,
                selectedPadIndex = padIndex.coerceIn(0, 7),
                statusMessage = "Assigned '${sample.displayName}' → Pad ${padIndex + 1}"
            )
        }
    }

    fun dismissPendingSampleDialog() {
        _uiState.update { it.copy(pendingImportedSample = null) }
    }

    fun deleteCustomSample(sample: CustomSample) {
        viewModelScope.launch {
            audioEngine.removeCustomSampleFile(sample)
            repository.deleteCustomSample(sample.id)
            _uiState.update { it.copy(statusMessage = "Removed '${sample.displayName}'") }
        }
    }

    fun savePatch(targetNumber: Int, newName: String, category: String) {
        patchAutoSaveJob?.cancel()
        dirtyPatchToFlush = null
        val cleanNum = targetNumber.coerceIn(1, FactoryPatchSeeder.TOTAL_PATCHES)
        val cleanName = newName.trim().ifEmpty { "USER KIT ${cleanNum.toString().padStart(3, '0')}" }.take(20).uppercase()
        viewModelScope.launch {
            val patchToSave = _uiState.value.currentPatch.copy(
                patchNumber = cleanNum,
                name = cleanName,
                category = category,
                isModified = true,
                updatedAt = System.currentTimeMillis()
            )
            repository.savePatch(patchToSave)
            _uiState.update {
                it.copy(
                    currentPatch = patchToSave,
                    hasUnsavedEdits = false,
                    showSaveDialog = false,
                    statusMessage = "Saved ${cleanNum.toString().padStart(3, '0')} · $cleanName"
                )
            }
            persistSettingsDebounced()
        }
    }

    fun resetCurrentPatchToFactory() {
        patchAutoSaveJob?.cancel()
        dirtyPatchToFlush = null
        val num = _uiState.value.currentPatch.patchNumber
        viewModelScope.launch {
            val restored = repository.resetPatchToFactory(num)
            _uiState.update {
                it.copy(
                    currentPatch = restored,
                    hasUnsavedEdits = false,
                    showSaveDialog = false,
                    statusMessage = "Reset ${num.toString().padStart(3, '0')} to Factory"
                )
            }
        }
    }

    fun setShowPatchBrowser(show: Boolean) {
        _uiState.update { it.copy(showPatchBrowser = show) }
    }

    fun setShowSoundPicker(show: Boolean) {
        _uiState.update { it.copy(showSoundPicker = show) }
    }

    fun setShowSaveDialog(show: Boolean) {
        _uiState.update { it.copy(showSaveDialog = show) }
    }

    fun setShowBpmDialog(show: Boolean) {
        _uiState.update { it.copy(showBpmDialog = show) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun startMetronomeLoop() {
        metronomeJob?.cancel()
        metronomeJob = viewModelScope.launch {
            var beat = 0
            var nextTickNs = System.nanoTime()
            while (isActive && _uiState.value.metronomeEnabled) {
                val state = _uiState.value
                val currentBpm = state.bpm.coerceIn(40, 240)
                val intervalNs = (60_000_000_000L / currentBpm)

                audioEngine.triggerMetronomeClick(accent = (beat == 0), masterVolume = state.masterVolume)
                _uiState.update {
                    it.copy(
                        metronomeBeat = beat,
                        metronomePulseTick = it.metronomePulseTick + 1
                    )
                }

                beat = (beat + 1) % 4
                nextTickNs += intervalNs
                val remainingMs = ((nextTickNs - System.nanoTime()) / 1_000_000L).coerceAtLeast(10L)
                delay(remainingMs)
            }
        }
    }

    private suspend fun flushPendingPatchSync() {
        patchAutoSaveJob?.cancel()
        val pending = dirtyPatchToFlush ?: return
        dirtyPatchToFlush = null
        repository.savePatch(pending)
    }

    private fun autoSaveCurrentPatchDebounced() {
        patchAutoSaveJob?.cancel()
        patchAutoSaveJob = viewModelScope.launch {
            delay(220L)
            val pending = dirtyPatchToFlush ?: return@launch
            dirtyPatchToFlush = null
            repository.savePatch(pending)
        }
    }

    private fun persistSettingsDebounced() {
        val s = _uiState.value
        val snapshot = AppSettings(
            currentPatchNumber = s.currentPatch.patchNumber,
            masterVolume = s.masterVolume,
            bpm = s.bpm,
            metronomeEnabled = s.metronomeEnabled
        )
        dirtySettingsToFlush = snapshot
        settingsSaveJob?.cancel()
        settingsSaveJob = viewModelScope.launch {
            delay(160L)
            val pending = dirtySettingsToFlush ?: return@launch
            dirtySettingsToFlush = null
            repository.saveSettings(pending)
        }
    }

    fun flushPendingSaves() {
        patchAutoSaveJob?.cancel()
        settingsSaveJob?.cancel()
        val pendingPatch = dirtyPatchToFlush
        val pendingSettings = dirtySettingsToFlush
        dirtyPatchToFlush = null
        dirtySettingsToFlush = null
        if (pendingPatch != null || pendingSettings != null) {
            flushScope.launch {
                if (pendingPatch != null) repository.savePatch(pendingPatch)
                if (pendingSettings != null) repository.saveSettings(pendingSettings)
            }
        }
    }

    override fun onCleared() {
        metronomeJob?.cancel()
        flushPendingSaves()
        audioEngine.release()
        super.onCleared()
    }
}
