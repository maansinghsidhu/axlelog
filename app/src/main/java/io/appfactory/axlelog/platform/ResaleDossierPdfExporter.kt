package io.appfactory.axlelog.platform

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import io.appfactory.axlelog.domain.backup.ImportExportCodec
import io.appfactory.axlelog.domain.engine.VinDecoderEngine
import io.appfactory.axlelog.domain.model.FuelLog
import io.appfactory.axlelog.domain.model.ServiceLog
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.domain.model.VehicleTelemetrySnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale

private class DossierPaints {
    val headerBg = Paint().apply { color = Color.rgb(17, 19, 23) }
    val amberAccent = Paint().apply { color = Color.rgb(245, 158, 11) }
    val cardBg = Paint().apply { color = Color.rgb(246, 244, 238) }
    val border = Paint().apply {
        color = Color.rgb(206, 200, 186)
        strokeWidth = 1f
        style = Paint.Style.STROKE
    }
    val divider = Paint().apply {
        color = Color.rgb(218, 214, 203)
        strokeWidth = 1f
    }
    val bannerTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textSize = 18f
    }
    val bannerSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(245, 158, 11)
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textSize = 10f
    }
    val sectionTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(17, 19, 23)
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textSize = 13f
    }
    val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(30, 35, 42)
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textSize = 10f
    }
    val mono = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(30, 35, 42)
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        textSize = 9.5f
    }
    val monoRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(29, 78, 216)
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textSize = 10f
        textAlign = Paint.Align.RIGHT
    }
    val muted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(95, 102, 114)
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        textSize = 8.5f
    }
}

private data class PdfPageMeta(
    val doc: PdfDocument,
    val pageNum: Int,
    val totalPages: Int,
    val vehicle: Vehicle,
    val currencyCode: String,
    val paints: DossierPaints,
)

/**
 * PRO Branded Multi-Page PDF Vehicle Resale Dossier Exporter.
 * Renders a verified odometer timeline, vehicle specifications, VIN verification block,
 * efficiency metrics, and full chronological service history using Android [PdfDocument].
 */
