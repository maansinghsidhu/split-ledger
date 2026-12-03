package io.appfactory.splitledger.ui.screens.subscription

import androidx.annotation.StringRes
import io.appfactory.splitledger.R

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
    ;

    @get:StringRes
    val titleRes: Int
        get() =
            when (this) {
                MONTHLY -> R.string.plan_monthly_title
                YEARLY -> R.string.plan_yearly_title
                LIFETIME -> R.string.plan_lifetime_title
            }

    @get:StringRes
    val priceLabelRes: Int
        get() =
            when (this) {
                MONTHLY -> R.string.plan_monthly_price
                YEARLY -> R.string.plan_yearly_price
                LIFETIME -> R.string.plan_lifetime_price
            }

    @get:StringRes
    val periodNoteRes: Int
        get() =
            when (this) {
                MONTHLY -> R.string.plan_monthly_note
                YEARLY -> R.string.plan_yearly_note
                LIFETIME -> R.string.plan_lifetime_note
            }

    @get:StringRes
    val badgeRes: Int?
        get() =
            when (this) {
                MONTHLY -> null
                YEARLY -> R.string.plan_yearly_badge
                LIFETIME -> R.string.plan_lifetime_badge
            }
}
