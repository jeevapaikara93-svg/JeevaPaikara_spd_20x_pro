package com.example.model

data class PadConfig(
    val padIndex: Int,
    val label: String,
    val soundId: String,
    val volume: Float = 0.88f,
    val pitchSemitones: Int = 0,
    val pan: Float = 0f,
    val ledColor: PadLedColor = PadLedColor.AMBER,
    val retriggerCut: Boolean = false,
    val muteGroup: Int = 0 // 0 = Off, 1..3 = Choke group
)

data class Patch(
    val patchNumber: Int,
    val name: String,
    val category: String,
    val pads: List<PadConfig>,
    val isModified: Boolean = false,
    val updatedAt: Long = 0L
)

data class PatchSummary(
    val patchNumber: Int,
    val name: String,
    val category: String,
    val isModified: Boolean
)

data class CustomSample(
    val id: String,
    val displayName: String,
    val filePath: String,
    val mimeType: String,
    val durationMs: Long,
    val createdAt: Long
)

data class AppSettings(
    val currentPatchNumber: Int = 1,
    val masterVolume: Float = 0.90f,
    val bpm: Int = 120,
    val metronomeEnabled: Boolean = false
)
