package com.timeup.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.timeup.app.ui.theme.T

/*
 * TimeUp's own small design system. Instead of stock Material buttons we
 * use soft pill shapes, spring "squish" on press and light haptics, so the
 * app feels tactile and not like every other template.
 */

/* ------------------------------------------------------------------ */
/*  Press feedback                                                     */
/* ------------------------------------------------------------------ */

@Composable
fun Modifier.squishClick(
    enabled: Boolean = true,
    haptic: Boolean = true,
    pressedScale: Float = 0.95f,
    onClick: () -> Unit
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow),
        label = "squish"
    )
    val h = LocalHapticFeedback.current
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = interaction, indication = null, enabled = enabled) {
            if (haptic) h.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

/* ------------------------------------------------------------------ */
/*  Buttons                                                            */
/* ------------------------------------------------------------------ */

enum class PillStyle { Ink, Accent, Soft, Outline }

@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    style: PillStyle = PillStyle.Ink,
    enabled: Boolean = true,
    height: Dp = 52.dp
) {
    val c = T.colors
    val (bg, fg) = when (style) {
        PillStyle.Ink -> c.ink to c.bg
        PillStyle.Accent -> c.accent to c.onAccent
        PillStyle.Soft -> c.surfaceAlt to c.ink
        PillStyle.Outline -> Color.Transparent to c.ink
    }
    Row(
        modifier = modifier
            .height(height)
            .squishClick(enabled = enabled, onClick = onClick)
            .clip(CircleShape)
            .background(if (enabled) bg else c.surfaceAlt)
            .then(if (style == PillStyle.Outline) Modifier.border(BorderStroke(1.dp, c.line), CircleShape) else Modifier)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        val tint = if (enabled) fg else c.muted
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = T.type.bodyStrong, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun RoundIconButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PillStyle = PillStyle.Soft,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    contentDescription: String? = null
) {
    val c = T.colors
    val (bg, fg) = when (style) {
        PillStyle.Ink -> c.ink to c.bg
        PillStyle.Accent -> c.accent to c.onAccent
        PillStyle.Soft -> c.surfaceAlt to c.ink
        PillStyle.Outline -> Color.Transparent to c.inkSoft
    }
    Box(
        modifier = modifier
            .size(size)
            .squishClick(onClick = onClick, pressedScale = 0.9f)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = fg, modifier = Modifier.size(iconSize))
    }
}

/* ------------------------------------------------------------------ */
/*  Surfaces                                                           */
/* ------------------------------------------------------------------ */

@Composable
fun Tile(
    modifier: Modifier = Modifier,
    color: Color = T.colors.surface,
    onClick: (() -> Unit)? = null,
    padding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.squishClick(pressedScale = 0.98f, haptic = false, onClick = onClick) else Modifier)
            .clip(RoundedCornerShape(28.dp))
            .background(color)
            .padding(padding),
        content = content
    )
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, style = T.type.title, color = T.colors.ink, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(
                action,
                style = T.type.label,
                color = T.colors.inkSoft,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun Dot(color: Color, size: Dp = 10.dp) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
fun EmptyNote(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = T.type.body,
        color = T.colors.muted,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 24.dp)
    )
}

/* ------------------------------------------------------------------ */
/*  Selection controls                                                 */
/* ------------------------------------------------------------------ */

