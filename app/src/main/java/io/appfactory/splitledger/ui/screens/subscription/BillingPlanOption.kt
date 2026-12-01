package io.appfactory.splitledger.ui.screens.subscription

enum class BillingPlanOption(
    val id: String,
    val title: String,
    val priceLabel: String,
    val periodNote: String,
    val badge: String?,
) {
    MONTHLY(
        id = "pro_monthly",
        title = "Monthly",
        priceLabel = "$3.99 / mo",
        periodNote = "Flexible month-to-month access",
        badge = null,
    ),
    YEARLY(
        id = "pro_yearly",
        title = "Yearly",
        priceLabel = "$26.99 / yr",
        periodNote = "$2.25/mo billed annually",
        badge = "SAVE 44%",
    ),
    LIFETIME(
        id = "pro_lifetime",
        title = "Lifetime",
        priceLabel = "$59.99 once",
        periodNote = "One-time purchase, zero renewals",
        badge = "ONE-TIME",
    ),
}
