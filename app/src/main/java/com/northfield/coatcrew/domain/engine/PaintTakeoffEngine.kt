package com.northfield.coatcrew.domain.engine

import com.northfield.coatcrew.domain.model.ApplicationMethod
import com.northfield.coatcrew.domain.model.BidCalculationResult
import com.northfield.coatcrew.domain.model.BucketBreakdown
import com.northfield.coatcrew.domain.model.CanvasZone
import com.northfield.coatcrew.domain.model.PaintBid
import com.northfield.coatcrew.domain.model.PaintSkuPreset
import com.northfield.coatcrew.domain.model.PaintSurface
import com.northfield.coatcrew.domain.model.SurfaceMode
import com.northfield.coatcrew.domain.model.SurfaceQuoteBreakdown
import kotlin.math.ceil
import kotlin.math.max

object PaintCatalog {
    val defaultPresets: List<PaintSkuPreset> = listOf(
        PaintSkuPreset(
            id = "sw_cashmere",
            brand = "Sherwin-Williams",
            productName = "Cashmere Interior Acrylic",
            firstCoatSpreadSqFtPerGal = 375.0,
            nextCoatSpreadSqFtPerGal = 425.0,
            primerSpreadSqFtPerGal = 350.0,
            finishCostPerGal = 58.0,
            primerCostPerGal = 38.0,
            isProPreset = false,
        ),
        PaintSkuPreset(
            id = "bm_regal",
            brand = "Benjamin Moore",
            productName = "Regal Select Interior",
            firstCoatSpreadSqFtPerGal = 380.0,
            nextCoatSpreadSqFtPerGal = 435.0,
            primerSpreadSqFtPerGal = 360.0,
            finishCostPerGal = 68.0,
            primerCostPerGal = 42.0,
            isProPreset = true,
        ),
        PaintSkuPreset(
            id = "sw_duration_ext",
            brand = "Sherwin-Williams",
            productName = "Duration Exterior Acrylic",
            firstCoatSpreadSqFtPerGal = 350.0,
            nextCoatSpreadSqFtPerGal = 400.0,
            primerSpreadSqFtPerGal = 340.0,
            finishCostPerGal = 74.0,
            primerCostPerGal = 46.0,
            isProPreset = true,
        ),
        PaintSkuPreset(
            id = "bm_aura_bath",
            brand = "Benjamin Moore",
            productName = "Aura Bath & Spa",
            firstCoatSpreadSqFtPerGal = 365.0,
            nextCoatSpreadSqFtPerGal = 415.0,
            primerSpreadSqFtPerGal = 350.0,
            finishCostPerGal = 84.0,
            primerCostPerGal = 48.0,
            isProPreset = true,
        ),
    )

    fun presetById(id: String, customPresets: List<PaintSkuPreset> = emptyList()): PaintSkuPreset {
        val allPresets = defaultPresets + customPresets
        return allPresets.firstOrNull { it.id == id } ?: defaultPresets.first()
    }
}

object PaintTakeoffEngine {

    private const val DOOR_AREA_SQ_FT = 21.0
    private const val WINDOW_OPENING_SQ_FT = 15.0
    private const val WINDOW_TRIM_SQ_FT = 9.0
    private const val BASEBOARD_SQ_FT_PER_LF = 0.55
    private const val FASCIA_SQ_FT_PER_LF = 1.05
    private const val DOOR_WIDTH_FT = 3.0
    private const val SPRAY_MASKING_HOURS_PER_SURFACE = 0.35

    fun calculateBid(
        bid: PaintBid,
        customPresets: List<PaintSkuPreset> = emptyList(),
    ): BidCalculationResult {
        val breakdowns = bid.surfaces.map { surface ->
            val sku = PaintCatalog.presetById(surface.skuPresetId, customPresets)
            calculateSurface(
                surface = surface,
                sku = sku,
                hourlyRate = bid.hourlyCrewRate.coerceAtLeast(15.0),
                calibratedSqFtPerHour = bid.calibratedSqFtPerHour,
            )
        }

        val totalNetArea = breakdowns.sumOf { it.netPaintableAreaSqFt }
        val exactPrimer = breakdowns.sumOf { it.primerGallons }
        val exactFinish = breakdowns.sumOf { it.finishGallons }
        val primerBuckets = toBucketBreakdown(exactPrimer)
        val finishBuckets = toBucketBreakdown(exactFinish)

        val prepHours = breakdowns.sumOf { it.prepHours }
        val appHours = breakdowns.sumOf { it.applicationHours }
        val totalHours = prepHours + appHours

        val materialCost = breakdowns.sumOf { it.materialCost }
        val laborCost = breakdowns.sumOf { it.laborCost }
        val directCost = materialCost + laborCost
        val overheadRate = bid.overheadPercent.coerceIn(0.0, 60.0) / 100.0
        val overheadCost = directCost * overheadRate
        val subtotalCost = directCost + overheadCost

        val marginRate = bid.grossMarginPercent.coerceIn(0.0, 80.0) / 100.0
        val clientBidTotal = if (marginRate > 0.0) subtotalCost / (1.0 - marginRate) else subtotalCost
        val netProfit = clientBidTotal - subtotalCost

        return BidCalculationResult(
            surfaceBreakdowns = breakdowns,
            totalNetAreaSqFt = totalNetArea,
            primerBuckets = primerBuckets,
            finishBuckets = finishBuckets,
            totalPrepHours = prepHours,
            totalApplicationHours = appHours,
            totalCrewHours = totalHours,
            materialCost = materialCost,
            laborCost = laborCost,
            directCost = directCost,
            overheadCost = overheadCost,
            subtotalCost = subtotalCost,
            netProfit = netProfit,
            clientBidTotal = clientBidTotal,
        )
    }

