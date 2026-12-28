package com.northfield.coatcrew.domain.model

import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
enum class SurfaceMode {
    INTERIOR,
    EXTERIOR,
}

@Serializable
enum class SubstrateType(
    val porosityFactor: Double,
    val defaultFirstCoatSpread: Double,
    val defaultNextCoatSpread: Double,
) {
    DRYWALL_PRIMED(porosityFactor = 1.00, defaultFirstCoatSpread = 400.0, defaultNextCoatSpread = 450.0),
    DRYWALL_RAW(porosityFactor = 1.22, defaultFirstCoatSpread = 350.0, defaultNextCoatSpread = 425.0),
    TEXTURED_PLASTER(porosityFactor = 1.18, defaultFirstCoatSpread = 360.0, defaultNextCoatSpread = 415.0),
    RAW_WOOD(porosityFactor = 1.28, defaultFirstCoatSpread = 350.0, defaultNextCoatSpread = 400.0),
    CLAPBOARD(porosityFactor = 1.15, defaultFirstCoatSpread = 360.0, defaultNextCoatSpread = 410.0),
    STUCCO(porosityFactor = 1.40, defaultFirstCoatSpread = 350.0, defaultNextCoatSpread = 400.0),
    BRICK(porosityFactor = 1.48, defaultFirstCoatSpread = 350.0, defaultNextCoatSpread = 400.0),
}

@Serializable
enum class ApplicationMethod(val wasteMultiplier: Double, val sqFtPerHourBase: Double) {
    BRUSH_ROLL(wasteMultiplier = 1.05, sqFtPerHourBase = 145.0),
    AIRLESS_SPRAY(wasteMultiplier = 1.18, sqFtPerHourBase = 320.0),
}

@Serializable
enum class PrepTier(val prepSqFtPerHour: Double, val openingPrepHours: Double) {
    LIGHT_SAND(prepSqFtPerHour = 160.0, openingPrepHours = 0.25),
    SCRAPE_CAULK(prepSqFtPerHour = 95.0, openingPrepHours = 0.45),
    FULL_PRIME_SKIM(prepSqFtPerHour = 65.0, openingPrepHours = 0.65),
}

@Serializable
enum class FinishSheen {
    FLAT,
    MATTE,
    EGGSHELL,
    SATIN,
    SEMI_GLOSS,
}

@Serializable
enum class CanvasZone {
    WALL_NORTH,
    WALL_EAST,
    WALL_SOUTH,
    WALL_WEST,
    CEILING,
    DOORS,
    WINDOWS,
    BASEBOARD,
}

@Serializable
data class PaintSkuPreset(
    val id: String,
    val brand: String,
    val productName: String,
    val firstCoatSpreadSqFtPerGal: Double,
    val nextCoatSpreadSqFtPerGal: Double,
    val primerSpreadSqFtPerGal: Double,
    val finishCostPerGal: Double,
    val primerCostPerGal: Double,
    val isProPreset: Boolean = false,
)

@Serializable
data class PaintSurface(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val mode: SurfaceMode = SurfaceMode.INTERIOR,
    val lengthFt: Double = 14.0,
    val widthFt: Double = 12.0,
    val heightFt: Double = 9.0,
    val gablePeakFt: Double = 0.0,
    val doorCount: Int = 1,
    val windowCount: Int = 2,
    val substrate: SubstrateType = SubstrateType.DRYWALL_PRIMED,
    val applicationMethod: ApplicationMethod = ApplicationMethod.BRUSH_ROLL,
    val prepTier: PrepTier = PrepTier.LIGHT_SAND,
    val finishSheen: FinishSheen = FinishSheen.EGGSHELL,
    val primerEnabled: Boolean = false,
    val wallNorthCoats: Int = 2,
    val wallEastCoats: Int = 2,
    val wallSouthCoats: Int = 2,
    val wallWestCoats: Int = 2,
    val ceilingCoats: Int = 1,
    val doorCoats: Int = 2,
    val windowTrimCoats: Int = 2,
    val baseboardCoats: Int = 2,
    val skuPresetId: String = "sw_cashmere",
    val notes: String = "",
)

@Serializable
data class PaintBid(
    val id: String = UUID.randomUUID().toString(),
    val projectName: String = "Oakridge Living & Trim",
    val clientName: String = "Homeowner Quote",
    val surfaces: List<PaintSurface> = emptyList(),
    val hourlyCrewRate: Double = 65.0,
    val overheadPercent: Double = 12.0,
    val grossMarginPercent: Double = 28.0,
    val calibratedSqFtPerHour: Double? = null,
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
)

@Serializable
data class BucketBreakdown(
    val exactGallons: Double,
    val purchaseGallons: Int,
    val fiveGalPails: Int,
    val oneGalCans: Int,
)

@Serializable
data class SurfaceQuoteBreakdown(
    val surfaceId: String,
    val surfaceName: String,
    val mode: SurfaceMode,
    val sheen: FinishSheen,
    val netPaintableAreaSqFt: Double,
    val primerGallons: Double,
    val finishGallons: Double,
    val prepHours: Double,
    val applicationHours: Double,
    val totalHours: Double,
    val materialCost: Double,
    val laborCost: Double,
)

@Serializable
data class BidCalculationResult(
    val surfaceBreakdowns: List<SurfaceQuoteBreakdown>,
    val totalNetAreaSqFt: Double,
    val primerBuckets: BucketBreakdown,
    val finishBuckets: BucketBreakdown,
    val totalPrepHours: Double,
    val totalApplicationHours: Double,
    val totalCrewHours: Double,
    val materialCost: Double,
    val laborCost: Double,
    val directCost: Double,
    val overheadCost: Double,
    val subtotalCost: Double,
    val netProfit: Double,
    val clientBidTotal: Double,
)

@Serializable
enum class TimerPhase {
    PREP,
    SPRAY_COAT,
}

@Serializable
data class JobTimerState(
    val isRunning: Boolean = false,
    val phase: TimerPhase = TimerPhase.PREP,
    val prepElapsedSeconds: Long = 0L,
    val coatElapsedSeconds: Long = 0L,
    val areaCoveredSqFt: Double = 450.0,
) {
    val totalElapsedSeconds: Long get() = prepElapsedSeconds + coatElapsedSeconds
    val calibratedSqFtPerHour: Double
        get() {
            val activeHours = totalElapsedSeconds / 3600.0
            return if (activeHours >= 0.01) (areaCoveredSqFt / activeHours).coerceIn(40.0, 800.0) else 180.0
        }
}

@Serializable
data class AiPrepAssessment(
    val summary: String,
    val detectedMode: SurfaceMode,
    val suggestedSubstrate: SubstrateType,
    val suggestedPrepTier: PrepTier,
    val vaultedCeilingDetected: Boolean,
    val trimDensityLabel: String,
    val estimatedDoors: Int,
    val estimatedWindows: Int,
    val recommendedFinishCoats: Int,
    val primerRecommended: Boolean,
    val confidenceNote: String,
    val isOfflinePreview: Boolean,
)
