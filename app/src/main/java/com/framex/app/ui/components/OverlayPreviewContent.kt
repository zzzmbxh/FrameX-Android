package com.framex.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.framex.app.R
import com.framex.app.metrics.METRIC_MODULE_REGISTRY
import com.framex.app.metrics.MetricsState
import com.framex.app.metrics.isIconShown
import com.framex.app.metrics.metricValueFor
import com.framex.app.metrics.resolveMetricModuleOrder
import com.framex.app.metrics.resolveModuleIcon

@Immutable
data class OverlayDisplayConfig(
    val mode: String = "Compact",
    val enabledModules: Set<String> = setOf("fps"),
    val moduleOrder: List<String> = emptyList(),
    val opacity: Float = 0.75f,
    val textSize: Int = 1,
    val overlayScale: Float = 1.0f,
    val useMonospace: Boolean = false,
    val colorIndex: Int = 0,
    val bgColorIndex: Int = 0,
    val borderColorIndex: Int = 0,
    val textColorIndex: Int = 0,
    val enabledModuleIcons: Set<String> = emptySet(),
    val cpuHotWarningEnabled: Boolean = true,
    val isCollapsed: Boolean = false
)

private data class MetricRenderItem(
    val storageKey: String,
    val shortLabel: String,
    val displayValue: String,
    val icon: ImageVector,
    val showIcon: Boolean,
    val valueColor: Color
)

private const val MINIMAL_SINGLE_ROW_MAX_ITEMS = 4
private const val COMPACT_SINGLE_ROW_MAX_ITEMS = 3

