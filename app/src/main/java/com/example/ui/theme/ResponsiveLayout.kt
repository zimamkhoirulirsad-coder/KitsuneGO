package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class DeviceWidthClass {
    NARROW,
    COMPACT,
    MEDIUM,
    EXPANDED
}

@Immutable
data class ResponsiveMetrics(
    val widthClass: DeviceWidthClass,
    val horizontalPadding: Dp,
    val contentMaxWidth: Dp,
    val gridColumns: Int,
    val isShortHeight: Boolean,
    val isWide: Boolean
)

fun computeResponsiveMetrics(maxWidth: Dp, maxHeight: Dp): ResponsiveMetrics {
    val widthClass = when {
        maxWidth < 360.dp -> DeviceWidthClass.NARROW
        maxWidth < 600.dp -> DeviceWidthClass.COMPACT
        maxWidth < 840.dp -> DeviceWidthClass.MEDIUM
        else -> DeviceWidthClass.EXPANDED
    }
    val horizontalPadding = when (widthClass) {
        DeviceWidthClass.NARROW -> 12.dp
        DeviceWidthClass.COMPACT -> 16.dp
        DeviceWidthClass.MEDIUM -> 24.dp
        DeviceWidthClass.EXPANDED -> 32.dp
    }
    val contentMaxWidth = when (widthClass) {
        DeviceWidthClass.NARROW, DeviceWidthClass.COMPACT -> 600.dp
        DeviceWidthClass.MEDIUM -> 760.dp
        DeviceWidthClass.EXPANDED -> 960.dp
    }
    val gridColumns = when (widthClass) {
        DeviceWidthClass.NARROW, DeviceWidthClass.COMPACT -> 1
        DeviceWidthClass.MEDIUM -> 2
        DeviceWidthClass.EXPANDED -> 3
    }
    return ResponsiveMetrics(
        widthClass = widthClass,
        horizontalPadding = horizontalPadding,
        contentMaxWidth = contentMaxWidth,
        gridColumns = gridColumns,
        isShortHeight = maxHeight < 500.dp,
        isWide = widthClass == DeviceWidthClass.MEDIUM || widthClass == DeviceWidthClass.EXPANDED
    )
}
