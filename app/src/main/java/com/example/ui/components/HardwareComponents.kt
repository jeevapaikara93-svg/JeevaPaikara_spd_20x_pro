package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BuiltinSound
import com.example.model.PadConfig
import com.example.model.Patch
import com.example.ui.theme.ActiveGreen
import com.example.ui.theme.ChassisBlack
import com.example.ui.theme.ChassisBorder
import com.example.ui.theme.ChassisHighlight
import com.example.ui.theme.ChassisPanel
import com.example.ui.theme.HardwareDisplayFontFamily
import com.example.ui.theme.LcdAmber
import com.example.ui.theme.LcdAmberBright
import com.example.ui.theme.LcdCyan
import com.example.ui.theme.LcdDimText
import com.example.ui.theme.LcdMonoFontFamily
import com.example.ui.theme.LcdScreenBg
import com.example.ui.theme.LcdScreenInnerGlow
import com.example.ui.theme.PadBaseDark
import com.example.ui.theme.PadBaseRaised
import com.example.ui.theme.PadBevelStroke
import com.example.ui.theme.RolandRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun HardwareButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String,
    icon: ImageVector? = null,
    isLit: Boolean = false,
    ledColor: Color = LcdAmber,
    accentBorder: Boolean = false,
    fontSize: TextUnit = 11.sp,
    repeatOnHold: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
) {
    val shape = RoundedCornerShape(7.dp)
    val borderColor = when {
        isLit -> ledColor.copy(alpha = 0.85f)
        accentBorder -> ChassisHighlight
        else -> ChassisBorder
    }
    val bgBrush = Brush.verticalGradient(
        colors = if (isLit) {
            listOf(ledColor.copy(alpha = 0.24f), ChassisPanel)
        } else {
            listOf(Color(0xFF262C3A), Color(0xFF181C25))
        }
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val currentOnClick by rememberUpdatedState(onClick)

    if (repeatOnHold) {
        LaunchedEffect(isPressed) {
            if (isPressed) {
                delay(380L)
                while (true) {
                    currentOnClick()
                    delay(95L)
                }
            }
        }
    }

    Box(
        modifier = modifier
            .testTag(testTag)
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderColor, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = ledColor),
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isLit || icon == null) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (isLit) ledColor else Color(0xFF394152))
                )
            }
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label.ifEmpty { testTag },
                    tint = if (isLit) ledColor else TextPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
            if (label.isNotEmpty()) {
                Text(
                    text = label,
                    color = if (isLit) ledColor else TextPrimary,
                    fontFamily = HardwareDisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = fontSize,
                    letterSpacing = 0.4.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Custom machined hardware slider/fader with zero Material-3 thumb clipping.
 */
@Composable
fun HardwareFader(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    accentColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    centeredOrigin: Boolean = false
) {
    val currentOnChange by rememberUpdatedState(onValueChange)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-5f)
    val normalized = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .testTag(testTag)
            .height(32.dp)
            .pointerInput(valueRange) {
                detectTapGestures { offset ->
                    val usableWidth = (size.width - 16.dp.toPx()).coerceAtLeast(1f)
                    val ratio = ((offset.x - 8.dp.toPx()) / usableWidth).coerceIn(0f, 1f)
                    currentOnChange(valueRange.start + ratio * span)
                }
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val usableWidth = (size.width - 16.dp.toPx()).coerceAtLeast(1f)
                        val ratio = ((offset.x - 8.dp.toPx()) / usableWidth).coerceIn(0f, 1f)
                        currentOnChange(valueRange.start + ratio * span)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val usableWidth = (size.width - 16.dp.toPx()).coerceAtLeast(1f)
                        val ratio = ((change.position.x - 8.dp.toPx()) / usableWidth).coerceIn(0f, 1f)
                        currentOnChange(valueRange.start + ratio * span)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val padX = 8.dp.toPx()
            val trackWidth = (size.width - padX * 2f).coerceAtLeast(1f)
            val trackHeight = 6.dp.toPx()
            val centerY = size.height / 2f
            val topY = centerY - trackHeight / 2f

            // Recessed fader channel
            drawRoundRect(
                color = ChassisBlack,
                topLeft = Offset(padX, topY),
                size = Size(trackWidth, trackHeight),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            drawRoundRect(
                color = ChassisBorder,
                topLeft = Offset(padX, topY),
                size = Size(trackWidth, trackHeight),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )

            // Active fill
            val thumbX = padX + trackWidth * normalized
            if (centeredOrigin) {
                val midX = padX + trackWidth * 0.5f
                val fillLeft = minOf(midX, thumbX)
                val fillW = kotlin.math.abs(thumbX - midX)
                if (fillW > 1f) {
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(fillLeft, topY),
                        size = Size(fillW, trackHeight),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                }
            } else {
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(padX, topY),
                    size = Size((thumbX - padX).coerceAtLeast(0f), trackHeight),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
            }

            // Machined fader cap
            val capWidth = 14.dp.toPx()
            val capHeight = 18.dp.toPx()
            val capLeft = thumbX - capWidth / 2f
            val capTop = centerY - capHeight / 2f
            drawRoundRect(
                color = Color(0xFF2F3748),
                topLeft = Offset(capLeft, capTop),
                size = Size(capWidth, capHeight),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(capLeft, capTop),
                size = Size(capWidth, capHeight),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                style = Stroke(width = 1.2.dp.toPx())
            )
            // Center notch line on fader cap
            drawLine(
                color = Color.White.copy(alpha = 0.9f),
                start = Offset(thumbX, capTop + 3.dp.toPx()),
                end = Offset(thumbX, capTop + capHeight - 3.dp.toPx()),
                strokeWidth = 1.5.dp.toPx()
            )
        }
    }
}

@Composable
fun SpdLcdDisplay(
    patch: Patch,
    selectedPadIndex: Int,
    hasUnsavedEdits: Boolean,
    isEditMode: Boolean,
    isInitializing: Boolean,
    signalPulseTick: Int,
    bpm: Int,
    metronomeEnabled: Boolean,
    metronomeBeat: Int,
    masterVolume: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activePad = patch.pads.getOrNull(selectedPadIndex)
    val formattedPatchNumber = patch.patchNumber.toString().padStart(3, '0')
    val volPct = (masterVolume * 100).roundToInt()

    val signalAnim = remember { Animatable(0f) }
    LaunchedEffect(signalPulseTick) {
        if (signalPulseTick > 0) {
            signalAnim.snapTo(1f)
            signalAnim.animateTo(0f, tween(durationMillis = 160))
        }
    }

    Surface(
        modifier = modifier
            .testTag("lcd_display")
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = LcdScreenBg,
        border = BorderStroke(1.5.dp, Color(0xFF283A47))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(LcdScreenBg, LcdScreenInnerGlow, LcdScreenBg)
                    )
                )
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top LCD status row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        // Signal Activity LED
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (signalAnim.value > 0.1f) {
                                        ActiveGreen.copy(alpha = 0.4f + 0.6f * signalAnim.value)
                                    } else {
                                        Color(0xFF1F3440)
                                    }
                                )
                        )
                        Text(
                            text = if (isInitializing) "LOADING..." else patch.category.uppercase(),
                            fontFamily = LcdMonoFontFamily,
                            fontSize = 10.sp,
                            color = LcdCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (hasUnsavedEdits) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(RolandRed.copy(alpha = 0.25f))
                                    .border(0.8.dp, RolandRed, RoundedCornerShape(3.dp))
                                    .padding(horizontal = 4.dp, vertical = 0.5.dp)
                            ) {
                                Text(
                                    text = "MOD",
                                    fontFamily = LcdMonoFontFamily,
                                    fontSize = 9.sp,
                                    color = RolandRed
                                )
                            }
                        }
                        if (isEditMode) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(LcdAmber.copy(alpha = 0.22f))
                                    .padding(horizontal = 4.dp, vertical = 0.5.dp)
                            ) {
                                Text(
                                    text = "EDIT",
                                    fontFamily = LcdMonoFontFamily,
                                    fontSize = 9.sp,
                                    color = LcdAmberBright
                                )
                            }
                        }
                    }

                    // 4-Beat Metronome LEDs + BPM
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        for (b in 0..3) {
                            val lit = metronomeEnabled && metronomeBeat == b
                            val dotColor = when {
                                lit && b == 0 -> RolandRed
                                lit -> LcdCyan
                                else -> Color(0xFF1F3440)
                            }
                            Box(
                                modifier = Modifier
                                    .size(if (b == 0) 6.dp else 5.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                        }
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "$bpm",
                            fontFamily = LcdMonoFontFamily,
                            fontSize = 10.sp,
                            color = if (metronomeEnabled) LcdCyan else LcdDimText
                        )
                    }
                }

                // Main LCD Patch Number & Name Readout
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formattedPatchNumber,
                        fontFamily = LcdMonoFontFamily,
                        fontSize = 25.sp,
                        color = LcdAmberBright,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = patch.name,
                        fontFamily = LcdMonoFontFamily,
                        fontSize = 18.sp,
                        color = LcdAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Bottom LCD telemetry row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val padInfo = if (isEditMode && activePad != null) {
                        val pitchStr = if (activePad.pitchSemitones >= 0) "+${activePad.pitchSemitones}" else "${activePad.pitchSemitones}"
                        "P${selectedPadIndex + 1}:${activePad.label} ($pitchStr)"
                    } else if (activePad != null) {
                        "PAD${selectedPadIndex + 1}:${activePad.label}"
                    } else {
                        "TAP FOR 800 PATCHES"
                    }
                    Text(
                        text = padInfo,
                        fontFamily = LcdMonoFontFamily,
                        fontSize = 10.sp,
                        color = LcdCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "V$volPct%",
                        fontFamily = LcdMonoFontFamily,
                        fontSize = 10.sp,
                        color = LcdAmber
                    )
                }
            }
        }
    }
}

