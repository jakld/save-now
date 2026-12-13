package io.github.jakld.savenow.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jakld.savenow.ui.theme.LocalPalette
import io.github.jakld.savenow.ui.theme.Radius
import io.github.jakld.savenow.ui.theme.Spacing
import io.github.jakld.savenow.ui.theme.TypeScale

val W600 = FontWeight.SemiBold
val W700 = FontWeight.Bold

/** Text with an explicit style, so nothing leaks in from Material's defaults. */
@Composable
fun T(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = TypeScale.body,
    weight: FontWeight = FontWeight.Normal,
    color: Color = LocalPalette.current.text,
    align: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = if (maxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis,
    lineHeight: TextUnit = TextUnit.Unspecified,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    uppercase: Boolean = false,
) {
    Text(
        text = if (uppercase) text.uppercase() else text,
        modifier = modifier,
        maxLines = maxLines,
        overflow = overflow,
        style = TextStyle(
            color = color,
            fontSize = size,
            fontWeight = weight,
            lineHeight = lineHeight,
            letterSpacing = letterSpacing,
            textAlign = align ?: TextAlign.Unspecified,
        ),
    )
}

/** Click with "opacity while pressed" feedback instead of a ripple. */
@Composable
fun Modifier.pressable(
    enabled: Boolean = true,
    pressedAlpha: Float = 0.6f,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val a = if (pressed && enabled) pressedAlpha else 1f
    return this
        .graphicsLayer { alpha = a }
        .clickable(interactionSource = source, indication = null, enabled = enabled, role = role, onClick = onClick)
}

@Composable
fun AppIcon(icon: ImageVector, color: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Icon(icon, contentDescription = null, tint = color, modifier = modifier.size(size))
}

/** Rounded, bordered group of rows (the settings cards). */
@Composable
fun Group(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalPalette.current
    val shape = RoundedCornerShape(Radius.md)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(c.surface, shape)
            .border(Dp.Hairline, c.border, shape)
            .padding(horizontal = Spacing.lg),
        content = content,
    )
}

/** Section label above a group, with an optional muted text action on the right. */
@Composable
fun SectionLabel(text: String, actionLabel: String? = null, onAction: () -> Unit = {}) {
    val c = LocalPalette.current
    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
        T(
            text,
            size = TypeScale.caption,
            weight = W700,
            color = c.textMuted,
            letterSpacing = 0.8.sp,
            uppercase = true,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null) {
            T(
                actionLabel,
                size = TypeScale.label,
                weight = W700,
                color = c.textMuted,
                modifier = Modifier.pressable(pressedAlpha = 0.5f, onClick = onAction).padding(vertical = Spacing.xs),
            )
        }
    }
}

/** Section: label plus its content. */
@Composable
fun Block(
    title: String,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        SectionLabel(title, actionLabel, onAction)
        content()
    }
}

/** A row inside a [Group]: leading icon, label with optional hint, and trailing content or a chevron. */
@Composable
fun SettingsRow(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    hintColor: Color? = null,
    labelOverflow: TextOverflow = TextOverflow.Ellipsis,
    role: Role? = null,
    onClick: (() -> Unit)? = null,
    right: (@Composable () -> Unit)? = null,
) {
    val c = LocalPalette.current
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .then(if (onClick != null) Modifier.pressable(role = role, onClick = onClick) else Modifier)
            .padding(vertical = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        AppIcon(icon, c.textMuted)
        Column(Modifier.weight(1f)) {
            T(label, size = TypeScale.body, weight = W600, maxLines = 2, overflow = labelOverflow)
            if (hint != null) {
                T(hint, size = TypeScale.caption, color = hintColor ?: c.textMuted, modifier = Modifier.padding(top = 2.dp))
            }
        }
        when {
            right != null -> right()
            onClick != null -> AppIcon(AppIcons.ChevronRight, c.textFaint, size = 18.dp)
        }
    }
}
