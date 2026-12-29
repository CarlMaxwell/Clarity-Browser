package com.clarity.browser.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Check
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.clarity.browser.ui.theme.ClarityThemePalette
import com.clarity.browser.ui.theme.ClarityButtonRole
import com.clarity.browser.ui.theme.ClarityDimens
import com.clarity.browser.ui.theme.ClarityShapes
import com.clarity.browser.ui.theme.ClarityType
import com.clarity.browser.ui.theme.buttonColors

@Composable
fun ClarityIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: ClarityButtonRole = ClarityButtonRole.SecondaryContainer,
    enabled: Boolean = true
) {
    val pair = MaterialTheme.colorScheme.buttonColors(role)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = ClarityShapes.buttonShape(role),
        color = pair.container.copy(alpha = if (enabled) 1f else 0.38f),
        contentColor = pair.content.copy(alpha = if (enabled) 1f else 0.38f),
        modifier = modifier.size(ClarityDimens.IconButtonSize)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(ClarityDimens.ButtonIconSize)
            )
        }
    }
}

@Composable
fun ClarityButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    role: ClarityButtonRole = ClarityButtonRole.Primary,
    fillWidth: Boolean = true,
    enabled: Boolean = true
) {
    val pair = MaterialTheme.colorScheme.buttonColors(role)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = ClarityShapes.buttonShape(role),
        color = pair.container.copy(alpha = if (enabled) 1f else 0.38f),
        contentColor = pair.content.copy(alpha = if (enabled) 1f else 0.38f),
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = ClarityDimens.ButtonHeight)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(ClarityDimens.ButtonIconSize)
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
                text = label,
                style = ClarityType.Body,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

data class ClarityGroupOption<T>(
    val value: T,
    val label: String,
    val icon: ImageVector? = null
)

@Composable
fun <T> ClarityButtonGroup(
    options: List<ClarityGroupOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val itemHeight = if (fillWidth) {
        ClarityDimens.ButtonGroupTallHeight
    } else {
        ClarityDimens.ButtonGroupCompactHeight
    }

    Row(
        modifier = modifier.then(
            if (fillWidth) {
                Modifier.fillMaxWidth()
            } else {
                Modifier.horizontalScroll(rememberScrollState())
            }
        ),
        horizontalArrangement = Arrangement.spacedBy(ClarityDimens.ButtonGroupGap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, option ->
            val isSelected = option.value == selected
            val containerColor = if (isSelected) colors.primary else colors.secondaryContainer
            val contentColor = if (isSelected) colors.onPrimary else colors.onSecondaryContainer

            Surface(
                onClick = { onSelect(option.value) },
                shape = ClarityShapes.buttonGroupItemShape(index, options.size, isSelected),
                color = containerColor,
                contentColor = contentColor,
                modifier = Modifier
                    .then(if (fillWidth) Modifier.weight(1f) else Modifier)
                    .defaultMinSize(minHeight = itemHeight)
                    .height(itemHeight)
            ) {
                if (fillWidth) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (option.icon != null) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = null,
                                modifier = Modifier.size(ClarityDimens.ButtonIconSize)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        Text(
                            text = option.label,
                            style = ClarityType.Caption,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (option.icon != null) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = option.label,
                            style = ClarityType.Heading,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ClarityListGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = ClarityDimens.ScreenHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(ClarityDimens.GroupedItemSpacing),
        content = content
    )
}

@Composable
fun ClarityListItem(
    title: String,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailingContent: @Composable RowScope.() -> Unit = {},
    expandedContent: (@Composable ColumnScope.() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val shape = ClarityShapes.groupedItemShape(index, count)

    val itemContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        style = ClarityType.Heading,
                        color = colors.onSurface
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = ClarityType.Caption,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    content = trailingContent
                )
            }
            if (expandedContent != null) {
                expandedContent()
            }
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = colors.surfaceContainer,
            contentColor = colors.onSurface,
            modifier = modifier.fillMaxWidth(),
            content = itemContent
        )
    } else {
        Surface(
            shape = shape,
            color = colors.surfaceContainer,
            contentColor = colors.onSurface,
            modifier = modifier.fillMaxWidth(),
            content = itemContent
        )
    }
}

@Composable
fun ClaritySwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onRowClick: (() -> Unit)? = null,
    showArrowForward: Boolean = false
) {
    ClarityListItem(
        title = title,
        subtitle = subtitle,
        index = index,
        count = count,
        onClick = onRowClick ?: { onCheckedChange(!checked) },
        modifier = modifier,
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
            if (showArrowForward) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    )
}

@Composable
fun <T> ClarityPickerRow(
    title: String,
    options: List<ClarityGroupOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    val colors = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.value == selected }?.label.orEmpty()

    Box(modifier = modifier.fillMaxWidth()) {
        ClarityListItem(
            title = title,
            subtitle = subtitle,
            index = index,
            count = count,
            onClick = { expanded = true },
            trailingContent = {
                Text(
                    text = selectedLabel,
                    style = ClarityType.Heading,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Rounded.UnfoldMore,
                    contentDescription = "Choose $title",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option.label,
                            style = ClarityType.Heading
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(option.value)
                    }
                )
            }
        }
    }
}

@Composable
fun <T> ClarityExpandablePickerRow(
    title: String,
    options: List<ClarityGroupOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    initiallyExpanded: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val selectedLabel = options.firstOrNull { it.value == selected }?.label.orEmpty()
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "pickerAltChevron"
    )

    ClarityListItem(
        title = title,
        subtitle = subtitle,
        index = index,
        count = count,
        onClick = { expanded = !expanded },
        modifier = modifier,
        trailingContent = {
            Text(
                text = selectedLabel,
                style = ClarityType.Heading,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                tint = colors.onSurfaceVariant,
                modifier = Modifier
                    .size(16.dp)
                    .rotate(chevronRotation)
            )
        },
        expandedContent = {
            AnimatedVisibility(visible = expanded) {
                ClarityButtonGroup(
                    options = options,
                    selected = selected,
                    onSelect = onSelect,
                    fillWidth = false,
                    modifier = Modifier.padding(top = 14.dp)
                )
            }
        }
    )
}

@Composable
fun ClarityNavRow(
    title: String,
    onClick: () -> Unit,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    externalOrSheet: Boolean = false
) {
    ClarityListItem(
        title = title,
        subtitle = subtitle,
        index = index,
        count = count,
        onClick = onClick,
        modifier = modifier,
        trailingContent = {
            Icon(
                imageVector = if (externalOrSheet) {
                    Icons.Rounded.ArrowOutward
                } else {
                    Icons.AutoMirrored.Rounded.ArrowForward
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    )
}
@Composable
fun ClarityPaletteSwatchRow(
    selected: ClarityThemePalette,
    onSelect: (ClarityThemePalette) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ClarityThemePalette.entries.forEach { option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(option.swatchColor)
                    .border(
                        width = if (isSelected) 3.dp else 1.dp,
                        color = if (isSelected) colors.onSurface else colors.outlineVariant,
                        shape = CircleShape
                    )
                    .clickable { onSelect(option) },
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "${option.label} selected",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

