package com.leteciel.control.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.leteciel.control.R
import com.leteciel.control.ui.theme.ExpressiveCorners
import com.leteciel.control.usb.ProductKind
import kotlin.math.PI
import kotlin.math.sin

/** Squishy press feedback used across the expressive surface. */
@Composable
fun Modifier.pressScale(interaction: MutableInteractionSource, enabled: Boolean = true): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "pressScale",
    )
    return this.graphicsLayer { scaleX = scale; scaleY = scale }
}

@Composable
fun SectionHeader(
    overline: String?,
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 26.dp, bottom = 12.dp, start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            // In English the overline and the title often share the same word; show it once.
            if (overline != null && !overline.equals(title, ignoreCase = true)) {
                Text(
                    text = overline.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(4.dp))
            }
            Text(text = title, style = MaterialTheme.typography.headlineMedium)
        }
        trailing?.invoke()
    }
}

@Composable
fun ExpressiveCard(
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    shape: Shape = RoundedCornerShape(ExpressiveCorners.card),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(container)
            .padding(20.dp),
        content = content,
    )
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    pulsing: Boolean = false,
) {
    val transition = rememberInfiniteTransition(label = "statusPulse")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (pulsing) 0.55f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseAlpha",
    )
    val dotScale by animateFloatAsState(
        targetValue = if (pulsing) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow),
        label = "pulseScale",
    )
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(8.dp * dotScale)
                .clip(CircleShape)
                .background(color.copy(alpha = if (pulsing) pulse else 1f)),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun RoundIconButton(
    glyph: Glyph,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 52.dp,
    container: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(size)
            .pressScale(interaction, enabled)
            .clip(CircleShape)
            .background(if (enabled) container else container.copy(alpha = 0.35f))
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = false, radius = size / 2),
                enabled = enabled,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        GlyphIcon(glyph, tint = if (enabled) tint else tint.copy(alpha = 0.38f), size = size * 0.44f)
    }
}

