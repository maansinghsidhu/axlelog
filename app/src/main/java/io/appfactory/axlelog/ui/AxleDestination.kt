package io.appfactory.axlelog.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.ui.graphics.vector.ImageVector
import io.appfactory.axlelog.R

enum class AxleDestination(val label: String, @StringRes val labelRes: Int, val icon: ImageVector) {
    CLUSTER("Cluster", R.string.nav_cluster, Icons.Outlined.Speed),
    LOGBOOK("Logbook", R.string.nav_logbook, Icons.AutoMirrored.Outlined.ReceiptLong),
    GUIDE("Guide", R.string.nav_guide, Icons.AutoMirrored.Outlined.MenuBook),
    GARAGE("Garage", R.string.nav_garage, Icons.Outlined.Settings),
}