    fun calculateSurface(
        surface: PaintSurface,
        sku: PaintSkuPreset,
        hourlyRate: Double,
        calibratedSqFtPerHour: Double? = null,
    ): SurfaceQuoteBreakdown {
        val zoneAreas = computeZoneAreas(surface)
        val porosity = surface.substrate.porosityFactor
        val firstSpread = (
            (surface.substrate.defaultFirstCoatSpread + sku.firstCoatSpreadSqFtPerGal) / 2.0
            ).coerceIn(320.0, 410.0)
        val nextSpread = (
            (surface.substrate.defaultNextCoatSpread + sku.nextCoatSpreadSqFtPerGal) / 2.0
            ).coerceIn(380.0, 460.0)

        var primerGal = 0.0
        var finishGal = 0.0
        var coatWeightedArea = 0.0
        var netPaintableArea = 0.0

        val activeZones = listOf(
            zoneAreas.northWallSqFt to surface.wallNorthCoats,
            zoneAreas.eastWallSqFt to surface.wallEastCoats,
            zoneAreas.southWallSqFt to surface.wallSouthCoats,
            zoneAreas.westWallSqFt to surface.wallWestCoats,
            zoneAreas.ceilingSqFt to surface.ceilingCoats,
            zoneAreas.doorsSqFt to surface.doorCoats,
            zoneAreas.windowsSqFt to surface.windowTrimCoats,
            zoneAreas.baseboardSqFt to surface.baseboardCoats,
        )

        activeZones.forEach { (area, coats) ->
            val clampedCoats = coats.coerceIn(0, 3)
            if (area > 0.0 && (clampedCoats > 0 || surface.primerEnabled)) {
                netPaintableArea += area
            }
            if (area > 0.0 && surface.primerEnabled && clampedCoats > 0) {
                primerGal += (area * porosity) / sku.primerSpreadSqFtPerGal.coerceAtLeast(250.0)
                coatWeightedArea += area
            }
            if (area > 0.0 && clampedCoats > 0) {
                val coatOneGal = (area * porosity) / firstSpread
                val extraCoatsGal = if (clampedCoats > 1) {
                    (area * (clampedCoats - 1)) / nextSpread
                } else {
                    0.0
                }
                finishGal += coatOneGal + extraCoatsGal
                coatWeightedArea += area * clampedCoats
            }
        }

        val waste = surface.applicationMethod.wasteMultiplier
        primerGal *= waste
        finishGal *= waste

        val prepAreaBasis = max(
            netPaintableArea,
            zoneAreas.northWallSqFt + zoneAreas.eastWallSqFt + zoneAreas.southWallSqFt + zoneAreas.westWallSqFt,
        )
        val prepHours = (prepAreaBasis / surface.prepTier.prepSqFtPerHour) +
            ((surface.doorCount + surface.windowCount) * surface.prepTier.openingPrepHours)

        val effectiveAppSpeed = calibratedSqFtPerHour?.coerceIn(60.0, 550.0)
            ?: surface.applicationMethod.sqFtPerHourBase
        val isSpray = surface.applicationMethod == ApplicationMethod.AIRLESS_SPRAY
        val maskingOverhead = if (isSpray && coatWeightedArea > 0) {
            SPRAY_MASKING_HOURS_PER_SURFACE
        } else {
            0.0
        }
        val trimDetailHours = (surface.doorCount * 0.35 * surface.doorCoats.coerceAtLeast(0)) +
            (surface.windowCount * 0.25 * surface.windowTrimCoats.coerceAtLeast(0))
        val applicationHours = (coatWeightedArea / effectiveAppSpeed) + maskingOverhead + trimDetailHours

        val totalHours = prepHours + applicationHours
        val materialCost = (primerGal * sku.primerCostPerGal) + (finishGal * sku.finishCostPerGal)
        val laborCost = totalHours * hourlyRate

        return SurfaceQuoteBreakdown(
            surfaceId = surface.id,
            surfaceName = surface.name,
            mode = surface.mode,
            sheen = surface.finishSheen,
            netPaintableAreaSqFt = netPaintableArea,
            primerGallons = primerGal,
            finishGallons = finishGal,
            prepHours = prepHours,
            applicationHours = applicationHours,
            totalHours = totalHours,
            materialCost = materialCost,
            laborCost = laborCost,
        )
    }

