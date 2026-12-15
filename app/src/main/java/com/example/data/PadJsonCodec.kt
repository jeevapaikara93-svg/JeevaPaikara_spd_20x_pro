package com.example.data

import com.example.model.PadConfig
import com.example.model.PadLedColor

/**
 * Pure-Kotlin compact delimiter-free serializer for 8-pad configurations.
 * Zero reflection and zero external dependencies.
 */
object PadJsonCodec {

    private const val RECORD_SEP = "\u001E"
    private const val FIELD_SEP = "\u001F"

    fun encode(pads: List<PadConfig>): String {
        return pads.joinToString(separator = RECORD_SEP) { pad ->
            val safeLabel = pad.label.replace(RECORD_SEP, " ").replace(FIELD_SEP, " ")
            val safeSoundId = pad.soundId.replace(RECORD_SEP, "").replace(FIELD_SEP, "")
            listOf(
                pad.padIndex.toString(),
                safeLabel,
                safeSoundId,
                pad.volume.toString(),
                pad.pitchSemitones.toString(),
                pad.pan.toString(),
                pad.ledColor.id,
                if (pad.retriggerCut) "1" else "0",
                pad.muteGroup.toString()
            ).joinToString(separator = FIELD_SEP)
        }
    }

    fun decode(encoded: String): List<PadConfig> {
        if (encoded.isBlank()) return emptyList()
        val records = encoded.split(RECORD_SEP)
        return records.mapIndexed { idx, rec ->
            val parts = rec.split(FIELD_SEP)
            PadConfig(
                padIndex = parts.getOrNull(0)?.toIntOrNull() ?: idx,
                label = parts.getOrNull(1) ?: "PAD ${idx + 1}",
                soundId = parts.getOrNull(2) ?: "builtin:acoustic_kick",
                volume = parts.getOrNull(3)?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.88f,
                pitchSemitones = parts.getOrNull(4)?.toIntOrNull()?.coerceIn(-12, 12) ?: 0,
                pan = parts.getOrNull(5)?.toFloatOrNull()?.coerceIn(-1f, 1f) ?: 0f,
                ledColor = PadLedColor.fromId(parts.getOrNull(6) ?: "amber"),
                retriggerCut = parts.getOrNull(7) == "1",
                muteGroup = (parts.getOrNull(8)?.toIntOrNull() ?: 0).coerceIn(0, 3)
            )
        }
    }
}
