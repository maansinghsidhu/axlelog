package io.appfactory.axlelog.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.ui.graphics.vector.ImageVector

enum class AxleDestination(val label: String, val icon: ImageVector) {
    CLUSTER("Cluster", Icons.Outlined.Speed),
    LOGBOOK("Logbook", Icons.AutoMirrored.Outlined.ReceiptLong),
    GUIDE("Guide", Icons.AutoMirrored.Outlined.MenuBook),
    GARAGE("Garage", Icons.Outlined.Settings),
}
