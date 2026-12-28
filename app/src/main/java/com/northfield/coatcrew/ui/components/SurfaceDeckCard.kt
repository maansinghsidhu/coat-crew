package com.northfield.coatcrew.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.northfield.coatcrew.R
import com.northfield.coatcrew.domain.model.ApplicationMethod
import com.northfield.coatcrew.domain.model.CanvasZone
import com.northfield.coatcrew.domain.model.FinishSheen
import com.northfield.coatcrew.domain.model.PaintSkuPreset
import com.northfield.coatcrew.domain.model.PaintSurface
import com.northfield.coatcrew.domain.model.PrepTier
import com.northfield.coatcrew.domain.model.SubstrateType
import com.northfield.coatcrew.domain.model.SurfaceMode
import com.northfield.coatcrew.domain.model.SurfaceQuoteBreakdown
import com.northfield.coatcrew.ui.theme.CoatCrewMonoMetricStyle
import java.util.Locale

@Composable
fun SurfaceDeckCard(
    surface: PaintSurface,
    breakdown: SurfaceQuoteBreakdown,
    allPresets: List<PaintSkuPreset>,
    isProActive: Boolean,
    canRemove: Boolean,
    onUpdateSurface: ((PaintSurface) -> PaintSurface) -> Unit,
    onToggleMode: (SurfaceMode) -> Unit,
    onCycleZone: (CanvasZone) -> Unit,
    onRemoveSurface: () -> Unit,
    onRequirePro: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SurfaceHeaderRow(
            surface = surface,
            canRemove = canRemove,
            onRename = { name -> onUpdateSurface { it.copy(name = name) } },
            onToggleMode = onToggleMode,
            onRemoveSurface = onRemoveSurface,
        )

        RoomUnfoldCanvas(
            surface = surface,
            breakdown = breakdown,
            onCycleZone = onCycleZone,
        )

        DimensionsAndOpeningsCard(
            surface = surface,
            onUpdateSurface = onUpdateSurface,
        )

        SubstrateAndPhysicsCard(
            surface = surface,
            allPresets = allPresets,
            isProActive = isProActive,
            onUpdateSurface = onUpdateSurface,
            onRequirePro = onRequirePro,
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SurfaceHeaderRow(
    surface: PaintSurface,
    canRemove: Boolean,
    onRename: (String) -> Unit,
    onToggleMode: (SurfaceMode) -> Unit,
    onRemoveSurface: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = surface.name,
                    onValueChange = onRename,
                    label = { Text(stringResource(R.string.label_surface_name)) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_surface_name"),
                )
                if (canRemove) {
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = onRemoveSurface,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("btn_remove_surface"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.action_remove_surface),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = surface.mode == SurfaceMode.INTERIOR,
                    onClick = { onToggleMode(SurfaceMode.INTERIOR) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_mode_interior"),
                ) {
                    Text(text = stringResource(R.string.mode_interior), maxLines = 1)
                }
                SegmentedButton(
                    selected = surface.mode == SurfaceMode.EXTERIOR,
                    onClick = { onToggleMode(SurfaceMode.EXTERIOR) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_mode_exterior"),
                ) {
                    Text(text = stringResource(R.string.mode_exterior), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun DimensionsAndOpeningsCard(
    surface: PaintSurface,
    onUpdateSurface: ((PaintSurface) -> PaintSurface) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MetricStepperRow(
                label = stringResource(R.string.label_length_ft),
                valueText = String.format(Locale.US, "%.0f ft", surface.lengthFt),
                minusTag = "btn_length_minus",
                plusTag = "btn_length_plus",
                valueTag = "txt_length_val",
                onMinus = {
                    onUpdateSurface { it.copy(lengthFt = (it.lengthFt - 1.0).coerceAtLeast(4.0)) }
                },
                onPlus = {
                    onUpdateSurface { it.copy(lengthFt = (it.lengthFt + 1.0).coerceAtMost(120.0)) }
                },
            )

            if (surface.mode == SurfaceMode.INTERIOR) {
                MetricStepperRow(
                    label = stringResource(R.string.label_width_ft),
                    valueText = String.format(Locale.US, "%.0f ft", surface.widthFt),
                    minusTag = "btn_width_minus",
                    plusTag = "btn_width_plus",
                    valueTag = "txt_width_val",
                    onMinus = {
                        onUpdateSurface { it.copy(widthFt = (it.widthFt - 1.0).coerceAtLeast(4.0)) }
                    },
                    onPlus = {
                        onUpdateSurface { it.copy(widthFt = (it.widthFt + 1.0).coerceAtMost(120.0)) }
                    },
                )
            } else {
                MetricStepperRow(
                    label = stringResource(R.string.label_gable_ft),
                    valueText = String.format(Locale.US, "%.0f ft", surface.gablePeakFt),
                    minusTag = "btn_gable_minus",
                    plusTag = "btn_gable_plus",
                    valueTag = "txt_gable_val",
                    onMinus = {
                        onUpdateSurface { it.copy(gablePeakFt = (it.gablePeakFt - 1.0).coerceAtLeast(0.0)) }
                    },
                    onPlus = {
                        onUpdateSurface { it.copy(gablePeakFt = (it.gablePeakFt + 1.0).coerceAtMost(24.0)) }
                    },
                )
            }

            MetricStepperRow(
                label = stringResource(R.string.label_height_ft),
                valueText = String.format(Locale.US, "%.0f ft", surface.heightFt),
                minusTag = "btn_height_minus",
                plusTag = "btn_height_plus",
                valueTag = "txt_height_val",
                onMinus = {
                    onUpdateSurface { it.copy(heightFt = (it.heightFt - 1.0).coerceAtLeast(6.0)) }
                },
                onPlus = {
                    onUpdateSurface { it.copy(heightFt = (it.heightFt + 1.0).coerceAtMost(32.0)) }
                },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CompactCountStepper(
                    label = stringResource(R.string.label_doors),
                    count = surface.doorCount,
                    minusTag = "btn_doors_minus",
                    plusTag = "btn_doors_plus",
                    onMinus = {
                        onUpdateSurface { it.copy(doorCount = (it.doorCount - 1).coerceAtLeast(0)) }
                    },
                    onPlus = {
                        onUpdateSurface { it.copy(doorCount = (it.doorCount + 1).coerceAtMost(20)) }
                    },
                    modifier = Modifier.weight(1f),
                )
                CompactCountStepper(
                    label = stringResource(R.string.label_windows),
                    count = surface.windowCount,
                    minusTag = "btn_windows_minus",
                    plusTag = "btn_windows_plus",
                    onMinus = {
                        onUpdateSurface { it.copy(windowCount = (it.windowCount - 1).coerceAtLeast(0)) }
                    },
                    onPlus = {
                        onUpdateSurface { it.copy(windowCount = (it.windowCount + 1).coerceAtMost(30)) }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun SubstrateAndPhysicsCard(
    surface: PaintSurface,
    allPresets: List<PaintSkuPreset>,
    isProActive: Boolean,
    onUpdateSurface: ((PaintSurface) -> PaintSurface) -> Unit,
    onRequirePro: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.label_primer_coat),
                    style = MaterialTheme.typography.titleSmall,
                )
                Switch(
                    checked = surface.primerEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSurface { it.copy(primerEnabled = checked) }
                    },
                    modifier = Modifier.testTag("switch_primer"),
                )
            }

            Text(
                text = stringResource(R.string.label_substrate),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val substrates = if (surface.mode == SurfaceMode.INTERIOR) {
                    listOf(
                        SubstrateType.DRYWALL_PRIMED,
                        SubstrateType.DRYWALL_RAW,
                        SubstrateType.TEXTURED_PLASTER,
                        SubstrateType.RAW_WOOD,
                    )
                } else {
                    listOf(
                        SubstrateType.CLAPBOARD,
                        SubstrateType.STUCCO,
                        SubstrateType.BRICK,
                        SubstrateType.RAW_WOOD,
                    )
                }
                substrates.forEach { sub ->
                    FilterChip(
                        selected = surface.substrate == sub,
                        onClick = { onUpdateSurface { it.copy(substrate = sub) } },
                        label = { Text(substrateLabel(sub), maxLines = 1) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("chip_substrate_${sub.name.lowercase(Locale.US)}"),
                    )
                }
            }

            Text(
                text = stringResource(R.string.label_application),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = surface.applicationMethod == ApplicationMethod.BRUSH_ROLL,
                    onClick = {
                        onUpdateSurface { it.copy(applicationMethod = ApplicationMethod.BRUSH_ROLL) }
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_app_brush"),
                ) {
                    Text(stringResource(R.string.app_method_brush_roll), maxLines = 1)
                }
                SegmentedButton(
                    selected = surface.applicationMethod == ApplicationMethod.AIRLESS_SPRAY,
                    onClick = {
                        onUpdateSurface { it.copy(applicationMethod = ApplicationMethod.AIRLESS_SPRAY) }
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_app_spray"),
                ) {
                    Text(stringResource(R.string.app_method_airless_spray), maxLines = 1)
                }
            }

            Text(
                text = stringResource(R.string.label_prep_tier),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PrepTier.entries.forEach { tier ->
                    FilterChip(
                        selected = surface.prepTier == tier,
                        onClick = { onUpdateSurface { it.copy(prepTier = tier) } },
                        label = { Text(prepTierLabel(tier), maxLines = 1) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("chip_prep_${tier.name.lowercase(Locale.US)}"),
                    )
                }
            }

            Text(
                text = stringResource(R.string.label_sheen),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FinishSheen.entries.forEach { sheen ->
                    FilterChip(
                        selected = surface.finishSheen == sheen,
                        onClick = { onUpdateSurface { it.copy(finishSheen = sheen) } },
                        label = { Text(sheenLabel(sheen), maxLines = 1) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("chip_sheen_${sheen.name.lowercase(Locale.US)}"),
                    )
                }
            }

            Text(
                text = stringResource(R.string.label_sku_preset),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                allPresets.forEach { preset ->
                    val locked = preset.isProPreset && !isProActive
                    FilterChip(
                        selected = surface.skuPresetId == preset.id,
                        onClick = {
                            if (locked) {
                                onRequirePro()
                            } else {
                                onUpdateSurface { it.copy(skuPresetId = preset.id) }
                            }
                        },
                        leadingIcon = if (locked) {
                            {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = stringResource(R.string.paywall_pro_badge),
                                )
                            }
                        } else {
                            null
                        },
                        label = { Text("${preset.brand} ${preset.productName}", maxLines = 1) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("chip_sku_${preset.id}"),
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricStepperRow(
    label: String,
    valueText: String,
    minusTag: String,
    plusTag: String,
    valueTag: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onMinus,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(minusTag),
            ) {
                Icon(Icons.Outlined.Remove, contentDescription = "-")
            }
            Text(
                text = valueText,
                style = CoatCrewMonoMetricStyle.copy(
                    fontSize = MaterialTheme.typography.titleMedium.fontSize,
                    fontWeight = FontWeight.Bold,
                ),
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .testTag(valueTag),
            )
            IconButton(
                onClick = onPlus,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(plusTag),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "+")
            }
        }
    }
}

@Composable
private fun CompactCountStepper(
    label: String,
    count: Int,
    minusTag: String,
    plusTag: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            modifier = Modifier.padding(start = 6.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onMinus,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(minusTag),
            ) {
                Icon(Icons.Outlined.Remove, contentDescription = "-")
            }
            Text(
                text = count.toString(),
                style = CoatCrewMonoMetricStyle,
            )
            IconButton(
                onClick = onPlus,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(plusTag),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "+")
            }
        }
    }
}

@Composable
private fun substrateLabel(substrate: SubstrateType): String = when (substrate) {
    SubstrateType.DRYWALL_PRIMED -> stringResource(R.string.substrate_drywall_primed)
    SubstrateType.DRYWALL_RAW -> stringResource(R.string.substrate_drywall_raw)
    SubstrateType.TEXTURED_PLASTER -> stringResource(R.string.substrate_textured_plaster)
    SubstrateType.RAW_WOOD -> stringResource(R.string.substrate_raw_wood)
    SubstrateType.CLAPBOARD -> stringResource(R.string.substrate_clapboard)
    SubstrateType.STUCCO -> stringResource(R.string.substrate_stucco)
    SubstrateType.BRICK -> stringResource(R.string.substrate_brick)
}

@Composable
private fun prepTierLabel(tier: PrepTier): String = when (tier) {
    PrepTier.LIGHT_SAND -> stringResource(R.string.prep_light_sand)
    PrepTier.SCRAPE_CAULK -> stringResource(R.string.prep_scrape_caulk)
    PrepTier.FULL_PRIME_SKIM -> stringResource(R.string.prep_full_prime)
}

@Composable
private fun sheenLabel(sheen: FinishSheen): String = when (sheen) {
    FinishSheen.FLAT -> stringResource(R.string.sheen_flat)
    FinishSheen.MATTE -> stringResource(R.string.sheen_matte)
    FinishSheen.EGGSHELL -> stringResource(R.string.sheen_eggshell)
    FinishSheen.SATIN -> stringResource(R.string.sheen_satin)
    FinishSheen.SEMI_GLOSS -> stringResource(R.string.sheen_semi_gloss)
}
