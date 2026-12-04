package com.buglist.presentation.person_detail

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buglist.R
import com.buglist.domain.model.DebtEntry
import com.buglist.domain.model.DebtEntryWithPayments
import com.buglist.domain.model.DebtStatus
import com.buglist.domain.model.Person
import com.buglist.domain.model.paidAt
import com.buglist.domain.model.repaymentHistory
import com.buglist.presentation.add_debt.AddDebtSheet
import com.buglist.presentation.add_debt.AddPaymentSheet
import com.buglist.presentation.components.AmountText
import com.buglist.presentation.components.RepaymentCard
import com.buglist.presentation.components.StreetEmptyState
import com.buglist.presentation.edit_person.EditPersonSheet
import com.buglist.presentation.components.DebtCard
import com.buglist.presentation.components.PersonAvatar
import com.buglist.presentation.settlement.SettlementSheet
import com.buglist.presentation.theme.BebasNeueFontFamily
import com.buglist.presentation.theme.OswaldFontFamily
import com.buglist.presentation.theme.RobotoCondensedFontFamily
import kotlinx.coroutines.launch

/**
 * Person detail screen — shows all debts for a specific person.
 *
 * Features:
 * - Tab filter: OFFEN / BEZAHLT / ALLE
 * - Expandable DebtCards with payment history
 * - Swipe-left to open partial payment sheet
 * - Swipe-right to cancel a debt (with Undo snackbar)
 * - FAB to add new debt
 * - Delete-person confirmation dialog
 *
 * @param onBack Navigate back to dashboard.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonDetailScreen(
    onBack: () -> Unit,
    viewModel: PersonDetailViewModel = hiltViewModel()
) {
    val colors = com.buglist.presentation.theme.LocalBugListPalette.current

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showEditPerson by remember { mutableStateOf(false) }
    var showAddDebt by remember { mutableStateOf(false) }
    // Import dialog state
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var paymentDebtId by remember { mutableStateOf<Long?>(null) }
    // Edit sheet: non-null when editing an existing debt entry via long-press
    var editDebtEntry by remember { mutableStateOf<DebtEntry?>(null) }
    // Settlement sheet: null = closed, true = settling "owed to me", false = settling "I owe"
    var settlementDirection by remember { mutableStateOf<Boolean?>(null) }
    // MVP celebration after a successful repayment for Nos.
    var showKissEgg by remember { mutableStateOf(false) }
    var kissDirection by remember { mutableStateOf(true) }
    // Tracks which debt entry's context menu is open (null = closed)
    var contextMenuDebtId by remember { mutableStateOf<Long?>(null) }

    val clipboardManager = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }
    var showCouple by remember { mutableStateOf(false) }
    val syncRole by viewModel.syncRole.collectAsStateWithLifecycle()
    val pairing by viewModel.pairing.collectAsStateWithLifecycle()
    val coupleCode by viewModel.coupleCode.collectAsStateWithLifecycle()
    val coupleError by viewModel.coupleError.collectAsStateWithLifecycle()
    val coupleBusy by viewModel.coupleBusy.collectAsStateWithLifecycle()
    val coupleSynced by viewModel.coupleSynced.collectAsStateWithLifecycle()
    val canEdit = syncRole?.canEdit != false

    val cancelledLabel = stringResource(R.string.person_detail_debt_cancelled)
    val undoLabel = stringResource(R.string.action_undo)

    // Handle import result via snackbar
    LaunchedEffect(importState) {
        when (val s = importState) {
            is ImportUiState.Success -> {
                snackbarHostState.showSnackbar("${s.count} Einträge importiert ✓")
                showImportDialog = false
                importText = ""
                viewModel.resetImportState()
            }
            is ImportUiState.Error -> {
                snackbarHostState.showSnackbar("Fehler: ${s.message}")
                viewModel.resetImportState()
            }
            else -> Unit
        }
    }

    when (val state = uiState) {
        is PersonDetailUiState.Loading -> {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(colors.Background),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = colors.Gold)
            }
        }
        is PersonDetailUiState.PersonNotFound -> {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(colors.Background),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.person_not_found),
                    fontFamily = OswaldFontFamily,
                    fontSize = 18.sp,
                    color = colors.Muted
                )
            }
        }
        is PersonDetailUiState.Ready -> {
            val repayments = remember(state.debts) { repaymentHistory(state.debts) }
            var expandedRepaymentKey by remember { mutableStateOf<String?>(null) }
            val copyHistory: () -> Unit = {
                val history = buildShareText(state.person.name, state.activeTab, state.debts)
                clipboardManager.setText(AnnotatedString(history))
                scope.launch {
                    snackbarHostState.showSnackbar("Historie kopiert – bereit zum Teilen ✓")
                }
            }
            if (showDeleteConfirm) {
                AlertDialog(
                    onDismissRequest = { showDeleteConfirm = false },
                    title = {
                        Text(
                            stringResource(R.string.person_detail_delete_title),
                            fontFamily = OswaldFontFamily,
                            color = colors.Platinum
                        )
                    },
                    text = {
                        Text(
                            stringResource(R.string.person_detail_delete_message, state.person.name),
                            fontFamily = RobotoCondensedFontFamily,
                            color = colors.Muted
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            viewModel.deletePerson()
                            showDeleteConfirm = false
                            onBack()
                        }) {
                            Text(
                                stringResource(R.string.action_delete),
                                color = colors.DebtRed
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteConfirm = false }) {
                            Text(
                                stringResource(R.string.action_cancel),
                                color = colors.Muted
                            )
                        }
                    },
                    containerColor = colors.Surface
                )
            }

            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState)
                },
                topBar = {
                    TopAppBar(
                        title = { Text("") },
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.action_back),
                                    tint = colors.Platinum
                                )
                            }
                        },
                        actions = {
                            IconButton(onClick = { showCouple = true }) {
                                Icon(Icons.Default.Sync, contentDescription = stringResource(R.string.wizard_title),
                                    tint = colors.Gold)
                            }
                            if (canEdit) IconButton(onClick = { showEditPerson = true }) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Person bearbeiten",
                                    tint = colors.Platinum
                                )
                            }
                            if (canEdit) IconButton(onClick = { showDeleteConfirm = true }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.action_delete),
                                    tint = colors.DebtRed
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = colors.Background
                        )
                    )
                },
                floatingActionButton = {
                    if (canEdit) FloatingActionButton(
                        onClick = { showAddDebt = true },
                        modifier = Modifier.size(64.dp),
                        containerColor = colors.Gold,
                        contentColor = colors.Background
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = stringResource(R.string.person_detail_add_debt),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            ) { paddingValues ->
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = {
                        isRefreshing = false
                        viewModel.refresh()
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 80.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(key = "person_header") {
                        PersonDetailHeader(
                            person = state.person,
                            reliabilityScore = state.reliabilityScore,
                            syncRole = syncRole,
                            onSecretTap = { showCouple = true }
                        )
                    }
                    item(key = "debt_tabs") {
                        DebtTabRow(
                            activeTab = state.activeTab,
                            onTabChange = viewModel::setActiveTab
                        )
                    }
                    if (syncRole == com.buglist.domain.model.SyncRole.GUEST && state.activeTab != DebtTab.PAID) {
                        item(key = "viewer_notice") {
                            Text(
                                text = stringResource(R.string.couple_role_guest),
                                fontFamily = RobotoCondensedFontFamily,
                                fontSize = 14.sp,
                                color = colors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                    if (state.activeTab == DebtTab.PAID) {
                        item(key = "paid_overview") {
                            PaidHistoryOverview(
                                onCopy = copyHistory,
                                modifier = Modifier.animateItem(
                                    fadeInSpec = tween(160), placementSpec = null, fadeOutSpec = null
                                )
                            )
                        }
                    } else {
                        item(key = "balance_overview") {
                            PersonDetailBalance(
                                debts = state.debts,
                                hasOpenDebtsOwedToMe = state.hasOpenDebtsOwedToMe,
                                hasOpenDebtsIOwe = state.hasOpenDebtsIOwe,
                                canEdit = canEdit,
                                onSettleOwedToMe = { if (canEdit) settlementDirection = true },
                                onSettleIOwe = { if (canEdit) settlementDirection = false },
                                onLongPressBalance = {
                                    clipboardManager.setText(AnnotatedString(buildBalanceText(state.debts)))
                                    scope.launch { snackbarHostState.showSnackbar("Betrag kopiert ✓") }
                                },
                                onDoubleTapBalance = copyHistory
                            )
                        }
                    }
                    if (state.activeTab == DebtTab.PAID) {
                        if (repayments.isEmpty()) {
                            item {
                                StreetEmptyState(title = stringResource(R.string.repayment_empty),
                                    modifier = Modifier.fillMaxWidth())
                            }
                        }
                        items(repayments, key = { "repayment:${it.key}" }) { repayment ->
                            RepaymentCard(
                                item = repayment,
                                expanded = expandedRepaymentKey == repayment.key,
                                onAmountClick = {
                                    expandedRepaymentKey = repayment.key.takeUnless { it == expandedRepaymentKey }
                                },
                                modifier = Modifier
                                    .animateItem(fadeInSpec = tween(160), placementSpec = null, fadeOutSpec = null)
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }
                    } else if (state.debts.isEmpty()) {
                        item {
                            StreetEmptyState(
                                title = stringResource(if (state.activeTab == DebtTab.PAID)
                                    R.string.paid_empty else R.string.person_detail_empty),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        itemsIndexed(state.debts, key = { _, debt -> "${state.activeTab.name}:${debt.entry.id}" }) { index, debtWithPayments ->
                            Column(Modifier.animateItem(fadeInSpec = tween(160), placementSpec = null, fadeOutSpec = null)) {
                                Box {
                                    SwipeableDebtCard(
                                        debtWithPayments = debtWithPayments,
                                        expanded = state.expandedDebtId == debtWithPayments.entry.id,
                                        onTap = { viewModel.toggleDebtExpanded(debtWithPayments.entry.id) },
                                        // Long press → context menu (Bearbeiten / Stornieren)
                                        onContextMenu = {
                                            if (canEdit) contextMenuDebtId = debtWithPayments.entry.id
                                        },
                                        onSwipeLeft = {
                                            if (canEdit) paymentDebtId = debtWithPayments.entry.id
                                        },
                                        onSwipeRight = {
                                            if (canEdit) editDebtEntry = debtWithPayments.entry
                                        },
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                    )
                                    // Context menu — anchored to this card, opens on long press
                                    DropdownMenu(
                                        expanded = contextMenuDebtId == debtWithPayments.entry.id,
                                        onDismissRequest = { contextMenuDebtId = null },
                                        containerColor = colors.Surface
                                    ) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    stringResource(R.string.context_menu_edit),
                                                    fontFamily = OswaldFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.Gold
                                                )
                                            },
                                            onClick = {
                                                contextMenuDebtId = null
                                                editDebtEntry = debtWithPayments.entry
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    stringResource(R.string.context_menu_cancel),
                                                    fontFamily = OswaldFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.DebtRed
                                                )
                                            },
                                            onClick = {
                                                contextMenuDebtId = null
                                                val debtId = debtWithPayments.entry.id
                                                viewModel.cancelDebt(debtId)
                                                scope.launch {
                                                    val result = snackbarHostState.showSnackbar(
                                                        message = cancelledLabel,
                                                        actionLabel = undoLabel,
                                                        duration = SnackbarDuration.Short
                                                    )
                                                    if (result == SnackbarResult.ActionPerformed) {
                                                        viewModel.undoCancelDebt(debtId)
                                                    }
                                                }
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    stringResource(R.string.context_menu_delete),
                                                    fontFamily = OswaldFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.Muted
                                                )
                                            },
                                            onClick = {
                                                contextMenuDebtId = null
                                                viewModel.deleteDebtEntry(debtWithPayments.entry.id)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                } // end PullToRefreshBox
            }

            // AddDebt sheet
            if (showAddDebt) {
                AddDebtSheet(
                    personId = viewModel.personId,
                    onDismiss = { showAddDebt = false },
                    onSaved = {
                        showAddDebt = false
                        viewModel.refresh()
                    }
                )
            }

            // Edit debt sheet — opened via 2-second long press on a DebtCard
            val currentEditDebt = editDebtEntry
            if (currentEditDebt != null) {
                AddDebtSheet(
                    personId = currentEditDebt.personId,
                    existingDebt = currentEditDebt,
                    onDismiss = { editDebtEntry = null },
                    onSaved = {
                        editDebtEntry = null
                        viewModel.refresh()
                    }
                )
            }

            // AddPayment sheet
            val currentPaymentDebtId = paymentDebtId
            if (currentPaymentDebtId != null) {
                val debtWithPayments = state.debts.firstOrNull { it.entry.id == currentPaymentDebtId }
                if (debtWithPayments != null) {
                    AddPaymentSheet(
                        debtEntryId = currentPaymentDebtId,
                        remaining = debtWithPayments.remaining,
                        personName = state.person.name,
                        isOwedToMe = debtWithPayments.entry.isOwedToMe,
                        currency = debtWithPayments.entry.currency,
                        onDismiss = { paymentDebtId = null },
                        onSaved = {
                            paymentDebtId = null
                            if (state.person.name.trim().equals("nos", ignoreCase = true)) {
                                kissDirection = debtWithPayments.entry.isOwedToMe
                                showKissEgg = true
                            }
                        }
                    )
                }
            }

            // Settlement sheet
            val currentSettlementDirection = settlementDirection
            if (currentSettlementDirection != null) {
                SettlementSheet(
                    personId = viewModel.personId,
                    personName = state.person.name,
                    isOwedToMe = currentSettlementDirection,
                    onDismiss = { settlementDirection = null },
                    onSuccess = { _ ->
                        settlementDirection = null
                        if (state.person.name.trim().equals("nos", ignoreCase = true)) {
                            kissDirection = currentSettlementDirection
                            showKissEgg = true
                        }
                    }
                )
            }

            // Edit person sheet — opened via the pencil icon in the TopAppBar
            if (showEditPerson) {
                EditPersonSheet(
                    person = state.person,
                    onDismiss = { showEditPerson = false },
                    onSaved = { showEditPerson = false }
                )
            }

            // Import dialog — paste a BugList share-text to replace all entries for this person
            if (showImportDialog) {
                ImportDebtListDialog(
                    importText = importText,
                    isRunning = importState is ImportUiState.Running,
                    onTextChange = { importText = it },
                    onImport = { viewModel.importDebtList(importText) },
                    onDismiss = {
                        if (importState !is ImportUiState.Running) {
                            showImportDialog = false
                            importText = ""
                        }
                    }
                )
            }

            if (showCouple) {
                CoupleSheet(
                    personName = state.person.name,
                    link = pairing,
                    code = coupleCode,
                    error = coupleError,
                    busy = coupleBusy,
                    synced = coupleSynced,
                    onStart = { viewModel.startCoupling(false) },
                    onAccept = viewModel::acceptCoupling,
                    onClaim = viewModel::claimRole,
                    onUnlink = {
                        viewModel.unlinkCoupling()
                        showCouple = false
                    },
                    onSyncNow = { viewModel.refresh() },
                    onDismiss = {
                        showCouple = false
                        viewModel.clearCoupleCode()
                    }
                )
            }

            // Non-blocking MVP celebration; totals include all historical entries.
            if (showKissEgg) {
                NosMvpOverlay(
                    summaries = state.repaymentSummaries.filter { it.isOwedToMe == kissDirection },
                    onFinished = { showKissEgg = false }
                )
            }
        }
    }
}

/**
 * Dialog for importing a debt list by pasting the BugList share-text format.
 *
 * The user pastes the text (e.g., from a WhatsApp message) into the text field and taps
 * "IMPORTIEREN". All existing entries for this person are replaced by the parsed list.
 *
 * Format example (as produced by double-tap on balance):
 * ```
 * Schulden mit NOS – Offen
 *
 * • 30.03.26 | +€ 310,00 [Cal]
 *   ↳ 28.03.26 | € 50,00 · Anzahlung
 * • 27.03.26 | -€ 50,00
 *
 * Gesamt: +€ 260,00
 * ```
 */
