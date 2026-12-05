package io.appfactory.splitledger.domain.currency

import io.appfactory.splitledger.domain.model.CurrencySpec
import java.util.Currency
import java.util.Locale
import kotlin.math.roundToLong

object CurrencyCatalog {
    val currencies: List<CurrencySpec> =
        listOf(
            CurrencySpec("USD", "$", "US Dollar", "United States", 2, 1.0),
            CurrencySpec("EUR", "€", "Euro", "Eurozone", 2, 0.92),
            CurrencySpec("GBP", "£", "British Pound", "United Kingdom", 2, 0.79),
            CurrencySpec("CAD", "$", "Canadian Dollar", "Canada", 2, 1.38),
            CurrencySpec("AUD", "$", "Australian Dollar", "Australia", 2, 1.52),
            CurrencySpec("JPY", "¥", "Japanese Yen", "Japan", 0, 152.0),
            CurrencySpec("CHF", "CHF ", "Swiss Franc", "Switzerland", 2, 0.88),
            CurrencySpec("INR", "₹", "Indian Rupee", "India", 2, 84.0),
            CurrencySpec("MXN", "$", "Mexican Peso", "Mexico", 2, 19.8),
            CurrencySpec("SGD", "$", "Singapore Dollar", "Singapore", 2, 1.33),
            CurrencySpec("KRW", "₩", "South Korean Won", "South Korea", 0, 1380.0),
            CurrencySpec("BRL", "R$", "Brazilian Real", "Brazil", 2, 5.75),
            CurrencySpec("THB", "฿", "Thai Baht", "Thailand", 2, 34.0),
            CurrencySpec("AED", "AED ", "UAE Dirham", "United Arab Emirates", 2, 3.67),
            CurrencySpec("SEK", "kr", "Swedish Krona", "Sweden", 2, 10.7),
            CurrencySpec("NOK", "kr", "Norwegian Krone", "Norway", 2, 10.9),
            CurrencySpec("DKK", "kr", "Danish Krone", "Denmark", 2, 6.87),
            CurrencySpec("NZD", "$", "New Zealand Dollar", "New Zealand", 2, 1.67),
            CurrencySpec("HKD", "$", "Hong Kong Dollar", "Hong Kong", 2, 7.78),
            CurrencySpec("TWD", "NT$", "New Taiwan Dollar", "Taiwan", 2, 32.1),
            CurrencySpec("PLN", "zł", "Polish Zloty", "Poland", 2, 4.02),
            CurrencySpec("CZK", "Kč", "Czech Koruna", "Czechia", 2, 23.4),
            CurrencySpec("TRY", "₺", "Turkish Lira", "Turkey", 2, 34.3),
            CurrencySpec("ZAR", "R", "South African Rand", "South Africa", 2, 17.8),
            CurrencySpec("IDR", "Rp", "Indonesian Rupiah", "Indonesia", 0, 15700.0),
            CurrencySpec("MYR", "RM", "Malaysian Ringgit", "Malaysia", 2, 4.38),
            CurrencySpec("PHP", "₱", "Philippine Peso", "Philippines", 2, 58.2),
            CurrencySpec("VND", "₫", "Vietnamese Dong", "Vietnam", 0, 25300.0),
            CurrencySpec("COP", "$", "Colombian Peso", "Colombia", 2, 4350.0),
            CurrencySpec("CLP", "$", "Chilean Peso", "Chile", 0, 955.0),
            CurrencySpec("ILS", "₪", "Israeli Shekel", "Israel", 2, 3.72),
            CurrencySpec("SAR", "SAR ", "Saudi Riyal", "Saudi Arabia", 2, 3.75),
        )

    private val byCode: Map<String, CurrencySpec> = currencies.associateBy { it.code }
    private val usdSpec: CurrencySpec = byCode.getValue("USD")

    fun findByCode(code: String): CurrencySpec {
        val normalized = code.trim().uppercase()
        return byCode[normalized] ?: usdSpec
    }

    fun localizedName(
        code: String,
        fallback: String,
        locale: Locale = Locale.getDefault(),
    ): String = runCatching {
        Currency.getInstance(code.trim().uppercase(Locale.ROOT)).getDisplayName(locale)
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: fallback

    fun effectiveRatePerUsd(
        code: String,
        customRates: Map<String, Double> = emptyMap(),
    ): Double {
        val spec = findByCode(code)
        val overrideRate =
            customRates[spec.code]
                ?: customRates.entries.firstOrNull { it.key.equals(spec.code, ignoreCase = true) }?.value
        return if (overrideRate != null && overrideRate.isFinite() && overrideRate > 0.0) {
            overrideRate
        } else {
            spec.ratePerUsd
        }
    }

    fun convertMinor(
        amountMinor: Long,
        fromCode: String,
        toCode: String,
        customRates: Map<String, Double> = emptyMap(),
    ): Long {
        val fromSpec = findByCode(fromCode)
        val toSpec = findByCode(toCode)
        return if (amountMinor == 0L || fromSpec.code == toSpec.code) {
            amountMinor
        } else {
            val fromRate = effectiveRatePerUsd(fromSpec.code, customRates)
            val toRate = effectiveRatePerUsd(toSpec.code, customRates)
            val fromMajor = amountMinor.toDouble() / pow10Double(fromSpec.minorUnits)
            val usdMajor = fromMajor / fromRate
            val toMajor = usdMajor * toRate
            val convertedMinor = toMajor * pow10Double(toSpec.minorUnits)
            if (convertedMinor.isFinite()) convertedMinor.roundToLong() else amountMinor
        }
    }

    private fun pow10Double(exponent: Int): Double {
        var result = 1.0
        repeat(exponent.coerceIn(0, 6)) {
            result *= 10.0
        }
        return result
    }
}
