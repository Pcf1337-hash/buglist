package com.buglist.presentation.settings

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buglist.BuildConfig
import com.buglist.R
import com.buglist.data.remote.UpdateState
import com.buglist.presentation.components.GoldButton
import com.buglist.presentation.components.StartupUpdateDialog
import com.buglist.presentation.theme.OswaldFontFamily
import com.buglist.presentation.theme.RobotoCondensedFontFamily
import java.io.File

/**
 * Settings screen — currency, auto-lock timeout, export, reset.
 *
 * @param onBack       Navigate up (back button in top bar).
 * @param onDeleteAll  Called after all data has been successfully deleted so the caller
 *                     can navigate back to the dashboard / auth screen.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onDeleteAll: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val colors = com.buglist.presentation.theme.LocalBugListPalette.current

    val uiData by viewModel.uiData.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val downloadState by viewModel.downloadState.collectAsStateWithLifecycle()
    val allTags by viewModel.allTags.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // Backup dialog state
    var showExportPasswordDialog by remember { mutableStateOf(false) }
    var showImportPasswordDialog by remember { mutableStateOf(false) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }

    // SAF launcher — opens file picker for .blbak files
    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingImportUri = uri
            showImportPasswordDialog = true
        }
    }

    // Navigate away once all data has been deleted / restored.
    LaunchedEffect(Unit) {
        viewModel.deleteAllEvent.collect {
            onDeleteAll()
        }
    }

    // Share the backup file once export finishes
    LaunchedEffect(uiData.backupExportFile) {
        val file = uiData.backupExportFile ?: return@LaunchedEffect
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${BuildConfig.APPLICATION_ID}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "BugList Backup")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Backup teilen"))
        } finally {
            viewModel.clearBackupExportFile()
        }
    }

    // Show import errors as snackbar
    LaunchedEffect(uiData.importError) {
        val msg = uiData.importError ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.dismissImportResult()
    }

    // Show snackbar feedback for update check results that don't have their own dialog.
    // Without this the user sees no reaction at all after pressing "AUF UPDATES PRÜFEN".
    LaunchedEffect(updateState) {
        when (val state = updateState) {
            is UpdateState.UpToDate -> {
                snackbarHostState.showSnackbar("Du hast die neueste Version \u2713")
                viewModel.onUpdateDismissed()
            }
            is UpdateState.NoConnection -> {
                snackbarHostState.showSnackbar("Keine Verbindung \u2013 check dein Internet")
                viewModel.onUpdateDismissed()
            }
            is UpdateState.Error -> {
                snackbarHostState.showSnackbar("Update-Prüfung fehlgeschlagen: ${state.message}")
                viewModel.onUpdateDismissed()
            }
            else -> Unit
        }
    }

    val currentUpdate = updateState
    if (currentUpdate is UpdateState.UpdateAvailable) {
        StartupUpdateDialog(
            updateState = currentUpdate,
            downloadState = downloadState,
            onUpdate = {
                viewModel.startDownload(currentUpdate.downloadUrl)
            },
            onInstall = {
                val intent = viewModel.buildInstallIntent()
                if (intent != null) context.startActivity(intent)
                viewModel.onUpdateDismissed()
            },
            onRetry = { viewModel.resetDownload() },
            onSkip = { viewModel.onUpdateSkipped(currentUpdate.newVersion) },
            onDismiss = { viewModel.onUpdateDismissed() }
        )
    }

    // Share CSV when export completes
    LaunchedEffect(uiData.exportCsv) {
        val csv = uiData.exportCsv ?: return@LaunchedEffect
        try {
            val file = File(context.cacheDir, "buglist_export.csv")
            file.writeText(csv)
            val uri = FileProvider.getUriForFile(
                context,
                "${BuildConfig.APPLICATION_ID}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "BugList Export")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Export CSV"))
        } finally {
            viewModel.clearExportCsv()
        }
    }

    // Export password dialog
    if (showExportPasswordDialog) {
        BackupPasswordDialog(
            isExport = true,
            isLoading = uiData.isExportingBackup,
            errorMessage = null,
            onConfirm = { password ->
                showExportPasswordDialog = false
                viewModel.exportBackup(password)
            },
            onDismiss = { showExportPasswordDialog = false }
        )
    }

    // Import password dialog (shown after file is selected via SAF)
    if (showImportPasswordDialog) {
        BackupPasswordDialog(
            isExport = false,
            isLoading = uiData.isImportingBackup,
            errorMessage = null,
            onConfirm = { password ->
                showImportPasswordDialog = false
                val uri = pendingImportUri
                if (uri != null) viewModel.validateImportFile(uri, password)
            },
            onDismiss = {
                showImportPasswordDialog = false
                pendingImportUri = null
            }
        )
    }

    // Import confirmation dialog (shown after successful decryption + validation)
    val importSummary = uiData.importSummary
    if (importSummary != null) {
        BackupConfirmDialog(
            personCount = importSummary.personCount,
            debtCount = importSummary.debtCount,
            onConfirm = { viewModel.confirmImport() },
            onDismiss = { viewModel.dismissImportResult() }
        )
    }

    if (uiData.showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDeleteConfirm,
            title = {
                Text(
                    stringResource(R.string.settings_delete_all_title),
                    fontFamily = OswaldFontFamily,
                    color = colors.DebtRed
                )
            },
            text = {
                Text(
                    stringResource(R.string.settings_delete_all_message),
                    fontFamily = RobotoCondensedFontFamily,
                    color = colors.Muted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteAllData()
                }) {
                    Text(stringResource(R.string.action_delete), color = colors.DebtRed)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDeleteConfirm) {
                    Text(stringResource(R.string.action_cancel), color = colors.Muted)
                }
            },
            containerColor = colors.Surface
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.nav_settings).uppercase(),
                        fontFamily = OswaldFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = colors.Gold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = colors.Platinum
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.Background
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            item(key = "appearance") {
                AppearanceSection(selected = uiData.appDesign, onSelect = viewModel::setAppDesign)
            }
            item {
                SettingsSection(title = "BEWEGUNG") {
                    SettingsToggleRow(
                        label = "Animationen",
                        sublabel = "Weiche Übergänge und animierte Fortschritte. Beachtet die Systemeinstellung.",
                        checked = uiData.uiMotion,
                        onCheckedChange = viewModel::setUiMotion
                    )
                }
            }
            item {
                SettingsSection(title = stringResource(R.string.settings_section_preferences)) {
                    CurrencyDropdown(
                        selected = uiData.currency,
                        onSelect = viewModel::setCurrency
                    )
                    Spacer(Modifier.height(12.dp))
                    SettingsToggleRow(
                        label = stringResource(R.string.settings_group_inactive),
                        sublabel = stringResource(R.string.settings_group_inactive_hint),
                        checked = uiData.groupInactive,
                        onCheckedChange = viewModel::setGroupInactive
                    )
                    Spacer(Modifier.height(12.dp))
                    SettingsToggleRow(
                        label = stringResource(R.string.settings_ambient_motion),
                        sublabel = stringResource(R.string.settings_ambient_motion_hint),
                        checked = uiData.ambientMotion,
                        onCheckedChange = viewModel::setAmbientMotion
                    )
                }
            }
            item {
                TagsSection(
                    allTags = allTags,
                    onAddTag = viewModel::addTag,
                    onDeleteTag = viewModel::deleteTag,
                    showDescription = uiData.showDescription,
                    onShowDescriptionChange = viewModel::setShowDescription
                )
            }
            item {
                SettingsSection(title = stringResource(R.string.settings_section_data)) {
                    GoldButton(
                        text = stringResource(R.string.settings_export_button),
                        onClick = viewModel::exportData,
                        enabled = !uiData.isExporting
                    )
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = colors.Divider)
                    Spacer(Modifier.height(8.dp))
                    // ── Backup section ──────────────────────────────────────
                    Text(
                        text = stringResource(R.string.settings_backup_section).uppercase(),
                        fontFamily = OswaldFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = colors.Muted,
                        letterSpacing = 2.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    GoldButton(
                        text = stringResource(R.string.settings_backup_export_button),
                        onClick = { showExportPasswordDialog = true },
                        enabled = !uiData.isExportingBackup && !uiData.isImportingBackup
                    )
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        onClick = { importFileLauncher.launch(arrayOf("*/*")) },
                        enabled = !uiData.isImportingBackup && !uiData.isExportingBackup,
                        shape = RoundedCornerShape(16.dp),
                        color = colors.Gold.copy(alpha = 0.08f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.settings_backup_import_button).uppercase(),
                                fontFamily = OswaldFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = colors.Gold,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                    // ────────────────────────────────────────────────────────
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = colors.Divider)
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        onClick = viewModel::showDeleteConfirm,
                        shape = RoundedCornerShape(16.dp),
                        color = colors.DebtRed.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.settings_delete_all_button).uppercase(),
                            fontFamily = OswaldFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = colors.DebtRed,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            if (BuildConfig.DEBUG) {
                item {
                    SettingsSection(title = stringResource(R.string.settings_section_debug)) {
                        Surface(
                            onClick = { viewModel.seedTestData() },
                            shape = RoundedCornerShape(16.dp),
                            color = colors.Gold.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (uiData.isSeedingData)
                                    "GENERIERE DATEN..."
                                else
                                    stringResource(R.string.settings_seed_data_button),
                                fontFamily = OswaldFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = if (uiData.isSeedingData) colors.GoldDim else colors.Gold,
                                letterSpacing = 1.sp,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
            }
            item {
                SettingsSection(title = stringResource(R.string.settings_section_about)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.settings_version_label),
                            fontFamily = RobotoCondensedFontFamily,
                            fontSize = 14.sp,
                            color = colors.Muted,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = BuildConfig.VERSION_NAME,
                            fontFamily = RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            color = colors.Platinum
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    GoldButton(
                        text = "AUF UPDATES PRÜFEN",
                        onClick = viewModel::checkForUpdateManually,
                        enabled = updateState !is UpdateState.Checking
                    )
                }
            }
        }
    }
}

