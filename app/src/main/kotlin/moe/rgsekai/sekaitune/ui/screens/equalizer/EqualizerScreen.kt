/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

@file:OptIn(ExperimentalMaterial3Api::class)

package moe.rgsekai.sekaitune.ui.screens.equalizer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.eq.EqPreset
import moe.rgsekai.sekaitune.eq.EqPresets
import moe.rgsekai.sekaitune.eq.EqSettings
import moe.rgsekai.sekaitune.viewmodels.EqualizerViewModel
import moe.rgsekai.sekaitune.viewmodels.isFlat
import kotlin.math.roundToInt

@Composable
fun EqualizerScreen(
    navController: NavController,
    viewModel: EqualizerViewModel = hiltViewModel(),
) {
    val eq by viewModel.eq.collectAsState()
    val presets by viewModel.presets.collectAsState()
    val deviceAutoSwitch by viewModel.deviceAutoSwitch.collectAsState()
    val activeDevice by viewModel.activeDevice.collectAsState()
    val deviceProfiles by viewModel.deviceProfiles.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var selectedNode by rememberSaveable { mutableIntStateOf(0) }
    var savingPreset by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<EqPreset?>(null) }

    ListenToAudio()

    val insets = WindowInsets.systemBars.asPaddingValues()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = insets.calculateTopPadding())
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1C1C1E)),
                contentAlignment = Alignment.Center,
            ) {
                IconButton(onClick = { navController.navigateUp() }) {
                    Icon(
                        painter = painterResource(R.drawable.arrow_back),
                        contentDescription = stringResource(R.string.back_button_desc),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            Text(
                text = stringResource(R.string.equalizer),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            EqCard(padding = 10.dp) {
                EqToggleRow(
                    title = stringResource(R.string.equalizer),
                    subtitle = statusLine(eq, presets),
                    checked = eq.enabled,
                    onCheckedChange = viewModel::setEnabled,
                    leadingDot = true,
                )
            }
            Spacer(Modifier.height(14.dp))
            EqSegmented(
                options = listOf(
                    stringResource(R.string.eq_tab_graph),
                    stringResource(R.string.eq_bands),
                    stringResource(R.string.eq_tab_autoeq),
                ),
                selectedIndex = tab,
                onSelect = { tab = it },
            )
            Spacer(Modifier.height(18.dp))

            val dim = animatedDim(!eq.enabled)
            Column(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = dim }
            ) {
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        val dir = if (targetState > initialState) 1 else -1
                        (fadeIn(tween(220, 60)) + slideInHorizontally(spring(dampingRatio = 0.9f, stiffness = 420f)) { it / 8 * dir }) togetherWith fadeOut(tween(120))
                    },
                    label = "eqTab",
                ) { page ->
                    Column(Modifier.fillMaxWidth()) {
                        when (page) {
                            0, 1 -> {
                                Presets(
                                    eq = eq,
                                    presets = presets,
                                    onPick = viewModel::applyPreset,
                                    onReset = viewModel::reset,
                                    onSave = {
                                        presetNameInput = ""
                                        savingPreset = true
                                    },
                                    onLongPress = { id -> deleting = presets.firstOrNull { it.id == id } },
                                )
                                Spacer(Modifier.height(18.dp))
                                if (page == 0) {
                                    EqGraphSection(
                                        nodes = eq.nodes,
                                        selected = selectedNode,
                                        onSelect = { selectedNode = it },
                                        onMove = { i, f, g -> viewModel.updateNode(i) { it.copy(frequency = f, gain = g) } },
                                        onAdd = { f, g -> viewModel.addNode(f, g).takeIf { it >= 0 }?.let { selectedNode = it } },
                                        onUpdate = viewModel::updateNode,
                                        onRemove = { i ->
                                            viewModel.removeNode(i)
                                            selectedNode = (i - 1).coerceAtLeast(0)
                                        },
                                        canAdd = eq.nodes.size < EqualizerViewModel.MaxNodes,
                                    )
                                } else {
                                    EqBandsSection(
                                        nodes = eq.nodes,
                                        onGain = { i, g -> viewModel.updateNode(i) { it.copy(gain = g) } },
                                    )
                                }
                            }
                            else -> AutoEqTab(viewModel = viewModel, eq = eq)
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Output(
                    eq = eq,
                    headroom = viewModel.autoHeadroom(eq),
                    deviceAutoSwitch = deviceAutoSwitch,
                    activeDeviceName = activeDevice?.name,
                    hasDeviceProfile = activeDevice?.let { deviceProfiles.containsKey(viewModel.store.profileKeyFor(it)) } == true,
                    viewModel = viewModel,
                )
            }
            Spacer(Modifier.height(120.dp))
        }
    }

    if (savingPreset) {
        AlertDialog(
            onDismissRequest = { savingPreset = false },
            title = { Text(stringResource(R.string.eq_save_preset_title), fontWeight = FontWeight.Bold, color = Color.White) },
            text = {
                OutlinedTextField(
                    value = presetNameInput,
                    onValueChange = { presetNameInput = it },
                    placeholder = { Text(stringResource(R.string.eq_save_preset_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val name = presetNameInput.trim()
                        if (name.isNotEmpty()) {
                            viewModel.savePreset(name)
                        }
                        savingPreset = false
                    }
                ) {
                    Text(stringResource(R.string.save), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { savingPreset = false }) {
                    Text(stringResource(R.string.cancel), color = EqColors.Secondary)
                }
            },
            containerColor = EqColors.Card,
        )
    }

    deleting?.let { preset ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.eq_delete_preset_title, preset.name), fontWeight = FontWeight.Bold, color = Color.White) },
            text = { Text(stringResource(R.string.eq_delete_preset_message), color = EqColors.Secondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deletePreset(preset.id)
                        deleting = null
                    }
                ) {
                    Text(stringResource(R.string.delete), color = Color(0xFFFF8A80))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) {
                    Text(stringResource(R.string.cancel), color = EqColors.Secondary)
                }
            },
            containerColor = EqColors.Card,
        )
    }
}