@Composable
private fun ImportDebtListDialog(
    importText: String,
    isRunning: Boolean,
    onTextChange: (String) -> Unit,
    onImport: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = com.buglist.presentation.theme.LocalBugListPalette.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.Surface,
        title = {
            Text(
                stringResource(R.string.person_detail_import_title),
                fontFamily = OswaldFontFamily,
                fontWeight = FontWeight.Bold,
                color = colors.Platinum
            )
        },
        text = {
            Column {
                Text(
                    stringResource(R.string.person_detail_import_hint),
                    fontFamily = RobotoCondensedFontFamily,
                    fontSize = 13.sp,
                    color = colors.Muted
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = importText,
                    onValueChange = onTextChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    enabled = !isRunning,
                    placeholder = {
                        Text(
                            stringResource(R.string.person_detail_import_placeholder),
                            fontFamily = RobotoCondensedFontFamily,
                            fontSize = 12.sp,
                            color = colors.Muted
                        )
                    },
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontFamily = RobotoCondensedFontFamily,
                        fontSize = 13.sp,
                        color = colors.Platinum
                    ),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.Gold,
                        unfocusedBorderColor = colors.Muted,
                        cursorColor = colors.Gold
                    )
                )
                if (isRunning) {
                    Spacer(Modifier.height(8.dp))
                    CircularProgressIndicator(
                        color = colors.Gold,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onImport,
                enabled = importText.isNotBlank() && !isRunning
            ) {
                Text(
                    stringResource(R.string.person_detail_import_action),
                    fontFamily = OswaldFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = if (importText.isNotBlank() && !isRunning)
                        colors.Gold else colors.Muted
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isRunning) {
                Text(
                    stringResource(R.string.action_cancel),
                    color = colors.Muted
                )
            }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PersonDetailHeader(
    person: Person,
    reliabilityScore: Int,
    syncRole: com.buglist.domain.model.SyncRole?,
    onSecretTap: () -> Unit
) {
    val colors = com.buglist.presentation.theme.LocalBugListPalette.current

    var nameTaps by remember { mutableIntStateOf(0) }
    var lastNameTap by remember { mutableLongStateOf(0L) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.Surface)
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        // Reliability ring around avatar — red < 40, orange < 75, green >= 75
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(64.dp)
        ) {
            val ringColor = when {
                reliabilityScore >= 75 -> colors.DebtGreen
                reliabilityScore >= 40 -> colors.Orange
                else                   -> colors.DebtRed
            }
            val sweep = (reliabilityScore.coerceIn(0, 100) / 100f) * 360f
            Canvas(modifier = Modifier.size(64.dp)) {
                // Background track
                drawArc(
                    color = colors.Divider,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
                // Progress arc
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            PersonAvatar(
                name = person.name,
                avatarColor = person.avatarColor,
                size = 54.dp,
                avatarImagePath = person.avatarImagePath
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = person.name.uppercase(),
            fontFamily = OswaldFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            color = colors.Platinum,
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                val now = System.currentTimeMillis()
                nameTaps = if (now - lastNameTap > 2_000L) 1 else nameTaps + 1
                lastNameTap = now
                if (nameTaps >= 10) {
                    nameTaps = 0
                    onSecretTap()
                }
            }
        )
        if (syncRole == com.buglist.domain.model.SyncRole.HOST ||
            syncRole == com.buglist.domain.model.SyncRole.GUEST
        ) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(
                    if (syncRole == com.buglist.domain.model.SyncRole.HOST) {
                        R.string.couple_badge_host
                    } else {
                        R.string.couple_badge_view
                    }
                ),
                fontFamily = OswaldFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = colors.Gold
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PersonDetailBalance(
    debts: List<DebtEntryWithPayments>,
    hasOpenDebtsOwedToMe: Boolean,
    hasOpenDebtsIOwe: Boolean,
    canEdit: Boolean,
    onSettleOwedToMe: () -> Unit,
    onSettleIOwe: () -> Unit,
    onLongPressBalance: () -> Unit,
    onDoubleTapBalance: () -> Unit
) {
    val colors = com.buglist.presentation.theme.LocalBugListPalette.current

    val netBalance = debts.sumOf { dwp ->
        val amount = when (dwp.entry.status) {
            DebtStatus.OPEN, DebtStatus.PARTIAL -> dwp.remaining
            DebtStatus.PAID -> dwp.entry.amount
            DebtStatus.CANCELLED -> 0.0
        }
        if (dwp.entry.isOwedToMe) amount else -amount
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.Surface)
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        // Long press → copy balance | Double tap → copy full tab history
        AmountText(
            amount = netBalance,
            fontSize = 48.sp,
            modifier = Modifier.combinedClickable(
                onClick = {},
                onLongClick = onLongPressBalance,
                onDoubleClick = onDoubleTapBalance
            )
        )
        Text(
            text = "Gedrückt halten = Summe  •  2× tippen = Detaillierte Liste",
            fontFamily = RobotoCondensedFontFamily,
            fontSize = 10.sp,
            color = colors.Muted.copy(alpha = 0.6f)
        )

        if (canEdit && (hasOpenDebtsOwedToMe || hasOpenDebtsIOwe)) {
            Spacer(Modifier.height(16.dp))
            if (hasOpenDebtsOwedToMe && hasOpenDebtsIOwe) {
                // Both directions have open debts — show two smaller buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onSettleOwedToMe,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.DebtGreen,
                            contentColor = colors.Background
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settlement_button_label),
                            fontFamily = OswaldFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = onSettleIOwe,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.DebtRed,
                            contentColor = colors.Platinum
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settlement_button_label),
                            fontFamily = OswaldFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                    }
                }
            } else {
                // Single direction — full-width button, color depends on direction
                val onClick = if (hasOpenDebtsOwedToMe) onSettleOwedToMe else onSettleIOwe
                val buttonColor = if (hasOpenDebtsOwedToMe) colors.DebtGreen else colors.DebtRed
                val textColor = if (hasOpenDebtsOwedToMe) colors.Background else colors.Platinum
                Button(
                    onClick = onClick,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = buttonColor,
                        contentColor = textColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settlement_button_label),
                        fontFamily = OswaldFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun DebtTabRow(activeTab: DebtTab, onTabChange: (DebtTab) -> Unit) {
    val colors = com.buglist.presentation.theme.LocalBugListPalette.current

    val tabs = listOf(
        DebtTab.OPEN to stringResource(R.string.person_detail_tab_open),
        DebtTab.PAID to stringResource(R.string.person_detail_tab_paid),
        DebtTab.ALL to stringResource(R.string.person_detail_tab_all)
    )
    val selectedIndex = tabs.indexOfFirst { it.first == activeTab }

    TabRow(
        selectedTabIndex = selectedIndex,
        containerColor = colors.Surface,
        contentColor = colors.Gold,
        indicator = { tabPositions ->
            SecondaryIndicator(
                Modifier.tabIndicatorOffset(tabPositions[selectedIndex]),
                color = colors.Gold
            )
        }
    ) {
        tabs.forEachIndexed { index, (tab, label) ->
            Tab(
                selected = selectedIndex == index,
                onClick = { onTabChange(tab) },
                modifier = Modifier.height(56.dp),
                text = {
                    Text(
                        text = label.uppercase(),
                        fontFamily = OswaldFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 2.sp,
                        color = if (selectedIndex == index) colors.Gold else colors.Muted
                    )
                }
            )
        }
    }
}

/**
 * Debt card with swipe gestures and a standard long-press context menu.
 *
 * Gestures:
 * - Tap           → expand/collapse ([onTap])
 * - Swipe right   → open edit sheet ([onSwipeRight])
 * - Swipe left    → open partial payment sheet ([onSwipeLeft])
 * - Long press    → system-standard duration (~500 ms), triggers [onContextMenu]
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun SwipeableDebtCard(
    debtWithPayments: DebtEntryWithPayments,
    expanded: Boolean,
    onTap: () -> Unit,
    onContextMenu: () -> Unit,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = com.buglist.presentation.theme.LocalBugListPalette.current

    val haptic = LocalHapticFeedback.current
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> { onSwipeRight(); false }
                SwipeToDismissBoxValue.EndToStart -> { onSwipeLeft(); false }
                SwipeToDismissBoxValue.Settled -> false
            }
        },
        // Require 60% of the item width to be swiped before triggering —
        // prevents accidental activation from casual scrolling touches.
        positionalThreshold = { totalDistance -> totalDistance * 0.60f }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromEndToStart = debtWithPayments.entry.status in listOf(DebtStatus.OPEN, DebtStatus.PARTIAL),
        backgroundContent = {
            val direction = dismissState.dismissDirection
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Swipe right → edit (Gold)
                if (direction == SwipeToDismissBoxValue.StartToEnd) {
                    Text(
                        stringResource(R.string.person_detail_swipe_edit),
                        fontFamily = OswaldFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = colors.Gold
                    )
                }
                Spacer(Modifier.weight(1f))
                // Swipe left → partial payment (Orange)
                if (direction == SwipeToDismissBoxValue.EndToStart) {
                    Text(
                        stringResource(R.string.person_detail_swipe_partial_payment),
                        fontFamily = OswaldFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = colors.Orange
                    )
                }
            }
        },
        modifier = modifier
    ) {
        // Pass onClick = null so DebtCard doesn't add its own clickable.
        // combinedClickable handles both tap and long-press with system-standard timing.
        DebtCard(
            debtWithPayments = debtWithPayments,
            expanded = expanded,
            onClick = null,
            modifier = Modifier.combinedClickable(
                onClick = onTap,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onContextMenu()
                }
            )
        )
    }
}

// ---------------------------------------------------------------------------
// Clipboard / Share helpers
// ---------------------------------------------------------------------------

/**
 * Returns the net balance of [debts] as a plain-text string suitable for copying.
 * Example: "+€ 150,00" or "-€ 42,50"
 */
private fun buildBalanceText(debts: List<DebtEntryWithPayments>): String {
    val net = debts.sumOf { dwp ->
        val amount = when (dwp.entry.status) {
            DebtStatus.OPEN, DebtStatus.PARTIAL -> dwp.remaining
            DebtStatus.PAID -> dwp.entry.amount
            DebtStatus.CANCELLED -> 0.0
        }
        if (dwp.entry.isOwedToMe) amount else -amount
    }
    val currency = debts.firstOrNull()?.entry?.currency ?: "EUR"
    val symbol = currencySymbol(currency)
    val sign = if (net >= 0) "+" else ""
    return "$sign$symbol ${String.format(Locale.GERMAN, "%.2f", kotlin.math.abs(net))}"
}

/**
 * Builds a messenger-ready formatted debt history for [personName] and the current [activeTab].
 *
 * Format example:
 * ```
 * Schulden mit MIKE – Offen
 *
 * 01.03.26  Poker Night       +€ 50,00
 * 15.02.26  Drinks            -€ 20,00
 * 10.02.26  —                +€ 100,00
 *
 * Gesamt: +€ 130,00
 * ```
 */
/**
 * Builds a WhatsApp-friendly share text for the current tab's debt list.
 *
 * Design rules:
 *  - No space-based column alignment (proportional font in messengers breaks it).
 *  - Each entry on its own line: `• DD.MM.YY | [sign][symbol] [amount]`
 *  - Description and tags appended inline after ` · ` when present.
 *  - Short enough per line that even a narrow phone won't wrap mid-entry.
 */
private fun buildShareText(
    personName: String,
    activeTab: DebtTab,
    debts: List<DebtEntryWithPayments>
): String {
    if (activeTab == DebtTab.PAID) {
        val dateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.GERMAN)
        return buildString {
            appendLine("Tilgungen mit ${personName.uppercase()}")
            repaymentHistory(debts).forEach { item ->
                val direction = if (item.payment == null) "Als bezahlt markiert"
                    else if (item.debt.entry.isOwedToMe) "Tilgung erhalten" else "Tilgung gezahlt"
                val date = item.date?.let { dateFormat.format(Date(it)) } ?: "Datum nicht erfasst"
                appendLine("• $date | $direction | ${com.buglist.presentation.components.formatAmount(item.amount, item.debt.entry.currency)}")
            }
        }.trimEnd()
    }
    val tabLabel = when (activeTab) {
        DebtTab.OPEN -> "Offen"
        DebtTab.PAID -> "Bezahlt"
        DebtTab.ALL  -> "Alle"
    }
    val currency = debts.firstOrNull()?.entry?.currency ?: "EUR"
    val symbol = currencySymbol(currency)
    val df = SimpleDateFormat("dd.MM.yy", Locale.GERMAN)

    return buildString {
        appendLine("Schulden mit ${personName.uppercase()} – $tabLabel")
        appendLine()
        // CANCELLED entries are excluded — they cannot be meaningfully re-imported
        debts.filter { it.entry.status != DebtStatus.CANCELLED }.forEach { dwp ->
            val date = df.format(Date(dwp.entry.date))
            // Always export the original amount (not remaining) so the import can reconstruct
            // the entry + payments losslessly. For OPEN entries this equals the remaining.
            val raw = dwp.entry.amount
            val signed = if (dwp.entry.isOwedToMe) raw else -raw
            val sign = if (signed >= 0) "+" else "-"
            val amount = "$sign$symbol ${String.format(Locale.GERMAN, "%.2f", kotlin.math.abs(signed))}"

            // Optional description and tags — appended after a middle-dot separator
            val desc = dwp.entry.description?.trim()?.takeIf { it.isNotBlank() }
            val tags = dwp.entry.tags.takeIf { it.isNotEmpty() }?.joinToString(", ")

            val meta = buildString {
                if (desc != null) append(" · $desc")
                if (tags != null) append(" [$tags]")
            }

            appendLine("• $date | $amount$meta")
            if (dwp.entry.status == DebtStatus.PAID) {
                val completed = dwp.paidAt?.let {
                    SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.GERMAN).format(Date(it))
                }
                appendLine(if (completed != null) "  Vollständig bezahlt am $completed"
                    else "  Als bezahlt erfasst – Bezahldatum nicht erfasst")
            }

            // Payment lines — oldest first so import applies them in chronological order
            val sortedPayments = dwp.payments.sortedBy { it.date }
            if (sortedPayments.isNotEmpty()) {
                sortedPayments.forEach { payment ->
                    val payDate = df.format(Date(payment.date))
                    val payAmount = String.format(Locale.GERMAN, "%.2f", payment.amount)
                    val noteMeta = payment.note?.trim()
                        ?.takeIf { it.isNotBlank() }
                        ?.let { " · $it" } ?: ""
                    appendLine("  ↳ $payDate | $symbol $payAmount$noteMeta")
                }
            } else if (dwp.entry.status == DebtStatus.PAID) {
                // Entry was marked paid directly (no individual payment records).
                // Add a synthetic payment line so import can reconstruct PAID status.
                val payDate = df.format(Date(dwp.entry.date))
                val payAmount = String.format(Locale.GERMAN, "%.2f", dwp.entry.amount)
                appendLine("  ↳ $payDate | $symbol $payAmount")
            }
        }
        appendLine()
        // Gesamt = net outstanding balance (remaining-based), not sum of entry amounts
        append("Gesamt: ${buildBalanceText(debts)}")
    }
}

/** Maps ISO currency code to display symbol. Falls back to the code itself. */
private fun currencySymbol(code: String): String = when (code.uppercase()) {
    "EUR" -> "€"
    "USD" -> "$"
    "GBP" -> "£"
    "CHF" -> "CHF"
    else  -> code
}
