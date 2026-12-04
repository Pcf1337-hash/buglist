package com.buglist.presentation.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buglist.presentation.dashboard.GyroEffectStage
import com.buglist.presentation.theme.*

@Composable
internal fun AppearanceSettingsEntry(onClick: () -> Unit) {
    val colors = LocalBugListPalette.current
    Surface(Modifier.padding(16.dp).fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp), color = colors.SurfaceCard) {
        Row(Modifier.padding(18.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Palette, null, tint = colors.Gold)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Darstellung", style = MaterialTheme.typography.titleLarge, color = colors.TextPrimary)
                Text("Design, Gyro-Effekte und Bewegung", style = MaterialTheme.typography.bodyMedium, color = colors.TextSecondary)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.TextMuted)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun AppearanceScreen(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.uiData.collectAsStateWithLifecycle()
    val colors = LocalBugListPalette.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Scaffold(containerColor = colors.Background, topBar = {
        TopAppBar(title = { Text("Darstellung", color = colors.Gold) }, navigationIcon = {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Zurück", tint = colors.TextPrimary) }
        }, colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.Background))
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 32.dp)) {
            item(key = "preview") {
                if (state.dashboardEffect == DashboardEffect.NONE) {
                    Box(Modifier.fillMaxWidth().height(116.dp), contentAlignment = Alignment.Center) {
                        Text("Deine Übersicht. Ganz pur.", color = colors.TextMuted)
                    }
                } else GyroEffectStage(effect = state.dashboardEffect.resolve(state.appDesign))
            }
            stickyHeader(key = "tabs") {
                Surface(color = colors.Background) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                    listOf("Design", "Effekte", "Bewegung").forEachIndexed { index, label ->
                        SegmentedButton(selected = tab == index, onClick = { tab = index },
                            shape = SegmentedButtonDefaults.itemShape(index, 3), icon = {}) { Text(label) }
                    }
                }
                }
            }
            when (tab) {
                0 -> item { AppearanceSection(state.appDesign, viewModel::setAppDesign) }
                1 -> item {
                    Column(Modifier.padding(16.dp).selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Dein schwebender Begleiter", style = MaterialTheme.typography.headlineSmall, color = colors.TextPrimary)
                        Text("Unabhängig vom Design auswählbar.", style = MaterialTheme.typography.bodyMedium, color = colors.TextMuted)
                        DashboardEffect.entries.forEach { effect ->
                            Surface(color = if (state.dashboardEffect == effect) colors.SurfaceElevated else colors.SurfaceCard,
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, if (state.dashboardEffect == effect) colors.Gold else colors.BorderSubtle),
                                modifier = Modifier.fillMaxWidth().selectable(state.dashboardEffect == effect, role = Role.RadioButton,
                                    onClick = { viewModel.setDashboardEffect(effect) })) {
                                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(effect.title, style = MaterialTheme.typography.titleMedium, color = colors.TextPrimary)
                                        Text(effect.detail, style = MaterialTheme.typography.bodyMedium, color = colors.TextSecondary)
                                    }
                                    RadioButton(state.dashboardEffect == effect, onClick = null)
                                }
                            }
                        }
                    }
                }
                else -> item {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
                        Text("So fühlt es sich an", style = MaterialTheme.typography.headlineSmall, color = colors.TextPrimary)
                        MotionToggle("Animationen", "Lichtimpulse und weiche Übergänge", state.uiMotion, viewModel::setUiMotion)
                        MotionToggle("Auf Neigung reagieren", "Bewegt den Effekt mit deinem Smartphone", state.gyroEnabled, viewModel::setGyroEnabled)
                        var strength by remember(state.gyroStrength) { mutableFloatStateOf(state.gyroStrength) }
                        Text("Intensität", style = MaterialTheme.typography.titleMedium, color = colors.TextPrimary)
                        Slider(value = strength, onValueChange = { strength = it }, valueRange = .35f..1.65f,
                            onValueChangeFinished = { viewModel.setGyroStrength(strength) }, enabled = state.gyroEnabled && state.uiMotion)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Sanft", color = colors.TextMuted); Text("Lebendig", color = colors.TextMuted)
                        }
                        Text("Die Systemeinstellung für reduzierte Bewegung wird berücksichtigt. Du kannst die Vorschau auch mit dem Finger bewegen.",
                            style = MaterialTheme.typography.bodyMedium, color = colors.TextMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun MotionToggle(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = LocalBugListPalette.current
    Row(Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Switch, onValueChange = onChange).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.TextSecondary)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}