/**
 * Standard Material 3 slider, used for volume and channel balance.
 * The balance variant fills outwards from the centre so both directions read equally.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimpleSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    centered: Boolean = false,
) {
    val active = MaterialTheme.colorScheme.primary
    val inactive = MaterialTheme.colorScheme.surfaceVariant
    val marker = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    Slider(
        value = value.coerceIn(valueRange.start, valueRange.endInclusive),
        onValueChange = onValueChange,
        valueRange = valueRange,
        enabled = enabled,
        modifier = modifier.fillMaxWidth(),
        track = { state ->
            Canvas(Modifier.fillMaxWidth().height(30.dp)) {
                val stroke = 6.dp.toPx()
                val cy = size.height / 2f
                val startX = stroke / 2f
                val endX = size.width - stroke / 2f
                drawLine(inactive, Offset(startX, cy), Offset(endX, cy), stroke, StrokeCap.Round)
                val fraction = ((state.value - valueRange.start) /
                    (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
                val thumbX = startX + (endX - startX) * fraction
                val originX = if (centered) size.width / 2f else startX
                if (kotlin.math.abs(thumbX - originX) > 0.75f) {
                    drawLine(
                        color = active,
                        start = Offset(kotlin.math.min(originX, thumbX), cy),
                        end = Offset(kotlin.math.max(originX, thumbX), cy),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                }
                if (centered) {
                    drawLine(
                        color = marker,
                        start = Offset(size.width / 2f, cy - 10.dp.toPx()),
                        end = Offset(size.width / 2f, cy + 10.dp.toPx()),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        },
    )
}

data class SegmentOption<T>(val value: T, val label: String)

@Composable
fun <T> SegmentedSelector(
    options: List<SegmentOption<T>>,
    selected: T,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    // Expressive "button group": each option is a pill, the active one fills with primary and
    // grows a check mark. Separated pills keep the selected state legible at any width.
    val darkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val unselectedContainer =
        if (darkSurface) MaterialTheme.colorScheme.surfaceContainerHighest
        else MaterialTheme.colorScheme.surface
    val unselectedOutline =
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (darkSurface) 0.45f else 0.8f)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            val isSelected = option.value == selected
            val interaction = remember { MutableInteractionSource() }
            val container by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primary
                else unselectedContainer,
                animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
                label = "segmentContainer",
            )
            val content by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
                label = "segmentContent",
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .pressScale(interaction, enabled)
                    .clip(CircleShape)
                    .background(if (enabled) container else container.copy(alpha = 0.5f))
                    .then(
                        if (isSelected) Modifier
                        else Modifier.border(
                            width = 1.dp,
                            color = unselectedOutline,
                            shape = CircleShape,
                        )
                    )
                    .clickable(
                        interactionSource = interaction,
                        indication = ripple(bounded = true),
                        enabled = enabled,
                        onClick = { onSelected(option.value) },
                    )
                    .padding(horizontal = 10.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedVisibility(
                    visible = isSelected,
                    enter = fadeIn(tween(160)) + expandHorizontally(tween(200), expandFrom = Alignment.Start),
                    exit = fadeOut(tween(100)) + shrinkHorizontally(tween(140), shrinkTowards = Alignment.Start),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GlyphIcon(Glyph.Check, tint = content, size = 16.dp, strokeWidth = 2.6.dp)
                        Spacer(Modifier.width(6.dp))
                    }
                }
                Text(
                    text = option.label,
                    color = content,
                    style = MaterialTheme.typography.titleSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun SelectableOption(
    selected: Boolean,
    title: String,
    subtitle: String?,
    description: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(ExpressiveCorners.tile)
    val border by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        animationSpec = tween(240),
        label = "optionBorder",
    )
    val container by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = tween(240),
        label = "optionContainer",
    )
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interaction, enabled)
            .clip(shape)
            .background(container)
            .border(if (selected) 2.dp else 1.dp, border, shape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioDot(selected)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    )
                }
            }
            AnimatedVisibility(visible = selected, enter = fadeIn(tween(180)), exit = fadeOut(tween(120))) {
                GlyphIcon(Glyph.Check, tint = MaterialTheme.colorScheme.primary, size = 20.dp, strokeWidth = 2.4.dp)
            }
        }
        AnimatedVisibility(
            visible = selected && description != null,
            enter = fadeIn(tween(200)) + expandVertically(spring(dampingRatio = 0.8f)),
            exit = fadeOut(tween(120)) + shrinkVertically(),
        ) {
            Text(
                text = description.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp, start = 30.dp),
            )
        }
    }
}

@Composable
private fun RadioDot(selected: Boolean) {
    val ring by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        animationSpec = tween(220),
        label = "radioRing",
    )
    val dotScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "radioDot",
    )
    Box(
        modifier = Modifier
            .size(20.dp)
            .border(2.dp, ring, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(10.dp * dotScale)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
    }
}

@Composable
fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    ExpressiveCard(
        modifier = modifier,
        container = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(ExpressiveCorners.tile),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    checkedBorderColor = Color.Transparent,
                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surface,
                    uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f),
                ),
            )
        }
    }
}

/**
 * Hero artwork. Debug builds show the character key art from the stock APK
 * (MAGIC FLUTE -> sn.png, MAGIVANT -> -x.png). Release builds override the same
 * drawable names with the official product photos under src/release/res, so the
 * published APK carries no character art. Everything else falls back to the drawn dongle.
 */
@Composable
fun DeviceArt(
    product: ProductKind,
    modifier: Modifier = Modifier,
    active: Boolean = true,
) {
    when (product) {
        ProductKind.Flute -> CharacterPortrait(
            portrait = R.drawable.portrait_magic_flute,
            product = product,
            modifier = modifier,
            active = active,
        )
        ProductKind.Magivant -> CharacterPortrait(
            portrait = R.drawable.portrait_magivant,
            product = product,
            modifier = modifier,
            active = active,
        )
        ProductKind.Unknown -> DongleArt(modifier = modifier, active = active)
    }
}

