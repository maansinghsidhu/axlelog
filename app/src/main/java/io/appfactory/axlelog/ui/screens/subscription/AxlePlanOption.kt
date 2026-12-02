package io.appfactory.axlelog.ui.screens.subscription

enum class AxlePlanOption(
    val title: String,
    val price: String,
    val cadence: String,
    val badge: String?,
) {
    MONTHLY("Monthly Pass", "$2.99", "per month", null),
    YEARLY("Annual Garage", "$19.99", "per year", "SAVE 44%"),
    LIFETIME("Lifetime Driver", "$39.99", "one-time unlock", "BEST VALUE"),
}
