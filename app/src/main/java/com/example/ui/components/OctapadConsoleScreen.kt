package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.OctapadUiState
import com.example.ui.OctapadViewModel
import com.example.ui.theme.ActiveGreen
import com.example.ui.theme.ChassisBlack
import com.example.ui.theme.ChassisBorder
import com.example.ui.theme.ChassisGunmetal
import com.example.ui.theme.ChassisHighlight
import com.example.ui.theme.ChassisPanel
import com.example.ui.theme.HardwareDisplayFontFamily
import com.example.ui.theme.LcdAmber
import com.example.ui.theme.LcdAmberBright
import com.example.ui.theme.LcdCyan
import com.example.ui.theme.LcdMonoFontFamily
import com.example.ui.theme.RolandRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun OctapadConsoleScreen(
    uiState: OctapadUiState,
    viewModel: OctapadViewModel
) {
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val autoAssign = uiState.isEditMode || uiState.showSoundPicker
            viewModel.importAudioFile(uri, autoAssignActivePad = autoAssign)
        }
    }

    val launchAudioPicker = {
        audioPickerLauncher.launch(
            arrayOf("audio/wav", "audio/x-wav", "audio/mpeg", "audio/mp3", "audio/*")
        )
    }

    LaunchedEffect(uiState.statusMessage) {
        if (uiState.statusMessage != null) {
            delay(2400L)
            viewModel.clearStatusMessage()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF191D26), ChassisBlack, Color(0xFF0A0C10))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Hardware Control Deck (responsive across compact phone landscape & tablets)
            TopControlDeck(
                uiState = uiState,
                onPatchPrev = { viewModel.stepPatch(-1) },
                onPatchNext = { viewModel.stepPatch(1) },
                onOpenPatches = { viewModel.setShowPatchBrowser(true) },
                onToggleEdit = { viewModel.toggleEditMode() },
                onOpenSave = { viewModel.setShowSaveDialog(true) },
                onImportAudio = launchAudioPicker,
                onStopAll = { viewModel.stopAllSounds() },
                onToggleMetronome = { viewModel.toggleMetronome() },
                onBpmStep = { viewModel.adjustBpm(it) },
                onOpenBpmDialog = { viewModel.setShowBpmDialog(true) },
                onTapTempo = { viewModel.tapTempo() },
                onMasterVolumeChange = { viewModel.setMasterVolume(it) }
            )

            // Main Body: 4x2 Drum Pad Matrix + Optional Slide-In Pad Inspector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Recessed Pad Tray (8 Pads in 4x2 layout)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF090B0F))
                        .border(1.5.dp, ChassisBorder, RoundedCornerShape(14.dp))
                        .padding(8.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Top Row: Pads 1, 2, 3, 4
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (i in 0..3) {
                                val pad = uiState.currentPatch.pads[i]
                                DrumPadTile(
                                    pad = pad,
                                    hitTick = uiState.padHitTicks[i],
                                    isSelectedForEdit = uiState.selectedPadIndex == i,
                                    isEditMode = uiState.isEditMode,
                                    onTrigger = { viewModel.onPadTriggered(i) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                        // Bottom Row: Pads 5, 6, 7, 8
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (i in 4..7) {
                                val pad = uiState.currentPatch.pads[i]
                                DrumPadTile(
                                    pad = pad,
                                    hitTick = uiState.padHitTicks[i],
                                    isSelectedForEdit = uiState.selectedPadIndex == i,
                                    isEditMode = uiState.isEditMode,
                                    onTrigger = { viewModel.onPadTriggered(i) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }

                // Right-side Pad Inspector Panel (slides open in Edit Mode)
                AnimatedVisibility(
                    visible = uiState.isEditMode,
                    enter = expandHorizontally() + fadeIn(),
                    exit = shrinkHorizontally() + fadeOut()
                ) {
                    val activePad = uiState.currentPatch.pads[uiState.selectedPadIndex]
                    PadInspectorPanel(
                        pad = activePad,
                        selectedPadIndex = uiState.selectedPadIndex,
                        customSamples = uiState.customSamples,
                        hasCopiedPad = uiState.copiedPadConfig != null,
                        onSelectPad = { viewModel.selectPadForEdit(it) },
                        onUpdatePad = { transform -> viewModel.updateActivePad(transform) },
                        onOpenSoundPicker = { viewModel.setShowSoundPicker(true) },
                        onImportAudioClick = launchAudioPicker,
                        onCopyPad = { viewModel.copyActivePad() },
                        onPastePad = { viewModel.pasteToActivePad() },
                        onTestHit = { viewModel.onPadTriggered(uiState.selectedPadIndex) },
                        onClose = { viewModel.closeEditMode() },
                        modifier = Modifier.width(284.dp)
                    )
                }
            }
        }

        // Floating Hardware Toast Notification
        AnimatedVisibility(
            visible = uiState.statusMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(ChassisPanel.copy(alpha = 0.96f))
                    .border(1.dp, LcdCyan.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp, vertical = 7.dp)
            ) {
                Text(
                    text = uiState.statusMessage.orEmpty(),
                    fontFamily = LcdMonoFontFamily,
                    fontSize = 12.sp,
                    color = LcdCyan
                )
            }
        }
    }

    // Modal Dialogs
    if (uiState.showPatchBrowser) {
        PatchBrowserDialog(
            patches = uiState.patchSummaries,
            currentPatchNumber = uiState.currentPatch.patchNumber,
            onSelectPatch = { viewModel.loadPatch(it) },
            onDismiss = { viewModel.setShowPatchBrowser(false) }
        )
    }

    if (uiState.showSoundPicker) {
        val activePad = uiState.currentPatch.pads[uiState.selectedPadIndex]
        SoundPickerDialog(
            activePadIndex = uiState.selectedPadIndex,
            currentSoundId = activePad.soundId,
            customSamples = uiState.customSamples,
            onPreviewSound = { viewModel.previewSound(it) },
            onAssignSound = { id, label, led -> viewModel.assignSoundToActivePad(id, label, led) },
            onImportAudioClick = launchAudioPicker,
            onDeleteCustomSample = { viewModel.deleteCustomSample(it) },
            onDismiss = { viewModel.setShowSoundPicker(false) }
        )
    }

    if (uiState.showSaveDialog) {
        SavePatchDialog(
            currentPatch = uiState.currentPatch,
            onSave = { slot, name, cat -> viewModel.savePatch(slot, name, cat) },
            onResetToFactory = { viewModel.resetCurrentPatchToFactory() },
            onDismiss = { viewModel.setShowSaveDialog(false) }
        )
    }

    if (uiState.showBpmDialog) {
        BpmQuickDialog(
            currentBpm = uiState.bpm,
            onSetBpm = { viewModel.setBpm(it) },
            onDismiss = { viewModel.setShowBpmDialog(false) }
        )
    }

    val pendingSample = uiState.pendingImportedSample
    if (pendingSample != null) {
        AssignImportedSampleDialog(
            sample = pendingSample,
            pads = uiState.currentPatch.pads,
            onPreviewSample = { viewModel.previewSound("user:${pendingSample.id}") },
            onAssignToPad = { padIdx -> viewModel.assignPendingSampleToPad(padIdx) },
            onDismiss = { viewModel.dismissPendingSampleDialog() }
        )
    }
}

@Composable
private fun TopControlDeck(
    uiState: OctapadUiState,
    onPatchPrev: () -> Unit,
    onPatchNext: () -> Unit,
    onOpenPatches: () -> Unit,
    onToggleEdit: () -> Unit,
    onOpenSave: () -> Unit,
    onImportAudio: () -> Unit,
    onStopAll: () -> Unit,
    onToggleMetronome: () -> Unit,
    onBpmStep: (Int) -> Unit,
    onOpenBpmDialog: () -> Unit,
    onTapTempo: () -> Unit,
    onMasterVolumeChange: (Float) -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(88.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ChassisGunmetal)
            .border(1.dp, ChassisHighlight, RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        val isCompact = maxWidth < 760.dp
        val btnFontSize = if (isCompact) 10.sp else 11.sp
        val btnPad = if (isCompact) PaddingValues(horizontal = 6.dp, vertical = 3.dp) else PaddingValues(horizontal = 8.dp, vertical = 4.dp)

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Brand Plaque + Patch Down/Up + Bank
            Column(
                modifier = Modifier.fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(RolandRed)
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "PAIKARA",
                            fontFamily = HardwareDisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isCompact) 10.sp else 11.sp,
                            letterSpacing = 0.8.sp,
                            color = Color.White
                        )
                    }
                    Text(
                        text = "SPD 20X PRO",
                        fontFamily = HardwareDisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompact) 10.sp else 12.sp,
                        letterSpacing = 0.6.sp,
                        color = TextPrimary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HardwareButton(
                        label = "",
                        icon = Icons.Filled.Remove,
                        onClick = onPatchPrev,
                        testTag = "patch_down_button",
                        accentBorder = true,
                        repeatOnHold = true,
                        modifier = Modifier.size(width = if (isCompact) 34.dp else 38.dp, height = 36.dp),
                        contentPadding = PaddingValues(0.dp)
                    )
                    HardwareButton(
                        label = "",
                        icon = Icons.Filled.Add,
                        onClick = onPatchNext,
                        testTag = "patch_up_button",
                        accentBorder = true,
                        repeatOnHold = true,
                        modifier = Modifier.size(width = if (isCompact) 34.dp else 38.dp, height = 36.dp),
                        contentPadding = PaddingValues(0.dp)
                    )
                    HardwareButton(
                        label = "BANK",
                        icon = Icons.Filled.LibraryMusic,
                        onClick = onOpenPatches,
                        testTag = "patch_bank_button",
                        accentBorder = true,
                        fontSize = btnFontSize,
                        contentPadding = btnPad,
                        modifier = Modifier.height(36.dp)
                    )
                }
            }

            // 2. Center Backlit LCD Display (guaranteed readable minimum width)
            SpdLcdDisplay(
                patch = uiState.currentPatch,
                selectedPadIndex = uiState.selectedPadIndex,
                hasUnsavedEdits = uiState.hasUnsavedEdits,
                isEditMode = uiState.isEditMode,
                isInitializing = uiState.isInitializing,
                signalPulseTick = uiState.padHitTicks.sum(),
                bpm = uiState.bpm,
                metronomeEnabled = uiState.metronomeEnabled,
                metronomeBeat = uiState.metronomeBeat,
                masterVolume = uiState.masterVolume,
                onClick = onOpenPatches,
                modifier = Modifier
                    .weight(1f)
                    .widthIn(min = 148.dp)
                    .fillMaxHeight()
            )

            // 3. Edit / Write / Import / Stop Section
            Column(
                modifier = Modifier.fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    HardwareButton(
                        label = "EDIT",
                        icon = Icons.Filled.Edit,
                        onClick = onToggleEdit,
                        testTag = "edit_mode_button",
                        isLit = uiState.isEditMode,
                        ledColor = LcdAmber,
                        fontSize = btnFontSize,
                        contentPadding = btnPad,
                        modifier = Modifier.height(35.dp)
                    )
                    HardwareButton(
                        label = "WRITE",
                        icon = Icons.Filled.Save,
                        onClick = onOpenSave,
                        testTag = "write_patch_button",
                        isLit = uiState.hasUnsavedEdits,
                        ledColor = RolandRed,
                        fontSize = btnFontSize,
                        contentPadding = btnPad,
                        modifier = Modifier.height(35.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    HardwareButton(
                        label = "IMPORT",
                        icon = Icons.Filled.FileOpen,
                        onClick = onImportAudio,
                        testTag = "top_import_button",
                        accentBorder = true,
                        fontSize = btnFontSize,
                        contentPadding = btnPad,
                        modifier = Modifier.height(35.dp)
                    )
                    HardwareButton(
                        label = "STOP",
                        icon = Icons.Filled.Stop,
                        onClick = onStopAll,
                        testTag = "stop_all_button",
                        accentBorder = true,
                        fontSize = btnFontSize,
                        contentPadding = btnPad,
                        modifier = Modifier.height(35.dp)
                    )
                }
            }

            // 4. Metronome, BPM & Tap Tempo Module
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .background(ChassisPanel)
                    .border(1.dp, ChassisBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HardwareButton(
                        label = "CLICK",
                        onClick = onToggleMetronome,
                        testTag = "metronome_toggle_button",
                        isLit = uiState.metronomeEnabled,
                        ledColor = ActiveGreen,
                        fontSize = btnFontSize,
                        modifier = Modifier.height(31.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp)
                    )
                    HardwareButton(
                        label = "TAP",
                        icon = Icons.Filled.TouchApp,
                        onClick = onTapTempo,
                        testTag = "tap_tempo_button",
                        accentBorder = true,
                        fontSize = btnFontSize,
                        modifier = Modifier.height(31.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    HardwareButton(
                        label = "-",
                        onClick = { onBpmStep(-1) },
                        testTag = "bpm_down_button",
                        repeatOnHold = true,
                        modifier = Modifier.size(width = 28.dp, height = 28.dp),
                        contentPadding = PaddingValues(0.dp)
                    )
                    Text(
                        text = "${uiState.bpm}BPM",
                        fontFamily = LcdMonoFontFamily,
                        fontSize = 11.sp,
                        color = LcdCyan,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .width(46.dp)
                            .testTag("bpm_readout")
                            .clickable(onClick = onOpenBpmDialog)
                    )
                    HardwareButton(
                        label = "+",
                        onClick = { onBpmStep(1) },
                        testTag = "bpm_up_button",
                        repeatOnHold = true,
                        modifier = Modifier.size(width = 28.dp, height = 28.dp),
                        contentPadding = PaddingValues(0.dp)
                    )
                }
            }

            // 5. Master Volume Fader Module
            Column(
                modifier = Modifier
                    .width(if (isCompact) 94.dp else 112.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .background(ChassisPanel)
                    .border(1.dp, ChassisBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 7.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Master Volume",
                            tint = LcdAmber,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (isCompact) "VOL" else "MASTER",
                            fontFamily = HardwareDisplayFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary
                        )
                    }
                    Text(
                        text = "${(uiState.masterVolume * 100).roundToInt()}%",
                        fontFamily = LcdMonoFontFamily,
                        fontSize = 10.sp,
                        color = LcdAmberBright
                    )
                }
                HardwareFader(
                    value = uiState.masterVolume,
                    onValueChange = onMasterVolumeChange,
                    valueRange = 0f..1f,
                    accentColor = LcdAmberBright,
                    testTag = "master_volume_slider",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
