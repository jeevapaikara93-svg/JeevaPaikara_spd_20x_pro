package com.example.model

import androidx.compose.ui.graphics.Color

enum class PadLedColor(
    val id: String,
    val label: String,
    val colorHex: Long,
    val glowHex: Long
) {
    AMBER("amber", "Amber", 0xFFFF8F00, 0xFFFFB300),
    RED("red", "Roland Red", 0xFFFF2E4C, 0xFFFF5252),
    CYAN("cyan", "Neon Cyan", 0xFF00E5FF, 0xFF40C4FF),
    BLUE("blue", "Electric Blue", 0xFF2979FF, 0xFF448AFF),
    GREEN("green", "Acid Green", 0xFF00E676, 0xFF69F0AE),
    MAGENTA("magenta", "Magenta", 0xFFFF2A85, 0xFFFF80AB),
    YELLOW("yellow", "Solar Yellow", 0xFFFFEA00, 0xFFFFFF00),
    VIOLET("violet", "Violet", 0xFFAA00FF, 0xFFE040FB);

    val color: Color get() = Color(colorHex)
    val glowColor: Color get() = Color(glowHex)

    companion object {
        fun fromId(id: String): PadLedColor = entries.firstOrNull { it.id == id } ?: AMBER
    }
}

enum class SoundCategory(val displayName: String) {
    KICK("Kick"),
    SNARE("Snare / Rim"),
    HIHAT_CYMBAL("Hats & Cymbal"),
    TOM("Toms"),
    ELECTRONIC("Clap & FX"),
    INDIAN_WORLD("Indian & World")
}

