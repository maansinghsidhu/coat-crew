package com.northfield.coatcrew.data.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.northfield.coatcrew.domain.model.BidCalculationResult
import com.northfield.coatcrew.domain.model.PaintBid
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PdfProposalGenerator(private val context: Context) {

    fun generateProposalPdf(bid: PaintBid, calc: BidCalculationResult): File {
        val proposalsDir = File(context.filesDir, "proposals").apply { mkdirs() }
        val safeName = bid.projectName.replace(Regex("[^A-Za-z0-9_-]"), "_").take(32).ifBlank { "CoatCrew_Bid" }
        val outFile = File(proposalsDir, "${safeName}_proposal.pdf")

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val headerBg = Paint().apply { color = Color.parseColor("#15171C") }
        val accentBar = Paint().apply { color = Color.parseColor("#1E88E5") }
        val goldBar = Paint().apply { color = Color.parseColor("#F4B400") }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#D6EAFF")
            textSize = 11f
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.parseColor("#1565C0")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#14171D")
            textSize = 10.5f
            isAntiAlias = true
        }
        val monoPaint = Paint().apply {
            color = Color.parseColor("#14171D")
            textSize = 10.5f
            typeface = Typeface.MONOSPACE
            isAntiAlias = true
        }
        val rulePaint = Paint().apply {
            color = Color.parseColor("#D5D8DF")
            strokeWidth = 1f
        }

        canvas.drawRect(0f, 0f, 595f, 92f, headerBg)
        canvas.drawRect(0f, 92f, 595f, 98f, accentBar)
        canvas.drawRect(0f, 98f, 595f, 102f, goldBar)

        canvas.drawText("CoatCrew — Painting Proposal", 36f, 42f, titlePaint)
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        canvas.drawText(
            "Project: ${bid.projectName}   |   Client: ${bid.clientName}   |   Date: $dateStr",
            36f,
            68f,
            subtitlePaint,
        )

        var y = 134f
        canvas.drawText("1. Executive Material & Labor Summary", 36f, y, sectionPaint)
        y += 20f
        canvas.drawText(
            String.format(Locale.US, "Total Net Paintable Area: %.0f sq ft", calc.totalNetAreaSqFt),
            36f,
            y,
            monoPaint,
        )
        y += 16f
        canvas.drawText(
            "Primer Needed: ${calc.primerBuckets.purchaseGallons} gal " +
                "(${calc.primerBuckets.fiveGalPails}x5gal + ${calc.primerBuckets.oneGalCans}x1gal)",
            36f,
            y,
            monoPaint,
        )
        y += 16f
        canvas.drawText(
            "Finish Needed: ${calc.finishBuckets.purchaseGallons} gal " +
                "(${calc.finishBuckets.fiveGalPails}x5gal + ${calc.finishBuckets.oneGalCans}x1gal)",
            36f,
            y,
            monoPaint,
        )
        y += 16f
        canvas.drawText(
            String.format(
                Locale.US,
                "Crew Hours: %.1f hr (Prep %.1f hr + Application %.1f hr)",
                calc.totalCrewHours,
                calc.totalPrepHours,
                calc.totalApplicationHours,
            ),
            36f,
            y,
            monoPaint,
        )

        y += 26f
        canvas.drawLine(36f, y, 559f, y, rulePaint)
        y += 22f
        canvas.drawText("2. Room-by-Room Sheen & Coat Schedule", 36f, y, sectionPaint)
        y += 18f
        calc.surfaceBreakdowns.take(12).forEach { row ->
            canvas.drawText(
                String.format(
                    Locale.US,
                    "• %-20s | %-10s | %.0f sq ft | P: %.1fg | F: %.1fg | %.1f hr",
                    row.surfaceName.take(20),
                    row.sheen.name,
                    row.netPaintableAreaSqFt,
                    row.primerGallons,
                    row.finishGallons,
                    row.totalHours,
                ),
                36f,
                y,
                monoPaint,
            )
            y += 16f
        }

        y += 14f
        canvas.drawLine(36f, y, 559f, y, rulePaint)
        y += 22f
        canvas.drawText("3. Commercial Proposal Tiers & Pricing", 36f, y, sectionPaint)
        y += 18f
        val basePrice = calc.clientBidTotal
        canvas.drawText(
            String.format(Locale.US, "Standard Scope (Selected Sheen & Prep): $%.2f", basePrice),
            36f,
            y,
            monoPaint,
        )
        y += 16f
        canvas.drawText(
            String.format(Locale.US, "Premium Scuff-Shield Upgrade (+12%%):   $%.2f", basePrice * 1.12),
            36f,
            y,
            monoPaint,
        )
        y += 24f

        canvas.drawText("4. Workmanship & Warranty Terms", 36f, y, sectionPaint)
        y += 16f
        canvas.drawText(
            "Includes masking, floor drop cloths, caulked trim joints, and 2-year peeling/blistering labor warranty.",
            36f,
            y,
            bodyPaint,
        )
        y += 15f
        canvas.drawText(
            "Proposal valid for 30 days. Prepared with CoatCrew Studio Takeoff.",
            36f,
            y,
            bodyPaint,
        )

        doc.finishPage(page)
        FileOutputStream(outFile).use { out ->
            doc.writeTo(out)
        }
        doc.close()
        return outFile
    }
}
