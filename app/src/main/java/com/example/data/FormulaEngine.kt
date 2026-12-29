package com.example.data

import java.text.DecimalFormat
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.round

/**
 * Pure Kotlin spreadsheet formula evaluator supporting:
 * - Arithmetic: +, -, *, /, ^, parentheses, unary minus
 * - Cell references: A1, B12, etc.
 * - Ranges: A1:A5, B2:D4
 * - Functions: SUM, AVG/AVERAGE, MIN, MAX, COUNT, ROUND, ABS, IF
 * - Circular reference guard
 */
object FormulaEngine {

    private val numberFmt = DecimalFormat("#,##0.##")
    private val inrFmt = DecimalFormat("₹#,##0.00")
    private val usdFmt = DecimalFormat("$#,##0.00")
    private val pctFmt = DecimalFormat("#,##0.##'%'")
    private val cellRefRegex = Regex("^([A-Za-z]+)(\\d+)$")

    fun evaluateDisplay(sheet: ExcelSheet, ref: String): String {
        val cell = sheet.cells[ref] ?: return ""
        val raw = cell.raw
        if (raw.isEmpty()) return ""
        val value = evaluateRaw(sheet, raw, mutableSetOf(ref.uppercase()))
        return formatValue(value, cell.format)
    }

    fun evaluateNumeric(sheet: ExcelSheet, ref: String): Double? {
        val cell = sheet.cells[ref] ?: return null
        val res = evaluateRaw(sheet, cell.raw, mutableSetOf(ref.uppercase()))
        return res as? Double
    }

