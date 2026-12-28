package com.northfield.coatcrew.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.northfield.coatcrew.R
import com.northfield.coatcrew.domain.engine.PaintTakeoffEngine
import com.northfield.coatcrew.domain.model.CanvasZone
import com.northfield.coatcrew.domain.model.PaintSurface
import com.northfield.coatcrew.domain.model.SubstrateType
import com.northfield.coatcrew.domain.model.SurfaceMode
import com.northfield.coatcrew.domain.model.SurfaceQuoteBreakdown
import com.northfield.coatcrew.ui.theme.CoatCobaltAccent
import com.northfield.coatcrew.ui.theme.CoatCrewMonoMetricStyle
import com.northfield.coatcrew.ui.theme.CoatGoldAccent
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomUnfoldCanvas(
    surface: PaintSurface,
    breakdown: SurfaceQuoteBreakdown,
    onCycleZone: (CanvasZone) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val outlineColor = MaterialTheme.colorScheme.outline
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant
    val primerFill = CoatGoldAccent
    val finishFill = CoatCobaltAccent
    val textColor = MaterialTheme.colorScheme.onSurface

    val triggerZone: (CanvasZone) -> Unit = { zone ->
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onCycleZone(zone)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (surface.mode == SurfaceMode.INTERIOR) {
                        stringResource(R.string.mode_interior)
                    } else {
                        stringResource(R.string.mode_exterior)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = String.format(Locale.US, "%.0f sq ft", breakdown.netPaintableAreaSqFt),
                    style = CoatCrewMonoMetricStyle.copy(
                        fontSize = MaterialTheme.typography.labelLarge.fontSize,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("txt_surface_sqft"),
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.canvas_tap_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(188.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(surfaceColor.copy(alpha = 0.45f))
                    .testTag("canvas_room_unfold"),
            ) {
                val canvasLeftWidth = size.width * 0.68f
                val gaugeLeft = canvasLeftWidth + 10f
                val gaugeWidth = size.width - gaugeLeft - 8f

                if (surface.mode == SurfaceMode.INTERIOR) {
                    drawInteriorUnfold(
                        surface = surface,
                        width = canvasLeftWidth,
                        height = size.height,
                        outlineColor = outlineColor,
                        primerColor = primerFill,
                        finishColor = finishFill,
                        baseCardColor = textColor.copy(alpha = 0.06f),
                    )
                } else {
                    drawExteriorFacade(
                        surface = surface,
                        width = canvasLeftWidth,
                        height = size.height,
                        outlineColor = outlineColor,
                        primerColor = primerFill,
                        finishColor = finishFill,
                        baseCardColor = textColor.copy(alpha = 0.06f),
                    )
                }

                drawBucketFillGauges(
                    left = gaugeLeft,
                    width = gaugeWidth,
                    height = size.height,
                    primerGallons = breakdown.primerGallons,
                    finishGallons = breakdown.finishGallons,
                    outlineColor = outlineColor,
                    primerColor = primerFill,
                    finishColor = finishFill,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            val zoneItems = if (surface.mode == SurfaceMode.INTERIOR) {
                listOf(
                    Triple(CanvasZone.WALL_NORTH, R.string.zone_wall_north, surface.wallNorthCoats),
                    Triple(CanvasZone.WALL_EAST, R.string.zone_wall_east, surface.wallEastCoats),
                    Triple(CanvasZone.WALL_SOUTH, R.string.zone_wall_south, surface.wallSouthCoats),
                    Triple(CanvasZone.WALL_WEST, R.string.zone_wall_west, surface.wallWestCoats),
                    Triple(CanvasZone.CEILING, R.string.zone_ceiling, surface.ceilingCoats),
                    Triple(CanvasZone.DOORS, R.string.zone_doors, surface.doorCoats),
                    Triple(CanvasZone.WINDOWS, R.string.zone_windows, surface.windowTrimCoats),
                    Triple(CanvasZone.BASEBOARD, R.string.zone_baseboard, surface.baseboardCoats),
                )
            } else {
                listOf(
                    Triple(CanvasZone.WALL_NORTH, R.string.zone_siding, surface.wallNorthCoats),
                    Triple(CanvasZone.BASEBOARD, R.string.zone_fascia, surface.baseboardCoats),
                    Triple(CanvasZone.DOORS, R.string.zone_doors, surface.doorCoats),
                    Triple(CanvasZone.WINDOWS, R.string.zone_windows, surface.windowTrimCoats),
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                zoneItems.forEach { (zone, labelRes, coats) ->
                    ZoneCoatChip(
                        label = stringResource(labelRes),
                        coats = coats,
                        primerEnabled = surface.primerEnabled && coats > 0,
                        tag = "zone_${zone.name.lowercase(Locale.US)}",
                        onClick = { triggerZone(zone) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            BucketPurchaseRow(breakdown = breakdown)
        }
    }
}

@Composable
private fun ZoneCoatChip(
    label: String,
    coats: Int,
    primerEnabled: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val active = coats > 0
    val container = if (active) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val content = if (active) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(container)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = content,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.width(6.dp))
            val badgeText = if (primerEnabled) "P+${coats}C" else "${coats}C"
            Text(
                text = badgeText,
                style = CoatCrewMonoMetricStyle.copy(
                    fontSize = MaterialTheme.typography.labelMedium.fontSize,
                    fontWeight = FontWeight.Bold,
                ),
                color = if (primerEnabled) CoatGoldAccent else content,
            )
        }
    }
}

@Composable
private fun BucketPurchaseRow(breakdown: SurfaceQuoteBreakdown) {
    val primerBucket = PaintTakeoffEngine.toBucketBreakdown(breakdown.primerGallons)
    val finishBucket = PaintTakeoffEngine.toBucketBreakdown(breakdown.finishGallons)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(
                text = stringResource(R.string.metric_primer_gal),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = String.format(
                    Locale.US,
                    "%.1f gal (%d×5g + %d×1g)",
                    primerBucket.exactGallons,
                    primerBucket.fiveGalPails,
                    primerBucket.oneGalCans,
                ),
                style = CoatCrewMonoMetricStyle.copy(
                    fontSize = MaterialTheme.typography.labelMedium.fontSize,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = stringResource(R.string.metric_finish_gal),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = String.format(
                    Locale.US,
                    "%.1f gal (%d×5g + %d×1g)",
                    finishBucket.exactGallons,
                    finishBucket.fiveGalPails,
                    finishBucket.oneGalCans,
                ),
                style = CoatCrewMonoMetricStyle.copy(
                    fontSize = MaterialTheme.typography.labelMedium.fontSize,
                ),
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

private fun DrawScope.drawInteriorUnfold(
    surface: PaintSurface,
    width: Float,
    height: Float,
    outlineColor: Color,
    primerColor: Color,
    finishColor: Color,
    baseCardColor: Color,
) {
    val cx = width * 0.5f
    val cy = height * 0.5f
    val centerW = width * 0.34f
    val centerH = height * 0.34f
    val wallDepth = (minOf(width, height) * 0.24f)

    // Ceiling center
    drawCoatRect(
        topLeft = Offset(cx - centerW / 2f, cy - centerH / 2f),
        size = Size(centerW, centerH),
        coats = surface.ceilingCoats,
        primerEnabled = surface.primerEnabled,
        outlineColor = outlineColor,
        primerColor = primerColor,
        finishColor = finishColor,
        baseCardColor = baseCardColor,
    )
    // North wall
    drawCoatRect(
        topLeft = Offset(cx - centerW / 2f, cy - centerH / 2f - wallDepth - 4f),
        size = Size(centerW, wallDepth),
        coats = surface.wallNorthCoats,
        primerEnabled = surface.primerEnabled,
        outlineColor = outlineColor,
        primerColor = primerColor,
        finishColor = finishColor,
        baseCardColor = baseCardColor,
    )
    // South wall
    drawCoatRect(
        topLeft = Offset(cx - centerW / 2f, cy + centerH / 2f + 4f),
        size = Size(centerW, wallDepth),
        coats = surface.wallSouthCoats,
        primerEnabled = surface.primerEnabled,
        outlineColor = outlineColor,
        primerColor = primerColor,
        finishColor = finishColor,
        baseCardColor = baseCardColor,
    )
    // West wall
    drawCoatRect(
        topLeft = Offset(cx - centerW / 2f - wallDepth - 4f, cy - centerH / 2f),
        size = Size(wallDepth, centerH),
        coats = surface.wallWestCoats,
        primerEnabled = surface.primerEnabled,
        outlineColor = outlineColor,
        primerColor = primerColor,
        finishColor = finishColor,
        baseCardColor = baseCardColor,
    )
    // East wall
    drawCoatRect(
        topLeft = Offset(cx + centerW / 2f + 4f, cy - centerH / 2f),
        size = Size(wallDepth, centerH),
        coats = surface.wallEastCoats,
        primerEnabled = surface.primerEnabled,
        outlineColor = outlineColor,
        primerColor = primerColor,
        finishColor = finishColor,
        baseCardColor = baseCardColor,
    )

    // Baseboard perimeter band around ceiling/walls fold
    if (surface.baseboardCoats > 0) {
        drawRoundRect(
            color = finishColor.copy(alpha = 0.25f + surface.baseboardCoats * 0.2f),
            topLeft = Offset(cx - centerW / 2f + 4f, cy + centerH / 2f - 7f),
            size = Size(centerW - 8f, 5f),
            cornerRadius = CornerRadius(2f, 2f),
        )
    }

    // Door cutout icon on South wall
    if (surface.doorCount > 0) {
        val doorW = 14f
        val doorH = wallDepth * 0.72f
        val doorX = cx - doorW / 2f
        val doorY = cy + centerH / 2f + 4f + (wallDepth - doorH)
        drawRect(
            color = if (surface.doorCoats > 0) finishColor.copy(alpha = 0.85f) else baseCardColor,
            topLeft = Offset(doorX, doorY),
            size = Size(doorW, doorH),
        )
        drawRect(
            color = outlineColor,
            topLeft = Offset(doorX, doorY),
            size = Size(doorW, doorH),
            style = Stroke(width = 1.5f),
        )
    }

    // Window cutout on North wall
    if (surface.windowCount > 0) {
        val winW = 24f
        val winH = wallDepth * 0.45f
        val winX = cx - winW / 2f
        val winY = cy - centerH / 2f - wallDepth * 0.72f
        drawRect(
            color = if (surface.windowTrimCoats > 0) primerColor.copy(alpha = 0.75f) else baseCardColor,
            topLeft = Offset(winX, winY),
            size = Size(winW, winH),
        )
        drawRect(
            color = outlineColor,
            topLeft = Offset(winX, winY),
            size = Size(winW, winH),
            style = Stroke(width = 1.5f),
        )
    }
}

private fun DrawScope.drawExteriorFacade(
    surface: PaintSurface,
    width: Float,
    height: Float,
    outlineColor: Color,
    primerColor: Color,
    finishColor: Color,
    baseCardColor: Color,
) {
    val marginX = 18f
    val facadeW = width - marginX * 2f
    val peakH = if (surface.gablePeakFt > 0.0) height * 0.24f else 0f
    val wallTop = 18f + peakH
    val wallH = height - wallTop - 18f

    if (peakH > 0f) {
        val gablePath = Path().apply {
            moveTo(marginX, wallTop)
            lineTo(marginX + facadeW / 2f, 18f)
            lineTo(marginX + facadeW, wallTop)
            close()
        }
        val alpha = if (surface.wallNorthCoats > 0) 0.16f + surface.wallNorthCoats * 0.22f else 0.06f
        drawPath(gablePath, color = finishColor.copy(alpha = alpha))
        drawPath(gablePath, color = outlineColor, style = Stroke(width = 2f))
    }

    drawCoatRect(
        topLeft = Offset(marginX, wallTop),
        size = Size(facadeW, wallH),
        coats = surface.wallNorthCoats,
        primerEnabled = surface.primerEnabled,
        outlineColor = outlineColor,
        primerColor = primerColor,
        finishColor = finishColor,
        baseCardColor = baseCardColor,
    )

    // Substrate pattern lines (clapboard horizontal, stucco dots, brick mortar)
    when (surface.substrate) {
        SubstrateType.CLAPBOARD -> {
            var y = wallTop + 10f
            while (y < wallTop + wallH - 6f) {
                drawLine(
                    color = outlineColor.copy(alpha = 0.45f),
                    start = Offset(marginX + 4f, y),
                    end = Offset(marginX + facadeW - 4f, y),
                    strokeWidth = 1f,
                )
                y += 10f
            }
        }
        SubstrateType.BRICK -> {
            var y = wallTop + 12f
            while (y < wallTop + wallH - 6f) {
                drawLine(
                    color = outlineColor.copy(alpha = 0.45f),
                    start = Offset(marginX + 4f, y),
                    end = Offset(marginX + facadeW - 4f, y),
                    strokeWidth = 1f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 6f)),
                )
                y += 12f
            }
        }
        else -> {
            // Subtle stipple indicator for stucco/other substrates
            var x = marginX + 12f
            while (x < marginX + facadeW - 10f) {
                drawCircle(
                    color = outlineColor.copy(alpha = 0.35f),
                    radius = 1.5f,
                    center = Offset(x, wallTop + wallH * 0.25f),
                )
                x += 18f
            }
        }
    }

    // Fascia trim bar
    if (surface.baseboardCoats > 0) {
        drawRect(
            color = primerColor.copy(alpha = 0.7f),
            topLeft = Offset(marginX - 4f, wallTop - 4f),
            size = Size(facadeW + 8f, 6f),
        )
    }

    // Entry Door
    if (surface.doorCount > 0) {
        val doorW = 24f
        val doorH = wallH * 0.56f
        drawRect(
            color = if (surface.doorCoats > 0) finishColor.copy(alpha = 0.85f) else baseCardColor,
            topLeft = Offset(marginX + facadeW * 0.22f, wallTop + wallH - doorH),
            size = Size(doorW, doorH),
        )
        drawRect(
            color = outlineColor,
            topLeft = Offset(marginX + facadeW * 0.22f, wallTop + wallH - doorH),
            size = Size(doorW, doorH),
            style = Stroke(width = 1.5f),
        )
    }

    // Window
    if (surface.windowCount > 0) {
        val winW = 28f
        val winH = wallH * 0.34f
        drawRect(
            color = if (surface.windowTrimCoats > 0) primerColor.copy(alpha = 0.8f) else baseCardColor,
            topLeft = Offset(marginX + facadeW * 0.62f, wallTop + wallH * 0.28f),
            size = Size(winW, winH),
        )
        drawRect(
            color = outlineColor,
            topLeft = Offset(marginX + facadeW * 0.62f, wallTop + wallH * 0.28f),
            size = Size(winW, winH),
            style = Stroke(width = 1.5f),
        )
    }
}

private fun DrawScope.drawCoatRect(
    topLeft: Offset,
    size: Size,
    coats: Int,
    primerEnabled: Boolean,
    outlineColor: Color,
    primerColor: Color,
    finishColor: Color,
    baseCardColor: Color,
) {
    drawRoundRect(
        color = baseCardColor,
        topLeft = topLeft,
        size = size,
        cornerRadius = CornerRadius(6f, 6f),
    )

    if (primerEnabled && coats > 0) {
        drawRoundRect(
            color = primerColor.copy(alpha = 0.32f),
            topLeft = topLeft,
            size = Size(size.width, size.height * 0.26f),
            cornerRadius = CornerRadius(4f, 4f),
        )
    }

    if (coats > 0) {
        val fillFraction = (coats / 3f).coerceIn(0.25f, 1f)
        drawRoundRect(
            color = finishColor.copy(alpha = 0.24f + coats * 0.18f),
            topLeft = Offset(topLeft.x, topLeft.y + size.height * (1f - fillFraction)),
            size = Size(size.width, size.height * fillFraction),
            cornerRadius = CornerRadius(6f, 6f),
        )
    }

    drawRoundRect(
        color = if (coats > 0) finishColor else outlineColor,
        topLeft = topLeft,
        size = size,
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(width = if (coats > 0) 2.2f else 1.2f),
    )
}

private fun DrawScope.drawBucketFillGauges(
    left: Float,
    width: Float,
    height: Float,
    primerGallons: Double,
    finishGallons: Double,
    outlineColor: Color,
    primerColor: Color,
    finishColor: Color,
) {
    if (width < 24f) return
    val bucketW = ((width - 14f) / 2f).coerceAtLeast(18f)
    val bucketH = height - 40f
    val topY = 20f

    // 1-Gal / Primer gauge
    val primerFillRatio = ((primerGallons % 5.0) / 5.0).let {
        if (primerGallons > 0.0 && it < 0.15) 0.2f else it.toFloat()
    }
    drawSingleBucketGauge(
        topLeft = Offset(left, topY),
        size = Size(bucketW, bucketH),
        fillFraction = if (primerGallons <= 0.0) 0f else primerFillRatio.coerceIn(0.12f, 1f),
        fillColor = primerColor,
        outlineColor = outlineColor,
    )

    // 5-Gal / Finish gauge
    val finishFillRatio = ((finishGallons / 5.0).coerceIn(0.0, 1.0)).toFloat()
    drawSingleBucketGauge(
        topLeft = Offset(left + bucketW + 10f, topY),
        size = Size(bucketW, bucketH),
        fillFraction = if (finishGallons <= 0.0) 0f else finishFillRatio.coerceIn(0.12f, 1f),
        fillColor = finishColor,
        outlineColor = outlineColor,
    )
}

private fun DrawScope.drawSingleBucketGauge(
    topLeft: Offset,
    size: Size,
    fillFraction: Float,
    fillColor: Color,
    outlineColor: Color,
) {
    drawRoundRect(
        color = outlineColor.copy(alpha = 0.18f),
        topLeft = topLeft,
        size = size,
        cornerRadius = CornerRadius(8f, 8f),
    )
    if (fillFraction > 0f) {
        val fillH = size.height * fillFraction
        drawRoundRect(
            color = fillColor.copy(alpha = 0.85f),
            topLeft = Offset(topLeft.x, topLeft.y + size.height - fillH),
            size = Size(size.width, fillH),
            cornerRadius = CornerRadius(8f, 8f),
        )
    }
    drawRoundRect(
        color = outlineColor,
        topLeft = topLeft,
        size = size,
        cornerRadius = CornerRadius(8f, 8f),
        style = Stroke(width = 1.6f),
    )
}
