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
import androidx.compose.ui.text.style.TextOverflow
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

private data class CanvasPalette(
    val outline: Color,
    val primer: Color,
    val finish: Color,
    val baseCard: Color,
)

private data class InteriorFrame(
    val cx: Float,
    val cy: Float,
    val centerW: Float,
    val centerH: Float,
    val wallDepth: Float,
)

private data class FacadeBox(
    val marginX: Float,
    val wallTop: Float,
    val facadeW: Float,
    val wallH: Float,
)

@Composable
fun RoomUnfoldCanvas(
    surface: PaintSurface,
    breakdown: SurfaceQuoteBreakdown,
    onCycleZone: (CanvasZone) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val palette = CanvasPalette(
        outline = MaterialTheme.colorScheme.outline,
        primer = CoatGoldAccent,
        finish = CoatCobaltAccent,
        baseCard = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
    )
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant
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
            UnfoldHeaderRow(surface = surface, breakdown = breakdown)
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
                    drawInteriorUnfold(surface, canvasLeftWidth, size.height, palette)
                } else {
                    drawExteriorFacade(surface, canvasLeftWidth, size.height, palette)
                }
                drawBucketFillGauges(
                    left = gaugeLeft,
                    width = gaugeWidth,
                    height = size.height,
                    breakdown = breakdown,
                    palette = palette,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            CanvasZoneChipsRow(surface = surface, onCycleZone = triggerZone)
            Spacer(modifier = Modifier.height(10.dp))
            BucketPurchaseRow(breakdown = breakdown)
        }
    }
}

@Composable
private fun UnfoldHeaderRow(
    surface: PaintSurface,
    breakdown: SurfaceQuoteBreakdown,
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CanvasZoneChipsRow(
    surface: PaintSurface,
    onCycleZone: (CanvasZone) -> Unit,
) {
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
                onClick = { onCycleZone(zone) },
            )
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
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(modifier = Modifier.width(6.dp))
            val badgeText = if (primerEnabled) "P+${coats}C" else "${coats}C"
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (primerEnabled) CoatGoldAccent else Color.Transparent)
                    .padding(horizontal = if (primerEnabled) 5.dp else 0.dp, vertical = 1.dp),
            ) {
                Text(
                    text = badgeText,
                    style = CoatCrewMonoMetricStyle.copy(
                        fontSize = MaterialTheme.typography.labelMedium.fontSize,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (primerEnabled) Color(0xFF1A1400) else content,
                )
            }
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
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.metric_primer_gal),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                text = stringResource(R.string.metric_finish_gal),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun DrawScope.drawInteriorUnfold(
    surface: PaintSurface,
    width: Float,
    height: Float,
    palette: CanvasPalette,
) {
    val frame = InteriorFrame(
        cx = width * 0.5f,
        cy = height * 0.5f,
        centerW = width * 0.34f,
        centerH = height * 0.34f,
        wallDepth = minOf(width, height) * 0.24f,
    )

    drawCoatRect(
        Offset(frame.cx - frame.centerW / 2f, frame.cy - frame.centerH / 2f),
        Size(frame.centerW, frame.centerH),
        surface.ceilingCoats,
        surface.primerEnabled,
        palette,
    )
    drawCoatRect(
        Offset(frame.cx - frame.centerW / 2f, frame.cy - frame.centerH / 2f - frame.wallDepth - 4f),
        Size(frame.centerW, frame.wallDepth),
        surface.wallNorthCoats,
        surface.primerEnabled,
        palette,
    )
    drawCoatRect(
        Offset(frame.cx - frame.centerW / 2f, frame.cy + frame.centerH / 2f + 4f),
        Size(frame.centerW, frame.wallDepth),
        surface.wallSouthCoats,
        surface.primerEnabled,
        palette,
    )
    drawCoatRect(
        Offset(frame.cx - frame.centerW / 2f - frame.wallDepth - 4f, frame.cy - frame.centerH / 2f),
        Size(frame.wallDepth, frame.centerH),
        surface.wallWestCoats,
        surface.primerEnabled,
        palette,
    )
    drawCoatRect(
        Offset(frame.cx + frame.centerW / 2f + 4f, frame.cy - frame.centerH / 2f),
        Size(frame.wallDepth, frame.centerH),
        surface.wallEastCoats,
        surface.primerEnabled,
        palette,
    )
    drawInteriorOpenings(surface, frame, palette)
}

