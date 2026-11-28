package com.spendwise.app.report

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.compose.ui.graphics.toArgb
import com.spendwise.app.data.Budget
import com.spendwise.app.data.Categories
import com.spendwise.app.data.Fmt
import com.spendwise.app.data.OVERALL
import com.spendwise.app.data.Txn
import com.spendwise.app.data.expense
import com.spendwise.app.data.inMonth
import com.spendwise.app.data.income
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.abs

/** Builds a one-month PDF report: totals, categories, budgets and every transaction. */
object PdfReport {
    private const val W = 595 // A4 in points
    private const val H = 842
    private const val M = 40f // margin

    private val ink = 0xFF0F172A.toInt()
    private val muted = 0xFF64748B.toInt()
    private val line = 0xFFE2E8F0.toInt()
    private val track = 0xFFEEF0F6.toInt()
    private val green = 0xFF16A34A.toInt()
    private val red = 0xFFE11D48.toInt()
    private val amber = 0xFFF59E0B.toInt()
    private val indigo = 0xFF4F46E5.toInt()

    fun build(context: Context, month: YearMonth, all: List<Txn>, budgets: List<Budget>, currency: String): File {
        val txns = all.inMonth(month).sortedWith(compareBy<Txn> { it.date }.thenBy { it.id })
        val prev = all.inMonth(month.minusMonths(1))
        val income = txns.income()
        val expense = txns.expense()
        val byCat = txns.filter { !it.isIncome }.groupBy { it.category }
            .mapValues { e -> e.value.sumOf { it.amount } }.toList().sortedByDescending { it.second }

        val doc = PdfDocument()
        var pageNo = 0
        lateinit var page: PdfDocument.Page
        lateinit var c: Canvas
        var y = 0f

        fun footer() {
            val p = text(9f, muted)
            c.drawText("Spendwise · ${month.format(Fmt.monthYear)} report · generated ${LocalDate.now().format(Fmt.dateLong)}", M, H - 24f, p)
            p.textAlign = Paint.Align.RIGHT
            c.drawText("Page $pageNo", W - M, H - 24f, p)
        }

        fun newPage() {
            if (pageNo > 0) {
                footer()
                doc.finishPage(page)
            }
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, pageNo).create())
            c = page.canvas
            y = M
        }

        fun ensure(space: Float) {
            if (y + space > H - 50f) newPage()
        }

        // ---- page 1 header ----
        newPage()
        val header = RectF(0f, 0f, W.toFloat(), 120f)
        val grad = Paint().apply {
            shader = LinearGradient(0f, 0f, W.toFloat(), 120f, intArrayOf(0xFF4338CA.toInt(), 0xFF6D28D9.toInt(), 0xFFC026D3.toInt()), null, Shader.TileMode.CLAMP)
        }
        c.drawRect(header, grad)
        c.drawText("SPENDWISE", M, 42f, text(10f, 0xCCFFFFFF.toInt(), bold = true))
        c.drawText("Monthly report", M, 76f, text(26f, 0xFFFFFFFF.toInt(), bold = true))
        c.drawText(month.format(Fmt.monthYear), M, 100f, text(13f, 0xDDFFFFFF.toInt()))
        y = 150f

        // ---- totals ----
        val boxW = (W - 2 * M - 20f) / 3f
        listOf(
            Triple("Income", Fmt.money(income, currency), green),
            Triple("Expenses", Fmt.money(expense, currency), red),
            Triple("Net", Fmt.money(income - expense, currency), if (income >= expense) indigo else red),
        ).forEachIndexed { i, (label, value, color) ->
            val x = M + i * (boxW + 10f)
            val r = RectF(x, y, x + boxW, y + 64f)
            c.drawRoundRect(r, 12f, 12f, fill(track))
            c.drawText(label, x + 14f, y + 24f, text(10f, muted))
            c.drawText(fit(value, boxW - 28f, text(15f, color, bold = true)), x + 14f, y + 48f, text(15f, color, bold = true))
        }
        y += 88f

        val rate = if (income > 0) ((income - expense) / income * 100).toInt() else null
        val prevExp = prev.expense()
        val change = if (prevExp > 0) ((expense - prevExp) / prevExp * 100).toInt() else null
        val summary = buildList {
            add("${txns.size} transactions")
            if (rate != null) add("savings rate $rate%")
            if (change != null) add("spending ${if (change >= 0) "up" else "down"} ${abs(change)}% on last month")
        }.joinToString(" · ")
        c.drawText(summary, M, y, text(11f, muted))
        y += 30f

        // ---- categories ----
        if (byCat.isNotEmpty()) {
            section(c, "Spending by category", y); y += 26f
            byCat.forEach { (key, amt) ->
                ensure(26f)
                val cat = Categories.of(key)
                val share = if (expense > 0) amt / expense else 0.0
                c.drawCircle(M + 5f, y - 4f, 5f, fill(cat.color.toArgb()))
                c.drawText(fit(cat.label, 130f, text(11f, ink)), M + 18f, y, text(11f, ink))
                val barX = M + 160f
                val barW = 220f
                c.drawRoundRect(RectF(barX, y - 9f, barX + barW, y - 1f), 4f, 4f, fill(track))
                c.drawRoundRect(RectF(barX, y - 9f, barX + (barW * share).toFloat().coerceAtLeast(4f), y - 1f), 4f, 4f, fill(cat.color.toArgb()))
                c.drawText("${(share * 100).toInt()}%", barX + barW + 12f, y, text(10f, muted))
                c.drawText(Fmt.money(amt, currency), W - M, y, text(11f, ink, bold = true, right = true))
                y += 22f
            }
            y += 16f
        }

        // ---- budgets ----
        val spentBy = byCat.toMap()
        val budgetRows = budgets.sortedBy { if (it.category == OVERALL) 0 else 1 }.map { b ->
            val spent = if (b.category == OVERALL) expense else spentBy[b.category] ?: 0.0
            val label = if (b.category == OVERALL) "Total budget" else Categories.of(b.category).label
            Triple(label, spent, b.monthlyLimit)
        }
        if (budgetRows.isNotEmpty()) {
            ensure(60f)
            section(c, "Budgets", y); y += 26f
            budgetRows.forEach { (label, spent, limit) ->
                ensure(26f)
                val ratio = if (limit > 0) spent / limit else 0.0
                val color = when { ratio >= 1.0 -> red; ratio >= 0.75 -> amber; else -> indigo }
                c.drawText(fit(label, 140f, text(11f, ink)), M, y, text(11f, ink))
                val barX = M + 160f
                val barW = 220f
                c.drawRoundRect(RectF(barX, y - 9f, barX + barW, y - 1f), 4f, 4f, fill(track))
                c.drawRoundRect(RectF(barX, y - 9f, barX + (barW * ratio.coerceAtMost(1.0)).toFloat().coerceAtLeast(4f), y - 1f), 4f, 4f, fill(color))
                c.drawText("${(ratio * 100).toInt()}%", barX + barW + 12f, y, text(10f, color, bold = true))
                c.drawText("${Fmt.compact(spent, currency)} / ${Fmt.compact(limit, currency)}", W - M, y, text(10f, muted, right = true))
                y += 22f
            }
            y += 16f
        }

        // ---- transactions ----
        ensure(70f)
        section(c, "Transactions", y); y += 22f
        val dateFmt = DateTimeFormatter.ofPattern("d MMM")
        fun tableHeader() {
            val p = text(9f, muted, bold = true)
            c.drawText("DATE", M, y, p)
            c.drawText("DESCRIPTION", M + 60f, y, p)
            c.drawText("CATEGORY", M + 290f, y, p)
            c.drawText("AMOUNT", W - M, y, text(9f, muted, bold = true, right = true))
            y += 8f
            c.drawLine(M, y, W - M, y, stroke(line))
            y += 16f
        }
        if (txns.isEmpty()) {
            c.drawText("No transactions this month.", M, y, text(11f, muted))
        } else {
            tableHeader()
            txns.forEach { t ->
                if (y + 20f > H - 50f) {
                    newPage()
                    tableHeader()
                }
                val cat = Categories.of(t.category)
                c.drawText(LocalDate.ofEpochDay(t.date).format(dateFmt), M, y, text(10f, muted))
                var desc = t.note.ifBlank { cat.label }
                if (t.origCurrency.isNotEmpty() && t.origCurrency != currency) desc += " (${Fmt.money(t.origAmount, t.origCurrency)})"
                c.drawText(fit(desc, 220f, text(10f, ink)), M + 60f, y, text(10f, ink))
                c.drawText(fit(cat.label, 110f, text(10f, muted)), M + 290f, y, text(10f, muted))
                c.drawText(
                    (if (t.isIncome) "+" else "-") + Fmt.money(t.amount, currency),
                    W - M, y, text(10f, if (t.isIncome) green else ink, bold = true, right = true),
                )
                y += 6f
                c.drawLine(M, y, W - M, y, stroke(line))
                y += 14f
            }
        }

        footer()
        doc.finishPage(page)

        val file = File(context.cacheDir, "spendwise-report-$month.pdf")
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
        return file
    }

    private fun section(c: Canvas, title: String, y: Float) {
        c.drawText(title, M, y, text(14f, ink, bold = true))
    }

    private fun text(size: Float, color: Int, bold: Boolean = false, right: Boolean = false) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
        if (right) textAlign = Paint.Align.RIGHT
    }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.FILL }
    private fun stroke(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; strokeWidth = 0.7f }

    /** Shortens text with an ellipsis so it fits in [width]. */
    private fun fit(s: String, width: Float, p: Paint): String {
        if (p.measureText(s) <= width) return s
        val n = p.breakText(s, true, width - p.measureText("…"), null)
        return s.take(n.coerceAtLeast(1)) + "…"
    }
}
