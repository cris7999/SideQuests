package com.sidequests.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Ambient gradient backdrop so translucent Liquid Glass surfaces have depth to refract.
 */
@Composable
fun LiquidGlassBackground(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val bg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val orb1Alpha = if (isDark) 0.20f else 0.24f
            val orb2Alpha = if (isDark) 0.14f else 0.18f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = orb1Alpha), Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.12f),
                    radius = size.minDimension * 0.72f
                ),
                center = Offset(size.width * 0.15f, size.height * 0.12f),
                radius = size.minDimension * 0.72f
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(secondary.copy(alpha = orb2Alpha), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.45f),
                    radius = size.minDimension * 0.65f
                ),
                center = Offset(size.width * 0.88f, size.height * 0.45f),
                radius = size.minDimension * 0.65f
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = orb2Alpha * 0.8f), Color.Transparent),
                    center = Offset(size.width * 0.30f, size.height * 0.88f),
                    radius = size.minDimension * 0.60f
                ),
                center = Offset(size.width * 0.30f, size.height * 0.88f),
                radius = size.minDimension * 0.60f
            )
        }

        content()
    }
}

/**
 * Frosted Liquid Glass card with specular rim highlight and subtle top sheen.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    cornerRadius: Dp = 22.dp,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val surfaceColor = MaterialTheme.colorScheme.surface
    val primary = MaterialTheme.colorScheme.primary
    val isDark = surfaceColor.red + surfaceColor.green + surfaceColor.blue < 1.5f

    val glassFill = Brush.verticalGradient(
        colors = listOf(
            surfaceColor.copy(alpha = if (isDark) 0.72f else 0.82f),
            surfaceColor.copy(alpha = if (isDark) 0.56f else 0.68f)
        )
    )

    val rimBrush = if (isHighlighted) {
        Brush.linearGradient(
            colors = listOf(
                primary.copy(alpha = 0.85f),
                primary.copy(alpha = 0.25f),
                primary.copy(alpha = 0.65f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) 0.24f else 0.70f),
                Color.White.copy(alpha = if (isDark) 0.05f else 0.22f),
                Color.White.copy(alpha = if (isDark) 0.14f else 0.45f)
            )
        )
    }

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(glassFill, shape)
            .border(
                width = if (isHighlighted) 1.5.dp else 1.dp,
                brush = rimBrush,
                shape = shape
            )
            .then(clickableModifier)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Liquid Glass button with spring-physics press swell.
 */
@Composable
fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tinted: Boolean = false,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(14.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_button_scale"
    )

    val primary = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface
    val isDark = surface.red + surface.green + surface.blue < 1.5f

    val bgColor = when {
        !enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        tinted -> primary.copy(alpha = if (isDark) 0.26f else 0.18f)
        else -> surface.copy(alpha = if (isDark) 0.55f else 0.72f)
    }

    val borderBrush = Brush.linearGradient(
        colors = listOf(
            if (tinted) primary.copy(alpha = 0.55f) else Color.White.copy(alpha = if (isDark) 0.25f else 0.65f),
            Color.White.copy(alpha = if (isDark) 0.06f else 0.20f)
        )
    )

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bgColor, shape)
            .border(1.dp, borderBrush, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        content = content
    )
}

/**
 * Shared glass pill container for related quick actions (e.g. +15m | +30m).
 */
@Composable
fun GlassButtonGroup(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val surface = MaterialTheme.colorScheme.surface
    val isDark = surface.red + surface.green + surface.blue < 1.5f
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = modifier
            .clip(shape)
            .background(surface.copy(alpha = if (isDark) 0.55f else 0.75f), shape)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.24f else 0.70f),
                        Color.White.copy(alpha = if (isDark) 0.06f else 0.20f)
                    )
                ),
                shape = shape
            ),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/**
 * Frosted glass badge pill.
 */
@Composable
fun GlassBadge(
    text: String,
    modifier: Modifier = Modifier,
    tinted: Boolean = false
) {
    val primary = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface
    val isDark = surface.red + surface.green + surface.blue < 1.5f

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = if (tinted) {
            primary.copy(alpha = if (isDark) 0.22f else 0.14f)
        } else {
            surface.copy(alpha = if (isDark) 0.52f else 0.75f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (tinted) {
                primary.copy(alpha = 0.45f)
            } else {
                Color.White.copy(alpha = if (isDark) 0.18f else 0.60f)
            }
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (tinted) primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/**
 * Segmented control with a traveling glass lens indicator.
 */
@Composable
fun <T> GlassSegmentedTabs(
    items: List<T>,
    selectedIndex: Int,
    labelProvider: (T) -> String,
    onSelect: (Int, T) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return

    val surface = MaterialTheme.colorScheme.surface
    val primary = MaterialTheme.colorScheme.primary
    val isDark = surface.red + surface.green + surface.blue < 1.5f
    val containerShape = CircleShape

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(containerShape)
            .background(surface.copy(alpha = if (isDark) 0.50f else 0.68f), containerShape)
            .border(
                1.dp,
                Color.White.copy(alpha = if (isDark) 0.16f else 0.55f),
                containerShape
            )
            .padding(4.dp)
    ) {
        val tabWidth = maxWidth / items.size
        val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)
        val indicatorOffset by animateDpAsState(
            targetValue = tabWidth * safeIndex,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "glass_lens_offset"
        )

        // Traveling refracting lens
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(tabWidth)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            primary.copy(alpha = if (isDark) 0.34f else 0.22f),
                            primary.copy(alpha = if (isDark) 0.18f else 0.12f)
                        )
                    ),
                    CircleShape
                )
                .border(
                    1.dp,
                    primary.copy(alpha = 0.50f),
                    CircleShape
                )
        )

        Row(modifier = Modifier.fillMaxSize()) {
            items.forEachIndexed { index, item ->
                val isSelected = index == safeIndex
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable { onSelect(index, item) }
                ) {
                    Text(
                        text = labelProvider(item),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