@Composable
private fun statusLine(eq: EqSettings, presets: List<EqPreset>): String {
    if (!eq.enabled) return stringResource(R.string.dark_theme_off)
    val curve = eq.presetId?.let { id ->
        EqPresets.BuiltIn.firstOrNull { it.id == id }?.name ?: presets.firstOrNull { it.id == id }?.name
    } ?: stringResource(R.string.custom)
    val correction = eq.correction?.takeIf { eq.correctionEnabled }?.model
    return when {
        eq.isFlat() -> stringResource(R.string.eq_status_on_flat)
        correction != null && eq.presetId == EqPresets.FlatId -> stringResource(R.string.eq_status_on_single, correction)
        correction != null -> stringResource(R.string.eq_status_on_combined, curve, correction)
        else -> stringResource(R.string.eq_status_on_single, curve)
    }
}

@Composable
private fun Presets(
    eq: EqSettings,
    presets: List<EqPreset>,
    onPick: (String) -> Unit,
    onReset: () -> Unit,
    onSave: () -> Unit,
    onLongPress: (String) -> Unit,
) {
    EqSectionLabel(stringResource(R.string.eq_presets)) {
        EqTextAction(stringResource(R.string.reset), R.drawable.refresh, onClick = onReset)
        EqTextAction(stringResource(R.string.save), R.drawable.add, onClick = onSave)
    }
    val customLabel = stringResource(R.string.custom)
    val chips = buildList {
        if (eq.presetId == null) add(EqChipItem("custom", customLabel))
        presets.forEach { add(EqChipItem(it.id, it.name, dot = Color.White)) }
        EqPresets.BuiltIn.forEach { add(EqChipItem(it.id, it.name)) }
    }
    EqChips(
        chips = chips,
        selectedKey = eq.presetId ?: "custom",
        onSelect = { if (it != "custom") onPick(it) },
        onLongPress = { id -> if (presets.any { it.id == id }) onLongPress(id) },
    )
}

@Composable
private fun Output(
    eq: EqSettings,
    headroom: Double,
    deviceAutoSwitch: Boolean,
    activeDeviceName: String?,
    hasDeviceProfile: Boolean,
    viewModel: EqualizerViewModel,
) {
    EqSectionLabel(stringResource(R.string.eq_output_section))
    EqCard(padding = 16.dp) {
        EqSlider(
            label = stringResource(R.string.eq_preamp),
            valueText = (if (eq.preamp > 0) "+" else "") + String.format("%.1f dB", eq.preamp),
            value = eq.preamp.toFloat(),
            onValueChange = { viewModel.setPreamp((it * 2).roundToInt() / 2.0) },
            valueRange = -12f..6f,
        )
        Spacer(Modifier.height(6.dp))
        EqToggleRow(
            title = stringResource(R.string.eq_auto_preamp_title),
            subtitle = if (eq.autoPreamp) {
                if (headroom < -0.05) stringResource(R.string.eq_auto_preamp_lowering, String.format("%.1f", -headroom))
                else stringResource(R.string.eq_auto_preamp_no_lowering)
            } else stringResource(R.string.eq_auto_preamp_off),
            checked = eq.autoPreamp,
            onCheckedChange = viewModel::setAutoPreamp,
        )
        Spacer(Modifier.height(6.dp))
        EqToggleRow(
            title = stringResource(R.string.eq_device_profiles_title),
            subtitle = if (deviceAutoSwitch && !activeDeviceName.isNullOrBlank()) {
                stringResource(R.string.eq_device_profiles_active, activeDeviceName)
            } else {
                stringResource(R.string.eq_device_profiles_off)
            },
            checked = deviceAutoSwitch,
            onCheckedChange = viewModel::setDeviceAutoSwitch,
        )
        if (deviceAutoSwitch && hasDeviceProfile && !activeDeviceName.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            EqTextAction(
                label = stringResource(R.string.eq_device_profiles_reset, activeDeviceName),
                icon = R.drawable.refresh,
                onClick = viewModel::clearActiveDeviceProfile,
            )
        }
    }
}

