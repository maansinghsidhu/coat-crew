package com.northfield.coatcrew.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.northfield.coatcrew.domain.model.ApplicationMethod
import com.northfield.coatcrew.domain.model.FinishSheen
import com.northfield.coatcrew.domain.model.PaintBid
import com.northfield.coatcrew.domain.model.PaintSkuPreset
import com.northfield.coatcrew.domain.model.PaintSurface
import com.northfield.coatcrew.domain.model.PrepTier
import com.northfield.coatcrew.domain.model.SubstrateType
import com.northfield.coatcrew.domain.model.SurfaceMode

@Entity(tableName = "painting_bids")
data class PaintBidEntity(
    @PrimaryKey
    val id: String,
    val projectName: String,
    val clientName: String,
    val hourlyCrewRate: Double,
    val overheadPercent: Double,
    val grossMarginPercent: Double,
    val calibratedSqFtPerHour: Double?,
    val updatedAtEpochMs: Long,
)

@Entity(
    tableName = "painting_surfaces",
    foreignKeys = [
        ForeignKey(
            entity = PaintBidEntity::class,
            parentColumns = ["id"],
            childColumns = ["bidId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["bidId"])],
)
data class PaintSurfaceEntity(
    @PrimaryKey
    val id: String,
    val bidId: String,
    val sortOrder: Int,
    val name: String,
    val mode: String,
    val lengthFt: Double,
    val widthFt: Double,
    val heightFt: Double,
    val gablePeakFt: Double,
    val doorCount: Int,
    val windowCount: Int,
    val substrate: String,
    val applicationMethod: String,
    val prepTier: String,
    val finishSheen: String,
    val primerEnabled: Boolean,
    val wallNorthCoats: Int,
    val wallEastCoats: Int,
    val wallSouthCoats: Int,
    val wallWestCoats: Int,
    val ceilingCoats: Int,
    val doorCoats: Int,
    val windowTrimCoats: Int,
    val baseboardCoats: Int,
    val skuPresetId: String,
    val notes: String,
)

@Entity(tableName = "paint_sku_presets")
data class PaintSkuPresetEntity(
    @PrimaryKey
    val id: String,
    val brand: String,
    val productName: String,
    val firstCoatSpreadSqFtPerGal: Double,
    val nextCoatSpreadSqFtPerGal: Double,
    val primerSpreadSqFtPerGal: Double,
    val finishCostPerGal: Double,
    val primerCostPerGal: Double,
    val isProPreset: Boolean,
)

data class BidWithSurfaces(
    @Embedded
    val bid: PaintBidEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "bidId",
    )
    val surfaces: List<PaintSurfaceEntity>,
)

fun BidWithSurfaces.toDomain(): PaintBid = PaintBid(
    id = bid.id,
    projectName = bid.projectName,
    clientName = bid.clientName,
    surfaces = surfaces.sortedBy { it.sortOrder }.map { it.toDomain() },
    hourlyCrewRate = bid.hourlyCrewRate,
    overheadPercent = bid.overheadPercent,
    grossMarginPercent = bid.grossMarginPercent,
    calibratedSqFtPerHour = bid.calibratedSqFtPerHour,
    updatedAtEpochMs = bid.updatedAtEpochMs,
)

fun PaintSurfaceEntity.toDomain(): PaintSurface = PaintSurface(
    id = id,
    name = name,
    mode = runCatching { SurfaceMode.valueOf(mode) }.getOrDefault(SurfaceMode.INTERIOR),
    lengthFt = lengthFt,
    widthFt = widthFt,
    heightFt = heightFt,
    gablePeakFt = gablePeakFt,
    doorCount = doorCount,
    windowCount = windowCount,
    substrate = runCatching { SubstrateType.valueOf(substrate) }.getOrDefault(SubstrateType.DRYWALL_PRIMED),
    applicationMethod = runCatching { ApplicationMethod.valueOf(applicationMethod) }
        .getOrDefault(ApplicationMethod.BRUSH_ROLL),
    prepTier = runCatching { PrepTier.valueOf(prepTier) }.getOrDefault(PrepTier.LIGHT_SAND),
    finishSheen = runCatching { FinishSheen.valueOf(finishSheen) }.getOrDefault(FinishSheen.EGGSHELL),
    primerEnabled = primerEnabled,
    wallNorthCoats = wallNorthCoats,
    wallEastCoats = wallEastCoats,
    wallSouthCoats = wallSouthCoats,
    wallWestCoats = wallWestCoats,
    ceilingCoats = ceilingCoats,
    doorCoats = doorCoats,
    windowTrimCoats = windowTrimCoats,
    baseboardCoats = baseboardCoats,
    skuPresetId = skuPresetId,
    notes = notes,
)

fun PaintBid.toEntity(): PaintBidEntity = PaintBidEntity(
    id = id,
    projectName = projectName,
    clientName = clientName,
    hourlyCrewRate = hourlyCrewRate,
    overheadPercent = overheadPercent,
    grossMarginPercent = grossMarginPercent,
    calibratedSqFtPerHour = calibratedSqFtPerHour,
    updatedAtEpochMs = updatedAtEpochMs,
)

fun PaintSurface.toEntity(bidId: String, sortOrder: Int): PaintSurfaceEntity = PaintSurfaceEntity(
    id = id,
    bidId = bidId,
    sortOrder = sortOrder,
    name = name,
    mode = mode.name,
    lengthFt = lengthFt,
    widthFt = widthFt,
    heightFt = heightFt,
    gablePeakFt = gablePeakFt,
    doorCount = doorCount,
    windowCount = windowCount,
    substrate = substrate.name,
    applicationMethod = applicationMethod.name,
    prepTier = prepTier.name,
    finishSheen = finishSheen.name,
    primerEnabled = primerEnabled,
    wallNorthCoats = wallNorthCoats,
    wallEastCoats = wallEastCoats,
    wallSouthCoats = wallSouthCoats,
    wallWestCoats = wallWestCoats,
    ceilingCoats = ceilingCoats,
    doorCoats = doorCoats,
    windowTrimCoats = windowTrimCoats,
    baseboardCoats = baseboardCoats,
    skuPresetId = skuPresetId,
    notes = notes,
)

fun PaintSkuPresetEntity.toDomain(): PaintSkuPreset = PaintSkuPreset(
    id = id,
    brand = brand,
    productName = productName,
    firstCoatSpreadSqFtPerGal = firstCoatSpreadSqFtPerGal,
    nextCoatSpreadSqFtPerGal = nextCoatSpreadSqFtPerGal,
    primerSpreadSqFtPerGal = primerSpreadSqFtPerGal,
    finishCostPerGal = finishCostPerGal,
    primerCostPerGal = primerCostPerGal,
    isProPreset = isProPreset,
)

fun PaintSkuPreset.toEntity(): PaintSkuPresetEntity = PaintSkuPresetEntity(
    id = id,
    brand = brand,
    productName = productName,
    firstCoatSpreadSqFtPerGal = firstCoatSpreadSqFtPerGal,
    nextCoatSpreadSqFtPerGal = nextCoatSpreadSqFtPerGal,
    primerSpreadSqFtPerGal = primerSpreadSqFtPerGal,
    finishCostPerGal = finishCostPerGal,
    primerCostPerGal = primerCostPerGal,
    isProPreset = isProPreset,
)
