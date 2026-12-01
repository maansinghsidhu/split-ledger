package io.appfactory.splitledger.domain.ocr

import io.appfactory.splitledger.domain.model.ExpenseCategory

data class MerchantNormalizationRule(
    val pattern: String,
    val normalizedName: String,
    val category: ExpenseCategory,
    val isTaxDeductible: Boolean,
)

data class ClassificationResult(
    val normalizedMerchant: String,
    val category: ExpenseCategory,
    val isTaxDeductible: Boolean,
    val confidence: Float,
)

object MerchantCategoryCatalog {
    private val diningAndCoffeeRules: List<MerchantNormalizationRule> =
        listOf(
            MerchantNormalizationRule("UBER EATS", "Uber Eats", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("UBEREATS", "Uber Eats", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("DOORDASH", "DoorDash", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("GRUBHUB", "Grubhub", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("DELIVEROO", "Deliveroo", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("SBUX", "Starbucks", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("STARBUCKS", "Starbucks", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("BLUE BOTTLE", "Blue Bottle Coffee", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("PEET'S", "Peet's Coffee", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("PEETS COFFEE", "Peet's Coffee", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("PHILZ", "Philz Coffee", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("DUNKIN", "Dunkin'", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("TIM HORTONS", "Tim Hortons", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("PRET A MANGER", "Pret A Manger", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("CHIPOTLE", "Chipotle", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("SWEETGREEN", "Sweetgreen", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("PANERA", "Panera Bread", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("SHAKE SHACK", "Shake Shack", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("IN-N-OUT", "In-N-Out Burger", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("ICHIRAN", "Ichiran Ramen", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("MCDONALD", "McDonald's", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("SUBWAY", "Subway", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("CHICK-FIL-A", "Chick-fil-A", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("PANDA EXPRESS", "Panda Express", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("DOMINO", "Domino's", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("NANDO'S", "Nando's", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("WAGAMAMA", "Wagamama", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("CAVA", "CAVA", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("TACO BELL", "Taco Bell", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("FIVE GUYS", "Five Guys", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("BISTRO", "Bistro", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("RAMEN", "Ramen House", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("SUSHI", "Sushi Bar", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("PIZZERIA", "Pizzeria", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("TAQUERIA", "Taqueria", ExpenseCategory.DINING, false),
            MerchantNormalizationRule("BAKERY", "Bakery", ExpenseCategory.DINING, false),
        )

    private val groceryAndConvenienceRules: List<MerchantNormalizationRule> =
        listOf(
            MerchantNormalizationRule("TRADER JOE", "Trader Joe's", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("WHOLEFDS", "Whole Foods Market", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("WHOLE FOODS", "Whole Foods Market", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("SAFEWAY", "Safeway", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("KROGER", "Kroger", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("PUBLIX", "Publix", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("WEGMANS", "Wegmans", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("H MART", "H Mart", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("COSTCO", "Costco", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("ALDI", "Aldi", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("LIDL", "Lidl", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("TESCO", "Tesco", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("SAINSBURY", "Sainsbury's", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("WAITROSE", "Waitrose", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("MARKS & SPENCER", "M&S Food", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("CARREFOUR", "Carrefour", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("MIGROS", "Migros", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("COOP ", "Coop", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("EDEKA", "Edeka", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("REWE", "REWE", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("7-ELEVEN", "7-Eleven", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("LAWSON", "Lawson", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("FAMILYMART", "FamilyMart", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("EREWHON", "Erewhon", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("SPROUTS", "Sprouts Farmers Market", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("RALPHS", "Ralphs", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("MEIJER", "Meijer", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("MONOPRIX", "Monoprix", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("LOBLAWS", "Loblaws", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("COLES", "Coles", ExpenseCategory.GROCERIES, false),
            MerchantNormalizationRule("WOOLWORTHS", "Woolworths", ExpenseCategory.GROCERIES, false),
        )

    private val transitAndTravelRules: List<MerchantNormalizationRule> =
        listOf(
            MerchantNormalizationRule("UBER *TRIP", "Uber", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("UBER*TRIP", "Uber", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("UBER", "Uber", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("LYFT", "Lyft", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("GRAB", "Grab", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("BOLT", "Bolt", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("SHELL", "Shell", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("CHEVRON", "Chevron", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("BP ", "BP", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("EXXON", "ExxonMobil", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("MOBIL", "ExxonMobil", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("ARCO", "ARCO", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("TEXACO", "Texaco", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("JR EAST", "JR East", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("SBB CFF", "SBB CFF FFS", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("AMTRAK", "Amtrak", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("EUROSTAR", "Eurostar", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("CALTRAIN", "Caltrain", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("BART", "BART", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("MTA ", "MTA Transit", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("TFL ", "Transport for London", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("PARKING", "Parking", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("TOLL", "Toll Road", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("METRO", "Metro Transit", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("TRANSIT", "Public Transit", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("RAIL", "Railways", ExpenseCategory.TRANSIT, true),
            MerchantNormalizationRule("DELTA AIR", "Delta Air Lines", ExpenseCategory.TRAVEL_LODGING, true),
            MerchantNormalizationRule("UNITED AIR", "United Airlines", ExpenseCategory.TRAVEL_LODGING, true),
            MerchantNormalizationRule("AMERICAN AIR", "American Airlines", ExpenseCategory.TRAVEL_LODGING, true),
            MerchantNormalizationRule("SOUTHWEST", "Southwest Airlines", ExpenseCategory.TRAVEL_LODGING, true),
            MerchantNormalizationRule("ALASKA AIR", "Alaska Airlines", ExpenseCategory.TRAVEL_LODGING, true),
            MerchantNormalizationRule("JETBLUE", "JetBlue", ExpenseCategory.TRAVEL_LODGING, true),
            MerchantNormalizationRule("BRITISH AIR", "British Airways", ExpenseCategory.TRAVEL_LODGING, true),
            MerchantNormalizationRule("LUFTHANSA", "Lufthansa", ExpenseCategory.TRAVEL_LODGING, true),
            MerchantNormalizationRule("ANA ", "ANA", ExpenseCategory.TRAVEL_LODGING, true),
            MerchantNormalizationRule("JAPAN AIR", "Japan Airlines", ExpenseCategory.TRAVEL_LODGING, true),
            MerchantNormalizationRule("SINGAPORE AIR", "Singapore Airlines", ExpenseCategory.TRAVEL_LODGING, true),
            MerchantNormalizationRule("MARRIOTT", "Marriott", ExpenseCategory.TRAVEL_LODGING, true),
            MerchantNormalizationRule("HILTON", "Hilton", ExpenseCategory.TRAVEL_LODGING, true),
            MerchantNormalizationRule("HYATT", "Hyatt", ExpenseCategory.TRAVEL_LODGING, true),
            MerchantNormalizationRule("AIRBNB", "Airbnb", ExpenseCategory.TRAVEL_LODGING, true),
            MerchantNormalizationRule("BOOKING.COM", "Booking.com", ExpenseCategory.TRAVEL_LODGING, true),
            MerchantNormalizationRule("EXPEDIA", "Expedia", ExpenseCategory.TRAVEL_LODGING, true),
            MerchantNormalizationRule("HERTZ", "Hertz", ExpenseCategory.TRAVEL_LODGING, true),
            MerchantNormalizationRule("ENTERPRISE", "Enterprise Rent-A-Car", ExpenseCategory.TRAVEL_LODGING, true),
            MerchantNormalizationRule("HOTEL", "Hotel", ExpenseCategory.TRAVEL_LODGING, true),
            MerchantNormalizationRule("HOSTEL", "Hostel", ExpenseCategory.TRAVEL_LODGING, true),
        )

    private val retailHealthAndBusinessRules: List<MerchantNormalizationRule> =
        listOf(
            MerchantNormalizationRule("CVS", "CVS Pharmacy", ExpenseCategory.HEALTH, false),
            MerchantNormalizationRule("WALGREENS", "Walgreens", ExpenseCategory.HEALTH, false),
            MerchantNormalizationRule("RITE AID", "Rite Aid", ExpenseCategory.HEALTH, false),
            MerchantNormalizationRule("BOOTS", "Boots", ExpenseCategory.HEALTH, false),
            MerchantNormalizationRule("PHARMACY", "Pharmacy", ExpenseCategory.HEALTH, false),
            MerchantNormalizationRule("CLINIC", "Medical Clinic", ExpenseCategory.HEALTH, false),
            MerchantNormalizationRule("DENTAL", "Dental Care", ExpenseCategory.HEALTH, false),
            MerchantNormalizationRule("STAPLES", "Staples", ExpenseCategory.BUSINESS_TAX, true),
            MerchantNormalizationRule("OFFICE DEPOT", "Office Depot", ExpenseCategory.BUSINESS_TAX, true),
            MerchantNormalizationRule("FEDEX", "FedEx", ExpenseCategory.BUSINESS_TAX, true),
            MerchantNormalizationRule("UPS STORE", "The UPS Store", ExpenseCategory.BUSINESS_TAX, true),
            MerchantNormalizationRule("WEWORK", "WeWork", ExpenseCategory.BUSINESS_TAX, true),
            MerchantNormalizationRule("AWS", "Amazon Web Services", ExpenseCategory.BUSINESS_TAX, true),
            MerchantNormalizationRule("GOOGLE CLOUD", "Google Cloud", ExpenseCategory.BUSINESS_TAX, true),
            MerchantNormalizationRule("GITHUB", "GitHub", ExpenseCategory.BUSINESS_TAX, true),
            MerchantNormalizationRule("ADOBE", "Adobe", ExpenseCategory.BUSINESS_TAX, true),
            MerchantNormalizationRule("FIGMA", "Figma", ExpenseCategory.BUSINESS_TAX, true),
            MerchantNormalizationRule("APPLE STORE", "Apple Store", ExpenseCategory.SHOPPING, false),
            MerchantNormalizationRule("BEST BUY", "Best Buy", ExpenseCategory.SHOPPING, false),
            MerchantNormalizationRule("AMZN", "Amazon", ExpenseCategory.SHOPPING, false),
            MerchantNormalizationRule("AMAZON", "Amazon", ExpenseCategory.SHOPPING, false),
            MerchantNormalizationRule("TARGET", "Target", ExpenseCategory.SHOPPING, false),
            MerchantNormalizationRule("WALMART", "Walmart", ExpenseCategory.SHOPPING, false),
            MerchantNormalizationRule("IKEA", "IKEA", ExpenseCategory.UTILITIES, false),
            MerchantNormalizationRule("HOME DEPOT", "The Home Depot", ExpenseCategory.UTILITIES, false),
            MerchantNormalizationRule("LOWES", "Lowe's", ExpenseCategory.UTILITIES, false),
            MerchantNormalizationRule("LOWE'S", "Lowe's", ExpenseCategory.UTILITIES, false),
            MerchantNormalizationRule("ACE HARDWARE", "Ace Hardware", ExpenseCategory.UTILITIES, false),
            MerchantNormalizationRule("MUJI", "MUJI", ExpenseCategory.SHOPPING, false),
            MerchantNormalizationRule("UNIQLO", "UNIQLO", ExpenseCategory.SHOPPING, false),
            MerchantNormalizationRule("ZARA", "Zara", ExpenseCategory.SHOPPING, false),
            MerchantNormalizationRule("NORDSTROM", "Nordstrom", ExpenseCategory.SHOPPING, false),
            MerchantNormalizationRule("SEPHORA", "Sephora", ExpenseCategory.SHOPPING, false),
            MerchantNormalizationRule("AMC ", "AMC Theatres", ExpenseCategory.ENTERTAINMENT, false),
            MerchantNormalizationRule("REGAL", "Regal Cinemas", ExpenseCategory.ENTERTAINMENT, false),
            MerchantNormalizationRule("SPOTIFY", "Spotify", ExpenseCategory.ENTERTAINMENT, false),
            MerchantNormalizationRule("NETFLIX", "Netflix", ExpenseCategory.ENTERTAINMENT, false),
            MerchantNormalizationRule("TICKETMASTER", "Ticketmaster", ExpenseCategory.ENTERTAINMENT, false),
            MerchantNormalizationRule("STEAM", "Steam", ExpenseCategory.ENTERTAINMENT, false),
            MerchantNormalizationRule("NINTENDO", "Nintendo", ExpenseCategory.ENTERTAINMENT, false),
            MerchantNormalizationRule("PG&E", "PG&E", ExpenseCategory.UTILITIES, false),
            MerchantNormalizationRule("CONED", "Con Edison", ExpenseCategory.UTILITIES, false),
            MerchantNormalizationRule("AT&T", "AT&T", ExpenseCategory.UTILITIES, false),
            MerchantNormalizationRule("VERIZON", "Verizon", ExpenseCategory.UTILITIES, false),
            MerchantNormalizationRule("T-MOBILE", "T-Mobile", ExpenseCategory.UTILITIES, false),
        )

    val merchantRules: List<MerchantNormalizationRule> =
        diningAndCoffeeRules +
            groceryAndConvenienceRules +
            transitAndTravelRules +
            retailHealthAndBusinessRules

    val categoryKeywords: Map<ExpenseCategory, List<String>> =
        mapOf(
            ExpenseCategory.DINING to
                listOf(
                    "CAFE",
                    "COFFEE",
                    "ESPRESSO",
                    "LATTE",
                    "MATCHA",
                    "RESTAURANT",
                    "DINER",
                    "GRILL",
                    "SUSHI",
                    "RAMEN",
                    "PIZZA",
                    "BURGER",
                    "TACO",
                    "BAKERY",
                    "BAR",
                    "BREWERY",
                    "BISTRO",
                    "LUNCH",
                    "DINNER",
                    "BRUNCH",
                    "TIP",
                    "GRATUITY",
                ),
            ExpenseCategory.GROCERIES to
                listOf(
                    "GROCERY",
                    "MARKET",
                    "SUPERMARKET",
                    "PRODUCE",
                    "ORGANIC",
                    "MILK",
                    "EGGS",
                    "BREAD",
                    "AVOCADO",
                    "BANANA",
                    "CHEESE",
                    "DELI",
                    "BUTCHER",
                    "KONBINI",
                    "FOODS",
                ),
            ExpenseCategory.TRANSIT to
                listOf(
                    "GAS",
                    "FUEL",
                    "UNLEADED",
                    "DIESEL",
                    "PARKING",
                    "GARAGE",
                    "TOLL",
                    "SUBWAY",
                    "METRO",
                    "TRAIN",
                    "RAIL",
                    "BUS",
                    "TAXI",
                    "RIDESHARE",
                    "FARE",
                    "EV CHARGING",
                ),
            ExpenseCategory.TRAVEL_LODGING to
                listOf(
                    "AIRLINE",
                    "FLIGHT",
                    "BOARDING",
                    "HOTEL",
                    "INN",
                    "RESORT",
                    "HOSTEL",
                    "LODGING",
                    "ROOM CHARGE",
                    "CHECK-IN",
                    "RENTAL CAR",
                    "BAGGAGE",
                    "TERMINAL",
                ),
            ExpenseCategory.UTILITIES to
                listOf(
                    "ELECTRIC",
                    "WATER",
                    "GAS BILL",
                    "INTERNET",
                    "FIBER",
                    "WIRELESS",
                    "HARDWARE",
                    "LUMBER",
                    "PLUMBING",
                    "CLEANING",
                    "LAUNDRY",
                    "HOME",
                    "FURNITURE",
                ),
            ExpenseCategory.ENTERTAINMENT to
                listOf(
                    "CINEMA",
                    "THEATER",
                    "THEATRE",
                    "MOVIE",
                    "CONCERT",
                    "MUSEUM",
                    "TICKET",
                    "BOWLING",
                    "ARCADE",
                    "STREAMING",
                    "FESTIVAL",
                    "PARK PASS",
                ),
            ExpenseCategory.HEALTH to
                listOf(
                    "PHARMACY",
                    "RX",
                    "PRESCRIPTION",
                    "VITAMIN",
                    "CLINIC",
                    "DENTAL",
                    "OPTICAL",
                    "MEDICAL",
                    "COPAY",
                    "DOCTOR",
                    "BANDAGE",
                    "PAIN RELIEF",
                ),
            ExpenseCategory.SHOPPING to
                listOf(
                    "APPAREL",
                    "CLOTHING",
                    "SHOES",
                    "ELECTRONICS",
                    "BOOKSTORE",
                    "DEPARTMENT",
                    "ACCESSORIES",
                    "GIFT",
                    "WARRANTY",
                    "RETAIL",
                ),
            ExpenseCategory.BUSINESS_TAX to
                listOf(
                    "OFFICE",
                    "PRINTER",
                    "TONER",
                    "SHIPPING",
                    "POSTAGE",
                    "COURIER",
                    "NOTARY",
                    "COWORKING",
                    "SOFTWARE",
                    "CLOUD",
                    "DOMAIN",
                    "CONFERENCE",
                    "STATIONERY",
                ),
        )

    private val storeIdRegex = Regex("""(?i)\b(?:STORE|STR|UNIT|LOC)\s*#?\s*\d+\b""")
    private val hashCodeRegex = Regex("""#\s*\d+\b""")
    private val starTagRegex = Regex("""\*[A-Z0-9_-]+""")
    private val trailingDigitsRegex = Regex("""(?:\s+[-–]\s*|\s+)\d{3,}$""")
    private val whitespaceRegex = Regex("""\s+""")

    fun normalizeMerchant(rawMerchant: String): String {
        val trimmed = rawMerchant.trim()
        val matchedRule = if (trimmed.isEmpty()) null else findMatchingRule(trimmed.uppercase())
        val cleaned = if (trimmed.isEmpty() || matchedRule != null) "" else cleanPosNoise(trimmed)
        return when {
            trimmed.isEmpty() -> ""
            matchedRule != null -> matchedRule.normalizedName
            cleaned.isEmpty() -> trimmed
            else -> toSmartTitleCase(cleaned)
        }
    }

    fun classify(
        merchantRaw: String,
        lineItemNames: List<String> = emptyList(),
    ): ClassificationResult {
        val upperMerchant = merchantRaw.trim().uppercase()
        val matchedRule = findMatchingRule(upperMerchant)
        if (matchedRule != null) {
            val confidence = if (matchedRule.pattern.length >= 6) 0.94f else 0.86f
            return ClassificationResult(
                normalizedMerchant = matchedRule.normalizedName,
                category = matchedRule.category,
                isTaxDeductible = matchedRule.isTaxDeductible,
                confidence = confidence,
            )
        }

        val normalized = normalizeMerchant(merchantRaw)
        val combinedText =
            buildString {
                append(upperMerchant)
                for (item in lineItemNames) {
                    append(' ')
                    append(item.uppercase())
                }
            }

        var bestCategory: ExpenseCategory? = null
        var bestHits = 0
        for ((category, keywords) in categoryKeywords) {
            val hits = keywords.count { keyword -> containsKeyword(combinedText, keyword) }
            if (hits > bestHits) {
                bestHits = hits
                bestCategory = category
            }
        }

        val finalCategory = bestCategory ?: ExpenseCategory.OTHER
        val confidence =
            when {
                bestHits >= 3 -> 0.84f
                bestHits == 2 -> 0.72f
                bestHits == 1 -> 0.58f
                else -> 0.30f
            }
        return ClassificationResult(
            normalizedMerchant = normalized,
            category = finalCategory,
            isTaxDeductible = finalCategory.defaultTaxDeductible,
            confidence = confidence,
        )
    }

    private fun findMatchingRule(upperMerchant: String): MerchantNormalizationRule? {
        if (upperMerchant.isEmpty()) return null
        return merchantRules.firstOrNull { rule ->
            upperMerchant.contains(rule.pattern)
        }
    }

    private fun cleanPosNoise(raw: String): String = raw
        .replace(starTagRegex, " ")
        .replace(storeIdRegex, " ")
        .replace(hashCodeRegex, " ")
        .replace(trailingDigitsRegex, "")
        .replace(whitespaceRegex, " ")
        .trim(' ', '-', '*', '.', ',')

    private fun toSmartTitleCase(text: String): String {
        val lowerKeepWords = setOf("of", "and", "the", "at", "in", "on", "for", "by")
        return text
            .split(' ')
            .filter { it.isNotBlank() }
            .mapIndexed { index, token ->
                val lower = token.lowercase()
                when {
                    token.length in 2..4 && token.all { it.isUpperCase() } && index == 0 -> token
                    index > 0 && lower in lowerKeepWords -> lower
                    else -> lower.replaceFirstChar { ch -> ch.titlecase() }
                }
            }
            .joinToString(" ")
    }

    private fun containsKeyword(
        haystack: String,
        keyword: String,
    ): Boolean {
        if (keyword.contains(' ')) {
            return haystack.contains(keyword)
        }
        val index = haystack.indexOf(keyword)
        val endIndex = index + keyword.length
        return index >= 0 &&
            (index == 0 || !haystack[index - 1].isLetterOrDigit()) &&
            (endIndex == haystack.length || !haystack[endIndex].isLetterOrDigit())
    }
}