@Suppress("TooManyFunctions")
object ResaleDossierPdfExporter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 38f
    private const val MAX_CONTENT_Y = PAGE_HEIGHT - 56f
    private const val FUEL_ROWS_PER_PAGE = 28

    suspend fun exportResaleDossier(
        context: Context,
        snapshot: VehicleTelemetrySnapshot,
        fuelLogs: List<FuelLog>,
        serviceLogs: List<ServiceLog>,
        currencyCode: String = "USD",
    ): File = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        try {
            val paints = DossierPaints()
            val sortedServices = serviceLogs.sortedByDescending { it.servicedAtMs }
            val sortedFuel = fuelLogs.sortedByDescending { it.odometer }
            val firstPageCapacityY = MAX_CONTENT_Y - 252f
            val contPageCapacityY = MAX_CONTENT_Y - 86f
            val servicePages = paginateServiceLogs(sortedServices, firstPageCapacityY, contPageCapacityY)
            val firstChunk = servicePages.firstOrNull().orEmpty()
            val remainingChunks = if (servicePages.size > 1) servicePages.drop(1) else emptyList()
            val fuelPages = sortedFuel.chunked(FUEL_ROWS_PER_PAGE)
            val totalPages = 1 + remainingChunks.size + fuelPages.size

            drawCoverAndSummaryPage(
                meta = PdfPageMeta(doc, 1, totalPages, snapshot.vehicle, currencyCode, paints),
                snapshot = snapshot,
                services = firstChunk,
            )

            var currentPage = 2
            for (chunk in remainingChunks) {
                drawContinuationServicePage(
                    meta = PdfPageMeta(doc, currentPage++, totalPages, snapshot.vehicle, currencyCode, paints),
                    services = chunk,
                )
            }

            fuelPages.forEachIndexed { pageIndex, chunk ->
                drawOdometerTimelinePage(
                    meta = PdfPageMeta(doc, currentPage++, totalPages, snapshot.vehicle, currencyCode, paints),
                    fuelLogs = chunk,
                    isContinuation = pageIndex > 0,
                )
            }

            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeSlug =
                snapshot.vehicle.name
                    .lowercase()
                    .replace(Regex("[^a-z0-9]+"), "-")
                    .trim('-')
                    .ifEmpty { "vehicle" }
            val outFile = File(dir, "axlelog-dossier-$safeSlug-${System.currentTimeMillis()}.pdf")
            FileOutputStream(outFile).use { doc.writeTo(it) }
            outFile
        } finally {
            doc.close()
        }
    }

    private fun drawCoverAndSummaryPage(
        meta: PdfPageMeta,
        snapshot: VehicleTelemetrySnapshot,
        services: List<ServiceLog>,
    ) {
        val page = meta.doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, meta.pageNum).create())
        val c = page.canvas
        val v = snapshot.vehicle
        val paints = meta.paints
        val right = PAGE_WIDTH - MARGIN

        drawHeaderBanner(c, v, paints)

        var y = 114f
        c.drawRect(MARGIN, y, right, y + 84f, paints.cardBg)
        c.drawRect(MARGIN, y, right, y + 84f, paints.border)

        val numFmt = NumberFormat.getIntegerInstance(Locale.US)
        val odoText = "${numFmt.format(v.currentOdometer.toLong())} ${v.odometerUnit.shortLabel}"
        val avgEcoText =
            snapshot.fuelSummary.averageEconomy?.let {
                String.format(Locale.US, "%.1f %s", it, snapshot.fuelSummary.economyUnit.label)
            } ?: "N/A"
        val totalSvcCost = ImportExportCodec.formatCurrencyCents(snapshot.totalServiceCostCents, meta.currencyCode)
        val totalFuelCost = ImportExportCodec.formatCurrencyCents(
            snapshot.fuelSummary.totalFuelCostCents,
            meta.currencyCode,
        )

        c.drawText("VEHICLE PROFILE & VERIFIED TELEMETRY", MARGIN + 12f, y + 20f, paints.sectionTitle)
        val makeModelRaw = "${v.modelYear ?: ""} ${v.make} ${v.model}".trim().ifEmpty { v.name }
        c.drawText("Make/Model: ${makeModelRaw.take(36)}", MARGIN + 12f, y + 38f, paints.body)
        c.drawText("Powertrain: ${v.fuelType.label} (${v.vehicleType.label})", MARGIN + 12f, y + 54f, paints.body)
        val vinInfo =
            if (v.vin.isNotBlank()) {
                val decoded = VinDecoderEngine.decode(v.vin)
                "VIN: ${decoded.normalizedVin}  [${if (decoded.isCheckDigitValid) "CHECKSUM OK" else "UNVERIFIED"}]"
            } else {
                "VIN: Not recorded on file"
            }
        c.drawText(vinInfo, MARGIN + 12f, y + 70f, paints.mono)

        c.drawText("CURRENT ODO: $odoText", right - 12f, y + 38f, paints.monoRight)
        c.drawText("AVG ECONOMY: $avgEcoText", right - 12f, y + 54f, paints.monoRight)
        c.drawText("SERVICE + FUEL: $totalSvcCost / $totalFuelCost", right - 12f, y + 70f, paints.monoRight)

        y += 108f
        c.drawText("VERIFIED MAINTENANCE & SERVICE HISTORY", MARGIN, y, paints.sectionTitle)
        y += 12f
        c.drawLine(MARGIN, y, right, y, paints.divider)
        y += 18f

        if (services.isEmpty()) {
            c.drawText("No service records logged for this vehicle yet.", MARGIN, y, paints.body)
        } else {
            services.forEach { svc ->
                y = drawServiceRow(c, svc, v, meta.currencyCode, paints, MARGIN, right, y)
            }
        }
        drawFooter(c, meta.pageNum, meta.totalPages, paints)
        meta.doc.finishPage(page)
    }

    private fun drawContinuationServicePage(meta: PdfPageMeta, services: List<ServiceLog>) {
        val page = meta.doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, meta.pageNum).create())
        val c = page.canvas
        val right = PAGE_WIDTH - MARGIN
        var y = 52f
        c.drawText(
            "${meta.vehicle.name.take(36)} — Service History (Continued)",
            MARGIN,
            y,
            meta.paints.sectionTitle,
        )
        y += 14f
        c.drawLine(MARGIN, y, right, y, meta.paints.divider)
        y += 20f
        services.forEach { svc ->
            y = drawServiceRow(c, svc, meta.vehicle, meta.currencyCode, meta.paints, MARGIN, right, y)
        }
        drawFooter(c, meta.pageNum, meta.totalPages, meta.paints)
        meta.doc.finishPage(page)
    }

    private fun drawOdometerTimelinePage(
        meta: PdfPageMeta,
        fuelLogs: List<FuelLog>,
        isContinuation: Boolean,
    ) {
        val page = meta.doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, meta.pageNum).create())
        val c = page.canvas
        val right = PAGE_WIDTH - MARGIN
        var y = 52f
        val suffix = if (isContinuation) " (Continued)" else ""
        c.drawText(
            "${meta.vehicle.name.take(30)} — Verified Odometer & Refuel Audit Trail$suffix",
            MARGIN,
            y,
            meta.paints.sectionTitle,
        )
        y += 14f
        c.drawLine(MARGIN, y, right, y, meta.paints.divider)
        y += 20f
        val numFmt = NumberFormat.getIntegerInstance(Locale.US)
        for (log in fuelLogs) {
            val dateStr = ImportExportCodec.formatIsoDate(log.loggedAtMs)
            val odoStr = "${numFmt.format(log.odometer.toLong())} ${meta.vehicle.odometerUnit.shortLabel}"
            val volStr = String.format(Locale.US, "%.2f %s", log.volume, log.volumeUnit.shortLabel)
            val costStr = log.totalCostCents?.let {
                ImportExportCodec.formatCurrencyCents(it.toLong(), meta.currencyCode)
            } ?: "—"
            c.drawText("$dateStr   $odoStr   •   $volStr", MARGIN, y, meta.paints.mono)
            c.drawText(costStr, right, y, meta.paints.monoRight)
            y += 22f
            c.drawLine(MARGIN, y - 8f, right, y - 8f, meta.paints.divider)
        }
        drawFooter(c, meta.pageNum, meta.totalPages, meta.paints)
        meta.doc.finishPage(page)
    }

    private fun drawHeaderBanner(c: Canvas, vehicle: Vehicle, paints: DossierPaints) {
        c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 92f, paints.headerBg)
        c.drawRect(0f, 88f, PAGE_WIDTH.toFloat(), 92f, paints.amberAccent)
        c.drawText("AXLELOG // VEHICLE RESALE DOSSIER", MARGIN, 40f, paints.bannerTitle)
        val bannerSubText =
            "VERIFIED LOGBOOK · ${vehicle.name.take(34).uppercase()} · GENERATED " +
                ImportExportCodec.formatIsoDate(System.currentTimeMillis())
        c.drawText(
            bannerSubText,
            MARGIN,
            64f,
            paints.bannerSub,
        )
    }

    @Suppress("LongParameterList")
    private fun drawServiceRow(
        c: Canvas,
        svc: ServiceLog,
        vehicle: Vehicle,
        currencyCode: String,
        paints: DossierPaints,
        left: Float,
        right: Float,
        y: Float,
    ): Float {
        val dateStr = ImportExportCodec.formatIsoDate(svc.servicedAtMs)
        val odoStr = "${svc.odometer.toLong()} ${vehicle.odometerUnit.shortLabel}"
        val costStr = svc.costCents?.let {
            ImportExportCodec.formatCurrencyCents(it.toLong(), currencyCode)
        } ?: "DIY / —"
        c.drawText("$dateStr  [$odoStr]  ${svc.serviceType.shortBadge}: ${svc.title.take(36)}", left, y, paints.body)
        c.drawText(costStr, right, y, paints.monoRight)
        var nextY = y + 14f
        if (svc.notes.isNotBlank()) {
            c.drawText("  Note: ${svc.notes.take(78)}", left, nextY, paints.muted)
            nextY += 13f
        }
        c.drawLine(left, nextY - 4f, right, nextY - 4f, paints.divider)
        return nextY + 11f
    }

    private fun paginateServiceLogs(
        services: List<ServiceLog>,
        firstPageHeight: Float,
        continuationPageHeight: Float,
    ): List<List<ServiceLog>> {
        if (services.isEmpty()) return emptyList()
        val pages = mutableListOf<List<ServiceLog>>()
        var current = mutableListOf<ServiceLog>()
        var usedHeight = 0f
        var limit = firstPageHeight
        for (svc in services) {
            val rowHeight = if (svc.notes.isNotBlank()) 38f else 25f
            if (current.isNotEmpty() && usedHeight + rowHeight > limit) {
                pages += current
                current = mutableListOf()
                usedHeight = 0f
                limit = continuationPageHeight
            }
            current += svc
            usedHeight += rowHeight
        }
        if (current.isNotEmpty()) pages += current
        return pages
    }

    private fun drawFooter(c: Canvas, pageNum: Int, totalPages: Int, paints: DossierPaints) {
        c.drawText(
            "AxleLog Offline Garage Ledger  •  Page $pageNum of $totalPages",
            MARGIN,
            PAGE_HEIGHT - 24f,
            paints.muted,
        )
    }
}
