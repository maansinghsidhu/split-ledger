package io.appfactory.splitledger.domain.math

import io.appfactory.splitledger.domain.currency.CurrencyCatalog
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode

object MoneyFormatter {
    fun formatMinor(
        amountMinor: Long,
        currencyCode: String,
        showPlusSign: Boolean = false,
        includeCodeWhenAmbiguous: Boolean = false,
    ): String {
        val spec = CurrencyCatalog.findByCode(currencyCode)
        val negative = amountMinor < 0L
        val absMinor = BigInteger.valueOf(amountMinor).abs()
        val signPrefix =
            when {
                negative -> "-"
                showPlusSign && amountMinor > 0L -> "+"
                else -> ""
            }

        val formattedNumber =
            if (spec.minorUnits == 0) {
                groupDigits(absMinor.toString())
            } else {
                val factor = BigInteger.TEN.pow(spec.minorUnits)
                val (whole, frac) = absMinor.divideAndRemainder(factor)
                "${groupDigits(whole.toString())}.${frac.toString().padStart(spec.minorUnits, '0')}"
            }

        val symbolPart =
            if (includeCodeWhenAmbiguous && spec.symbol == "$") {
                "${spec.code} "
            } else {
                spec.symbol
            }

        return "$signPrefix$symbolPart$formattedNumber"
    }

    private const val MAX_MINOR_BOUND = 1_000_000_000_000L
    private val maxBoundBig = BigDecimal.valueOf(MAX_MINOR_BOUND)
    private val minBoundBig = BigDecimal.valueOf(-MAX_MINOR_BOUND)
    private val euDecimalRegex = Regex("""^[+-]?\d+,\d{1,2}$""")
    private val plainDecimalRegex = Regex("""^[+-]?(?:\d+\.?\d*|\.\d+)$""")

    fun parseToMinor(
        input: String,
        currencyCode: String,
    ): Long? {
        val decimal =
            normalizeNumericInput(input)
                ?.let { normalized -> runCatching { BigDecimal(normalized) }.getOrNull() }
                ?: return null
        val minorUnits = CurrencyCatalog.findByCode(currencyCode).minorUnits
        val scaled = decimal.movePointRight(minorUnits).setScale(0, RoundingMode.HALF_UP)
        val clamped = scaled.coerceIn(minBoundBig, maxBoundBig)
        return clamped.toLong()
    }

    private fun normalizeNumericInput(input: String): String? {
        val stripped =
            input
                .trim()
                .replace(" ", "")
                .filter { it.isDigit() || it == '.' || it == ',' || it == '-' || it == '+' }
        if (stripped.isEmpty()) return null
        val candidate =
            when {
                euDecimalRegex.matches(stripped) -> stripped.replace(',', '.')
                stripped.contains(',') && stripped.contains('.') -> {
                    val lastComma = stripped.lastIndexOf(',')
                    val lastDot = stripped.lastIndexOf('.')
                    if (lastComma > lastDot) {
                        stripped.replace(".", "").replace(',', '.')
                    } else {
                        stripped.replace(",", "")
                    }
                }
                stripped.contains(',') -> stripped.replace(",", "")
                else -> stripped
            }
        return candidate.takeIf { plainDecimalRegex.matches(it) }
    }

    fun formatEditableAmount(
        amountMinor: Long,
        currencyCode: String,
    ): String {
        val minorUnits = CurrencyCatalog.findByCode(currencyCode).minorUnits
        val negative = amountMinor < 0L
        val absMinor = BigInteger.valueOf(amountMinor).abs()
        val prefix = if (negative) "-" else ""
        if (minorUnits == 0) return "$prefix$absMinor"
        val factor = BigInteger.TEN.pow(minorUnits)
        val (whole, frac) = absMinor.divideAndRemainder(factor)
        return "$prefix$whole.${frac.toString().padStart(minorUnits, '0')}"
    }

    private fun groupDigits(raw: String): String {
        if (raw.length <= 3) return raw
        val sb = StringBuilder()
        var count = 0
        for (i in raw.length - 1 downTo 0) {
            sb.append(raw[i])
            count++
            if (count % 3 == 0 && i != 0) {
                sb.append(',')
            }
        }
        return sb.reverse().toString()
    }
}
