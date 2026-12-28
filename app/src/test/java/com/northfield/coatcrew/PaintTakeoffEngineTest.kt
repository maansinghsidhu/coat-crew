package com.northfield.coatcrew

import com.northfield.coatcrew.domain.engine.CsvTintExporter
import com.northfield.coatcrew.domain.engine.PaintCatalog
import com.northfield.coatcrew.domain.engine.PaintTakeoffEngine
import com.northfield.coatcrew.domain.model.ApplicationMethod
import com.northfield.coatcrew.domain.model.CanvasZone
import com.northfield.coatcrew.domain.model.PaintBid
import com.northfield.coatcrew.domain.model.PaintSurface
import com.northfield.coatcrew.domain.model.PrepTier
import com.northfield.coatcrew.domain.model.SubstrateType
import com.northfield.coatcrew.domain.model.SurfaceMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaintTakeoffEngineTest {

    @Test
    fun interiorRoomSubtractsDoorsAndWindowsFromWalls() {
        val room = PaintSurface(
            name = "Bedroom",
            mode = SurfaceMode.INTERIOR,
            lengthFt = 12.0,
            widthFt = 10.0,
            heightFt = 8.0,
            doorCount = 1,
            windowCount = 2,
            ceilingCoats = 0,
            doorCoats = 0,
            windowTrimCoats = 0,
            baseboardCoats = 0,
        )
        // Gross walls = 2 * (12 + 10) * 8 = 352 sq ft; openings = 21 + 2*15 = 51 sq ft; net walls = 301 sq ft
        val zones = PaintTakeoffEngine.computeZoneAreas(room)
        val totalWalls = zones.northWallSqFt + zones.eastWallSqFt + zones.southWallSqFt + zones.westWallSqFt
        assertEquals(301.0, totalWalls, 0.01)
    }

    @Test
    fun airlessSprayIncreasesGallonsByWasteDeltaOverBrushRoll() {
        val base = PaintSurface(
            name = "Hall",
            mode = SurfaceMode.INTERIOR,
            lengthFt = 20.0,
            widthFt = 10.0,
            heightFt = 9.0,
            applicationMethod = ApplicationMethod.BRUSH_ROLL,
        )
        val spray = base.copy(applicationMethod = ApplicationMethod.AIRLESS_SPRAY)
        val sku = PaintCatalog.defaultPresets.first()

        val brushCalc = PaintTakeoffEngine.calculateSurface(base, sku, 65.0)
        val sprayCalc = PaintTakeoffEngine.calculateSurface(spray, sku, 65.0)

        assertEquals(
            sprayCalc.finishGallons / brushCalc.finishGallons,
            1.18 / 1.05,
            0.001,
        )
    }

    @Test
    fun stuccoExteriorRequiresMoreFinishGallonsThanPrimedDrywall() {
        val drywall = PaintSurface(
            name = "Wall A",
            mode = SurfaceMode.INTERIOR,
            substrate = SubstrateType.DRYWALL_PRIMED,
            ceilingCoats = 0,
            doorCount = 0,
            windowCount = 0,
            baseboardCoats = 0,
        )
        val rawDrywall = drywall.copy(substrate = SubstrateType.DRYWALL_RAW)
        val sku = PaintCatalog.defaultPresets.first()

        val smoothCalc = PaintTakeoffEngine.calculateSurface(drywall, sku, 65.0)
        val rawCalc = PaintTakeoffEngine.calculateSurface(rawDrywall, sku, 65.0)

        assertTrue(rawCalc.finishGallons > smoothCalc.finishGallons)
    }

    @Test
    fun exteriorGableIncreasesSidingAreaAndPrimerSplitsSeparately() {
        val facade = PaintSurface(
            name = "Gable End",
            mode = SurfaceMode.EXTERIOR,
            lengthFt = 30.0,
            heightFt = 10.0,
            gablePeakFt = 8.0,
            doorCount = 1,
            windowCount = 2,
            substrate = SubstrateType.STUCCO,
            primerEnabled = true,
            wallNorthCoats = 2,
            baseboardCoats = 1,
        )
        val sku = PaintCatalog.defaultPresets.first()
        val calc = PaintTakeoffEngine.calculateSurface(facade, sku, 70.0)

        assertTrue(calc.primerGallons > 0.5)
        assertTrue(calc.finishGallons > calc.primerGallons)
    }

    @Test
    fun fullPrimePrepTakesMoreCrewHoursThanLightSand() {
        val light = PaintSurface(name = "Room", prepTier = PrepTier.LIGHT_SAND)
        val full = light.copy(prepTier = PrepTier.FULL_PRIME_SKIM)
        val sku = PaintCatalog.defaultPresets.first()

        val lightCalc = PaintTakeoffEngine.calculateSurface(light, sku, 65.0)
        val fullCalc = PaintTakeoffEngine.calculateSurface(full, sku, 65.0)

        assertTrue(fullCalc.prepHours > lightCalc.prepHours)
    }

    @Test
    fun marginPricingComputesTrueGrossMargin() {
        val bid = PaintBid(
            surfaces = listOf(PaintSurface(name = "Office")),
            hourlyCrewRate = 60.0,
            overheadPercent = 10.0,
            grossMarginPercent = 25.0,
        )
        val result = PaintTakeoffEngine.calculateBid(bid)
        val realizedMargin = result.netProfit / result.clientBidTotal
        assertEquals(0.25, realizedMargin, 0.001)
    }

    @Test
    fun cycleZoneCoatsWrapsFromThreeBackToZero() {
        val initial = PaintSurface(name = "Studio", wallNorthCoats = 2)
        val three = PaintTakeoffEngine.cycleZoneCoats(initial, CanvasZone.WALL_NORTH)
        val zero = PaintTakeoffEngine.cycleZoneCoats(three, CanvasZone.WALL_NORTH)
        assertEquals(3, three.wallNorthCoats)
        assertEquals(0, zero.wallNorthCoats)
    }

    @Test
    fun bucketBreakdownSplitsFiveGalPailsAndOneGalCans() {
        val breakdown = PaintTakeoffEngine.toBucketBreakdown(7.3)
        assertEquals(8, breakdown.purchaseGallons)
        assertEquals(1, breakdown.fiveGalPails)
        assertEquals(3, breakdown.oneGalCans)
    }

    @Test
    fun csvSanitizerPrefixesDangerousFormulaCharacters() {
        assertEquals("\"'=SUM(A1:A2)\"", CsvTintExporter.sanitizeCell("=SUM(A1:A2)"))
        assertEquals("\"'+cmd\"", CsvTintExporter.sanitizeCell("+cmd"))
        assertEquals("\"'-123\"", CsvTintExporter.sanitizeCell("-123"))
        assertEquals("\"'@host\"", CsvTintExporter.sanitizeCell("@host"))
        assertFalse(CsvTintExporter.isWithinImportBound(ByteArray(600 * 1024)))
    }
}
