package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BoseTechThemeTokens
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.abs

@Composable
fun BoseTechLogo(
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(R.drawable.ic_bosetech_logo),
        contentDescription = "BoseTech emblem",
        modifier = modifier.size(size)
    )
}

@Composable
fun BoseTechWordmark(
    fontSize: Float = 18f,
    modifier: Modifier = Modifier
) {
    val p = BoseTechThemeTokens.palette
    Text(
        text = "BOSETECH",
        color = p.accent,
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = fontSize.sp,
        letterSpacing = (fontSize * 0.08f).sp,
        maxLines = 1,
        modifier = modifier
    )
}

@Composable
fun ConsoleCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    backgroundColor: Color? = null,
    padding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = BoseTechThemeTokens.palette
    val shape = RoundedCornerShape(12.dp)
    Surface(
        color = backgroundColor ?: p.card,
        shape = shape,
        border = BorderStroke(1.dp, borderColor ?: p.border),
        modifier = modifier
            .then(
                if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier
            )
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    showDot: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.42f), CircleShape)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Text(
            text = label,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
fun ConsolePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
) {
    val p = BoseTechThemeTokens.palette
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = p.accent,
            contentColor = p.onAccent,
            disabledContainerColor = p.pill,
            disabledContentColor = p.textMuted
        ),
        contentPadding = contentPadding,
        modifier = modifier
            .heightIn(min = 48.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Text(
            text = text,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ConsoleSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val p = BoseTechThemeTokens.palette
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = p.pill,
            contentColor = p.textPrimary
        ),
        border = BorderStroke(1.dp, p.border),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Text(
            text = text,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ConsoleDangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val p = BoseTechThemeTokens.palette
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = p.danger.copy(alpha = 0.14f),
            contentColor = p.danger
        ),
        border = BorderStroke(1.dp, p.danger.copy(alpha = 0.45f)),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Text(text = text, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
fun ConsoleTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    monospace: Boolean = false,
    singleLine: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    trailingIcon: (@Composable () -> Unit)? = null,
    testTag: String? = null
) {
    val p = BoseTechThemeTokens.palette
    Column(modifier = modifier) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = p.textSecondary,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = if (placeholder.isNotEmpty()) {
                { Text(placeholder, color = p.textMuted, fontSize = 13.sp) }
            } else null,
            singleLine = singleLine,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            trailingIcon = trailingIcon,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = p.textPrimary,
                fontFamily = if (monospace) JetBrainsMonoFamily else InterFontFamily
            ),
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = p.inputBg,
                unfocusedContainerColor = p.inputBg,
                focusedBorderColor = p.accent,
                unfocusedBorderColor = p.border,
                cursorColor = p.accent,
                focusedTextColor = p.textPrimary,
                unfocusedTextColor = p.textPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        )
    }
}

@Composable
fun <T> SubTabBar(
    items: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = BoseTechThemeTokens.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .clip(RoundedCornerShape(10.dp))
            .background(p.bar)
            .border(1.dp, p.border, RoundedCornerShape(10.dp))
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items.forEach { (key, label) ->
            val isActive = key == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isActive) p.accentTint else Color.Transparent)
                    .then(
                        if (isActive) Modifier.border(1.dp, p.accent.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        else Modifier
                    )
                    .clickable { onSelect(key) }
                    .padding(horizontal = 13.dp, vertical = 8.dp)
            ) {
                Text(
                    text = label,
                    color = if (isActive) p.accent else p.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun PageHeader(
    eyebrow: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actions: (@Composable RowScope.() -> Unit)? = null
) {
    val p = BoseTechThemeTokens.palette
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = eyebrow.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = p.accent
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = p.textPrimary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            if (actions != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions
                )
            }
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = p.textMuted,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
fun LabeledSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val p = BoseTechThemeTokens.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
            if (!subtitle.isNullOrEmpty()) {
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = p.textMuted)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = p.onAccent,
                checkedTrackColor = p.accent,
                uncheckedThumbColor = p.textMuted,
                uncheckedTrackColor = p.pill,
                uncheckedBorderColor = p.border
            ),
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
fun ProgressMetricRow(
    label: String,
    percent: Int,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val p = BoseTechThemeTokens.palette
    val clamped = percent.coerceIn(0, 100)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(label, fontSize = 11.sp, color = p.textSecondary)
            Text(
                "$clamped%",
                fontSize = 11.sp,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                color = p.textPrimary
            )
        }
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(p.inputBg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped / 100f)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
    }
}

@Composable
fun KeyValueRow(
    label: String,
    value: String,
    monospaceValue: Boolean = true,
    valueColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val p = BoseTechThemeTokens.palette
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = p.textMuted)
        Text(
            text = value,
            fontFamily = if (monospaceValue) JetBrainsMonoFamily else InterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = valueColor ?: p.textPrimary
        )
    }
}