@Composable
fun OverlayPreviewContent(
    config: OverlayDisplayConfig,
    modifier: Modifier = Modifier,
    metricsState: MetricsState? = null,
    fpsHistory: List<Int> = emptyList()
) {
    OverlayPreviewContent(
        mode = config.mode,
        enabledModules = config.enabledModules,
        moduleOrder = config.moduleOrder,
        opacity = config.opacity,
        textSize = config.textSize,
        overlayScale = config.overlayScale,
        useMonospace = config.useMonospace,
        colorIndex = config.colorIndex,
        bgColorIndex = config.bgColorIndex,
        borderColorIndex = config.borderColorIndex,
        textColorIndex = config.textColorIndex,
        enabledModuleIcons = config.enabledModuleIcons,
        cpuHotWarningEnabled = config.cpuHotWarningEnabled,
        isCollapsed = config.isCollapsed,
        metricsState = metricsState,
        fpsHistory = fpsHistory,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OverlayPreviewContent(
    mode: String,
    enabledModules: Set<String>,
    moduleOrder: List<String>,
    opacity: Float,
    useMonospace: Boolean,
    colorIndex: Int,
    modifier: Modifier = Modifier,
    textSize: Int = 1,
    overlayScale: Float = 1.0f,
    bgColorIndex: Int = 0,
    borderColorIndex: Int = 0,
    textColorIndex: Int = 0,
    enabledModuleIcons: Set<String> = emptySet(),
    cpuHotWarningEnabled: Boolean = true,
    metricsState: MetricsState? = null,
    fpsHistory: List<Int> = emptyList(),
    isCollapsed: Boolean = false
) {
    val activeList = remember(
        moduleOrder,
        enabledModules,
        metricsState,
        cpuHotWarningEnabled,
        enabledModuleIcons,
        isCollapsed
    ) {
        resolveMetricModuleOrder(moduleOrder)
            .filter { if (isCollapsed) it.storageKey == "fps" else enabledModules.contains(it.storageKey) }
            .map { id ->
                val info = METRIC_MODULE_REGISTRY.getValue(id)
                val icon = resolveModuleIcon(id, metricsState)
                val displayValue = if (metricsState != null) {
                    metricValueFor(id, metricsState, cpuHotWarningEnabled)
                } else {
                    info.previewSampleValue
                }
                val showIcon = isIconShown(enabledModuleIcons, id.storageKey)
                MetricRenderItem(
                    storageKey = id.storageKey,
                    shortLabel = info.overlayShortLabel,
                    displayValue = displayValue,
                    icon = icon,
                    showIcon = showIcon,
                    valueColor = metricStatusColor(id.storageKey, metricsState)
                )
            }
    }

    val accentColor = com.framex.app.ui.theme.getAccentColor(colorIndex)
    val fontFamily = if (useMonospace) FontFamily.Monospace else MaterialTheme.typography.bodyMedium.fontFamily
    val textScale = if (overlayScale != 1.0f || textSize == 1) overlayScale else when (textSize) { 0 -> 0.8f; 2 -> 1.2f; else -> 1.0f }

    val bgBase = BackgroundOption.fromIndex(bgColorIndex).color
    val effectiveBg = if (bgBase == Color.Transparent) Color.Transparent else bgBase.copy(alpha = opacity)
    // System backdrop blur is supplied by WindowManager where supported.
    // Layered gradients preserve contrast when the OS disables cross-window blur.
    val glassBackground = Brush.linearGradient(
        colors = listOf(
            Color(0xFFB8E8FF).copy(alpha = 0.22f * opacity.coerceIn(0.35f, 1f)),
            Color(0xFF33465F).copy(alpha = 0.88f * opacity.coerceIn(0.35f, 1f)),
            Color(0xFF101827).copy(alpha = 0.94f * opacity.coerceIn(0.35f, 1f))
        )
    )
    val glassHighlight = Brush.verticalGradient(
        colors = listOf(Color.White.copy(alpha = 0.12f), Color.Transparent, Color.Black.copy(alpha = 0.10f))
    )

    val currentFps = metricsState?.fps ?: 60
    val autoFpsColor = metricStatusColor("fps", metricsState)
    val textValueColor = when (textColorIndex) {
        1 -> accentColor
        2 -> Color(0xFFCBD5E1)
        3 -> autoFpsColor
        else -> Color.White
    }

    Box(
        modifier = modifier
            .shadow(22.dp, RoundedCornerShape(20.dp), clip = false)
            .clip(RoundedCornerShape(20.dp))
            .animateContentSize(animationSpec = tween(360, easing = FastOutSlowInEasing))
            .background(glassBackground)
            .background(glassHighlight)
            .padding(if (isCollapsed || mode == "Minimal") (6 * textScale).dp else (10 * textScale).dp)
    ) {
        GlassShimmer(modifier = Modifier.matchParentSize())
        if (isCollapsed) {
            Text(
                text = activeList.firstOrNull()?.displayValue ?: "--",
                color = textValueColor,
                fontSize = (18 * textScale).sp,
                fontFamily = fontFamily,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        } else if (activeList.isEmpty()) {
            EmptyModulesText(textScale, fontFamily)
        } else {
            when (mode) {
                "Expanded" -> {
                    Column(
                        modifier = Modifier.widthIn(min = (130 * textScale).dp, max = (200 * textScale).dp),
                        verticalArrangement = Arrangement.spacedBy((6 * textScale).dp)
                    ) {
                        if ("fps" in enabledModules && fpsHistory.size > 1) {
                            FpsHistorySparkline(
                                values = fpsHistory,
                                modifier = Modifier.fillMaxWidth().height((30 * textScale).dp)
                            )
                        }
                        activeList.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (item.showIcon) {
                                    Icon(
                                        item.icon,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size((14 * textScale).dp)
                                    )
                                    Spacer(modifier = Modifier.width((6 * textScale).dp))
                                }
                                Text(
                                    text = item.shortLabel,
                                    color = Color(0xFFD5DFEA),
                                    fontSize = (10 * textScale).sp,
                                    fontFamily = fontFamily,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width((8 * textScale).dp))
                                AnimatedMetricValue(
                                    value = item.displayValue,
                                    color = item.valueColor,
                                    fontSize = (12 * textScale).sp,
                                    fontFamily = fontFamily
                                )
                            }
                        }
                    }
                }
                "Minimal" -> {
                    if (activeList.size <= MINIMAL_SINGLE_ROW_MAX_ITEMS) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy((8 * textScale).dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = (4 * textScale).dp)
                        ) {
                            activeList.forEachIndexed { index, item ->
                                MinimalMetricItem(item, textScale, accentColor, textValueColor, fontFamily)
                                if (index < activeList.size - 1) {
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height((12 * textScale).dp)
                                            .background(Color.DarkGray)
                                    )
                                }
                            }
                        }
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy((8 * textScale).dp),
                            verticalArrangement = Arrangement.spacedBy((4 * textScale).dp),
                            modifier = Modifier.padding(horizontal = (4 * textScale).dp)
                        ) {
                            activeList.forEach { item ->
                                MinimalMetricItem(item, textScale, accentColor, textValueColor, fontFamily)
                            }
                        }
                    }
                }
                else -> { // Compact
                    if (activeList.size <= COMPACT_SINGLE_ROW_MAX_ITEMS) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy((10 * textScale).dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = (4 * textScale).dp)
                        ) {
                            activeList.forEachIndexed { index, item ->
                                CompactMetricItem(item, textScale, accentColor, textValueColor, fontFamily)
                                if (index < activeList.size - 1) {
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height((24 * textScale).dp)
                                            .background(Color.DarkGray)
                                    )
                                }
                            }
                        }
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy((10 * textScale).dp),
                            verticalArrangement = Arrangement.spacedBy((6 * textScale).dp),
                            modifier = Modifier.padding(horizontal = (4 * textScale).dp)
                        ) {
                            activeList.forEach { item ->
                                CompactMetricItem(item, textScale, accentColor, textValueColor, fontFamily)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyModulesText(textScale: Float, fontFamily: FontFamily?) {
    Text(
        text = stringResource(R.string.overlay_no_modules),
        color = Color(0xFFD5DFEA),
        fontFamily = fontFamily,
        fontSize = (12 * textScale).sp,
        maxLines = 1,
        softWrap = false
    )
}

@Composable
private fun MinimalMetricItem(
    item: MetricRenderItem,
    textScale: Float,
    accentColor: Color,
    textValueColor: Color,
    fontFamily: FontFamily?
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (item.showIcon) {
            Icon(
                item.icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size((13 * textScale).dp)
            )
            Spacer(modifier = Modifier.width((4 * textScale).dp))
        }
        AnimatedMetricValue(
            value = item.displayValue,
            color = if (textValueColor == Color(0xFF22C55E) || textValueColor == Color(0xFFFBBF24) || textValueColor == Color(0xFFEF4444)) item.valueColor else textValueColor,
            fontSize = (14 * textScale).sp,
            fontFamily = fontFamily
        )
    }
}

@Composable
private fun CompactMetricItem(
    item: MetricRenderItem,
    textScale: Float,
    accentColor: Color,
    textValueColor: Color,
    fontFamily: FontFamily?
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (item.showIcon) {
                Icon(
                    item.icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size((10 * textScale).dp)
                )
                Spacer(modifier = Modifier.width((3 * textScale).dp))
            }
            Text(
                text = item.shortLabel,
                color = Color(0xFFD5DFEA),
                fontFamily = fontFamily,
                fontSize = (10 * textScale).sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
        AnimatedMetricValue(
            value = item.displayValue,
            color = item.valueColor,
            fontSize = (16 * textScale).sp,
            fontFamily = fontFamily
        )
    }
}



@Composable
private fun AnimatedMetricValue(
    value: String,
    color: Color,
    fontSize: androidx.compose.ui.unit.TextUnit,
    fontFamily: FontFamily?
) {
    val animatedColor by animateColorAsState(
        targetValue = color,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "metricColor"
    )
    AnimatedContent(
        targetState = value,
        transitionSpec = {
            (fadeIn(tween(180)) + scaleIn(initialScale = 0.94f, animationSpec = tween(180)))
                .togetherWith(fadeOut(tween(120)))
        },
        label = "metricValue"
    ) { target ->
        Text(
            text = target,
            color = animatedColor,
            fontSize = fontSize,
            fontFamily = fontFamily,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
private fun GlassShimmer(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "glassShimmer")
    val progress by transition.animateFloat(
        initialValue = -0.8f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "glassShimmerProgress"
    )
    Canvas(modifier = modifier) {
        val x = size.width * progress
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.075f), Color.Transparent),
                start = Offset(x - size.width * 0.32f, 0f),
                end = Offset(x + size.width * 0.32f, size.height)
            ),
            start = Offset(x - size.width * 0.32f, 0f),
            end = Offset(x + size.width * 0.32f, size.height),
            strokeWidth = size.width * 0.34f,
            cap = StrokeCap.Round
        )
    }
}

