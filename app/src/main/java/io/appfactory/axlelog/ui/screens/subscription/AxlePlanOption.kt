package io.appfactory.axlelog.ui.screens.subscription

import androidx.annotation.StringRes
import io.appfactory.axlelog.R

enum class AxlePlanOption(val title: String, val price: String, val cadence: String, val badge: String?) {
    MONTHLY("Monthly Pass", "$2.99", "per month", null),
    YEARLY("Annual Garage", "$19.99", "per year", "SAVE 44%"),
    LIFETIME("Lifetime Driver", "$39.99", "one-time unlock", "BEST VALUE"),
    ;

    @get:StringRes
    val titleRes: Int
        get() = when (this) {
            MONTHLY -> R.string.plan_monthly_title
            YEARLY -> R.string.plan_yearly_title
            LIFETIME -> R.string.plan_lifetime_title
        }

    @get:StringRes
    val cadenceRes: Int
        get() = when (this) {
            MONTHLY -> R.string.plan_monthly_cadence
            YEARLY -> R.string.plan_yearly_cadence
            LIFETIME -> R.string.plan_lifetime_cadence
        }

    @get:StringRes
    val badgeRes: Int?
        get() = when (this) {
            MONTHLY -> null
            YEARLY -> R.string.plan_yearly_badge
            LIFETIME -> R.string.plan_lifetime_badge
        }
}