/**
 * Settings section for managing user-defined tags.
 *
 * Displays existing tags as deletable [InputChip]s and provides an input field
 * + button to add new tags. Enforces max. 20 characters per tag and max. 30 tags total.
 *
 * @param allTags     Current list of tags from the repository.
 * @param onAddTag    Called with the new tag name when the user confirms.
 * @param onDeleteTag Called with the tag to delete when the X is tapped.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagsSection(
    allTags: List<com.buglist.domain.model.Tag>,
    onAddTag: (String) -> Unit,
    onDeleteTag: (com.buglist.domain.model.Tag) -> Unit,
    showDescription: Boolean,
    onShowDescriptionChange: (Boolean) -> Unit
) {
    val colors = com.buglist.presentation.theme.LocalBugListPalette.current

    var newTagText by remember { mutableStateOf("") }

    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(
            text = stringResource(R.string.settings_tags_section),
            fontFamily = OswaldFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = colors.Muted,
            letterSpacing = 2.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.Surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Chip grid of existing tags
                if (allTags.isEmpty()) {
                    Text(
                        text = stringResource(R.string.settings_tags_empty),
                        fontFamily = RobotoCondensedFontFamily,
                        fontSize = 13.sp,
                        color = colors.Muted,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                } else {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        allTags.forEach { tag ->
                            InputChip(
                                selected = false,
                                onClick = {},
                                label = {
                                    Text(
                                        text = tag.name,
                                        fontFamily = RobotoCondensedFontFamily,
                                        fontSize = 13.sp
                                    )
                                },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { onDeleteTag(tag) },
                                        modifier = Modifier.size(20.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = stringResource(
                                                R.string.tag_delete_content_description,
                                                tag.name
                                            ),
                                            modifier = Modifier.size(14.dp),
                                            tint = colors.Muted
                                        )
                                    }
                                },
                                colors = InputChipDefaults.inputChipColors(
                                    containerColor = colors.SurfaceHigh,
                                    labelColor = colors.Platinum
                                ),
                                border = InputChipDefaults.inputChipBorder(
                                    enabled = true,
                                    selected = false,
                                    borderColor = colors.Divider
                                )
                            )
                        }
                    }
                }

                // New tag input row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newTagText,
                        onValueChange = { if (it.length <= 20) newTagText = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.settings_tags_add_hint),
                                fontFamily = RobotoCondensedFontFamily,
                                color = colors.Muted,
                                fontSize = 13.sp
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.Gold,
                            unfocusedBorderColor = colors.Divider,
                            focusedTextColor = colors.Platinum,
                            unfocusedTextColor = colors.Platinum,
                            cursorColor = colors.Gold
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (newTagText.isNotBlank()) {
                                onAddTag(newTagText)
                                newTagText = ""
                            }
                        })
                    )
                    Button(
                        onClick = {
                            if (newTagText.isNotBlank()) {
                                onAddTag(newTagText)
                                newTagText = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.Gold,
                            contentColor = colors.SurfaceDark
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "+",
                            fontFamily = OswaldFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                }

                // Description field toggle — logically belongs with tags since both
                // control what meta-data appears when creating a debt entry.
                HorizontalDivider(
                    color = colors.Divider,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
                SettingsToggleRow(
                    label = "Kommentarfeld anzeigen",
                    sublabel = "Zeigt ein Beschreibungsfeld beim Anlegen von Schulden",
                    checked = showDescription,
                    onCheckedChange = onShowDescriptionChange
                )
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = com.buglist.presentation.theme.LocalBugListPalette.current

    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(
            text = title,
            fontFamily = OswaldFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = colors.Muted,
            letterSpacing = 2.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.Surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.BorderSubtle, RoundedCornerShape(20.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                content()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CurrencyDropdown(selected: String, onSelect: (String) -> Unit) {
    val colors = com.buglist.presentation.theme.LocalBugListPalette.current

    val currencies = listOf("EUR", "USD", "CHF", "GBP", "JPY")
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = {
                Text(stringResource(R.string.settings_currency_label),
                    fontFamily = RobotoCondensedFontFamily, color = colors.Muted)
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.Gold,
                unfocusedBorderColor = colors.Divider,
                focusedTextColor = colors.Platinum,
                unfocusedTextColor = colors.Platinum
            ),
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = colors.SurfaceHigh
        ) {
            currencies.forEach { currency ->
                DropdownMenuItem(
                    text = {
                        Text(currency,
                            fontFamily = RobotoCondensedFontFamily,
                            color = colors.Platinum)
                    },
                    onClick = { onSelect(currency); expanded = false }
                )
            }
        }
    }
}

/**
 * A labelled on/off toggle row for boolean settings.
 *
 * @param label           Primary label shown on the left.
 * @param sublabel        Optional smaller description below the label.
 * @param checked         Current toggle state.
 * @param onCheckedChange Callback when the user flips the switch.
 */
@Composable
private fun SettingsToggleRow(
    label: String,
    sublabel: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = com.buglist.presentation.theme.LocalBugListPalette.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
            .toggleable(value = checked, role = androidx.compose.ui.semantics.Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontFamily = RobotoCondensedFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = colors.Platinum
            )
            if (sublabel != null) {
                Text(
                    text = sublabel,
                    fontFamily = RobotoCondensedFontFamily,
                    fontSize = 12.sp,
                    color = colors.Muted
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = colors.Gold,
                checkedThumbColor = colors.Background,
                uncheckedTrackColor = colors.Divider,
                uncheckedThumbColor = colors.Muted
            )
        )
    }
}