@Composable
private fun CharacterPortrait(
    @DrawableRes portrait: Int,
    product: ProductKind,
    modifier: Modifier,
    active: Boolean,
) {
    val accent = when (product) {
        ProductKind.Magivant -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
    val glow = if (active) 0.42f else 0.16f
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = glow), Color.Transparent),
                            center = center,
                            radius = size.minDimension * 0.54f,
                        ),
                        radius = size.minDimension * 0.54f,
                    )
                },
        )
        Image(
            painter = painterResource(portrait),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize(0.80f)
                .graphicsLayer { alpha = if (active) 1f else 0.45f }
                .clip(CircleShape)
                .border(1.5.dp, accent.copy(alpha = 0.35f), CircleShape),
        )
    }
}

@Composable
private fun DongleArt(
    modifier: Modifier,
    active: Boolean,
) {
    val accent = MaterialTheme.colorScheme.primary
    val accentSoft = accent.copy(alpha = if (active) 0.22f else 0.10f)
    val onAccent = MaterialTheme.colorScheme.onPrimary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val variantColor = MaterialTheme.colorScheme.surfaceVariant
    val outlineColor = MaterialTheme.colorScheme.outline
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.30f), Color.Transparent),
                center = Offset(w / 2f, h / 2f),
                radius = w * 0.55f,
            ),
            radius = w * 0.55f,
            center = Offset(w / 2f, h / 2f),
        )
        val bodyWidth = w * 0.34f
        val bodyHeight = h * 0.52f
        val bodyLeft = (w - bodyWidth) / 2f
        val bodyTop = h * 0.30f
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(accent, accent.copy(alpha = 0.65f), variantColor),
                start = Offset(bodyLeft, bodyTop),
                end = Offset(bodyLeft + bodyWidth, bodyTop + bodyHeight),
            ),
            topLeft = Offset(bodyLeft, bodyTop),
            size = Size(bodyWidth, bodyHeight),
            cornerRadius = CornerRadius(bodyWidth * 0.34f),
        )
        // cable
        val cable = Path().apply {
            moveTo(w / 2f, bodyTop)
            cubicTo(w / 2f, bodyTop - h * 0.16f, w * 0.28f, bodyTop - h * 0.20f, w * 0.26f, bodyTop - h * 0.30f)
        }
        drawPath(cable, accent.copy(alpha = 0.85f), style = Stroke(width = 5.dp.toPx()))
        drawCircle(color = accent, radius = 4.dp.toPx(), center = Offset(w * 0.26f, bodyTop - h * 0.30f))
        // screen / buttons
        drawRoundRect(
            color = onAccent.copy(alpha = 0.85f),
            topLeft = Offset(bodyLeft + bodyWidth * 0.22f, bodyTop + bodyHeight * 0.14f),
            size = Size(bodyWidth * 0.56f, bodyHeight * 0.12f),
            cornerRadius = CornerRadius(bodyHeight * 0.06f),
        )
        drawCircle(
            color = surfaceColor.copy(alpha = 0.9f),
            radius = bodyWidth * 0.13f,
            center = Offset(bodyLeft + bodyWidth * 0.5f, bodyTop + bodyHeight * 0.52f),
        )
        drawCircle(
            color = accentSoft,
            radius = bodyWidth * 0.34f,
            center = Offset(bodyLeft + bodyWidth * 0.5f, bodyTop + bodyHeight * 0.52f),
        )
        drawCircle(
            color = surfaceColor.copy(alpha = 0.75f),
            radius = bodyWidth * 0.10f,
            center = Offset(bodyLeft + bodyWidth * 0.5f, bodyTop + bodyHeight * 0.80f),
        )
        // connector
        drawRoundRect(
            color = outlineColor.copy(alpha = 0.55f),
            topLeft = Offset(w / 2f - bodyWidth * 0.16f, bodyTop + bodyHeight),
            size = Size(bodyWidth * 0.32f, h * 0.05f),
            cornerRadius = CornerRadius(2.dp.toPx()),
        )
    }
}