    data class SurfaceZoneAreas(
        val northWallSqFt: Double,
        val eastWallSqFt: Double,
        val southWallSqFt: Double,
        val westWallSqFt: Double,
        val ceilingSqFt: Double,
        val doorsSqFt: Double,
        val windowsSqFt: Double,
        val baseboardSqFt: Double,
    )

    fun computeZoneAreas(surface: PaintSurface): SurfaceZoneAreas {
        val len = surface.lengthFt.coerceAtLeast(1.0)
        val wid = surface.widthFt.coerceAtLeast(1.0)
        val hgt = surface.heightFt.coerceAtLeast(1.0)
        val doors = surface.doorCount.coerceAtLeast(0)
        val windows = surface.windowCount.coerceAtLeast(0)
        val openingDeduction = (doors * DOOR_AREA_SQ_FT) + (windows * WINDOW_OPENING_SQ_FT)

        return if (surface.mode == SurfaceMode.INTERIOR) {
            val rawNorth = len * hgt
            val rawSouth = len * hgt
            val rawEast = wid * hgt
            val rawWest = wid * hgt
            val grossWalls = rawNorth + rawEast + rawSouth + rawWest
            val netRatio = if (grossWalls > 0.0) {
                max(0.0, grossWalls - openingDeduction) / grossWalls
            } else {
                0.0
            }
            val perimeter = 2.0 * (len + wid)
            val baseboardLf = max(0.0, perimeter - (doors * DOOR_WIDTH_FT))
            SurfaceZoneAreas(
                northWallSqFt = rawNorth * netRatio,
                eastWallSqFt = rawEast * netRatio,
                southWallSqFt = rawSouth * netRatio,
                westWallSqFt = rawWest * netRatio,
                ceilingSqFt = len * wid,
                doorsSqFt = doors * DOOR_AREA_SQ_FT,
                windowsSqFt = windows * WINDOW_TRIM_SQ_FT,
                baseboardSqFt = baseboardLf * BASEBOARD_SQ_FT_PER_LF,
            )
        } else {
            val gableArea = 0.5 * len * surface.gablePeakFt.coerceAtLeast(0.0)
            val grossFacade = (len * hgt) + gableArea
            val netSiding = max(0.0, grossFacade - openingDeduction)
            SurfaceZoneAreas(
                northWallSqFt = netSiding,
                eastWallSqFt = 0.0,
                southWallSqFt = 0.0,
                westWallSqFt = 0.0,
                ceilingSqFt = 0.0,
                doorsSqFt = doors * DOOR_AREA_SQ_FT,
                windowsSqFt = windows * WINDOW_TRIM_SQ_FT,
                baseboardSqFt = len * 1.15 * FASCIA_SQ_FT_PER_LF,
            )
        }
    }

    fun cycleZoneCoats(surface: PaintSurface, zone: CanvasZone): PaintSurface {
        fun next(c: Int): Int = (c + 1) % 4
        return when (zone) {
            CanvasZone.WALL_NORTH -> surface.copy(wallNorthCoats = next(surface.wallNorthCoats))
            CanvasZone.WALL_EAST -> surface.copy(wallEastCoats = next(surface.wallEastCoats))
            CanvasZone.WALL_SOUTH -> surface.copy(wallSouthCoats = next(surface.wallSouthCoats))
            CanvasZone.WALL_WEST -> surface.copy(wallWestCoats = next(surface.wallWestCoats))
            CanvasZone.CEILING -> surface.copy(ceilingCoats = next(surface.ceilingCoats))
            CanvasZone.DOORS -> surface.copy(doorCoats = next(surface.doorCoats))
            CanvasZone.WINDOWS -> surface.copy(windowTrimCoats = next(surface.windowTrimCoats))
            CanvasZone.BASEBOARD -> surface.copy(baseboardCoats = next(surface.baseboardCoats))
        }
    }

    fun toBucketBreakdown(exactGallons: Double): BucketBreakdown {
        val clean = exactGallons.coerceAtLeast(0.0)
        val purchase = if (clean <= 0.01) 0 else ceil(clean).toInt()
        val pails = purchase / 5
        val cans = purchase % 5
        return BucketBreakdown(
            exactGallons = clean,
            purchaseGallons = purchase,
            fiveGalPails = pails,
            oneGalCans = cans,
        )
    }
}
