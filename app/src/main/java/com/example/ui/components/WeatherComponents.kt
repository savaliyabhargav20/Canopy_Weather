package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.WeatherCondition
import com.example.ui.theme.LocalCanopyExtendedColors

enum class BadgeTone {
    SUCCESS,
    WARNING,
    ERROR,
    NEUTRAL,
}

@Composable
fun StatusBadge(
    text: String,
    tone: BadgeTone,
    modifier: Modifier = Modifier,
) {
    val extended = LocalCanopyExtendedColors.current
    val (bg, fg) = when (tone) {
        BadgeTone.SUCCESS -> extended.successContainer to extended.onSuccessContainer
        BadgeTone.WARNING -> extended.warningContainer to extended.onWarningContainer
        BadgeTone.ERROR -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        BadgeTone.NEUTRAL -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        color = bg,
        contentColor = fg,
        shape = CircleShape,
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun CanopyOutlinedCard(
    modifier: Modifier = Modifier,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    borderWidth: Dp = 1.dp,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(borderWidth, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

@Composable
fun WeatherConditionIcon(
    condition: WeatherCondition,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    tintOverride: Color? = null,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    when (condition) {
        WeatherCondition.CLEAR_DAY -> {
            Icon(
                imageVector = Icons.Outlined.WbSunny,
                contentDescription = "Clear sky",
                tint = tintOverride ?: secondary,
                modifier = modifier.size(size),
            )
        }
        WeatherCondition.PARTLY_CLOUDY -> {
            val sunColor = tintOverride ?: secondary
            val cloudColor = tintOverride ?: muted
            Box(
                modifier = modifier.size(size),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(size)) {
                    val w = this.size.width
                    val h = this.size.height
                    // Sun peeking top-left
                    drawCircle(
                        color = sunColor,
                        radius = w * 0.22f,
                        center = Offset(w * 0.34f, h * 0.34f),
                    )
                    // Cloud base + dome
                    drawCircle(
                        color = cloudColor,
                        radius = w * 0.24f,
                        center = Offset(w * 0.50f, h * 0.56f),
                    )
                    drawCircle(
                        color = cloudColor,
                        radius = w * 0.17f,
                        center = Offset(w * 0.72f, h * 0.64f),
                    )
                    drawRoundRect(
                        color = cloudColor,
                        topLeft = Offset(w * 0.22f, h * 0.56f),
                        size = Size(w * 0.66f, h * 0.26f),
                        cornerRadius = CornerRadius(w * 0.13f, w * 0.13f),
                    )
                }
            }
        }
        WeatherCondition.CLOUDY -> {
            Icon(
                imageVector = Icons.Outlined.Cloud,
                contentDescription = "Cloudy",
                tint = tintOverride ?: muted,
                modifier = modifier.size(size),
            )
        }
        WeatherCondition.RAINY -> {
            Icon(
                imageVector = Icons.Outlined.WaterDrop,
                contentDescription = "Rainy",
                tint = tintOverride ?: primary,
                modifier = modifier.size(size),
            )
        }
        WeatherCondition.THUNDERSTORM -> {
            Icon(
                imageVector = Icons.Outlined.Thunderstorm,
                contentDescription = "Thunderstorm",
                tint = tintOverride ?: primary,
                modifier = modifier.size(size),
            )
        }
        WeatherCondition.SNOW -> {
            Icon(
                imageVector = Icons.Outlined.AcUnit,
                contentDescription = "Snow",
                tint = tintOverride ?: primary,
                modifier = modifier.size(size),
            )
        }
    }
}
