package com.example.data

import com.example.model.BuiltinSound
import com.example.model.PadConfig
import com.example.model.PadLedColor
import com.example.model.Patch

object FactoryPatchSeeder {

    const val TOTAL_PATCHES = 800

    private data class KitTemplate(
        val name: String,
        val category: String,
        val sounds: List<BuiltinSound>,
        val pitches: List<Int> = List(8) { 0 },
        val pans: List<Float> = listOf(-0.25f, -0.1f, 0.1f, 0.25f, 0f, -0.15f, 0.15f, 0.3f)
    )

    private val signatureKits = listOf(
        KitTemplate(
            name = "STUDIO ACOUSTIC",
            category = "Acoustic",
            sounds = listOf(
                BuiltinSound.CRASH_CYMBAL, BuiltinSound.HIGH_TOM, BuiltinSound.MID_TOM, BuiltinSound.RIDE_CYMBAL,
                BuiltinSound.ACOUSTIC_KICK, BuiltinSound.ACOUSTIC_SNARE, BuiltinSound.CLOSED_HAT, BuiltinSound.OPEN_HAT
            )
        ),
        KitTemplate(
            name = "TABLA & DHOLAK",
            category = "Indian",
            sounds = listOf(
                BuiltinSound.GHUNGROO_SHAKER, BuiltinSound.TABLA_TIN, BuiltinSound.DHOLAK_TREBLE, BuiltinSound.TAMBOURINE,
                BuiltinSound.TABLA_GE, BuiltinSound.TABLA_KE, BuiltinSound.TABLA_NA, BuiltinSound.DHOLAK_BASS
            )
        ),
        KitTemplate(
            name = "BOLLYWOOD LIVE",
            category = "Indian",
            sounds = listOf(
                BuiltinSound.CRASH_CYMBAL, BuiltinSound.DHOLAK_TREBLE, BuiltinSound.TABLA_NA, BuiltinSound.GHUNGROO_SHAKER,
                BuiltinSound.ACOUSTIC_KICK, BuiltinSound.TIGHT_SNARE, BuiltinSound.DHOL_TA, BuiltinSound.DHOLAK_BASS
            )
        ),
        KitTemplate(
            name = "808 TRAP PRO",
            category = "Electronic",
            sounds = listOf(
                BuiltinSound.CLAP_808, BuiltinSound.COWBELL, BuiltinSound.LASER_ZAP, BuiltinSound.SYNTH_BASS,
                BuiltinSound.SUB_808_KICK, BuiltinSound.SNARE_808, BuiltinSound.CLOSED_HAT, BuiltinSound.OPEN_HAT
            )
        ),
        KitTemplate(
            name = "PUNJABI DHOL MIX",
            category = "Indian",
            sounds = listOf(
                BuiltinSound.TAMBOURINE, BuiltinSound.DHOLAK_TREBLE, BuiltinSound.HAND_CLAP, BuiltinSound.CRASH_CYMBAL,
                BuiltinSound.DANCE_KICK, BuiltinSound.DHOL_TA, BuiltinSound.DHOLAK_BASS, BuiltinSound.GHUNGROO_SHAKER
            )
        ),
        KitTemplate(
            name = "EDM FESTIVAL",
            category = "Electronic",
            sounds = listOf(
                BuiltinSound.CRASH_CYMBAL, BuiltinSound.HAND_CLAP, BuiltinSound.LASER_ZAP, BuiltinSound.SYNTH_BASS,
                BuiltinSound.DANCE_KICK, BuiltinSound.TIGHT_SNARE, BuiltinSound.CLOSED_HAT, BuiltinSound.OPEN_HAT
            )
        ),
        KitTemplate(
            name = "ROCK ARENA",
            category = "Acoustic",
            sounds = listOf(
                BuiltinSound.CRASH_CYMBAL, BuiltinSound.HIGH_TOM, BuiltinSound.LOW_TOM, BuiltinSound.RIDE_CYMBAL,
                BuiltinSound.ROCK_KICK, BuiltinSound.ACOUSTIC_SNARE, BuiltinSound.CLOSED_HAT, BuiltinSound.FLOOR_TOM
            )
        ),
        KitTemplate(
            name = "LATIN PERCUSSION",
            category = "World",
            sounds = listOf(
                BuiltinSound.TIMBALE, BuiltinSound.BONGO_HIGH, BuiltinSound.COWBELL, BuiltinSound.TAMBOURINE,
                BuiltinSound.CONGA_OPEN, BuiltinSound.CONGA_SLAP, BuiltinSound.WOODBLOCK, BuiltinSound.GHUNGROO_SHAKER
            )
        ),
        KitTemplate(
            name = "FUSION OCTAPAD",
            category = "Hybrid",
            sounds = listOf(
                BuiltinSound.SPLASH_CYMBAL, BuiltinSound.TABLA_TIN, BuiltinSound.CONGA_SLAP, BuiltinSound.RIDE_CYMBAL,
                BuiltinSound.ACOUSTIC_KICK, BuiltinSound.RIMSHOT, BuiltinSound.TABLA_NA, BuiltinSound.TABLA_GE
            )
        ),
        KitTemplate(
            name = "GARBA & FOLK",
            category = "Indian",
            sounds = listOf(
                BuiltinSound.TAMBOURINE, BuiltinSound.WOODBLOCK, BuiltinSound.HAND_CLAP, BuiltinSound.GHUNGROO_SHAKER,
                BuiltinSound.DHOLAK_BASS, BuiltinSound.DHOLAK_TREBLE, BuiltinSound.DHOL_TA, BuiltinSound.TABLA_KE
            )
        ),
        KitTemplate(
            name = "CLASSIC 808 KIT",
            category = "Electronic",
            sounds = listOf(
                BuiltinSound.CLAP_808, BuiltinSound.RIMSHOT, BuiltinSound.COWBELL, BuiltinSound.PEDAL_HAT,
                BuiltinSound.SUB_808_KICK, BuiltinSound.SNARE_808, BuiltinSound.CLOSED_HAT, BuiltinSound.OPEN_HAT
            )
        ),
        KitTemplate(
            name = "JAZZ & GROOVE",
            category = "Acoustic",
            sounds = listOf(
                BuiltinSound.SPLASH_CYMBAL, BuiltinSound.HIGH_TOM, BuiltinSound.FLOOR_TOM, BuiltinSound.RIDE_CYMBAL,
                BuiltinSound.ACOUSTIC_KICK, BuiltinSound.SIDE_STICK, BuiltinSound.ACOUSTIC_SNARE, BuiltinSound.PEDAL_HAT
            )
        ),
        KitTemplate(
            name = "HIP HOP BOOM",
            category = "Electronic",
            sounds = listOf(
                BuiltinSound.HAND_CLAP, BuiltinSound.RIMSHOT, BuiltinSound.SYNTH_BASS, BuiltinSound.CRASH_CYMBAL,
                BuiltinSound.SUB_808_KICK, BuiltinSound.TIGHT_SNARE, BuiltinSound.CLOSED_HAT, BuiltinSound.OPEN_HAT
            )
        ),
        KitTemplate(
            name = "KATHAK & TABLA",
            category = "Indian",
            sounds = listOf(
                BuiltinSound.GHUNGROO_SHAKER, BuiltinSound.TABLA_TIN, BuiltinSound.TABLA_NA, BuiltinSound.WOODBLOCK,
                BuiltinSound.TABLA_GE, BuiltinSound.TABLA_KE, BuiltinSound.TABLA_NA, BuiltinSound.TABLA_TIN
            ),
            pitches = listOf(0, 2, 0, -2, 0, 0, -2, 4)
        ),
        KitTemplate(
            name = "STAGE POWER KIT",
            category = "Acoustic",
            sounds = listOf(
                BuiltinSound.CRASH_CYMBAL, BuiltinSound.HIGH_TOM, BuiltinSound.MID_TOM, BuiltinSound.LOW_TOM,
                BuiltinSound.ROCK_KICK, BuiltinSound.TIGHT_SNARE, BuiltinSound.CLOSED_HAT, BuiltinSound.FLOOR_TOM
            )
        ),
        KitTemplate(
            name = "WORLD GROOVE",
            category = "World",
            sounds = listOf(
                BuiltinSound.TIMBALE, BuiltinSound.BONGO_HIGH, BuiltinSound.TAMBOURINE, BuiltinSound.SPLASH_CYMBAL,
                BuiltinSound.DHOLAK_BASS, BuiltinSound.CONGA_SLAP, BuiltinSound.CONGA_OPEN, BuiltinSound.WOODBLOCK
            )
        )
    )

