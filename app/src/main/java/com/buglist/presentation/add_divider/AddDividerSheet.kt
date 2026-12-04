package com.buglist.presentation.add_divider

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buglist.R
import com.buglist.domain.model.Divider
import com.buglist.domain.model.DividerLineStyle
import com.buglist.presentation.components.GoldButton
import com.buglist.presentation.dashboard.DividerRow
import com.buglist.presentation.theme.OswaldFontFamily
import com.buglist.presentation.theme.RobotoCondensedFontFamily

/** Preset color palette offered in the divider color picker. */
private val PRESET_COLORS = listOf(
    0xFF7AD7F0.toInt(), // Neon cyan
    0xFFE5E4E2.toInt(), // Platinum
    0xFFFF3B3B.toInt(), // DebtRed
    0xFF00E676.toInt(), // DebtGreen
    0xFF666666.toInt(), // Muted
    0xFFFFFFFF.toInt(), // White
    0xFFFF9500.toInt(), // Orange
    0xFF5856D6.toInt(), // Purple
    0xFF007AFF.toInt(), // Blue
    0xFFFF2D55.toInt(), // Pink
)

/**
 * Bottom sheet for creating or editing a divider separator in the crew list.
 *
 * ## Modes
 * - **Create** (`existingDivider = null`): saves a new divider via [AddDividerViewModel.saveDivider].
 * - **Edit** (`existingDivider != null`): pre-populates fields and calls [AddDividerViewModel.updateDivider].
 *
 * ## Controls
 * - Label text field (max 40 chars, optional)
 * - 10-color preset swatch row
 * - 7 style chips (SOLID · DASHED · THICK · DIAMOND_STAR · BRACKET · ARROW · DIAMOND_FLANKED)
 * - Live preview updates on every change
 *
 * @param existingDivider  If non-null, the sheet opens in edit mode pre-filled with this divider.
 * @param onDismiss        Called when the sheet is closed without saving.
 * @param onSaved          Called after a successful save/update with the divider's ID.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDividerSheet(
    existingDivider: Divider? = null,
    onDismiss: () -> Unit,
    onSaved: (Long) -> Unit,
    viewModel: AddDividerViewModel = hiltViewModel()
) {
    val colors = com.buglist.presentation.theme.LocalBugListPalette.current

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditMode = existingDivider != null

    // Initialise form state — overwrite with existingDivider values in edit mode.
    var label     by rememberSaveable { mutableStateOf(existingDivider?.label ?: "") }
    var color     by rememberSaveable { mutableIntStateOf(existingDivider?.color ?: PRESET_COLORS[0]) }
    var lineStyle by rememberSaveable { mutableStateOf(existingDivider?.lineStyle ?: DividerLineStyle.SOLID) }

    // Reset stale VM state whenever the sheet opens for a new divider.
    LaunchedEffect(existingDivider?.id) {
        viewModel.reset()
    }

    LaunchedEffect(uiState) {
        if (uiState is AddDividerUiState.Success) {
            viewModel.reset()
            onSaved((uiState as AddDividerUiState.Success).dividerId)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.Surface
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {

            // ── Title ────────────────────────────────────────────────────────
            Text(
                text = if (isEditMode)
                    stringResource(R.string.edit_divider_title)
                else
                    stringResource(R.string.add_divider_title),
                fontFamily = OswaldFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = colors.Gold
            )
            Spacer(Modifier.height(20.dp))

            // ── Live Preview ─────────────────────────────────────────────────
            SectionLabel(stringResource(R.string.add_divider_preview_label))
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.SurfaceHigh)
                    .padding(vertical = 4.dp)
            ) {
                DividerRow(
                    divider = Divider(
                        label = label,
                        color = color,
                        lineStyle = lineStyle
                    )
                )
            }

            Spacer(Modifier.height(20.dp))

            // ── Label input ──────────────────────────────────────────────────
            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor   = colors.Gold,
                unfocusedBorderColor = colors.Divider,
                focusedTextColor     = colors.Platinum,
                unfocusedTextColor   = colors.Platinum,
                cursorColor          = colors.Gold
            )
            OutlinedTextField(
                value = label,
                onValueChange = { if (it.length <= 40) label = it },
                label = {
                    Text(
                        stringResource(R.string.add_divider_label_hint),
                        fontFamily = RobotoCondensedFontFamily,
                        color = colors.Muted
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(20.dp))

            // ── Color picker ─────────────────────────────────────────────────
            SectionLabel(stringResource(R.string.add_divider_color_label))
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(PRESET_COLORS) { presetColor ->
                    ColorSwatch(
                        color = Color(presetColor),
                        selected = color == presetColor,
                        onClick = { color = presetColor }
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // ── Line style picker (7 styles) ─────────────────────────────────
            SectionLabel(stringResource(R.string.add_divider_style_label))
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DividerLineStyle.entries) { style ->
                    val chipLabel = when (style) {
                        DividerLineStyle.SOLID           -> stringResource(R.string.divider_style_solid)
                        DividerLineStyle.DASHED          -> stringResource(R.string.divider_style_dashed)
                        DividerLineStyle.THICK           -> stringResource(R.string.divider_style_thick)
                        DividerLineStyle.DIAMOND_STAR    -> stringResource(R.string.divider_style_diamond_star)
                        DividerLineStyle.BRACKET         -> stringResource(R.string.divider_style_bracket)
                        DividerLineStyle.ARROW           -> stringResource(R.string.divider_style_arrow)
                        DividerLineStyle.DIAMOND_FLANKED -> stringResource(R.string.divider_style_diamond_flanked)
                    }
                    FilterChip(
                        selected = lineStyle == style,
                        onClick = { lineStyle = style },
                        label = {
                            Text(
                                text = chipLabel,
                                fontFamily = OswaldFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.Gold,
                            selectedLabelColor     = colors.Background,
                            containerColor         = colors.SurfaceHigh,
                            labelColor             = colors.Platinum
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled             = true,
                            selected            = lineStyle == style,
                            selectedBorderColor = colors.Gold,
                            borderColor         = colors.Divider
                        )
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // ── Error ────────────────────────────────────────────────────────
            if (uiState is AddDividerUiState.Error) {
                Text(
                    text = (uiState as AddDividerUiState.Error).message,
                    fontFamily = RobotoCondensedFontFamily,
                    fontSize = 13.sp,
                    color = colors.DebtRed
                )
                Spacer(Modifier.height(8.dp))
            }

            // ── Save button ──────────────────────────────────────────────────
            GoldButton(
                text = stringResource(R.string.action_save),
                onClick = {
                    if (isEditMode) {
                        viewModel.updateDivider(
                            id        = existingDivider!!.id,
                            label     = label,
                            color     = color,
                            lineStyle = lineStyle,
                            sortIndex = existingDivider.sortIndex
                        )
                    } else {
                        viewModel.saveDivider(label, color, lineStyle)
                    }
                },
                enabled = uiState !is AddDividerUiState.Loading,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

// ── Private helpers ───────────────────────────────────────────────────────────

@Composable
private fun SectionLabel(text: String) {
    val colors = com.buglist.presentation.theme.LocalBugListPalette.current

    Text(
        text = text,
        fontFamily = OswaldFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        color = colors.Muted,
        letterSpacing = 2.sp
    )
}

/**
 * Circular color swatch with a check-mark when [selected].
 */
@Composable
private fun ColorSwatch(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = com.buglist.presentation.theme.LocalBugListPalette.current

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(color)
            .then(
                if (selected) Modifier.border(2.dp, colors.Platinum, CircleShape)
                else Modifier.border(1.dp, colors.Divider, CircleShape)
            )
            .clickable(onClick = onClick)
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = if (color.luminance() > 0.5f) Color.Black else Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/** Perceived luminance (0 = black, 1 = white). */
private fun Color.luminance(): Float =
    0.2126f * red + 0.7152f * green + 0.0722f * blue
