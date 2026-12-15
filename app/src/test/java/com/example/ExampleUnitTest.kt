package com.example

import com.example.audio.DrumSynthesizer
import com.example.data.FactoryPatchSeeder
import com.example.data.PadJsonCodec
import com.example.model.BuiltinSound
import com.example.model.PadConfig
import com.example.model.PadLedColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class ExampleUnitTest {

    @Test
    fun `all 800 patches have 8 valid playable pads and roundtrip serialization`() {
        val patches = FactoryPatchSeeder.generateAll800Patches()
        assertEquals(800, patches.size)
        assertEquals(1, patches.first().patchNumber)
        assertEquals(800, patches.last().patchNumber)

        val acousticPatch = patches.first()
        val closedHat = acousticPatch.pads.first { it.soundId == BuiltinSound.CLOSED_HAT.soundUriId }
        val openHat = acousticPatch.pads.first { it.soundId == BuiltinSound.OPEN_HAT.soundUriId }
        assertEquals(1, closedHat.muteGroup)
        assertEquals(1, openHat.muteGroup)

        patches.forEach { patch ->
            assertEquals("Patch ${patch.patchNumber} must have 8 pads", 8, patch.pads.size)
            patch.pads.forEachIndexed { idx, pad ->
                assertEquals(idx, pad.padIndex)
                assertNotNull("Unknown soundId ${pad.soundId}", BuiltinSound.fromSoundId(pad.soundId))
                assertTrue(pad.volume in 0f..1f)
                assertTrue(pad.pitchSemitones in -12..12)
                assertTrue(pad.pan in -1f..1f)
            }
            val encoded = PadJsonCodec.encode(patch.pads)
            val decoded = PadJsonCodec.decode(encoded)
            assertEquals(patch.pads, decoded)
        }
    }

    @Test
    fun `pad json codec preserves volume pitch pan ledColor retriggerCut and muteGroup`() {
        val pads = PadLedColor.entries.mapIndexed { idx, ledColor ->
            PadConfig(
                padIndex = idx,
                label = "PAD_${idx + 1}",
                soundId = if (idx % 2 == 0) "user:sample_$idx" else BuiltinSound.entries[idx].soundUriId,
                volume = (0.2f + idx * 0.1f).coerceIn(0f, 1f),
                pitchSemitones = idx - 4,
                pan = ((idx - 3.5f) / 4f).coerceIn(-1f, 1f),
                ledColor = ledColor,
                retriggerCut = idx % 2 == 0,
                muteGroup = idx % 4
            )
        }
        val decoded = PadJsonCodec.decode(PadJsonCodec.encode(pads))
        assertEquals(pads, decoded)
        assertTrue(decoded[0].retriggerCut)
        assertFalse(decoded[1].retriggerCut)
        assertEquals(PadLedColor.entries.toList(), decoded.map { it.ledColor })
    }

    @Test
    fun `drum synthesizer generates valid 44khz pcm wav files for all 44 sounds and metronome`() {
        val tempDir = Files.createTempDirectory("spd_synth_test_final").toFile()
        try {
            val filesMap = DrumSynthesizer.ensureBuiltinSoundsGenerated(tempDir)
            assertEquals(44, BuiltinSound.entries.size)
            assertEquals(44 + 2, filesMap.size)
            filesMap.values.forEach { file ->
                assertTrue("Missing ${file.name}", file.exists())
                assertTrue("Too small ${file.name}", file.length() > 44L)
                val bytes = file.readBytes()
                assertEquals("RIFF", bytes.copyOfRange(0, 4).toString(Charsets.US_ASCII))
                assertEquals("WAVE", bytes.copyOfRange(8, 12).toString(Charsets.US_ASCII))
                assertEquals("data", bytes.copyOfRange(36, 40).toString(Charsets.US_ASCII))
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
