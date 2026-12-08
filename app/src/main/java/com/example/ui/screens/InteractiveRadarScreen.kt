package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CityWeather
import com.example.data.DefaultWeatherCatalog
import com.example.data.RadarLayer
import com.example.ui.components.BadgeTone
import com.example.ui.components.CanopyOutlinedCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CanopyMonoTypography
import com.example.ui.theme.LocalCanopyExtendedColors

@Composable
fun InteractiveRadarScreen(
    city: CityWeather,
    selectedLayer: RadarLayer,
    overlayEnabled: Boolean,
    timelineProgress: Float,
    formattedTime: String,
    isPlaying: Boolean,
    recenterTrigger: Int,
    onSelectLayer: (RadarLayer) -> Unit,
    onToggleOverlay: () -> Unit,
    onRecenter: () -> Unit,
    onTimelineChange: (Float) -> Unit,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = LocalCanopyExtendedColors.current
    var panOffset by remember(city.id) { mutableStateOf(Offset.Zero) }

    LaunchedEffect(recenterTrigger) {
        panOffset = Offset.Zero
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Layer Selector Chips
            item(key = "layer_chips") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RadarLayer.entries.forEach { layer ->
                        val selected = layer == selectedLayer
                        val icon = when (layer) {
                            RadarLayer.PRECIPITATION -> Icons.Outlined.WaterDrop
                            RadarLayer.WIND -> Icons.Outlined.Air
                            RadarLayer.TEMP -> Icons.Outlined.Thermostat
                            RadarLayer.AQI -> Icons.Outlined.BlurOn
                        }
                        val iconTint = when {
                            selected -> MaterialTheme.colorScheme.onPrimary
                            layer == RadarLayer.TEMP -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Surface(
                            onClick = { onSelectLayer(layer) },
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = if (selected) null
                            else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.testTag("radar_layer_${layer.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = layer.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            // 2. Interactive Radar Map Viewport
            item(key = "radar_viewport") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(384.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val nextX = (panOffset.x + dragAmount.x).coerceIn(-120f, 120f)
                                    val nextY = (panOffset.y + dragAmount.y).coerceIn(-120f, 120f)
                                    panOffset = Offset(nextX, nextY)
                                }
                            },
                    ) {
                        // Hotlinked Doppler radar image from Stitch artifact
                        AsyncImage(
                            model = DefaultWeatherCatalog.RADAR_MAP_IMAGE_URL,
                            contentDescription = "Doppler ${selectedLayer.label.lowercase()} radar map over ${city.displayName}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = 1.15f
                                    scaleY = 1.15f
                                    translationX = panOffset.x
                                    translationY = panOffset.y
                                },
                        )

                        // Interactive layer sweep & motion overlay driven by timelineProgress & selectedLayer
                        if (overlayEnabled) {
                            RadarOverlayCanvas(
                                layer = selectedLayer,
                                progress = timelineProgress,
                                panOffset = panOffset,
                                primaryColor = MaterialTheme.colorScheme.primary,
                                secondaryColor = MaterialTheme.colorScheme.secondary,
                                successContainer = extended.successContainer,
                                errorColor = MaterialTheme.colorScheme.error,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        // Top-left Live Status Pill
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                )
                                Text(
                                    text = "Live · $formattedTime",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }

                        // Top-right Map Controls
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                onClick = onRecenter,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .size(42.dp)
                                    .testTag("radar_recenter_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.MyLocation,
                                        contentDescription = stringResource(R.string.cd_recenter_map),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Surface(
                                onClick = onToggleOverlay,
                                shape = CircleShape,
                                color = if (overlayEnabled) MaterialTheme.colorScheme.surfaceContainerLowest
                                else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .size(42.dp)
                                    .testTag("radar_layers_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Layers,
                                        contentDescription = stringResource(R.string.cd_toggle_overlay),
                                        tint = if (overlayEnabled) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }

                        // Bottom-left Intensity Scale
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = if (selectedLayer == RadarLayer.TEMP) "Cool" else "Light",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf(
                                        extended.successContainer,
                                        MaterialTheme.colorScheme.primary,
                                        extended.warning,
                                        MaterialTheme.colorScheme.error,
                                    ).forEach { swatchColor ->
                                        Box(
                                            modifier = Modifier
                                                .width(16.dp)
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(swatchColor),
                                        )
                                    }
                                }
                                Text(
                                    text = if (selectedLayer == RadarLayer.TEMP) "Warm" else "Heavy",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // 3. Radar Playback Scrubber Card
            item(key = "radar_scrubber") {
                CanopyOutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = 16.dp,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            onClick = onTogglePlay,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("radar_play_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.cd_play_pause_radar),
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Slider(
                                value = timelineProgress,
                                onValueChange = onTimelineChange,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainer,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(24.dp),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "8:00 PM",
                                    style = CanopyMonoTypography.monoSm,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = formattedTime,
                                    style = CanopyMonoTypography.monoSm,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "10:00 PM",
                                    style = CanopyMonoTypography.monoSm,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // 4. Active Storm & Wind Advisories
            item(key = "advisories_header") {
                Text(
                    text = "Active advisories (${city.advisories.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (city.advisories.isEmpty()) {
                item(key = "advisories_empty") {
                    CanopyOutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = 16.dp,
                    ) {
                        Text(
                            text = "No active weather advisories for ${city.displayName}. Conditions remain calm.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(city.advisories, key = { it.id }) { advisory ->
                    CanopyOutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = 16.dp,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusBadge(
                                text = advisory.badgeLabel,
                                tone = if (advisory.isSevere) BadgeTone.ERROR else BadgeTone.WARNING,
                            )
                            Text(
                                text = advisory.timeLabel,
                                style = CanopyMonoTypography.monoSm,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = advisory.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RadarOverlayCanvas(
    layer: RadarLayer,
    progress: Float,
    panOffset: Offset,
    primaryColor: Color,
    secondaryColor: Color,
    successContainer: Color,
    errorColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val shiftX = (progress - 0.5f) * size.width * 0.45f + panOffset.x * 0.5f
        val shiftY = (progress - 0.5f) * size.height * -0.15f + panOffset.y * 0.5f

        when (layer) {
            RadarLayer.PRECIPITATION -> {
                val center = Offset(size.width * 0.45f + shiftX, size.height * 0.48f + shiftY)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.34f),
                            successContainer.copy(alpha = 0.22f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = size.minDimension * 0.42f,
                    ),
                    center = center,
                    radius = size.minDimension * 0.42f,
                )
            }
            RadarLayer.WIND -> {
                for (i in 0..4) {
                    val y = size.height * (0.22f + i * 0.14f)
                    val xStart = ((size.width * 0.12f + i * 35f + progress * 160f) % (size.width * 0.7f))
                    drawLine(
                        color = primaryColor.copy(alpha = 0.45f),
                        start = Offset(xStart, y),
                        end = Offset(xStart + 64f, y - 16f),
                        strokeWidth = 4f,
                    )
                }
            }
            RadarLayer.TEMP -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.18f),
                            secondaryColor.copy(alpha = 0.22f),
                            errorColor.copy(alpha = 0.15f),
                        ),
                    ),
                )
            }
            RadarLayer.AQI -> {
                val center = Offset(size.width * 0.55f + shiftX * 0.4f, size.height * 0.52f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            successContainer.copy(alpha = 0.38f),
                            primaryColor.copy(alpha = 0.16f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = size.minDimension * 0.46f,
                    ),
                    center = center,
                    radius = size.minDimension * 0.46f,
                )
            }
        }
    }
}