@Composable
fun LiveSpeedChart(
    downloadSeries: List<Float>,
    uploadSeries: List<Float>,
    modifier: Modifier = Modifier
) {
    val p = BoseTechThemeTokens.palette
    Canvas(modifier = modifier.fillMaxWidth()) {
        if (downloadSeries.size < 2) return@Canvas
        val maxVal = (downloadSeries.maxOrNull() ?: 100f).coerceAtLeast(100f) * 1.15f
        val stepX = size.width / (downloadSeries.size - 1).coerceAtLeast(1)

        // Subtle horizontal grid lines
        for (i in 1..3) {
            val y = size.height * (i / 4f)
            drawLine(
                color = p.border.copy(alpha = 0.45f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        fun buildSmoothPath(values: List<Float>): Path {
            val path = Path()
            values.forEachIndexed { idx, v ->
                val x = idx * stepX
                val y = size.height - (v / maxVal).coerceIn(0f, 1f) * (size.height - 8f) - 4f
                if (idx == 0) {
                    path.moveTo(x, y)
                } else {
                    val prevX = (idx - 1) * stepX
                    val prevY = size.height - (values[idx - 1] / maxVal).coerceIn(0f, 1f) * (size.height - 8f) - 4f
                    val midX = (prevX + x) / 2f
                    path.cubicTo(midX, prevY, midX, y, x, y)
                }
            }
            return path
        }

        val downPath = buildSmoothPath(downloadSeries)
        val fillPath = Path().apply {
            addPath(downPath)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(p.accent.copy(alpha = 0.28f), p.accent.copy(alpha = 0.01f))
            )
        )
        drawPath(
            path = downPath,
            color = p.accent,
            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        if (uploadSeries.size >= 2) {
            val upPath = buildSmoothPath(uploadSeries)
            drawPath(
                path = upPath,
                color = p.online,
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
fun PhysicalPortsStrip(
    ports: List<Triple<String, Boolean, String>>,
    onPortClick: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val p = BoseTechThemeTokens.palette
    ConsoleCard(modifier = modifier.fillMaxWidth(), padding = 14.dp) {
        val activeCount = ports.count { it.second }
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
        ) {
            Text(
                text = "Physical Ports — BoseTech Gateway",
                style = MaterialTheme.typography.titleSmall,
                color = p.textPrimary
            )
            Text(
                text = "$activeCount/${ports.size} Active",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = p.online
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            ports.forEachIndexed { idx, (label, active, sub) ->
                val color = if (active) p.online else p.textMuted
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) p.online.copy(alpha = 0.12f) else p.inputBg)
                        .border(1.dp, if (active) p.online.copy(alpha = 0.5f) else p.border, RoundedCornerShape(8.dp))
                        .then(
                            if (onPortClick != null && idx > 0) Modifier.clickable { onPortClick(idx) } else Modifier
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cable,
                        contentDescription = "$label port",
                        tint = color,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = label,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = color
                    )
                    if (sub.isNotEmpty()) {
                        Text(
                            text = sub,
                            fontSize = 10.sp,
                            color = p.textMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QrCodeCanvas(
    seed: String,
    size: Dp = 140.dp,
    modifier: Modifier = Modifier
) {
    val modules = 21
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White)
            .padding(10.dp)
    ) {
        Canvas(modifier = Modifier.size(size - 20.dp)) {
            val cell = this.size.width / modules
            val dark = Color(0xFF071222)

            fun drawFinder(gx: Int, gy: Int) {
                drawRoundRect(
                    color = dark,
                    topLeft = Offset(gx * cell, gy * cell),
                    size = Size(7 * cell, 7 * cell),
                    cornerRadius = CornerRadius(cell * 0.5f, cell * 0.5f)
                )
                drawRect(
                    color = Color.White,
                    topLeft = Offset((gx + 1) * cell, (gy + 1) * cell),
                    size = Size(5 * cell, 5 * cell)
                )
                drawRect(
                    color = dark,
                    topLeft = Offset((gx + 2) * cell, (gy + 2) * cell),
                    size = Size(3 * cell, 3 * cell)
                )
            }

            drawFinder(0, 0)
            drawFinder(modules - 7, 0)
            drawFinder(0, modules - 7)

            var hash = seed.hashCode()
            for (r in 0 until modules) {
                for (c in 0 until modules) {
                    val inTopLeft = r < 8 && c < 8
                    val inTopRight = r < 8 && c >= modules - 8
                    val inBottomLeft = r >= modules - 8 && c < 8
                    if (inTopLeft || inTopRight || inBottomLeft) continue
                    hash = hash * 1103515245 + 12345 + r * 31 + c * 17
                    if (abs(hash) % 2 == 0) {
                        drawRect(
                            color = dark,
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell + 0.5f, cell + 0.5f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color? = null
) {
    val p = BoseTechThemeTokens.palette
    val active = accentColor ?: p.accent
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(CircleShape)
            .background(if (selected) active.copy(alpha = 0.18f) else p.pill)
            .border(1.dp, if (selected) active.copy(alpha = 0.55f) else p.border, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) active else p.textSecondary,
            maxLines = 1
        )
    }
}
