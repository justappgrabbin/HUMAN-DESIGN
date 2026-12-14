package com.example.engine

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.OutputStream

/**
 * Generates a structured multi-page Human Design + Astrology + Variables + DreamRave PDF report
 * directly onto a user-selected SAF OutputStream (zero broad storage permissions required).
 */
object PdfReportExporter {

    private const val PAGE_WIDTH = 595   // A4 portrait points
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 44f
    private const val MAX_LINE_WIDTH = PAGE_WIDTH - 88f

    fun writeChartPdf(
        chart: CalculatedChart,
        astroWheel: AstrologyWheelReport,
        variables: CompleteVariablesReport,
        dreamRave: DreamRaveChartReport,
        context: Context,
        output: OutputStream,
    ) {
        val doc = PdfDocument()
        val constants = HdAssetLoader.constants(context)

        val titlePaint = Paint().apply {
            color = Color.rgb(34, 42, 48)
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.rgb(160, 74, 48)
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(42, 46, 52)
            textSize = 9.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.rgb(100, 108, 118)
            textSize = 8.4f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            isAntiAlias = true
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas
        var y = 50f

        fun newPageIfNeeded(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - 44f) {
                canvas.drawText("Page $pageNum · ${chart.input.name} (${chart.zodiacFrame.shortLabel})", MARGIN_X, PAGE_HEIGHT - 22f, mutedPaint)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                canvas = page.canvas
                y = 50f
            }
        }

        fun drawWrapped(text: String, paint: Paint, lineHeight: Float = 13.5f) {
            text.split('\n').forEach { para ->
                val words = para.split(' ')
                var line = StringBuilder()
                words.forEach { w ->
                    val candidate = if (line.isEmpty()) w else "$line $w"
                    if (paint.measureText(candidate) > MAX_LINE_WIDTH && line.isNotEmpty()) {
                        newPageIfNeeded(lineHeight + 4f)
                        canvas.drawText(line.toString(), MARGIN_X, y, paint)
                        y += lineHeight
                        line = StringBuilder(w)
                    } else {
                        if (line.isNotEmpty()) line.append(' ')
                        line.append(w)
                    }
                }
                if (line.isNotEmpty()) {
                    newPageIfNeeded(lineHeight + 4f)
                    canvas.drawText(line.toString(), MARGIN_X, y, paint)
                    y += lineHeight
                }
            }
        }

        fun drawHeading(title: String) {
            newPageIfNeeded(28f)
            y += 6f
            canvas.drawText(title, MARGIN_X, y, sectionPaint)
            y += 14f
        }

        // Page 1 Header
        canvas.drawText("HUMAN DESIGN & ASTROLOGY SYNTHESIS REPORT", MARGIN_X, y, titlePaint)
        y += 16f
        drawWrapped(
            "${chart.input.name} | Birth: ${chart.input.birthDate} ${chart.input.birthTime} (${chart.input.timezoneId}) | ${astroWheel.placeLabel}",
            bodyPaint,
        )
        drawWrapped("Frame: ${chart.zodiacFrame.label} · Ephemeris: VSOP87 / Meeus Ch. 37 & 47 · Nodes: ${chart.input.nodeMode.displayLabel}", mutedPaint)
        y += 6f

        drawHeading("1. CORE BODYGRAPH MECHANICS")
        drawWrapped(
            "Type: ${chart.type.name} (${chart.type.strategyShort})\n" +
                "Inner Authority: ${chart.authority.name} · Definition: ${chart.definition.name}\n" +
                "Profile: ${chart.profile.code} ${chart.profile.name} (${chart.profile.angle.displayName})\n" +
                "Signature: ${chart.type.signature} | Not-Self: ${chart.type.notSelf}\n" +
                "Incarnation Cross: ${chart.incarnationCross.formatted} (${chart.incarnationCross.quarterName} Quarter)\n" +
                "Defined Centers: ${chart.definedCenters.joinToString { it.displayName }.ifBlank { "None (Reflector)" }}\n" +
                "Undefined Centers: ${chart.undefinedCenters.joinToString { it.displayName }}",
            bodyPaint,
        )

        drawHeading("2. FOUR VARIABLES, PHS & RAVE PSYCHOLOGY (${variables.code})")
        drawWrapped(
            "16-Variable Configuration: ${variables.sixteenConfig.archetypeTitle} (${variables.sixteenConfig.strategicVsReceptiveRatio})\n" +
                "• Determination (D Sun C${variables.determinationSpec.color} T${variables.designCognitionSpec.tone}): ${variables.determinationSpec.name} — ${variables.determinationSpec.activeCondition} | Cognition: ${variables.designCognitionSpec.name}\n" +
                "• Environment (D Nodes C${variables.environmentSpec.color} T${variables.environmentArrow.activation.tone}): ${variables.environmentSpec.name} — ${variables.environmentSpec.activeOrientation}\n" +
                "• Perspective (P Nodes C${variables.perspectiveSpec.color} T${variables.perspectiveArrow.activation.tone}): ${variables.perspectiveSpec.name} — ${variables.perspectiveSpec.activeView} (Distraction: ${variables.perspectiveSpec.distractionName})\n" +
                "• Motivation (P Sun C${variables.motivationSpec.color} T${variables.motivationArrow.activation.tone}): ${variables.motivationSpec.name} — ${variables.motivationSpec.activeRole} (Transference: ${variables.motivationSpec.transferenceName})\n" +
                variables.medicalDisclaimer,
            bodyPaint,
        )

        drawHeading("3. DEFINED CHANNELS (${chart.definedChannels.size}/36)")
        if (chart.definedChannels.isEmpty()) {
            drawWrapped("No fixed defined channels (Reflector aura).", bodyPaint)
        } else {
            chart.definedChannels.forEach { ch ->
                drawWrapped("• ${ch.id} ${ch.name} (${ch.centers.first.displayName} <-> ${ch.centers.second.displayName}): ${ReadingContentEngine.CHANNEL_EXPRESSIONS[ch.id] ?: ch.userLine}", bodyPaint)
            }
        }

        drawHeading("4. PLANETARY ACTIVATIONS & ASTROLOGICAL HOUSES (${astroWheel.effectiveHouseSystem.displayName})")
        drawWrapped(
            "Angles: ASC ${EphemerisEngine.formatZodiacCompact(astroWheel.ascendantDeg)} · MC ${EphemerisEngine.formatZodiacCompact(astroWheel.midheavenDeg)} · " +
                "Part of Fortune ${EphemerisEngine.formatZodiacCompact(astroWheel.partOfFortuneDeg)} · Vertex ${EphemerisEngine.formatZodiacCompact(astroWheel.vertexDeg)}",
            bodyPaint,
        )
        astroWheel.placements.forEach { pt ->
            drawWrapped("• ${pt.canonical13.compact} [${pt.dignity}]", bodyPaint)
        }

        drawHeading("5. DREAMRAVE (5-CENTER, 15-GATE SLEEPING MATRIX)")
        drawWrapped(
            "Sleeping Type: ${dreamRave.sleepingType.label}\n" +
                "Active Sleeping Centers: ${dreamRave.activeCenters.joinToString { it.displayName }.ifBlank { "None (Sleeping Reflector)" }}\n" +
                "Natal Dream Gates: ${dreamRave.activeGates.joinToString().ifBlank { "None" }}\n" +
                "Comparison: ${dreamRave.wakingVsSleepingComparison}",
            bodyPaint,
        )

        drawHeading("6. EPISTEMIC SOURCE & STUDY BOUNDARIES")
        drawWrapped(
            "Astronomical angles, ephemeris coordinates, and HD mandala geometry are deterministically computed on-device. " +
                "Line keynotes, PHS hypotheses, and Rave Psychology guidance reflect original Human Design teachings (Ra Uru Hu) " +
                "framed strictly for personal experimentation rather than medical diagnosis.",
            mutedPaint,
        )

        canvas.drawText("Page $pageNum · ${chart.input.name} (${chart.zodiacFrame.shortLabel})", MARGIN_X, PAGE_HEIGHT - 22f, mutedPaint)
        doc.finishPage(page)
        doc.writeTo(output)
        doc.close()
    }
}
