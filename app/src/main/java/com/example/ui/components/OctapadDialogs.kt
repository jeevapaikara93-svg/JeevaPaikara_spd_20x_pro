package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.FactoryPatchSeeder
import com.example.model.BuiltinSound
import com.example.model.CustomSample
import com.example.model.PadLedColor
import com.example.model.Patch
import com.example.model.PatchSummary
import com.example.model.SoundCategory
import com.example.ui.theme.ChassisBlack
import com.example.ui.theme.ChassisBorder
import com.example.ui.theme.ChassisGunmetal
import com.example.ui.theme.ChassisPanel
import com.example.ui.theme.HardwareDisplayFontFamily
import com.example.ui.theme.LcdAmber
import com.example.ui.theme.LcdAmberBright
import com.example.ui.theme.LcdCyan
import com.example.ui.theme.LcdMonoFontFamily
import com.example.ui.theme.RolandRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun PatchBrowserDialog(
    patches: List<PatchSummary>,
    currentPatchNumber: Int,
    onSelectPatch: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedBank by remember { mutableIntStateOf((currentPatchNumber - 1) / 100) } // 0..7, -1 = Modified
    var searchQuery by remember { mutableStateOf("") }

    val editedCount = remember(patches) { patches.count { it.isModified } }

    val filteredPatches = remember(patches, selectedBank, searchQuery) {
        val query = searchQuery.trim().lowercase()
        patches.filter { p ->
            val matchesQuery = if (query.isEmpty()) {
                true
            } else {
                p.patchNumber.toString().padStart(3, '0').contains(query) ||
                    p.patchNumber.toString().contains(query) ||
                    p.name.lowercase().contains(query) ||
                    p.category.lowercase().contains(query)
            }
            val matchesBank = when {
                query.isNotEmpty() -> true
                selectedBank == -1 -> p.isModified
                else -> p.patchNumber in (selectedBank * 100 + 1)..((selectedBank + 1) * 100)
            }
            matchesQuery && matchesBank
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.88f)
                .clip(RoundedCornerShape(14.dp))
                .background(ChassisGunmetal)
                .border(1.5.dp, ChassisBorder, RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "800 PATCHES BANK",
                        fontFamily = HardwareDisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = LcdAmberBright
                    )
                    Text(
                        text = "Select any patch (001–800) to load immediately",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search # or name...", fontSize = 12.sp, color = TextMuted) },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = LcdCyan, modifier = Modifier.size(16.dp))
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear Search", tint = TextSecondary, modifier = Modifier.size(15.dp))
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(
                            onGo = {
                                val exactNum = searchQuery.trim().toIntOrNull()
                                if (exactNum != null && exactNum in 1..FactoryPatchSeeder.TOTAL_PATCHES) {
                                    onSelectPatch(exactNum)
                                } else if (filteredPatches.isNotEmpty()) {
                                    onSelectPatch(filteredPatches.first().patchNumber)
                                }
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LcdCyan,
                            unfocusedBorderColor = ChassisBorder,
                            focusedContainerColor = ChassisBlack,
                            unfocusedContainerColor = ChassisBlack
                        ),
                        modifier = Modifier
                            .width(230.dp)
                            .height(48.dp)
                            .testTag("patch_search_input")
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_patch_browser")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextPrimary)
                    }
                }
            }

            // Bank Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (b in 0..7) {
                    val start = (b * 100 + 1).toString().padStart(3, '0')
                    val end = ((b + 1) * 100).toString().padStart(3, '0')
                    val active = selectedBank == b && searchQuery.isBlank()
                    BankFilterChip(
                        label = "$start–$end",
                        selected = active,
                        onClick = {
                            searchQuery = ""
                            selectedBank = b
                        }
                    )
                }
                BankFilterChip(
                    label = "EDITED ($editedCount)",
                    selected = selectedBank == -1 && searchQuery.isBlank(),
                    onClick = {
                        searchQuery = ""
                        selectedBank = -1
                    }
                )
            }

            // Patch Grid
            if (filteredPatches.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (selectedBank == -1) "No user-edited patches saved yet." else "No patches match '$searchQuery'.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 175.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredPatches, key = { it.patchNumber }) { patch ->
                        val isCurrent = patch.patchNumber == currentPatchNumber
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("patch_item_${patch.patchNumber}")
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isCurrent) LcdAmber.copy(alpha = 0.16f) else ChassisPanel)
                                .border(
                                    width = if (isCurrent) 1.5.dp else 1.dp,
                                    color = if (isCurrent) LcdAmberBright else ChassisBorder,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { onSelectPatch(patch.patchNumber) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = patch.patchNumber.toString().padStart(3, '0'),
                                fontFamily = LcdMonoFontFamily,
                                fontSize = 15.sp,
                                color = if (isCurrent) LcdAmberBright else LcdCyan
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = patch.name,
                                    fontFamily = HardwareDisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = patch.category,
                                    fontSize = 10.sp,
                                    color = TextMuted,
                                    maxLines = 1
                                )
                            }
                            if (patch.isModified) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(RolandRed)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SoundPickerDialog(
    activePadIndex: Int,
    currentSoundId: String,
    customSamples: List<CustomSample>,
    onPreviewSound: (String) -> Unit,
    onAssignSound: (soundId: String, label: String, led: PadLedColor?) -> Unit,
    onImportAudioClick: () -> Unit,
    onDeleteCustomSample: (CustomSample) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .fillMaxHeight(0.88f)
                .clip(RoundedCornerShape(14.dp))
                .background(ChassisGunmetal)
                .border(1.5.dp, ChassisBorder, RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SOUND LIBRARY — PAD ${activePadIndex + 1}",
                        fontFamily = HardwareDisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = LcdAmberBright
                    )
                    Text(
                        text = "${BuiltinSound.entries.size} built-in sounds + ${customSamples.size} imported WAV/MP3",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Filter sound...", fontSize = 12.sp, color = TextMuted) },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = LcdCyan, modifier = Modifier.size(16.dp))
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LcdCyan,
                            unfocusedBorderColor = ChassisBorder,
                            focusedContainerColor = ChassisBlack,
                            unfocusedContainerColor = ChassisBlack
                        ),
                        modifier = Modifier
                            .width(180.dp)
                            .height(46.dp)
                    )
                    HardwareButton(
                        label = "IMPORT WAV / MP3",
                        icon = Icons.Filled.FileOpen,
                        onClick = onImportAudioClick,
                        testTag = "sound_picker_import_button",
                        isLit = true,
                        ledColor = LcdCyan,
                        modifier = Modifier.height(38.dp)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextPrimary)
                    }
                }
            }

            // Category Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BankFilterChip(
                    label = "ALL SOUNDS",
                    selected = selectedTab == "ALL",
                    onClick = { selectedTab = "ALL" }
                )
                BankFilterChip(
                    label = "USER WAV/MP3 (${customSamples.size})",
                    selected = selectedTab == "USER",
                    onClick = { selectedTab = "USER" }
                )
                SoundCategory.entries.forEach { cat ->
                    BankFilterChip(
                        label = cat.displayName.uppercase(),
                        selected = selectedTab == cat.name,
                        onClick = { selectedTab = cat.name }
                    )
                }
            }

            // Sound list
            val q = searchQuery.trim().lowercase()
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (selectedTab == "USER") {
                    val filteredSamples = customSamples.filter {
                        q.isEmpty() || it.displayName.lowercase().contains(q)
                    }
                    if (filteredSamples.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (customSamples.isEmpty()) {
                                        "No imported WAV or MP3 files yet. Tap 'IMPORT WAV / MP3' above to load audio from storage."
                                    } else {
                                        "No custom samples match '$searchQuery'."
                                    },
                                    color = TextSecondary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    } else {
                        items(filteredSamples, key = { it.id }) { sample ->
                            val soundId = "${BuiltinSound.PREFIX_USER}${sample.id}"
                            val selected = currentSoundId == soundId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) LcdCyan.copy(alpha = 0.16f) else ChassisPanel)
                                    .border(1.dp, if (selected) LcdCyan else ChassisBorder, RoundedCornerShape(8.dp))
                                    .clickable {
                                        onAssignSound(soundId, sample.displayName, null)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = { onPreviewSound(soundId) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "Preview", tint = LcdCyan)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sample.displayName,
                                        fontFamily = HardwareDisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Custom Audio · ${String.format("%.1f", sample.durationMs / 1000.0)}s",
                                        fontSize = 11.sp,
                                        color = TextMuted
                                    )
                                }
                                IconButton(onClick = { onDeleteCustomSample(sample) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete Sample", tint = RolandRed)
                                }
                            }
                        }
                    }
                } else {
                    if (selectedTab == "ALL") {
                        val matchingCustom = customSamples.filter {
                            q.isEmpty() || it.displayName.lowercase().contains(q)
                        }
                        items(matchingCustom, key = { "all_user_${it.id}" }) { sample ->
                            val soundId = "${BuiltinSound.PREFIX_USER}${sample.id}"
                            val selected = currentSoundId == soundId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) LcdCyan.copy(alpha = 0.16f) else ChassisPanel)
                                    .border(1.dp, if (selected) LcdCyan else ChassisBorder, RoundedCornerShape(8.dp))
                                    .clickable {
                                        onAssignSound(soundId, sample.displayName, null)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = { onPreviewSound(soundId) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "Preview", tint = LcdCyan)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sample.displayName,
                                        fontFamily = HardwareDisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Imported WAV/MP3 · ${String.format("%.1f", sample.durationMs / 1000.0)}s",
                                        fontSize = 11.sp,
                                        color = LcdCyan
                                    )
                                }
                                if (selected) {
                                    Text(
                                        text = "ASSIGNED",
                                        fontFamily = LcdMonoFontFamily,
                                        fontSize = 11.sp,
                                        color = LcdCyan
                                    )
                                }
                            }
                        }
                    }
                    val builtins = BuiltinSound.entries.filter { sound ->
                        (selectedTab == "ALL" || sound.category.name == selectedTab) &&
                            (q.isEmpty() || sound.displayName.lowercase().contains(q) || sound.category.displayName.lowercase().contains(q))
                    }
                    items(builtins, key = { it.id }) { sound ->
                        val selected = currentSoundId == sound.soundUriId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sound_option_${sound.id}")
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) LcdAmber.copy(alpha = 0.16f) else ChassisPanel)
                                .border(1.dp, if (selected) LcdAmberBright else ChassisBorder, RoundedCornerShape(8.dp))
                                .clickable {
                                    onAssignSound(sound.soundUriId, sound.shortLabel, sound.defaultLed)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = { onPreviewSound(sound.soundUriId) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Preview ${sound.displayName}", tint = LcdAmber)
                            }
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(sound.defaultLed.color)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sound.displayName,
                                    fontFamily = HardwareDisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = TextPrimary
                                )
                                Text(
                                    text = sound.category.displayName,
                                    fontSize = 11.sp,
                                    color = TextMuted
                                )
                            }
                            if (selected) {
                                Text(
                                    text = "ASSIGNED",
                                    fontFamily = LcdMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = LcdAmberBright
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SavePatchDialog(
    currentPatch: Patch,
    onSave: (targetNumber: Int, name: String, category: String) -> Unit,
    onResetToFactory: () -> Unit,
    onDismiss: () -> Unit
) {
    var slotText by remember { mutableStateOf(currentPatch.patchNumber.toString().padStart(3, '0')) }
    var nameText by remember { mutableStateOf(currentPatch.name) }
    var selectedCategory by remember { mutableStateOf(currentPatch.category) }

    val categories = listOf("Acoustic", "Indian", "Electronic", "World", "Hybrid", "Stage", "User Bank")

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ChassisGunmetal)
                .border(1.5.dp, LcdAmber.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "WRITE / SAVE PATCH",
                    fontFamily = HardwareDisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = LcdAmberBright
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextSecondary)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = slotText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(3)
                        slotText = digits
                    },
                    label = { Text("Slot (001–800)", fontSize = 11.sp, color = TextSecondary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontFamily = LcdMonoFontFamily,
                        fontSize = 16.sp,
                        color = LcdAmberBright
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LcdAmber,
                        unfocusedBorderColor = ChassisBorder,
                        focusedContainerColor = ChassisBlack,
                        unfocusedContainerColor = ChassisBlack
                    ),
                    modifier = Modifier
                        .width(120.dp)
                        .testTag("save_slot_input")
                )

                OutlinedTextField(
                    value = nameText,
                    onValueChange = { nameText = it.take(20).uppercase() },
                    label = { Text("Patch Name", fontSize = 11.sp, color = TextSecondary) },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontFamily = LcdMonoFontFamily,
                        fontSize = 15.sp,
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
                        .testTag("save_name_input")
                )
            }

            // Category chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { cat ->
                    BankFilterChip(
                        label = cat.uppercase(),
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HardwareButton(
                    label = "FACTORY RESET",
                    icon = Icons.Filled.RestartAlt,
                    onClick = onResetToFactory,
                    testTag = "reset_factory_button",
                    accentBorder = true,
                    modifier = Modifier.height(40.dp)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HardwareButton(
                        label = "CANCEL",
                        onClick = onDismiss,
                        testTag = "cancel_save_button",
                        modifier = Modifier.height(40.dp)
                    )
                    HardwareButton(
                        label = "SAVE LOCAL",
                        icon = Icons.Filled.Save,
                        onClick = {
                            val num = (slotText.toIntOrNull() ?: currentPatch.patchNumber)
                                .coerceIn(1, FactoryPatchSeeder.TOTAL_PATCHES)
                            onSave(num, nameText, selectedCategory)
                        },
                        testTag = "confirm_save_button",
                        isLit = true,
                        ledColor = LcdAmber,
                        modifier = Modifier.height(40.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BpmQuickDialog(
    currentBpm: Int,
    onSetBpm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val presets = listOf(70, 90, 105, 120, 130, 145, 170)

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ChassisGunmetal)
                .border(1.5.dp, LcdCyan.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TEMPO / BPM",
                    fontFamily = HardwareDisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = LcdCyan
                )
                Text(
                    text = "$currentBpm BPM",
                    fontFamily = LcdMonoFontFamily,
                    fontSize = 22.sp,
                    color = LcdAmberBright
                )
            }

            HardwareFader(
                value = currentBpm.toFloat(),
                onValueChange = { onSetBpm(it.roundToInt()) },
                valueRange = 40f..240f,
                accentColor = LcdCyan,
                testTag = "bpm_dialog_slider",
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presets.forEach { preset ->
                    BankFilterChip(
                        label = "$preset",
                        selected = currentBpm == preset,
                        onClick = { onSetBpm(preset) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                HardwareButton(
                    label = "DONE",
                    onClick = onDismiss,
                    testTag = "bpm_dialog_done_button",
                    isLit = true,
                    ledColor = LcdCyan,
                    modifier = Modifier.height(38.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
fun AssignImportedSampleDialog(
    sample: CustomSample,
    pads: List<com.example.model.PadConfig>,
    onPreviewSample: () -> Unit,
    onAssignToPad: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ChassisGunmetal)
                .border(1.5.dp, LcdCyan.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ASSIGN IMPORTED AUDIO",
                        fontFamily = HardwareDisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = LcdCyan
                    )
                    Text(
                        text = "${sample.displayName} (${String.format("%.1f", sample.durationMs / 1000.0)}s)",
                        fontFamily = LcdMonoFontFamily,
                        fontSize = 12.sp,
                        color = LcdAmberBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                HardwareButton(
                    label = "PREVIEW",
                    icon = Icons.Filled.PlayArrow,
                    onClick = onPreviewSample,
                    testTag = "preview_imported_sample_button",
                    isLit = true,
                    ledColor = LcdCyan,
                    modifier = Modifier.height(34.dp)
                )
            }

            Text(
                text = "Tap a pad below to assign this WAV/MP3 sound:",
                fontSize = 12.sp,
                color = TextSecondary
            )

            // 4x2 Mini Pad Chooser
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (row in 0..1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (col in 0..3) {
                            val idx = row * 4 + col
                            val pad = pads.getOrNull(idx)
                            val led = pad?.ledColor?.color ?: LcdAmber
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("assign_import_pad_${idx + 1}")
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ChassisPanel)
                                    .border(1.dp, led.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                    .clickable { onAssignToPad(idx) }
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "PAD ${idx + 1}",
                                    fontFamily = HardwareDisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = led
                                )
                                Text(
                                    text = pad?.label ?: "EMPTY",
                                    fontFamily = LcdMonoFontFamily,
                                    fontSize = 9.sp,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                HardwareButton(
                    label = "KEEP IN LIBRARY ONLY",
                    onClick = onDismiss,
                    testTag = "keep_imported_library_only_button",
                    modifier = Modifier.height(36.dp)
                )
            }
        }
    }
}

@Composable
private fun BankFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) LcdAmber.copy(alpha = 0.22f) else ChassisPanel)
            .border(1.dp, if (selected) LcdAmberBright else ChassisBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontFamily = LcdMonoFontFamily,
            fontSize = 11.sp,
            color = if (selected) LcdAmberBright else TextSecondary
        )
    }
}
