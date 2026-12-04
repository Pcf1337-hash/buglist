package com.buglist.presentation.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

/**
 * Horizontal progress bar showing how much of a debt has been paid.
 *
 * Gold fill = amount paid. Dark gray = remaining.
 * Visible only when [totalPaid] > 0 (PARTIAL or PAID states).
 *
 * @param totalPaid   Amount already paid.
 * @param totalAmount Original debt amount.
 * @param modifier    Optional layout modifier.
 */
@Composable
fun PaymentProgressBar(
    totalPaid: Double,
    totalAmount: Double,
    modifier: Modifier = Modifier
) {
    val colors = com.buglist.presentation.theme.LocalBugListPalette.current

    val progress = if (totalAmount > 0.0) {
        (totalPaid / totalAmount).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = progress,
        animationSpec = androidx.compose.animation.core.tween(if (com.buglist.presentation.theme.LocalMotionEnabled.current) 450 else 0),
        label = "repayment_progress"
    )
    LinearProgressIndicator(
        progress = { animatedProgress },
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp)),
        color = colors.Gold,
        trackColor = colors.Divider,
    )
}