    fun evaluateRaw(
        sheet: ExcelSheet,
        raw: String,
        visited: MutableSet<String> = mutableSetOf(),
    ): Any {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("=")) {
            return trimmed.toDoubleOrNull() ?: trimmed
        }
        val expr = trimmed.substring(1).trim()
        if (expr.isEmpty()) return ""
        return try {
            Parser(expr, sheet, visited).parse()
        } catch (_: CircularRefException) {
            "#REF!"
        } catch (_: ArithmeticException) {
            "#DIV/0!"
        } catch (_: Exception) {
            "#ERR"
        }
    }

    fun formatValue(value: Any, format: CellNumberFormat): String {
        return when (value) {
            is Double -> {
                if (value.isNaN() || value.isInfinite()) return "#DIV/0!"
                when (format) {
                    CellNumberFormat.CURRENCY_INR -> inrFmt.format(value)
                    CellNumberFormat.CURRENCY_USD -> usdFmt.format(value)
                    CellNumberFormat.PERCENT -> pctFmt.format(value * if (abs(value) <= 1.0 && value != 0.0) 100.0 else 1.0)
                    CellNumberFormat.GENERAL -> numberFmt.format(value)
                }
            }
            else -> value.toString()
        }
    }

    private class CircularRefException : RuntimeException()

    private class Parser(
        private val input: String,
        private val sheet: ExcelSheet,
        private val visited: MutableSet<String>,
    ) {
        private var pos = 0

        fun parse(): Any {
            val result = parseComparison()
            skipWhitespace()
            if (pos < input.length) throw IllegalArgumentException("Unexpected char")
            return result
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        private fun peek(): Char? = if (pos < input.length) input[pos] else null

        private fun parseComparison(): Any {
            var left = parseAddSub()
            skipWhitespace()
            val ops = listOf(">=", "<=", "<>", "!=", ">", "<", "=")
            val op = ops.firstOrNull { input.startsWith(it, pos) } ?: return left
            pos += op.length
            val right = parseAddSub()
            val ln = toDoubleOrNull(left)
            val rn = toDoubleOrNull(right)
            val res = if (ln != null && rn != null) {
                when (op) {
                    ">=" -> ln >= rn
                    "<=" -> ln <= rn
                    "<>", "!=" -> ln != rn
                    ">" -> ln > rn
                    "<" -> ln < rn
                    "=" -> ln == rn
                    else -> false
                }
            } else {
                when (op) {
                    "=" -> left.toString().equals(right.toString(), ignoreCase = true)
                    "<>", "!=" -> !left.toString().equals(right.toString(), ignoreCase = true)
                    else -> false
                }
            }
            return if (res) 1.0 else 0.0
        }

        private fun parseAddSub(): Any {
            var left = parseMulDiv()
            while (true) {
                skipWhitespace()
                val c = peek()
                if (c == '+' || c == '-') {
                    pos++
                    val right = parseMulDiv()
                    val l = toDouble(left)
                    val r = toDouble(right)
                    left = if (c == '+') l + r else l - r
                } else break
            }
            return left
        }

        private fun parseMulDiv(): Any {
            var left = parsePower()
            while (true) {
                skipWhitespace()
                val c = peek()
                if (c == '*' || c == '/') {
                    pos++
                    val right = parsePower()
                    val l = toDouble(left)
                    val r = toDouble(right)
                    left = if (c == '*') l * r else {
                        if (r == 0.0) throw ArithmeticException("Division by zero")
                        l / r
                    }
                } else break
            }
            return left
        }

        private fun parsePower(): Any {
            var left = parseUnary()
            skipWhitespace()
            if (peek() == '^') {
                pos++
                val right = parsePower()
                left = toDouble(left).pow(toDouble(right))
            }
            return left
        }

        private fun parseUnary(): Any {
            skipWhitespace()
            return when (peek()) {
                '+' -> {
                    pos++
                    toDouble(parseUnary())
                }
                '-' -> {
                    pos++
                    -toDouble(parseUnary())
                }
                else -> parsePrimary()
            }
        }

        private fun parsePrimary(): Any {
            skipWhitespace()
            val c = peek() ?: throw IllegalArgumentException("Unexpected end")
            if (c == '(') {
                pos++
                val v = parseComparison()
                skipWhitespace()
                if (peek() != ')') throw IllegalArgumentException("Missing )")
                pos++
                return v
            }
            if (c == '"') {
                pos++
                val start = pos
                while (pos < input.length && input[pos] != '"') pos++
                val str = input.substring(start, pos)
                if (peek() == '"') pos++
                return str
            }
            if (c.isDigit() || c == '.') {
                val start = pos
                while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
                return input.substring(start, pos).toDouble()
            }
            if (c.isLetter()) {
                val start = pos
                while (pos < input.length && (input[pos].isLetterOrDigit() || input[pos] == '_')) pos++
                val token = input.substring(start, pos).uppercase()
                skipWhitespace()
                if (peek() == '(') {
                    return parseFunctionCall(token)
                }
                // Cell reference
                if (cellRefRegex.matches(token)) {
                    return resolveCellValue(token)
                }
                return token
            }
            throw IllegalArgumentException("Unexpected char: $c")
        }

        private fun parseFunctionCall(name: String): Any {
            pos++ // skip '('
            if (name == "IF") {
                val cond = parseComparison()
                skipWhitespace()
                if (peek() == ',') pos++
                val trueVal = parseComparison()
                skipWhitespace()
                val falseVal = if (peek() == ',') {
                    pos++
                    parseComparison()
                } else ""
                skipWhitespace()
                if (peek() == ')') pos++
                return if (toDouble(cond) != 0.0) trueVal else falseVal
            }

            if (name == "ROUND") {
                val num = toDouble(parseComparison())
                skipWhitespace()
                val digits = if (peek() == ',') {
                    pos++
                    toDouble(parseComparison()).toInt()
                } else 0
                skipWhitespace()
                if (peek() == ')') pos++
                val factor = 10.0.pow(digits)
                return round(num * factor) / factor
            }

            if (name == "ABS") {
                val num = toDouble(parseComparison())
                skipWhitespace()
                if (peek() == ')') pos++
                return abs(num)
            }

            val values = mutableListOf<Double>()
            var totalCount = 0
            skipWhitespace()
            if (peek() != ')') {
                while (true) {
                    skipWhitespace()
                    val savedPos = pos
                    val rangeValues = tryReadRange()
                    if (rangeValues != null) {
                        values.addAll(rangeValues)
                        totalCount += rangeValues.size
                    } else {
                        pos = savedPos
                        val v = parseComparison()
                        val d = toDoubleOrNull(v)
                        if (d != null) {
                            values.add(d)
                            totalCount++
                        } else if (v.toString().isNotBlank()) {
                            totalCount++
                        }
                    }
                    skipWhitespace()
                    if (peek() == ',') {
                        pos++
                    } else break
                }
            }
            if (peek() == ')') pos++

            return when (name) {
                "SUM" -> values.sum()
                "AVG", "AVERAGE" -> if (values.isEmpty()) 0.0 else values.average()
                "MIN" -> values.minOrNull() ?: 0.0
                "MAX" -> values.maxOrNull() ?: 0.0
                "COUNT" -> values.size.toDouble()
                "COUNTA" -> totalCount.toDouble()
                else -> throw IllegalArgumentException("Unknown fn: $name")
            }
        }

        private fun tryReadRange(): List<Double>? {
            val start = pos
            val a = readCellRefToken() ?: return null
            skipWhitespace()
            if (peek() != ':') {
                pos = start
                return null
            }
            pos++
            skipWhitespace()
            val b = readCellRefToken() ?: return null
            val (c1, r1) = parseCoord(a) ?: return null
            val (c2, r2) = parseCoord(b) ?: return null
            val colRange = minOf(c1, c2)..maxOf(c1, c2)
            val rowRange = minOf(r1, r2)..maxOf(r1, r2)
            val nums = mutableListOf<Double>()
            for (r in rowRange) {
                for (c in colRange) {
                    val ref = cellRef(c, r)
                    val v = resolveCellValue(ref)
                    val d = toDoubleOrNull(v)
                    if (d != null) nums.add(d)
                }
            }
            return nums
        }

        private fun readCellRefToken(): String? {
            val s = pos
            while (pos < input.length && input[pos].isLetterOrDigit()) pos++
            val tok = input.substring(s, pos).uppercase()
            return if (cellRefRegex.matches(tok)) tok else {
                pos = s
                null
            }
        }

        private fun resolveCellValue(ref: String): Any {
            val norm = ref.uppercase()
            if (norm in visited) throw CircularRefException()
            val cell = sheet.cells[norm] ?: return 0.0
            if (cell.raw.isBlank()) return 0.0
            visited.add(norm)
            val res = evaluateRaw(sheet, cell.raw, visited)
            visited.remove(norm)
            return res
        }

        private fun parseCoord(ref: String): Pair<Int, Int>? {
            val m = cellRefRegex.matchEntire(ref) ?: return null
            val colStr = m.groupValues[1].uppercase()
            val row = m.groupValues[2].toIntOrNull()?.minus(1) ?: return null
            var col = 0
            for (ch in colStr) {
                col = col * 26 + (ch.code - 'A'.code + 1)
            }
            return (col - 1) to row
        }

        private fun toDouble(v: Any): Double = toDoubleOrNull(v) ?: 0.0

        private fun toDoubleOrNull(v: Any): Double? = when (v) {
            is Double -> v
            is Int -> v.toDouble()
            is String -> v.trim().replace(",", "").replace("₹", "").replace("$", "").toDoubleOrNull()
            else -> null
        }
    }
}
