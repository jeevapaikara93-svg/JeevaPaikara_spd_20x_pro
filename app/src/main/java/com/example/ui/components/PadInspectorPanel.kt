package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BuiltinSound
import com.example.model.CustomSample
import com.example.model.PadConfig
import com.example.model.PadLedColor
import com.example.ui.theme.ChassisBlack
import com.example.ui.theme.ChassisBorder
import com.example.ui.theme.ChassisGunmetal
import com.example.ui.theme.ChassisPanel
import com.example.ui.theme.HardwareDisplayFontFamily
import com.example.ui.theme.LcdAmber
import com.example.ui.theme.LcdAmberBright
import com.example.ui.theme.LcdCyan
import com.example.ui.theme.LcdMonoFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun PadInspectorPanel(
    pad: PadConfig,
    selectedPadIndex: Int,
    customSamples: List<CustomSample>,
    hasCopiedPad: Boolean,
    onSelectPad: (Int) -> Unit,
    onUpdatePad: ((PadConfig) -> PadConfig) -> Unit,
    onOpenSoundPicker: () -> Unit,
    onImportAudioClick: () -> Unit,
    onCopyPad: () -> Unit,
    onPastePad: () -> Unit,
    onTestHit: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resolvedSoundName = BuiltinSound.fromSoundId(pad.soundId)?.displayName
        ?: if (pad.soundId.startsWith(BuiltinSound.PREFIX_USER)) {
            val id = pad.soundId.removePrefix(BuiltinSound.PREFIX_USER)
            customSamples.firstOrNull { it.id == id }?.displayName ?: "Custom Audio"
        } else {
            pad.soundId
        }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .background(ChassisGunmetal)
            .border(1.dp, ChassisBorder, RoundedCornerShape(12.dp))
            .padding(10.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(pad.ledColor.color)
                )
                Text(
                    text = "PAD ${selectedPadIndex + 1} INSPECTOR",
                    fontFamily = HardwareDisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = LcdAmberBright
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(32.dp)
                    .testTag("close_inspector_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close Pad Inspector",
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Quick Pad 1..8 selector row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (i in 0 until 8) {
                val selected = i == selectedPadIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp)
                        .testTag("inspector_pad_tab_${i + 1}")
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) LcdAmber else ChassisPanel)
                        .border(1.dp, if (selected) LcdAmberBright else ChassisBorder, RoundedCornerShape(6.dp))
                        .clickable { onSelectPad(i) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${i + 1}",
                        fontFamily = LcdMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) ChassisBlack else TextPrimary
                    )
                }
            }
        }

        // Sound Source & Import
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(ChassisPanel)
                .border(1.dp, ChassisBorder, RoundedCornerShape(8.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "SOUND SOURCE",
                fontFamily = HardwareDisplayFontFamily,
                fontSize = 10.sp,
                color = TextMuted
            )
            Text(
                text = resolvedSoundName,
                fontFamily = LcdMonoFontFamily,
                fontSize = 13.sp,
                color = LcdCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HardwareButton(
                    label = "SOUND LIB",
                    icon = Icons.Filled.AudioFile,
                    onClick = onOpenSoundPicker,
                    testTag = "choose_sound_button",
                    accentBorder = true,
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                )
                HardwareButton(
                    label = "WAV/MP3",
                    icon = Icons.Filled.FileOpen,
                    onClick = onImportAudioClick,
                    testTag = "inspector_import_button",
                    accentBorder = true,
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                )
            }
        }

        // Pad Label Input + Voice Mode (POLY / CUT)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = pad.label,
                onValueChange = { raw ->
                    onUpdatePad { it.copy(label = raw.take(11).uppercase()) }
                },
                label = {
                    Text("Pad Label", fontSize = 10.sp, color = TextSecondary)
                },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontFamily = LcdMonoFontFamily,
                    fontSize = 13.sp,
                    color = TextPrimary
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LcdAmber,
                    unfocusedBorderColor = ChassisBorder,
                    focusedContainerColor = ChassisBlack,
                    unfocusedContainerColor = ChassisBlack
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("pad_label_input")
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "VOICE",
                    fontFamily = HardwareDisplayFontFamily,
                    fontSize = 9.sp,
                    color = TextMuted
                )
                HardwareButton(
                    label = if (pad.retriggerCut) "CUT" else "POLY",
                    onClick = { onUpdatePad { it.copy(retriggerCut = !it.retriggerCut) } },
                    testTag = "pad_voice_mode_button",
                    isLit = pad.retriggerCut,
                    ledColor = LcdCyan,
                    modifier = Modifier
                        .width(66.dp)
                        .height(38.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                )
            }
        }

        // Volume Slider
        ParameterSliderRow(
            title = "VOLUME",
            valueText = "${(pad.volume * 100).roundToInt()}%",
            value = pad.volume,
            valueRange = 0f..1f,
            accentColor = pad.ledColor.color,
            testTag = "pad_volume_slider",
            onValueChange = { v -> onUpdatePad { it.copy(volume = v) } }
        )

        // Pitch Slider (-12..+12 semitones) + fine -/+ buttons
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PITCH",
                    fontFamily = HardwareDisplayFontFamily,
                    fontSize = 10.sp,
                    color = TextSecondary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HardwareButton(
                        label = "-",
                        onClick = { onUpdatePad { it.copy(pitchSemitones = (it.pitchSemitones - 1).coerceIn(-12, 12)) } },
                        testTag = "pad_pitch_down_button",
                        modifier = Modifier.size(width = 28.dp, height = 24.dp),
                        contentPadding = PaddingValues(0.dp)
                    )
                    val pStr = if (pad.pitchSemitones > 0) "+${pad.pitchSemitones} st" else "${pad.pitchSemitones} st"
                    Text(
                        text = pStr,
                        fontFamily = LcdMonoFontFamily,
                        fontSize = 12.sp,
                        color = LcdAmber,
                        modifier = Modifier
                            .clickable { onUpdatePad { it.copy(pitchSemitones = 0) } }
                            .padding(horizontal = 4.dp)
                    )
                    HardwareButton(
                        label = "+",
                        onClick = { onUpdatePad { it.copy(pitchSemitones = (it.pitchSemitones + 1).coerceIn(-12, 12)) } },
                        testTag = "pad_pitch_up_button",
                        modifier = Modifier.size(width = 28.dp, height = 24.dp),
                        contentPadding = PaddingValues(0.dp)
                    )
                }
            }
            HardwareFader(
                value = pad.pitchSemitones.toFloat(),
                onValueChange = { v -> onUpdatePad { it.copy(pitchSemitones = v.roundToInt().coerceIn(-12, 12)) } },
                valueRange = -12f..12f,
                accentColor = LcdAmberBright,
                centeredOrigin = true,
                testTag = "pad_pitch_slider",
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Stereo Pan Slider (-1..+1 -> L50..C..R50)
        val panLabel = when {
            pad.pan < -0.04f -> "L${(-pad.pan * 50).roundToInt()}"
            pad.pan > 0.04f -> "R${(pad.pan * 50).roundToInt()}"
            else -> "CENTER"
        }
        ParameterSliderRow(
            title = "STEREO PAN",
            valueText = panLabel,
            value = pad.pan,
            valueRange = -1f..1f,
            accentColor = LcdCyan,
            centeredOrigin = true,
            testTag = "pad_pan_slider",
            onValueChange = { v ->
                val snapped = if (kotlin.math.abs(v) < 0.06f) 0f else v
                onUpdatePad { it.copy(pan = snapped) }
            },
            onValueLabelClick = { onUpdatePad { it.copy(pan = 0f) } }
        )

        // LED Color Swatches
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = "PAD LED COLOR",
                fontFamily = HardwareDisplayFontFamily,
                fontSize = 10.sp,
                color = TextSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PadLedColor.entries.forEach { ledOption ->
                    val selected = pad.ledColor == ledOption
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp)
                            .testTag("led_color_${ledOption.id}")
                            .clip(RoundedCornerShape(6.dp))
                            .background(ledOption.color)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) Color.White else Color.Black.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(6.dp)
                            )
                            .clickable { onUpdatePad { it.copy(ledColor = ledOption) } }
                    )
                }
            }
        }

        // Mute / Choke Group selector (OFF, G1, G2, G3)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "MUTE GROUP",
                fontFamily = HardwareDisplayFontFamily,
                fontSize = 10.sp,
                color = TextSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (grp in 0..3) {
                    val active = pad.muteGroup == grp
                    Box(
                        modifier = Modifier
                            .testTag("mute_group_$grp")
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (active) LcdCyan.copy(alpha = 0.22f) else ChassisPanel)
                            .border(
                                width = 1.dp,
                                color = if (active) LcdCyan else ChassisBorder,
                                shape = RoundedCornerShape(5.dp)
                            )
                            .clickable { onUpdatePad { it.copy(muteGroup = grp) } }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (grp == 0) "OFF" else "G$grp",
                            fontFamily = LcdMonoFontFamily,
                            fontSize = 10.sp,
                            color = if (active) LcdCyan else TextSecondary
                        )
                    }
                }
            }
        }

        // Copy / Paste Pad Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HardwareButton(
                label = "COPY PAD",
                icon = Icons.Filled.ContentCopy,
                onClick = onCopyPad,
                testTag = "copy_pad_button",
                accentBorder = true,
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp),
                contentPadding = PaddingValues(horizontal = 6.dp)
            )
            HardwareButton(
                label = "PASTE",
                icon = Icons.Filled.ContentPaste,
                onClick = { if (hasCopiedPad) onPastePad() },
                testTag = "paste_pad_button",
                isLit = hasCopiedPad,
                ledColor = LcdCyan,
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp),
                contentPadding = PaddingValues(horizontal = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Test Hit + Done
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HardwareButton(
                label = "TEST HIT",
                icon = Icons.Filled.PlayArrow,
                onClick = onTestHit,
                testTag = "test_hit_button",
                isLit = true,
                ledColor = pad.ledColor.color,
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp),
                contentPadding = PaddingValues(horizontal = 8.dp)
            )
            HardwareButton(
                label = "DONE",
                onClick = onClose,
                testTag = "inspector_done_button",
                accentBorder = true,
                modifier = Modifier
                    .width(74.dp)
                    .height(38.dp)
            )
        }
    }
}

@Composable
private fun ParameterSliderRow(
    title: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accentColor: Color,
    testTag: String,
    onValueChange: (Float) -> Unit,
    centeredOrigin: Boolean = false,
    onValueLabelClick: (() -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontFamily = HardwareDisplayFontFamily,
                fontSize = 10.sp,
                color = TextSecondary
            )
            Text(
                text = valueText,
                fontFamily = LcdMonoFontFamily,
                fontSize = 12.sp,
                color = accentColor,
                modifier = if (onValueLabelClick != null) {
                    Modifier
                        .clickable { onValueLabelClick() }
                        .padding(horizontal = 4.dp)
                } else {
                    Modifier
                }
            )
        }
        HardwareFader(
            value = value,
            valueRange = valueRange,
            onValueChange = onValueChange,
            accentColor = accentColor,
            centeredOrigin = centeredOrigin,
            testTag = testTag,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