private fun DrawScope.drawInteriorOpenings(
    surface: PaintSurface,
    frame: InteriorFrame,
    palette: CanvasPalette,
) {
    if (surface.baseboardCoats > 0) {
        drawRoundRect(
            color = palette.finish.copy(alpha = 0.25f + surface.baseboardCoats * 0.2f),
            topLeft = Offset(frame.cx - frame.centerW / 2f + 4f, frame.cy + frame.centerH / 2f - 7f),
            size = Size(frame.centerW - 8f, 5f),
            cornerRadius = CornerRadius(2f, 2f),
        )
    }
    if (surface.doorCount > 0) {
        val doorW = 14f
        val doorH = frame.wallDepth * 0.72f
        val pos = Offset(
            frame.cx - doorW / 2f,
            frame.cy + frame.centerH / 2f + 4f + (frame.wallDepth - doorH),
        )
        val fill = if (surface.doorCoats > 0) palette.finish.copy(alpha = 0.85f) else palette.baseCard
        drawRect(color = fill, topLeft = pos, size = Size(doorW, doorH))
        drawRect(color = palette.outline, topLeft = pos, size = Size(doorW, doorH), style = Stroke(1.5f))
    }
    if (surface.windowCount > 0) {
        val winW = 24f
        val winH = frame.wallDepth * 0.45f
        val pos = Offset(frame.cx - winW / 2f, frame.cy - frame.centerH / 2f - frame.wallDepth * 0.72f)
        val fill = if (surface.windowTrimCoats > 0) palette.primer.copy(alpha = 0.75f) else palette.baseCard
        drawRect(color = fill, topLeft = pos, size = Size(winW, winH))
        drawRect(color = palette.outline, topLeft = pos, size = Size(winW, winH), style = Stroke(1.5f))
    }
}

private fun DrawScope.drawExteriorFacade(
    surface: PaintSurface,
    width: Float,
    height: Float,
    palette: CanvasPalette,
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
        drawPath(gablePath, color = palette.finish.copy(alpha = alpha))
        drawPath(gablePath, color = palette.outline, style = Stroke(width = 2f))
    }

    drawCoatRect(
        Offset(marginX, wallTop),
        Size(facadeW, wallH),
        surface.wallNorthCoats,
        surface.primerEnabled,
        palette,
    )
    val box = FacadeBox(
        marginX = 18f,
        wallTop = 18f + peakH,
        facadeW = facadeW,
        wallH = wallH,
    )
    drawSubstratePattern(surface.substrate, box, palette.outline)
    drawExteriorTrimAndOpenings(surface, box, palette)
}

private fun DrawScope.drawSubstratePattern(
    substrate: SubstrateType,
    box: FacadeBox,
    outlineColor: Color,
) {
    when (substrate) {
        SubstrateType.CLAPBOARD -> {
            var y = box.wallTop + 10f
            while (y < box.wallTop + box.wallH - 6f) {
                drawLine(
                    outlineColor.copy(alpha = 0.45f),
                    Offset(box.marginX + 4f, y),
                    Offset(box.marginX + box.facadeW - 4f, y),
                )
                y += 10f
            }
        }
        SubstrateType.BRICK -> {
            var y = box.wallTop + 12f
            while (y < box.wallTop + box.wallH - 6f) {
                drawLine(
                    outlineColor.copy(alpha = 0.45f),
                    Offset(box.marginX + 4f, y),
                    Offset(box.marginX + box.facadeW - 4f, y),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 6f)),
                )
                y += 12f
            }
        }
        else -> {
            var x = box.marginX + 12f
            while (x < box.marginX + box.facadeW - 10f) {
                drawCircle(
                    outlineColor.copy(alpha = 0.35f),
                    radius = 1.5f,
                    center = Offset(x, box.wallTop + box.wallH * 0.25f),
                )
                x += 18f
            }
        }
    }
}