@Composable
fun DrumPadTile(
    pad: PadConfig,
    hitTick: Int,
    isSelectedForEdit: Boolean,
    isEditMode: Boolean,
    onTrigger: () -> Unit,
    modifier: Modifier = Modifier
) {
    val flashAnim = remember { Animatable(0f) }
    val currentOnTrigger by rememberUpdatedState(onTrigger)

    LaunchedEffect(hitTick) {
        if (hitTick > 0) {
            flashAnim.snapTo(1f)
            flashAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 220)
            )
        }
    }

    val flash = flashAnim.value
    val led = pad.ledColor.color
    val glow = pad.ledColor.glowColor
    val scale = 1f - (0.032f * flash)
    val isUserSample = pad.soundId.startsWith(BuiltinSound.PREFIX_USER)

    Box(
        modifier = modifier
            .testTag("drum_pad_${pad.padIndex + 1}")
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .drawBehind {
                val ringRadius = size.minDimension * 0.31f
                drawCircle(
                    color = led.copy(alpha = 0.06f + 0.16f * flash),
                    radius = ringRadius,
                    center = Offset(size.width / 2f, size.height / 2f),
                    style = Stroke(width = 1.2.dp.toPx())
                )
                if (flash > 0.01f) {
                    drawRoundRect(
                        color = glow.copy(alpha = 0.45f * flash),
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                        style = Stroke(width = 6.dp.toPx())
                    )
                }
                if (isEditMode && isSelectedForEdit) {
                    drawRoundRect(
                        color = LcdAmberBright.copy(alpha = 0.92f),
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                }
            }
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        if (flash > 0.05f) led.copy(alpha = 0.32f * flash + 0.04f) else PadBaseRaised,
                        PadBaseDark
                    ),
                    radius = 360f
                )
            )
            .border(
                width = if (flash > 0.05f) 2.dp else 1.2.dp,
                color = if (flash > 0.05f) glow.copy(alpha = 0.45f + 0.55f * flash) else PadBevelStroke,
                shape = RoundedCornerShape(12.dp)
            )
            .pointerInput(pad.padIndex) {
                awaitPointerEventScope {
                    val activePointers = mutableSetOf<Long>()
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { change ->
                            if (change.pressed) {
                                if (event.type == PointerEventType.Press && activePointers.add(change.id.value)) {
                                    currentOnTrigger()
                                }
                            } else {
                                activePointers.remove(change.id.value)
                            }
                        }
                    }
                }
            }
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top hardware LED strip + Pad Number + Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (flash > 0.1f) glow else led.copy(alpha = 0.78f))
                    )
                    Text(
                        text = "PAD ${pad.padIndex + 1}",
                        fontFamily = HardwareDisplayFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (flash > 0.2f) TextPrimary else TextSecondary
                    )
                    if (isUserSample) {
                        Text(
                            text = "USR",
                            fontFamily = LcdMonoFontFamily,
                            fontSize = 8.sp,
                            color = LcdCyan
                        )
                    }
                    if (pad.retriggerCut) {
                        Text(
                            text = "CUT",
                            fontFamily = LcdMonoFontFamily,
                            fontSize = 8.sp,
                            color = LcdAmber
                        )
                    }
                    if (pad.muteGroup > 0) {
                        Text(
                            text = "M${pad.muteGroup}",
                            fontFamily = LcdMonoFontFamily,
                            fontSize = 8.sp,
                            color = led
                        )
                    }
                }

                // Illuminated LED light bar across top-right
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            if (flash > 0.08f) glow else led.copy(alpha = 0.65f)
                        )
                )
            }

            // Center Sound Label
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = pad.label,
                    fontFamily = HardwareDisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 0.8.sp,
                    color = if (flash > 0.15f) Color.White else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val pitchLabel = if (pad.pitchSemitones == 0) "" else if (pad.pitchSemitones > 0) "P+${pad.pitchSemitones}" else "P${pad.pitchSemitones}"
                val panLabel = when {
                    pad.pan < -0.05f -> "L${(-pad.pan * 50).roundToInt()}"
                    pad.pan > 0.05f -> "R${(pad.pan * 50).roundToInt()}"
                    else -> ""
                }
                val meta = listOf(pitchLabel, panLabel).filter { it.isNotEmpty() }.joinToString(" · ")
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        fontFamily = LcdMonoFontFamily,
                        fontSize = 10.sp,
                        color = led.copy(alpha = 0.92f),
                        maxLines = 1
                    )
                }
            }

            // Bottom subtle rubberized volume meter bar + corner screw accents
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF394152))
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(ChassisBlack)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(pad.volume.coerceIn(0.05f, 1f))
                            .background(led.copy(alpha = 0.55f + 0.45f * flash))
                    )
                }
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF394152))
                )
            }
        }
    }
}