enum class BuiltinSound(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val category: SoundCategory,
    val defaultLed: PadLedColor
) {
    // Kicks
    ACOUSTIC_KICK("acoustic_kick", "Acoustic Kick", "ACOUSTIC K", SoundCategory.KICK, PadLedColor.RED),
    SUB_808_KICK("sub_808_kick", "808 Sub Kick", "808 KICK", SoundCategory.KICK, PadLedColor.AMBER),
    ROCK_KICK("rock_kick", "Rock Punch Kick", "ROCK KICK", SoundCategory.KICK, PadLedColor.RED),
    DANCE_KICK("dance_kick", "EDM Dance Kick", "EDM KICK", SoundCategory.KICK, PadLedColor.MAGENTA),
    BASS_DROP("bass_drop", "Sub Bass Drop", "SUB DROP", SoundCategory.KICK, PadLedColor.VIOLET),

    // Snares & Rims
    ACOUSTIC_SNARE("acoustic_snare", "Acoustic Snare", "ACOUSTIC S", SoundCategory.SNARE, PadLedColor.CYAN),
    TIGHT_SNARE("tight_snare", "Tight Crack Snare", "TIGHT SNR", SoundCategory.SNARE, PadLedColor.BLUE),
    SNARE_808("snare_808", "808 Analog Snare", "808 SNARE", SoundCategory.SNARE, PadLedColor.CYAN),
    RIMSHOT("rimshot", "Sharp Rimshot", "RIMSHOT", SoundCategory.SNARE, PadLedColor.YELLOW),
    SIDE_STICK("side_stick", "Cross Stick", "SIDE STK", SoundCategory.SNARE, PadLedColor.AMBER),

    // Hats & Cymbals
    CLOSED_HAT("closed_hat", "Closed Hi-Hat", "CLSD HAT", SoundCategory.HIHAT_CYMBAL, PadLedColor.YELLOW),
    OPEN_HAT("open_hat", "Open Hi-Hat", "OPEN HAT", SoundCategory.HIHAT_CYMBAL, PadLedColor.YELLOW),
    PEDAL_HAT("pedal_hat", "Pedal Hi-Hat", "PEDAL HAT", SoundCategory.HIHAT_CYMBAL, PadLedColor.GREEN),
    CRASH_CYMBAL("crash_cymbal", "Crash Cymbal", "CRASH", SoundCategory.HIHAT_CYMBAL, PadLedColor.AMBER),
    RIDE_CYMBAL("ride_cymbal", "Ride Bell Cymbal", "RIDE BELL", SoundCategory.HIHAT_CYMBAL, PadLedColor.CYAN),
    SPLASH_CYMBAL("splash_cymbal", "Splash Cymbal", "SPLASH", SoundCategory.HIHAT_CYMBAL, PadLedColor.GREEN),
    CHINA_CYMBAL("china_cymbal", "China Trash Cymbal", "CHINA CYM", SoundCategory.HIHAT_CYMBAL, PadLedColor.RED),

    // Toms
    HIGH_TOM("high_tom", "High Rack Tom", "HI TOM", SoundCategory.TOM, PadLedColor.BLUE),
    MID_TOM("mid_tom", "Mid Rack Tom", "MID TOM", SoundCategory.TOM, PadLedColor.BLUE),
    LOW_TOM("low_tom", "Low Tom", "LOW TOM", SoundCategory.TOM, PadLedColor.VIOLET),
    FLOOR_TOM("floor_tom", "Deep Floor Tom", "FLR TOM", SoundCategory.TOM, PadLedColor.VIOLET),

    // Electronic & Claps
    HAND_CLAP("hand_clap", "Studio Hand Clap", "HAND CLAP", SoundCategory.ELECTRONIC, PadLedColor.MAGENTA),
    CLAP_808("clap_808", "808 Crisp Clap", "808 CLAP", SoundCategory.ELECTRONIC, PadLedColor.MAGENTA),
    COWBELL("cowbell", "808 Cowbell", "COWBELL", SoundCategory.ELECTRONIC, PadLedColor.YELLOW),
    LASER_ZAP("laser_zap", "Synth Laser Zap", "SYNTH ZAP", SoundCategory.ELECTRONIC, PadLedColor.CYAN),
    SYNTH_BASS("synth_bass", "FM Synth Stab", "FM STAB", SoundCategory.ELECTRONIC, PadLedColor.VIOLET),
    AGOGO_HIGH("agogo_high", "Agogo Bell", "AGOGO", SoundCategory.ELECTRONIC, PadLedColor.GREEN),

    // Indian & World Percussion
    TABLA_NA("tabla_na", "Tabla Na (Ta)", "TABLA NA", SoundCategory.INDIAN_WORLD, PadLedColor.AMBER),
    TABLA_TIN("tabla_tin", "Tabla Tin (Tun)", "TABLA TIN", SoundCategory.INDIAN_WORLD, PadLedColor.AMBER),
    TABLA_TIT("tabla_tit", "Tabla Tit (Ti)", "TABLA TIT", SoundCategory.INDIAN_WORLD, PadLedColor.CYAN),
    TABLA_GE("tabla_ge", "Tabla Bayan Ge", "TABLA GE", SoundCategory.INDIAN_WORLD, PadLedColor.RED),
    TABLA_KE("tabla_ke", "Tabla Bayan Ke", "TABLA KE", SoundCategory.INDIAN_WORLD, PadLedColor.YELLOW),
    DHOLAK_TREBLE("dholak_treble", "Dholak Chatki", "DHOLAK HI", SoundCategory.INDIAN_WORLD, PadLedColor.GREEN),
    DHOLAK_BASS("dholak_bass", "Dholak Dagga Bass", "DHOLAK LO", SoundCategory.INDIAN_WORLD, PadLedColor.RED),
    DHOL_TA("dhol_ta", "Punjabi Dhol Ta", "DHOL TA", SoundCategory.INDIAN_WORLD, PadLedColor.AMBER),
    MANJIRA_BELL("manjira_bell", "Manjira Brass Bell", "MANJIRA", SoundCategory.INDIAN_WORLD, PadLedColor.YELLOW),
    CONGA_SLAP("conga_slap", "Conga High Slap", "CONGA SLP", SoundCategory.INDIAN_WORLD, PadLedColor.CYAN),
    CONGA_OPEN("conga_open", "Conga Open Tone", "CONGA OPN", SoundCategory.INDIAN_WORLD, PadLedColor.BLUE),
    BONGO_HIGH("bongo_high", "Bongo High Pop", "BONGO HI", SoundCategory.INDIAN_WORLD, PadLedColor.GREEN),
    TIMBALE("timbale", "Latin Timbale", "TIMBALE", SoundCategory.INDIAN_WORLD, PadLedColor.YELLOW),
    GHUNGROO_SHAKER("ghungroo_shaker", "Ghungroo / Shaker", "GHUNGROO", SoundCategory.INDIAN_WORLD, PadLedColor.CYAN),
    CABASA("cabasa", "Studio Cabasa", "CABASA", SoundCategory.INDIAN_WORLD, PadLedColor.BLUE),
    TAMBOURINE("tambourine", "Live Tambourine", "TAMBOURN", SoundCategory.INDIAN_WORLD, PadLedColor.YELLOW),
    WOODBLOCK("woodblock", "Woodblock Clave", "WOODBLCK", SoundCategory.INDIAN_WORLD, PadLedColor.GREEN);

    val soundUriId: String get() = "builtin:$id"

    companion object {
        const val PREFIX_BUILTIN = "builtin:"
        const val PREFIX_USER = "user:"

        fun fromSoundId(soundId: String): BuiltinSound? {
            if (!soundId.startsWith(PREFIX_BUILTIN)) return null
            val raw = soundId.removePrefix(PREFIX_BUILTIN)
            return entries.firstOrNull { it.id == raw }
        }
    }
}
