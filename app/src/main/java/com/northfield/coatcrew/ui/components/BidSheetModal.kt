package com.northfield.coatcrew.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.northfield.coatcrew.R
import com.northfield.coatcrew.domain.model.BidCalculationResult
import com.northfield.coatcrew.domain.model.PaintBid
import com.northfield.coatcrew.ui.theme.CoatCrewMonoMetricStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun BidSheetModal(
    bid: PaintBid,
    calculation: BidCalculationResult,
    isProActive: Boolean,
    onDismiss: () -> Unit,
    onUpdateMetadata: (String, String) -> Unit,
    onUpdatePricing: (Double, Double, Double) -> Unit,
    onSaveBid: () -> Unit,
    onExportCsv: () -> Unit,
    onShareText: () -> Unit,
    onExportPdf: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.bid_sheet_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.testTag("txt_bid_sheet_title"),
            )
            OutlinedTextField(
                value = bid.projectName,
                onValueChange = { onUpdateMetadata(it, bid.clientName) },
                label = { Text(stringResource(R.string.label_project_name)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_project_name"),
            )
            OutlinedTextField(
                value = bid.clientName,
                onValueChange = { onUpdateMetadata(bid.projectName, it) },
                label = { Text(stringResource(R.string.label_client_name)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_client_name"),
            )
            PricingSlidersCard(bid = bid, onUpdatePricing = onUpdatePricing)
            BidFinancialSummaryCard(calculation = calculation)
            SheenScheduleCard(calculation = calculation)
            BidActionButtons(
                isProActive = isProActive,
                onSaveBid = onSaveBid,
                onExportCsv = onExportCsv,
                onShareText = onShareText,
                onExportPdf = onExportPdf,
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun BidActionButtons(
    isProActive: Boolean,
    onSaveBid: () -> Unit,
    onExportCsv: () -> Unit,
    onShareText: () -> Unit,
    onExportPdf: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = onSaveBid,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_save_bid"),
        ) {
            Icon(Icons.Outlined.Save, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_save_bid), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onExportCsv,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_export_csv"),
        ) {
            Icon(Icons.Outlined.TableChart, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_export_csv), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = onShareText,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_share_quote"),
        ) {
            Icon(Icons.Outlined.Share, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_share_quote), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Button(
            onClick = onExportPdf,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_export_pdf"),
        ) {
            Icon(
                imageVector = if (isProActive) Icons.Outlined.PictureAsPdf else Icons.Outlined.Lock,
                contentDescription = null,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_export_pdf), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PricingSlidersCard(
    bid: PaintBid,
    onUpdatePricing: (Double, Double, Double) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.bid_pricing_section),
                style = MaterialTheme.typography.titleSmall,
            )
            SliderMetricRow(
                label = stringResource(R.string.bid_hourly_rate),
                valueText = String.format(Locale.US, "$%.0f/hr", bid.hourlyCrewRate),
                value = bid.hourlyCrewRate.toFloat(),
                range = 25f..160f,
                sliderTag = "slider_hourly_rate",
                onChange = { onUpdatePricing(it.toDouble(), bid.overheadPercent, bid.grossMarginPercent) },
            )
            SliderMetricRow(
                label = stringResource(R.string.bid_overhead_pct),
                valueText = String.format(Locale.US, "%.0f%%", bid.overheadPercent),
                value = bid.overheadPercent.toFloat(),
                range = 0f..35f,
                sliderTag = "slider_overhead_pct",
                onChange = { onUpdatePricing(bid.hourlyCrewRate, it.toDouble(), bid.grossMarginPercent) },
            )
            SliderMetricRow(
                label = stringResource(R.string.bid_margin_pct),
                valueText = String.format(Locale.US, "%.0f%%", bid.grossMarginPercent),
                value = bid.grossMarginPercent.toFloat(),
                range = 5f..60f,
                sliderTag = "slider_margin_pct",
                onChange = { onUpdatePricing(bid.hourlyCrewRate, bid.overheadPercent, it.toDouble()) },
            )
        }
    }
}

@Composable
private fun SliderMetricRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    sliderTag: String,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = valueText,
                style = CoatCrewMonoMetricStyle.copy(
                    fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                ),
            )
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.testTag(sliderTag),
        )
    }
}

@Composable
private fun BidFinancialSummaryCard(calculation: BidCalculationResult) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FinancialLine(stringResource(R.string.bid_material_cost), calculation.materialCost)
            FinancialLine(stringResource(R.string.bid_labor_cost), calculation.laborCost)
            FinancialLine(stringResource(R.string.bid_overhead_cost), calculation.overheadCost)
            FinancialLine(stringResource(R.string.bid_profit_amount), calculation.netProfit)
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.metric_bid_total), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = String.format(Locale.US, "$%.2f", calculation.clientBidTotal),
                    style = CoatCrewMonoMetricStyle.copy(
                        fontSize = MaterialTheme.typography.titleLarge.fontSize,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("txt_sheet_bid_total"),
                )
            }
        }
    }
}

@Composable
private fun FinancialLine(label: String, amount: Double) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = String.format(Locale.US, "$%.2f", amount),
            style = CoatCrewMonoMetricStyle.copy(
                fontSize = MaterialTheme.typography.bodyMedium.fontSize,
            ),
        )
    }
}

@Composable
private fun SheenScheduleCard(calculation: BidCalculationResult) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.bid_sheen_schedule), style = MaterialTheme.typography.titleSmall)
            calculation.surfaceBreakdowns.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${row.surfaceName} • ${row.sheen.name}",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            "P:%.1fg F:%.1fg %.1fhr",
                            row.primerGallons,
                            row.finishGallons,
                            row.totalHours,
                        ),
                        style = CoatCrewMonoMetricStyle.copy(
                            fontSize = MaterialTheme.typography.labelMedium.fontSize,
                        ),
                    )
                }
            }
        }
    }
}