    private val bankThemes = listOf(
        "Acoustic",
        "Indian",
        "Electronic",
        "World",
        "Hybrid",
        "Stage",
        "Studio",
        "User Bank"
    )

    fun createFactoryPatch(patchNumber: Int): Patch {
        val index = (patchNumber - 1).coerceIn(0, TOTAL_PATCHES - 1)
        val template = signatureKits[index % signatureKits.size]
        val bankIndex = index / 100
        val bankCategory = bankThemes[bankIndex.coerceIn(0, bankThemes.lastIndex)]

        val patchName = when {
            index < signatureKits.size -> template.name
            patchNumber <= 600 -> {
                val variantNum = (index / signatureKits.size) + 1
                val shortPrefix = template.name.take(12).trim()
                "$shortPrefix V$variantNum"
            }
            else -> "USER KIT ${patchNumber.toString().padStart(3, '0')}"
        }

        val pitchShift = when {
            index < signatureKits.size -> 0
            patchNumber <= 600 -> ((index % 5) - 2)
            else -> 0
        }

        val colorPaletteOffset = (index / 2) % PadLedColor.entries.size

        val pads = (0 until 8).map { padIdx ->
            val sound = template.sounds[padIdx]
            val basePitch = template.pitches[padIdx]
            val finalPitch = (basePitch + pitchShift).coerceIn(-12, 12)
            val ledColor = if (index < signatureKits.size) {
                sound.defaultLed
            } else {
                PadLedColor.entries[(sound.defaultLed.ordinal + colorPaletteOffset) % PadLedColor.entries.size]
            }
            val isHiHat = sound == BuiltinSound.CLOSED_HAT ||
                sound == BuiltinSound.OPEN_HAT ||
                sound == BuiltinSound.PEDAL_HAT
            PadConfig(
                padIndex = padIdx,
                label = sound.shortLabel,
                soundId = sound.soundUriId,
                volume = 0.88f,
                pitchSemitones = finalPitch,
                pan = template.pans[padIdx],
                ledColor = ledColor,
                muteGroup = if (isHiHat) 1 else 0
            )
        }

        return Patch(
            patchNumber = patchNumber,
            name = patchName,
            category = if (index < signatureKits.size) template.category else bankCategory,
            pads = pads,
            isModified = false,
            updatedAt = 0L
        )
    }

    fun generateAll800Patches(): List<Patch> {
        return (1..TOTAL_PATCHES).map { createFactoryPatch(it) }
    }
}