/** Segmented control with a sliding thumb. */
@Composable
fun Segmented(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = T.colors
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(CircleShape)
            .background(c.surfaceAlt)
            .padding(4.dp)
    ) {
        val segW = maxWidth / options.size
        val offset by animateDpAsState(
            targetValue = segW * selected,
            animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
            label = "thumb"
        )
        Box(
            Modifier
                .offset(x = offset)
                .width(segW)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(c.surface)
        )
        Row(Modifier.fillMaxWidth()) {
            options.forEachIndexed { i, label ->
                val color by animateColorAsState(if (i == selected) c.ink else c.muted, tween(200), label = "segColor")
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(i) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, style = T.type.label, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun Chip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: Color? = null
) {
    val c = T.colors
    val bg by animateColorAsState(if (selected) c.ink else c.surfaceAlt, tween(180), label = "chipBg")
    val fg by animateColorAsState(if (selected) c.bg else c.inkSoft, tween(180), label = "chipFg")
    Row(
        modifier = modifier
            .height(38.dp)
            .squishClick(onClick = onClick, pressedScale = 0.93f)
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            Dot(leading, 8.dp)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = T.type.label, color = fg, maxLines = 1)
    }
}

/** Round check-mark toggle. */
@Composable
fun CheckCircle(checked: Boolean, onToggle: () -> Unit, color: Color = T.colors.ink) {
    val c = T.colors
    val bg by animateColorAsState(if (checked) color else Color.Transparent, tween(180), label = "check")
    Box(
        modifier = Modifier
            .size(26.dp)
            .squishClick(onClick = onToggle, pressedScale = 0.85f)
            .clip(CircleShape)
            .background(bg)
            .border(1.5.dp, if (checked) color else c.muted.copy(alpha = 0.6f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Canvas(Modifier.size(12.dp)) {
                val w = size.width
                val h = size.height
                drawLine(c.bg, Offset(w * 0.08f, h * 0.55f), Offset(w * 0.4f, h * 0.85f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(c.bg, Offset(w * 0.4f, h * 0.85f), Offset(w * 0.95f, h * 0.15f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/*  Progress                                                           */
/* ------------------------------------------------------------------ */

@Composable
fun ProgressLine(
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color = T.colors.ink,
    track: Color = T.colors.surfaceAlt,
    height: Dp = 6.dp
) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(700), label = "line")
    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val r = size.height / 2
        drawLine(track, Offset(r, r), Offset(size.width - r, r), strokeWidth = size.height, cap = StrokeCap.Round)
        if (f > 0f) {
            val end = r + (size.width - 2 * r) * f
            drawLine(color, Offset(r, r), Offset(end, r), strokeWidth = size.height, cap = StrokeCap.Round)
        }
    }
}

@Composable
fun Ring(
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color = T.colors.ink,
    track: Color = T.colors.surfaceAlt,
    stroke: Dp = 10.dp,
    content: @Composable () -> Unit = {}
) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(900), label = "ring")
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val sw = stroke.toPx()
            val d = size.minDimension - sw
            val topLeft = Offset((size.width - d) / 2, (size.height - d) / 2)
            drawArc(track, 0f, 360f, false, topLeft, Size(d, d), style = Stroke(sw, cap = StrokeCap.Round))
            if (f > 0f) drawArc(color, -90f, 360f * f, false, topLeft, Size(d, d), style = Stroke(sw, cap = StrokeCap.Round))
        }
        content()
    }
}

/* ------------------------------------------------------------------ */
/*  Inputs                                                             */
/* ------------------------------------------------------------------ */

@Composable
fun Field(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    textStyle: TextStyle = T.type.body,
    keyboardOptions: KeyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
) {
    val c = T.colors
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = singleLine,
        minLines = minLines,
        textStyle = textStyle.copy(color = c.ink),
        cursorBrush = SolidColor(c.accent),
        keyboardOptions = keyboardOptions,
        modifier = modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(c.surfaceAlt)
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                if (value.isEmpty()) Text(placeholder, style = textStyle, color = c.muted)
                inner()
            }
        }
    )
}

/** − value + */
@Composable
fun Stepper(
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier,
    caption: String? = null
) {
    val c = T.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(c.surfaceAlt)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RoundIconButton(Icons.Rounded.Remove, onMinus, style = PillStyle.Outline, size = 40.dp)
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = T.type.title, color = c.ink, maxLines = 1)
            if (caption != null) Text(caption, style = T.type.caption, color = c.muted, maxLines = 1)
        }
        RoundIconButton(Icons.Rounded.Add, onPlus, style = PillStyle.Outline, size = 40.dp)
    }
}

@Composable
fun FieldLabel(text: String) {
    Text(text, style = T.type.label, color = T.colors.inkSoft, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp, top = 4.dp))
}
