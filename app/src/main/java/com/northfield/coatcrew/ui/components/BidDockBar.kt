package com.northfield.coatcrew.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.northfield.coatcrew.R
import com.northfield.coatcrew.domain.model.BidCalculationResult
import com.northfield.coatcrew.ui.theme.CoatCrewMonoMetricStyle
import java.util.Locale

@Composable
fun BidDockBar(
    calculation: BidCalculationResult,
    onOpenBidSheet: () -> Unit,
    onQuickSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .clickable(onClick = onOpenBidSheet)
            .testTag("bid_dock_bar"),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DockMetricItem(
                    label = stringResource(R.string.metric_primer_gal),
                    value = "${calculation.primerBuckets.purchaseGallons} gal",
                    testTag = "txt_dock_primer",
                    modifier = Modifier.weight(1f),
                )
                DockMetricItem(
                    label = stringResource(R.string.metric_finish_gal),
                    value = "${calculation.finishBuckets.purchaseGallons} gal",
                    testTag = "txt_dock_finish",
                    modifier = Modifier.weight(1f),
                )
                DockMetricItem(
                    label = stringResource(R.string.metric_crew_hours),
                    value = String.format(Locale.US, "%.1f hr", calculation.totalCrewHours),
                    testTag = "txt_dock_hours",
                    modifier = Modifier.weight(1f),
                )
                DockMetricItem(
                    label = stringResource(R.string.metric_bid_total),
                    value = String.format(Locale.US, "$%.0f", calculation.clientBidTotal),
                    highlight = true,
                    testTag = "txt_dock_total",
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.dock_tap_expand),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(
                    onClick = onQuickSave,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_quick_save"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Save,
                        contentDescription = stringResource(R.string.action_save_bid),
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Button(
                    onClick = onOpenBidSheet,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_open_bid_sheet"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ReceiptLong,
                        contentDescription = null,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_bid_sheet),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun DockMetricItem(
    label: String,
    value: String,
    testTag: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        AnimatedContent(targetState = value, label = testTag) { target ->
            Text(
                text = target,
                style = CoatCrewMonoMetricStyle.copy(
                    fontSize = MaterialTheme.typography.titleMedium.fontSize,
                    fontWeight = FontWeight.Bold,
                ),
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag(testTag),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