private fun DrawScope.drawExteriorTrimAndOpenings(
    surface: PaintSurface,
    box: FacadeBox,
    palette: CanvasPalette,
) {
    if (surface.baseboardCoats > 0) {
        drawRect(
            color = palette.primer.copy(alpha = 0.7f),
            topLeft = Offset(box.marginX - 4f, box.wallTop - 4f),
            size = Size(box.facadeW + 8f, 6f),
        )
    }
    if (surface.doorCount > 0) {
        val doorH = box.wallH * 0.56f
        val pos = Offset(box.marginX + box.facadeW * 0.22f, box.wallTop + box.wallH - doorH)
        val fill = if (surface.doorCoats > 0) palette.finish.copy(alpha = 0.85f) else palette.baseCard
        drawRect(fill, pos, Size(24f, doorH))
        drawRect(palette.outline, pos, Size(24f, doorH), style = Stroke(1.5f))
    }
    if (surface.windowCount > 0) {
        val winH = box.wallH * 0.34f
        val pos = Offset(box.marginX + box.facadeW * 0.62f, box.wallTop + box.wallH * 0.28f)
        val fill = if (surface.windowTrimCoats > 0) palette.primer.copy(alpha = 0.8f) else palette.baseCard
        drawRect(fill, pos, Size(28f, winH))
        drawRect(palette.outline, pos, Size(28f, winH), style = Stroke(1.5f))
    }
}

private fun DrawScope.drawCoatRect(
    topLeft: Offset,
    size: Size,
    coats: Int,
    primerEnabled: Boolean,
    palette: CanvasPalette,
) {
    drawRoundRect(palette.baseCard, topLeft, size, CornerRadius(6f, 6f))
    if (primerEnabled && coats > 0) {
        drawRoundRect(
            palette.primer.copy(alpha = 0.32f),
            topLeft,
            Size(size.width, size.height * 0.26f),
            CornerRadius(4f, 4f),
        )
    }
    if (coats > 0) {
        val fillFraction = (coats / 3f).coerceIn(0.25f, 1f)
        drawRoundRect(
            palette.finish.copy(alpha = 0.24f + coats * 0.18f),
            Offset(topLeft.x, topLeft.y + size.height * (1f - fillFraction)),
            Size(size.width, size.height * fillFraction),
            CornerRadius(6f, 6f),
        )
    }
    drawRoundRect(
        if (coats > 0) palette.finish else palette.outline,
        topLeft,
        size,
        CornerRadius(6f, 6f),
        style = Stroke(if (coats > 0) 2.2f else 1.2f),
    )
}

private fun DrawScope.drawBucketFillGauges(
    left: Float,
    width: Float,
    height: Float,
    breakdown: SurfaceQuoteBreakdown,
    palette: CanvasPalette,
) {
    if (width < 24f) return
    val bucketW = ((width - 14f) / 2f).coerceAtLeast(18f)
    val bucketH = height - 40f
    val topY = 20f

    val primerRatio = ((breakdown.primerGallons % 5.0) / 5.0).let {
        if (breakdown.primerGallons > 0.0 && it < 0.15) 0.2f else it.toFloat()
    }
    drawSingleBucketGauge(
        Offset(left, topY),
        Size(bucketW, bucketH),
        if (breakdown.primerGallons <= 0.0) 0f else primerRatio.coerceIn(0.12f, 1f),
        palette.primer,
        palette.outline,
    )
    val finishRatio = (breakdown.finishGallons / 5.0).coerceIn(0.0, 1.0).toFloat()
    drawSingleBucketGauge(
        Offset(left + bucketW + 10f, topY),
        Size(bucketW, bucketH),
        if (breakdown.finishGallons <= 0.0) 0f else finishRatio.coerceIn(0.12f, 1f),
        palette.finish,
        palette.outline,
    )
}

private fun DrawScope.drawSingleBucketGauge(
    topLeft: Offset,
    size: Size,
    fillFraction: Float,
    fillColor: Color,
    outlineColor: Color,
) {
    drawRoundRect(outlineColor.copy(alpha = 0.18f), topLeft, size, CornerRadius(8f, 8f))
    if (fillFraction > 0f) {
        val fillH = size.height * fillFraction
        drawRoundRect(
            fillColor.copy(alpha = 0.85f),
            Offset(topLeft.x, topLeft.y + size.height - fillH),
            Size(size.width, fillH),
            CornerRadius(8f, 8f),
        )
    }
    drawRoundRect(outlineColor, topLeft, size, CornerRadius(8f, 8f), style = Stroke(1.6f))
}