/** Threshold-based accent colours; unknown/unavailable readings remain neutral. */
private fun metricStatusColor(key: String, state: MetricsState?): Color {
    if (state == null) return Color(0xFFEAF2FF)
    val green = Color(0xFF55E6A5)
    val amber = Color(0xFFFFC857)
    val red = Color(0xFFFF647C)
    return when (key) {
        "fps" -> when { state.fps <= 0 -> Color(0xFFEAF2FF); state.fps >= 55 -> green; state.fps >= 30 -> amber; else -> red }
        "cpu" -> when { (state.cpuPercentage ?: 0) >= 95 -> red; (state.cpuPercentage ?: 0) >= 80 -> amber; else -> green }
        "ram" -> {
            val used = if (state.ramTotalGb > 0f) state.ramUsedGb / state.ramTotalGb else 0f
            when { used >= 0.90f -> red; used >= 0.78f -> amber; else -> green }
        }
        "temp" -> when { state.batteryTempC >= 48f -> red; state.batteryTempC >= 42f -> amber; state.batteryTempC > 0f -> green; else -> Color(0xFFEAF2FF) }
        "thermal" -> when { state.isThrottling || state.thermalStatus >= 3 -> red; state.thermalStatus >= 1 -> amber; else -> green }
        "ping" -> when { state.pingMs >= 180 -> red; state.pingMs >= 90 -> amber; else -> green }
        "battery_level" -> when { state.batteryLevel in 0..15 -> red; state.batteryLevel in 16..30 -> amber; state.batteryLevel > 30 -> green; else -> Color(0xFFEAF2FF) }
        else -> Color(0xFFEAF2FF)
    }
}
