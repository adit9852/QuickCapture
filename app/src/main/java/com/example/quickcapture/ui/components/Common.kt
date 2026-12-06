package com.example.quickcapture.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quickcapture.R
import com.example.quickcapture.data.ItemType
import com.example.quickcapture.ui.theme.LocalTypeColors

@DrawableRes
fun ItemType.iconRes(): Int = when (this) {
    ItemType.IDEA -> R.drawable.ic_bulb
    ItemType.TASK -> R.drawable.ic_task
    ItemType.SHOPPING -> R.drawable.ic_cart
    ItemType.REMINDER -> R.drawable.ic_bell
    ItemType.VOICE -> R.drawable.ic_mic
}

@StringRes
fun ItemType.labelRes(): Int = when (this) {
    ItemType.IDEA -> R.string.type_idea
    ItemType.TASK -> R.string.type_task
    ItemType.SHOPPING -> R.string.type_shopping
    ItemType.REMINDER -> R.string.type_reminder
    ItemType.VOICE -> R.string.type_voice
}

/** One of the app's line icons. Pass null as [contentDescription] when the icon is decorative. */
@Composable
fun QcIcon(
    @DrawableRes icon: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    Icon(painter = painterResource(icon), contentDescription = contentDescription, modifier = modifier, tint = tint)
}

/** Type icon on its pastel circle. */
@Composable
fun TypeBadge(type: ItemType, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val colors = LocalTypeColors.current.of(type)
    Box(
        modifier = modifier.size(size).background(colors.container, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        QcIcon(type.iconRes(), contentDescription = null, modifier = Modifier.size(size * 0.5f), tint = colors.content)
    }
}

/**
 * Pill-shaped choice chip. Selected chips take the pastel of their type
 * (or [selectedContainer] when given); idle chips use [idleContainer].
 */
@Composable
fun PillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    selectedContainer: Color = MaterialTheme.colorScheme.primaryContainer,
    selectedContent: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    idleContainer: Color = MaterialTheme.colorScheme.surfaceContainer,
    idleContent: Color = MaterialTheme.colorScheme.onSurface,
) {
    val content = if (selected) selectedContent else idleContent
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .padding(vertical = 4.dp)
            .clip(CircleShape)
            .background(if (selected) selectedContainer else idleContainer)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (icon != null) QcIcon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = content)
        Text(label, style = MaterialTheme.typography.labelLarge, color = content, maxLines = 1)
    }
}

/** Pill-shaped button with an optional icon, for actions that sit in the page (add a photo, fix mistakes). */
@Composable
fun PillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    container: Color = MaterialTheme.colorScheme.surfaceContainer,
    content: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .padding(vertical = 4.dp)
            .clip(CircleShape)
            .background(container)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (icon != null) QcIcon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = content)
        Text(label, style = MaterialTheme.typography.labelLarge, color = content, maxLines = 1)
    }
}

/** Chip for an item type, coloured with that type's pastel when selected. */
@Composable
fun TypeChip(
    type: ItemType,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    idleContainer: Color = MaterialTheme.colorScheme.surfaceContainer,
    idleContent: Color = MaterialTheme.colorScheme.onSurface,
) {
    val colors = LocalTypeColors.current.of(type)
    PillChip(
        label = stringResource(type.labelRes()),
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        icon = type.iconRes(),
        selectedContainer = colors.container,
        selectedContent = colors.content,
        idleContainer = idleContainer,
        idleContent = idleContent,
    )
}

/** "Dot", the logo: a squircle with two eyes, a smile and a sparkle. Drawn in theme colours. */
@Composable
fun DotLogo(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    body: Color = MaterialTheme.colorScheme.primary,
    face: Color = MaterialTheme.colorScheme.onPrimary,
) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.minDimension / 48f // the logo is designed on a 48-unit grid
        drawRoundRect(
            color = body,
            topLeft = Offset(4 * u, 4 * u),
            size = androidx.compose.ui.geometry.Size(40 * u, 40 * u),
            cornerRadius = CornerRadius(15 * u, 15 * u),
        )
        drawCircle(face, radius = 2.6f * u, center = Offset(18 * u, 22 * u))
        drawCircle(face, radius = 2.6f * u, center = Offset(30 * u, 22 * u))
        val smile = Path().apply {
            moveTo(19 * u, 29 * u)
            cubicTo(21.5f * u, 32 * u, 26.5f * u, 32 * u, 29 * u, 29 * u)
        }
        drawPath(smile, face, style = Stroke(width = 2.6f * u, cap = StrokeCap.Round))
        drawLine(face, Offset(36 * u, 8 * u), Offset(36 * u, 14 * u), strokeWidth = 2.2f * u, cap = StrokeCap.Round)
        drawLine(face, Offset(33 * u, 11 * u), Offset(39 * u, 11 * u), strokeWidth = 2.2f * u, cap = StrokeCap.Round)
    }
}
