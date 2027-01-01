package com.clarity.browser.ui.components

import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.luminance
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

val DefaultAccentColor = Color(0xFFCDE4FB) // Blue (default)

private val PresetAccentColors = listOf(
    DefaultAccentColor, // Blue (default)
    Color(0xFF4ADE80),  // Green
    Color(0xFFEF4444),  // Red
    Color(0xFFEAB308)   // Yellow
)

private val RainbowSweepBrush = Brush.sweepGradient(
    listOf(
        Color.Red, Color.Yellow, Color.Green,
        Color.Cyan, Color.Blue, Color.Magenta, Color.Red
    )
)

@Composable
fun ThemeColorSection(
    useMaterialYou: Boolean,
    selectedAccent: Color,
    onToggleMaterialYou: (Boolean) -> Unit,
    onSelectAccent: (Color) -> Unit
) {
    val supportsMaterialYou = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    var showColorWheelDialog by remember { mutableStateOf(false) }
    val isCustomColor = PresetAccentColors.none { it.toArgb() == selectedAccent.toArgb() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (supportsMaterialYou) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("use material you colors", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "match your wallpaper's colors instead of a custom accent.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = useMaterialYou, onCheckedChange = onToggleMaterialYou)
            }
        }

        AnimatedVisibility(visible = !supportsMaterialYou || !useMaterialYou) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PresetAccentColors.forEach { swatch ->
                    val isSelected = swatch.toArgb() == selectedAccent.toArgb()
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .then(
                                if (isSelected) {
                                    Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                } else {
                                    Modifier
                                }
                            )
                            .clickable { onSelectAccent(swatch) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = if (swatch.luminance() > 0.5f) Color(0xFF111312) else Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Rainbow custom color trigger
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(RainbowSweepBrush)
                        .then(
                            if (isCustomColor) {
                                Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                            } else {
                                Modifier
                            }
                        )
                        .clickable { showColorWheelDialog = true },
                    contentAlignment = Alignment.Center
                ) {
                    if (isCustomColor) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(selectedAccent)
                                .border(2.dp, Color.White, CircleShape)
                        )
                    }
                }
            }
        }
    }

    if (showColorWheelDialog) {
        ColorWheelPickerDialog(
            initialColor = selectedAccent,
            onDismiss = { showColorWheelDialog = false },
            onConfirm = { picked ->
                onSelectAccent(picked)
                showColorWheelDialog = false
            }
        )
    }
}

@Composable
fun ColorWheelPickerDialog(
    initialColor: Color,
    onDismiss: () -> Unit,
    onConfirm: (Color) -> Unit
) {
    val initialHsv = remember(initialColor) {
        FloatArray(3).also { AndroidColor.colorToHSV(initialColor.toArgb(), it) }
    }

    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1]) }
    var value by remember { mutableFloatStateOf(initialHsv[2]) }

    val currentColor = remember(hue, saturation, value) {
        Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, value)))
    }

    var hexInput by remember { mutableStateOf(currentColor.toHexString()) }

    fun syncHexFromWheel(h: Float, s: Float, v: Float) {
        val c = Color(AndroidColor.HSVToColor(floatArrayOf(h, s, v)))
        hexInput = c.toHexString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("custom accent") },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Canvas(
                    modifier = Modifier
                        .size(216.dp)
                        .pointerInput(Unit) {
                            fun updateFromOffset(pos: Offset) {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val radius = min(cx, cy)
                                val dx = pos.x - cx
                                val dy = pos.y - cy
                                val dist = hypot(dx, dy).coerceAtMost(radius)
                                val angle = ((Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())) + 360.0) % 360.0).toFloat()

                                hue = angle
                                saturation = (dist / radius).coerceIn(0f, 1f)
                                syncHexFromWheel(hue, saturation, value)
                            }

                            awaitEachGesture {
                                val down = awaitFirstDown()
                                updateFromOffset(down.position)
                                drag(down.id) { change ->
                                    change.consume()
                                    updateFromOffset(change.position)
                                }
                            }
                        }
                ) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    drawCircle(brush = RainbowSweepBrush, radius = radius, center = center)

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, Color.Transparent),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )

                    if (value < 1f) {
                        drawCircle(
                            color = Color.Black.copy(alpha = 1f - value),
                            radius = radius,
                            center = center
                        )
                    }

                    val rad = Math.toRadians(hue.toDouble())
                    val thumbCenter = Offset(
                        x = center.x + (saturation * radius * cos(rad)).toFloat(),
                        y = center.y + (saturation * radius * sin(rad)).toFloat()
                    )
                    drawCircle(color = currentColor, radius = 12.dp.toPx(), center = thumbCenter)
                    drawCircle(color = Color.White, radius = 12.dp.toPx(), center = thumbCenter, style = Stroke(3.dp.toPx()))
                    drawCircle(color = Color.Black.copy(alpha = 0.25f), radius = 13.5.dp.toPx(), center = thumbCenter, style = Stroke(1.dp.toPx()))
                }

                Slider(
                    value = value,
                    onValueChange = {
                        value = it
                        syncHexFromWheel(hue, saturation, value)
                    },
                    valueRange = 0.15f..1f,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        val cleaned = raw.uppercase()
                            .removePrefix("#")
                            .filter { it in "0123456789ABCDEF" }
                            .take(6)
                        hexInput = "#$cleaned"
                        if (cleaned.length == 6) {
                            cleaned.toLongOrNull(16)?.let { rgb ->
                                val hsv = FloatArray(3)
                                AndroidColor.colorToHSV((0xFF000000L or rgb).toInt(), hsv)
                                hue = hsv[0]
                                saturation = hsv[1]
                                value = hsv[2]
                            }
                        }
                    },
                    singleLine = true,
                    label = { Text("HEX") },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(currentColor)
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(currentColor) }) {
                Text("apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("cancel")
            }
        }
    )
}

private fun Color.toHexString(): String =
    "#%06X".format(0xFFFFFF and this.toArgb())

