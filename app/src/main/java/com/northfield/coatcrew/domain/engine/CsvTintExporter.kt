package com.northfield.coatcrew.domain.engine

import com.northfield.coatcrew.domain.model.BidCalculationResult
import com.northfield.coatcrew.domain.model.PaintBid
import java.util.Locale

object CsvTintExporter {

    private const val MAX_IMPORT_BYTES = 512 * 1024

    fun sanitizeCell(raw: String): String {
        val trimmed = raw.replace("\r", " ").replace("\n", " ")
        val firstChar = trimmed.firstOrNull()
        val safe = if (firstChar != null && firstChar in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$trimmed"
        } else {
            trimmed
        }
        val escaped = safe.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    fun exportTintCsv(bid: PaintBid, calc: BidCalculationResult): String {
        val sb = StringBuilder()
        sb.appendLine("Project,Client,Surface,Mode,Sheen,NetSqFt,PrimerGal,FinishGal,CrewHrs,MaterialCost,LaborCost")
        calc.surfaceBreakdowns.forEach { row ->
            sb.append(sanitizeCell(bid.projectName)).append(',')
            sb.append(sanitizeCell(bid.clientName)).append(',')
            sb.append(sanitizeCell(row.surfaceName)).append(',')
            sb.append(sanitizeCell(row.mode.name)).append(',')
            sb.append(sanitizeCell(row.sheen.name)).append(',')
            sb.append(String.format(Locale.US, "%.1f", row.netPaintableAreaSqFt)).append(',')
            sb.append(String.format(Locale.US, "%.2f", row.primerGallons)).append(',')
            sb.append(String.format(Locale.US, "%.2f", row.finishGallons)).append(',')
            sb.append(String.format(Locale.US, "%.2f", row.totalHours)).append(',')
            sb.append(String.format(Locale.US, "%.2f", row.materialCost)).append(',')
            sb.appendLine(String.format(Locale.US, "%.2f", row.laborCost))
        }
        sb.appendLine(
            "TOTAL,,All Surfaces,,," +
                "${String.format(Locale.US, "%.1f", calc.totalNetAreaSqFt)}," +
                "${String.format(Locale.US, "%.2f", calc.primerBuckets.exactGallons)}," +
                "${String.format(Locale.US, "%.2f", calc.finishBuckets.exactGallons)}," +
                "${String.format(Locale.US, "%.2f", calc.totalCrewHours)}," +
                "${String.format(Locale.US, "%.2f", calc.materialCost)}," +
                String.format(Locale.US, "%.2f", calc.clientBidTotal),
        )
        return sb.toString()
    }

    fun formatPlainTextQuote(bid: PaintBid, calc: BidCalculationResult): String {
        val sb = StringBuilder()
        sb.appendLine("CoatCrew Paint Estimate — ${bid.projectName}")
        sb.appendLine("Client: ${bid.clientName}")
        sb.appendLine(
            "Primer: ${calc.primerBuckets.purchaseGallons} gal " +
                "(${calc.primerBuckets.fiveGalPails}x5gal + ${calc.primerBuckets.oneGalCans}x1gal)",
        )
        sb.appendLine(
            "Finish: ${calc.finishBuckets.purchaseGallons} gal " +
                "(${calc.finishBuckets.fiveGalPails}x5gal + ${calc.finishBuckets.oneGalCans}x1gal)",
        )
        sb.appendLine(String.format(Locale.US, "Crew Labor: %.1f hrs", calc.totalCrewHours))
        sb.appendLine(String.format(Locale.US, "Total Bid: $%.2f", calc.clientBidTotal))
        sb.appendLine("--- Surfaces ---")
        calc.surfaceBreakdowns.forEach { s ->
            sb.appendLine(
                String.format(
                    Locale.US,
                    "• %s (%s): %.0f sq ft | Primer %.1f gal | Finish %.1f gal | %.1f hr",
                    s.surfaceName,
                    s.sheen.name,
                    s.netPaintableAreaSqFt,
                    s.primerGallons,
                    s.finishGallons,
                    s.totalHours,
                ),
            )
        }
        return sb.toString()
    }

    fun isWithinImportBound(bytes: ByteArray): Boolean = bytes.size <= MAX_IMPORT_BYTES
}
